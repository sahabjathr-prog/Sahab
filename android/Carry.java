package app.sahab.video;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.zip.CRC32;
import org.json.*;

/** Files from one phone to another over any network: several streams at once, each piece checked, and what was cut goes on
 from its place. Knows nothing of radios or screens: `Near` gives it the way and the files. */
final class Carry{
 static final int MAGIC=0x53414831,PIECE=2<<20,STREAMS=4,HEAD=16<<20;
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
 private static void tune(Socket s)throws SocketException{s.setTcpNoDelay(true);s.setSendBufferSize(1<<20);s.setReceiveBufferSize(1<<20);}

 // ---- the phone that receives
 interface Shelf{
  /** Asked once for each sender. Null = take it; else why not: "no", "space". Waits for the person. */
  String ask(String from,List<Item> items);
  /** Where file i goes. */
  FileChannel open(int i,Item item)throws IOException;
  /** All of it is here and right. */
  void done(List<Item> items);
  /** It will not be finished. */
  void lost();
 }
 static class In implements Closeable{
  final ServerSocket door;final String code;final Shelf shelf;final Set<Socket> open=ConcurrentHashMap.newKeySet();
  volatile boolean closed,finished;volatile String from="";volatile List<Item> items;long id,refused;volatile FileChannel[] files;BitSet[] have;volatile long last;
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
    if(no==null)try{FileChannel[] f=new FileChannel[items.size()];have=new BitSet[f.length];for(int i=0;i<f.length;i++){have[i]=new BitSet();f[i]=shelf.open(i,items.get(i));}files=f;}catch(Exception e){no="space";shelf.lost();}
    if(no!=null){if(no.equals("no"))refused=who;items=null;files=null;text(out,no);out.flush();return;}
   }
   while(files==null){if(items==null||closed)return;Thread.sleep(50);}
   last=System.nanoTime();text(out,"ok");out.flush();s.setSoTimeout(0);
   // the talk stays open: the end, or a change of mind
   int c=in.readByte();
   if(c=='C'){drop(true);return;}
   if(c!='E')return;
   for(int i=0;i<items.size();i++)if(have[i].cardinality()!=items.get(i).pieces()){text(out,"more");out.flush();return;}
   synchronized(this){if(!finished){for(FileChannel f:files){f.force(false);f.close();}finished=true;shelf.done(items);}}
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
    if(ok){full(to[f],ByteBuffer.wrap(b,0,n),(long)k*PIECE,true);synchronized(have[f]){if(!have[f].get(k)){have[f].set(k);it.done.addAndGet(n);}}last=System.nanoTime();}
    out.writeByte(ok?1:0);out.flush();
   }
  }
  /** Stops this sender; the door stays open for another. */
  void drop(boolean tell){boolean was=files!=null&&!finished;FileChannel[] f=files;files=null;items=null;for(Socket s:open)quiet(s);if(f!=null)for(FileChannel x:f)quiet(x);if(was&&tell)shelf.lost();}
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
  volatile boolean stop,accepted;volatile long last;private final Set<Socket> open=ConcurrentHashMap.newKeySet();private volatile IOException broke;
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
      Thread[] t=new Thread[STREAMS];AtomicInteger busy=new AtomicInteger();AtomicReference<String> bad=new AtomicReference<>();
      for(int i=0;i<t.length;i++){t[i]=new Thread(()->push(left,busy,bad),"carry-out");t[i].start();}
      for(Thread x:t)x.join();
      if(stop)return "stop";if(bad.get()!=null)return bad.get();if(!left.isEmpty())return "net";
      talk.setSoTimeout(60000);out.writeByte('E');out.flush();say=text(in,100);if(say.equals("kept"))return say;
      for(int i=0;i<items.size();i++){items.get(i).done.set(0);for(int k=0;k<items.get(i).pieces();k++)left.add(new long[]{i,k});}
     }catch(IOException e){if(stop)return "stop";if(!accepted&&e instanceof SocketTimeoutException&&talk!=null)return "no";if(tired())return "net";Thread.sleep(700);}
     finally{if(talk!=null)open.remove(talk);quiet(talk);}
    }
   }catch(JSONException|InterruptedException e){return "net";}
  }
  private void push(Deque<long[]> left,AtomicInteger busy,AtomicReference<String> bad){
   Socket s=null;DataInputStream in=null;DataOutputStream out=null;byte[] b=new byte[PIECE];CRC32 sum=new CRC32();FileChannel[] files=new FileChannel[items.size()];
   try{
    while(!tired()&&bad.get()==null){
     long[] p=left.poll();if(p==null){if(busy.get()==0)break;Thread.sleep(5);continue;}
     busy.incrementAndGet();int f=(int)p[0];Item it=items.get(f);int n=(int)Math.min(PIECE,it.size-p[1]*PIECE);boolean ok=false;
     try{
      try{if(files[f]==null)files[f]=source.open(f);full(files[f],ByteBuffer.wrap(b,0,n),p[1]*PIECE,false);}catch(IOException|RuntimeException e){bad.set("file");return;}
      if(s==null){s=line(1);in=new DataInputStream(s.getInputStream());out=new DataOutputStream(new BufferedOutputStream(s.getOutputStream(),1<<16));}
      sum.reset();sum.update(b,0,n);out.writeInt(f);out.writeInt((int)p[1]);out.writeInt(n);out.write(b,0,n);out.writeInt((int)sum.getValue());out.flush();
      ok=in.readByte()==1;if(ok){it.done.addAndGet(n);last=System.nanoTime();}
     }catch(IOException e){if(s!=null)open.remove(s);quiet(s);s=null;}
     finally{if(!ok)left.addFirst(p);busy.decrementAndGet();}
     if(!ok&&s==null)Thread.sleep(400);
    }
    if(s!=null){out.writeInt(-1);out.flush();}
   }catch(InterruptedException|IOException ignored){}
   finally{if(s!=null)open.remove(s);quiet(s);for(FileChannel c:files)quiet(c);}
  }
  void stop(){DataOutputStream o=out;new Thread(()->{try{if(o!=null&&accepted){o.writeByte('C');o.flush();}}catch(IOException ignored){}stop=true;for(Socket s:open)quiet(s);}).start();}
 }
}
