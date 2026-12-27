package app.sahab.video;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.zip.CRC32;
import org.json.*;

/** Files from one phone to another over any network: several streams at once, each piece checked, and what was cut goes on
 from its place. Knows nothing of radios or screens: `Near` gives it the way and the files. */
final class Carry{
 static final int MAGIC=0x53414831,PIECE=2<<20,HEAD=16<<20;
 /** Streams at the start and at most; how much of one stream may be under way, in KB, before its answers are waited for. */
 static final int STREAMS=4,MOST=8,WINDOW=6200;
 static class Item{String name="",type="",url="",words="";long size,length;int item;final AtomicLong done=new AtomicLong();
  Item(){}
  Item(JSONObject o)throws IOException{name=cut(o.optString("name"),300);type=cut(o.optString("type"),80);url=cut(o.optString("url"),3000);words=o.optString("words");size=o.optLong("size",-1);length=o.optLong("length");item=o.optInt("item");if(size<0||size>1L<<42)throw new IOException("size");}
  JSONObject json()throws JSONException{return new JSONObject().put("name",name).put("type",type).put("url",url).put("words",words).put("size",size).put("length",length).put("item",item);}
  int pieces(){return (int)((size+PIECE-1)/PIECE);}
 }
 static String cut(String s,int n){return s.length()>n?s.substring(0,n):s;}
 static long total(List<Item> l){long n=0;for(Item i:l)n+=i.size;return n;}
 static long moved(List<Item> l){long n=0;for(Item i:l)n+=i.done.get();return n;}
 static void full(FileChannel c,ByteBuffer b,long at,boolean write)throws IOException{while(b.hasRemaining()){int n=write?c.write(b,at):c.read(b,at);if(n<0)throw new EOFException();at+=n;}}
 static void quiet(Closeable c){if(c!=null)try{c.close();}catch(IOException ignored){}}
 private static void text(DataOutputStream o,String s)throws IOException{byte[] b=s.getBytes("UTF-8");o.writeInt(b.length);o.write(b);}
 private static String text(DataInputStream i,int most)throws IOException{int n=i.readInt();if(n<0||n>most)throw new IOException("length");byte[] b=new byte[n];i.readFully(b);return new String(b,"UTF-8");}
 private static void tune(Socket s)throws SocketException{s.setTcpNoDelay(true);} // no fixed buffers: Android fits them to the way by itself

 // ---- the phone that receives
 interface Shelf{
  /** Asked once for each sender. Null = take it; else why not: "no", "space". Waits for the person. */
  String ask(String from,List<Item> items);
  /** Where file i goes. Asked when its first piece is here, perhaps for several files at once. */
  FileChannel open(int i,Item item)throws IOException;
  /** All of it is here and right. */
  void done(List<Item> items);
  /** It will not be finished. */
  void lost();
 }
 static class In implements Closeable{
  final ServerSocket door;final String code;final Shelf shelf;final Set<Socket> open=ConcurrentHashMap.newKeySet();
  volatile boolean closed,finished;volatile String from="";volatile List<Item> items;long id,refused;volatile FileChannel[] files;BitSet[] have;volatile ExecutorService keeper;volatile boolean hurt;final AtomicInteger waits=new AtomicInteger();volatile long last;
  In(ServerSocket door,String code,Shelf shelf){this.door=door;this.code=code;this.shelf=shelf;Thread t=new Thread(this::listen,"carry-door");t.setDaemon(true);t.start();}
  private void listen(){
   while(!closed)try{Socket s=door.accept();if(open.size()>24){s.close();continue;}open.add(s);Thread t=new Thread(()->{try{tune(s);serve(s);}catch(Exception|OutOfMemoryError e){}finally{open.remove(s);quiet(s);}},"carry-in");t.setDaemon(true);t.start();}
   catch(IOException e){if(!closed)try{Thread.sleep(200);}catch(InterruptedException x){return;}}
  }
  private void serve(Socket s)throws Exception{
   s.setSoTimeout(20000);DataInputStream in=new DataInputStream(new BufferedInputStream(s.getInputStream(),65536));DataOutputStream out=new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
   if(in.readInt()!=MAGIC)return;int kind=in.readByte();if(!text(in,40).equals(code)){Thread.sleep(600);return;}long who=in.readLong();
   if(kind==0)talk(s,in,out,who);else if(kind==1)pieces(s,in,out,who);
  }
  private void talk(Socket s,DataInputStream in,DataOutputStream out,long who)throws Exception{
   JSONObject o=new JSONObject(text(in,HEAD));boolean mine;
   synchronized(this){if(who==refused){text(out,"no");out.flush();return;}mine=items!=null&&id==who;if(!mine&&items!=null&&!finished){text(out,"busy");out.flush();return;}
    if(!mine){JSONArray a=o.getJSONArray("files");if(a.length()==0||a.length()>1000)throw new IOException("count");List<Item> l=new ArrayList<>();for(int i=0;i<a.length();i++)l.add(new Item(a.getJSONObject(i)));files=null;id=who;from=cut(o.optString("from"),60);finished=false;items=l;}}
   if(!mine){
    String no=shelf.ask(from,items);
    if(no==null){FileChannel[] f=new FileChannel[items.size()];have=new BitSet[f.length];for(int i=0;i<f.length;i++)have[i]=new BitSet();hurt=false;keeper=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"carry-keep");t.setDaemon(true);return t;});files=f;}
    if(no!=null){if(no.equals("no"))refused=who;items=null;files=null;text(out,no);out.flush();return;}
   }
   while(files==null){if(items==null||closed)return;Thread.sleep(50);}
   last=System.nanoTime();text(out,"ok");out.flush();s.setSoTimeout(0);
   // the talk stays open: the end, or a change of mind
   int c=in.readByte();
   if(c=='C'){drop(true);return;}
   if(c!='E')return;
   for(int i=0;i<items.size();i++)if(have[i].cardinality()!=items.get(i).pieces()){text(out,"more");out.flush();return;}
   synchronized(this){if(!finished){
    FileChannel[] to=files;if(to==null)return;for(int i=0;i<items.size();i++)if(items.get(i).size==0)synchronized(have[i]){if(files!=to)return;if(to[i]==null){to[i]=shelf.open(i,items.get(i));to[i].close();}}
    keeper.submit(()->{}).get();if(hurt){text(out,"space");out.flush();drop(true);return;}
    finished=true;keeper.shutdown();shelf.done(items);}}
   text(out,"kept");out.flush();
  }
  private void pieces(Socket s,DataInputStream in,DataOutputStream out,long who)throws Exception{
   byte[] b=new byte[PIECE];CRC32 sum=new CRC32();
   while(!closed){
    s.setSoTimeout(0);int f=in.readInt();if(f<0)return;s.setSoTimeout(20000);
    int k=in.readInt(),n=in.readInt();List<Item> l=items;FileChannel[] to=files;
    if(to==null||id!=who||f>=l.size()||finished)return;Item it=l.get(f);
    if(k<0||k>=it.pieces()||n!=(int)Math.min(PIECE,it.size-(long)k*PIECE))throw new IOException("piece");
    in.readFully(b,0,n);int right=in.readInt();sum.reset();sum.update(b,0,n);boolean ok=(int)sum.getValue()==right;
    if(ok){
     FileChannel c;boolean here;
     try{
      synchronized(have[f]){if(files!=to)return;here=have[f].get(k);if(!here&&to[f]==null)to[f]=shelf.open(f,it);c=to[f];}
      if(!here){full(c,ByteBuffer.wrap(b,0,n),(long)k*PIECE,true);boolean whole;synchronized(have[f]){whole=!have[f].get(k);if(whole){have[f].set(k);it.done.addAndGet(n);whole=have[f].cardinality()==it.pieces();}}
       // written out for good on the side, while the next pieces come
       if(whole){Runnable keep=()->{try{c.force(false);c.close();}catch(ClosedChannelException e){}catch(IOException e){hurt=true;}finally{waits.decrementAndGet();}};
        if(waits.incrementAndGet()>32)keep.run();else try{keeper.execute(keep);}catch(RejectedExecutionException e){keep.run();}}}
     }catch(IOException|RuntimeException e){if(files!=to||finished)return;refused=who;out.writeByte(2);out.flush();Thread.sleep(300);if(files==to)drop(true);return;}
     last=System.nanoTime();
    }
    out.writeByte(ok?1:0);if(in.available()<12)out.flush();
   }
  }
  /** Stops this sender; the door stays open for another. */
  void drop(boolean tell){boolean was=files!=null&&!finished;FileChannel[] f=files;BitSet[] h=have;files=null;ExecutorService e=keeper;if(e!=null)e.shutdown();for(Socket s:open)quiet(s);
   // a file that is just being made is waited for, so that nothing stays behind and nothing of the next sender is touched
   if(f!=null)for(int i=0;i<f.length;i++)synchronized(h[i]){quiet(f[i]);}if(was&&tell)shelf.lost();items=null;}
  public void close(){closed=true;try{door.close();}catch(IOException ignored){}drop(true);}
 }

 // ---- the phone that sends
 interface Way{
  /** A fresh line to the other phone; makes the way again when it was cut. May wait. */
  Socket open()throws IOException;
 }
 interface Source{FileChannel open(int i)throws IOException;}
 static class Out{
  final Way way;final Source source;final String code,from;final List<Item> items;final long id=new Random().nextLong();
  volatile boolean stop,accepted;volatile long last;private final Set<Socket> open=ConcurrentHashMap.newKeySet(); volatile int want=STREAMS;
  /** How long to go on trying after the last piece that arrived. */
  long patience=180_000_000_000L;
  Out(Way way,Source source,String code,String from,List<Item> items){this.way=way;this.source=source;this.code=code;this.from=from;this.items=items;}
  private DataInputStream in;private DataOutputStream out;
  private Socket line(int kind)throws IOException{
   Socket s=way.open();open.add(s);tune(s);s.setSoTimeout(20000);DataOutputStream o=new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));o.writeInt(MAGIC);o.writeByte(kind);text(o,code);o.writeLong(id);o.flush();if(stop){quiet(s);throw new IOException("stop");}return s;
  }
  private boolean tired(){return stop||System.nanoTime()-last>patience;}
  /** "kept" when all is there; else why not: "no", "busy", "space", "net", "stop", "file". */
  String run(){
   last=System.nanoTime();ConcurrentLinkedDeque<long[]> left=new ConcurrentLinkedDeque<>();
   for(int i=0;i<items.size();i++)for(int k=0;k<items.get(i).pieces();k++)left.add(new long[]{i,k});
   try{
    JSONArray a=new JSONArray();for(Item i:items)a.put(i.json());String head=new JSONObject().put("from",from).put("files",a).toString();
    while(true){
     Socket talk=null;
     try{
      talk=line(0);DataInputStream in=new DataInputStream(talk.getInputStream());DataOutputStream out=new DataOutputStream(new BufferedOutputStream(talk.getOutputStream()));this.out=out;
      text(out,head);out.flush();talk.setSoTimeout(accepted?20000:300000);String say=text(in,100);if(!say.equals("ok"))return say;
      accepted=true;last=System.nanoTime();
      AtomicInteger busy=new AtomicInteger();AtomicReference<String> bad=new AtomicReference<>();List<Thread> t=new ArrayList<>();want=STREAMS;
      // as many streams as this pair of phones gains from
      long before=0,mark=moved(items),since=System.nanoTime();boolean settled=false;
      while(true){
       while(t.size()<want){int me=t.size();Thread x=new Thread(()->push(me,left,busy,bad),"carry-out");t.add(x);x.start();}
       boolean alive=false;for(Thread x:t)if(x.isAlive()){alive=true;x.join(100);break;}if(!alive)break;
       long now=System.nanoTime();if(settled||now-since<1_200_000_000L)continue;
       long m=moved(items),rate=(m-mark)*1000/((now-since)/1_000_000);mark=m;since=now;if(rate<=0)continue;
       if(before>0&&rate<before*107/100){want-=2;settled=true;}else if(want<MOST&&left.size()>32){before=rate;want+=2;}else settled=true;
      }
      if(stop)return "stop";if(bad.get()!=null)return bad.get();if(!left.isEmpty())return "net";
      talk.setSoTimeout(60000);out.writeByte('E');out.flush();say=text(in,100);if(say.equals("kept"))return say;
      for(int i=0;i<items.size();i++){items.get(i).done.set(0);for(int k=0;k<items.get(i).pieces();k++)left.add(new long[]{i,k});}
     }catch(IOException e){if(stop)return "stop";if(!accepted&&e instanceof SocketTimeoutException&&talk!=null)return "no";if(tired())return "net";Thread.sleep(700);}
     finally{if(talk!=null)open.remove(talk);quiet(talk);}
    }
   }catch(JSONException|InterruptedException e){return "net";}
  }
  /** One stream: the pieces go out one behind the other, and their answers are read on the side. */
  private void push(int me,Deque<long[]> left,AtomicInteger busy,AtomicReference<String> bad){
   byte[] b=new byte[PIECE];CRC32 sum=new CRC32();FileChannel file=null;int which=-1;
   try{
    while(!tired()&&bad.get()==null&&me<want){
     Socket s=null;Thread ear=null;BlockingQueue<long[]> way=new LinkedBlockingQueue<>();Semaphore room=new Semaphore(WINDOW);AtomicBoolean cut=new AtomicBoolean();boolean end=false;DataOutputStream out1=null;
     try{
      while(!cut.get()&&!tired()&&bad.get()==null&&me<want){
       // counted before it is taken: the others must never see nothing left and nobody busy while one is in a hand
       busy.incrementAndGet();long[] p=left.poll();if(p==null){if(busy.decrementAndGet()==0){end=true;break;}Thread.sleep(5);continue;}
       int f=(int)p[0],n;boolean gone=false;Item it=items.get(f);n=(int)Math.min(PIECE,it.size-p[1]*PIECE);
       try{
        try{if(which!=f){quiet(file);file=null;which=-1;file=source.open(f);which=f;}full(file,ByteBuffer.wrap(b,0,n),p[1]*PIECE,false);}catch(IOException|RuntimeException e){bad.compareAndSet(null,"file");return;}
        if(s==null){s=line(1);Socket x=s;DataInputStream in=new DataInputStream(new BufferedInputStream(s.getInputStream(),64));s.setSoTimeout(30000);ear=new Thread(()->hear(x,in,way,room,cut,left,busy,bad),"carry-ear");ear.start();out1=new DataOutputStream(new BufferedOutputStream(s.getOutputStream(),1<<16));}
        int cost=n/1024+16;while(!room.tryAcquire(cost,200,TimeUnit.MILLISECONDS))if(cut.get()||stop)throw new IOException("cut");
        sum.reset();sum.update(b,0,n);way.add(p);gone=true;
        out1.writeInt(f);out1.writeInt((int)p[1]);out1.writeInt(n);out1.write(b,0,n);out1.writeInt((int)sum.getValue());out1.flush();
       }finally{if(!gone){left.addFirst(p);busy.decrementAndGet();}}
      }
     }catch(IOException e){cut.set(true);}
     finally{
      if(cut.get()||stop||bad.get()!=null)quiet(s);
      if(ear!=null){way.add(new long[0]);ear.join();}
      for(long[] p;(p=way.poll())!=null;)if(p.length>0){left.addFirst(p);busy.decrementAndGet();}
      if(s!=null){if(!cut.get())try{out1.writeInt(-1);out1.flush();}catch(IOException e){}open.remove(s);quiet(s);}
     }
     if(end&&!cut.get()){if(left.isEmpty()&&busy.get()==0)break;}
     else if(cut.get())Thread.sleep(400);
    }
   }catch(InterruptedException ignored){}
   finally{quiet(file);}
  }
  /** The answers of one stream, in the order its pieces went. */
  private void hear(Socket s,DataInputStream in,BlockingQueue<long[]> way,Semaphore room,AtomicBoolean cut,Deque<long[]> left,AtomicInteger busy,AtomicReference<String> bad){
   try{
    while(true){
     long[] p=way.take();if(p.length==0)return;int n=(int)Math.min(PIECE,items.get((int)p[0]).size-p[1]*PIECE),said=-1;
     try{said=in.readByte();}finally{if(said==1)items.get((int)p[0]).done.addAndGet(n);else left.addFirst(p);busy.decrementAndGet();}
     if(said==2){bad.compareAndSet(null,"space");cut.set(true);quiet(s);return;}if(said==1)last=System.nanoTime();room.release(n/1024+16);
    }
   }catch(IOException|InterruptedException e){cut.set(true);quiet(s);}
  }
  void stop(){DataOutputStream o=out;new Thread(()->{try{if(o!=null&&accepted){o.writeByte('C');o.flush();}}catch(IOException ignored){}stop=true;for(Socket s:open)quiet(s);}).start();}
 }
}
