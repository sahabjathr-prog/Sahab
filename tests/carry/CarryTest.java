package app.sahab.video;
import java.io.*;
import java.net.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
/** Phone to phone without phones: real files through real sockets, over a way that waits and cuts. bash tests/carry/run.sh */
public class CarryTest{
 static class Shelf implements Carry.Shelf{
  final File dir;final AtomicInteger opened=new AtomicInteger(),lost=new AtomicInteger(),done=new AtomicInteger();int full=-1;final Set<FileChannel> now=ConcurrentHashMap.newKeySet();volatile int most;
  Shelf(File d){dir=d;}
  public String ask(String f,List<Carry.Item> l){return null;}
  public FileChannel open(int i,Carry.Item it)throws IOException{if(i==full)throw new IOException("ENOSPC");opened.incrementAndGet();FileChannel c=FileChannel.open(new File(dir,""+i).toPath(),StandardOpenOption.CREATE,StandardOpenOption.WRITE);now.removeIf(x->!x.isOpen());now.add(c);most=Math.max(most,now.size());return c;}
  public void done(List<Carry.Item> l){done.incrementAndGet();}public void lost(){lost.incrementAndGet();}
 }
 /** A way with a delay in each direction; after "cut" bytes it drops every line once. */
 static class Relay implements Closeable{
  static int slow; // milliseconds that each 64 KB of one line takes: a way where each line has its own limit
  final ServerSocket door=new ServerSocket(0);final int to,wait;final AtomicLong cut;final Set<Socket> all=ConcurrentHashMap.newKeySet();
  Relay(int to,int wait,long cut)throws IOException{this.to=to;this.wait=wait;this.cut=new AtomicLong(cut);go(()->{while(true){Socket a=door.accept(),b=new Socket("127.0.0.1",to);all.add(a);all.add(b);pipe(a,b,true);pipe(b,a,false);}});}
  interface Job{void run()throws Exception;}static void go(Job j){Thread t=new Thread(()->{try{j.run();}catch(Exception e){}});t.setDaemon(true);t.start();}
  void pipe(Socket a,Socket b,boolean count){
   BlockingQueue<Object[]> q=new LinkedBlockingQueue<>(64);
   go(()->{InputStream in=a.getInputStream();while(true){byte[] x=new byte[65536];int n=in.read(x);q.put(new Object[]{x,n,System.nanoTime()+wait*1_000_000L});if(n<0)return;if(count&&cut.get()>0&&cut.addAndGet(-n)<=0)for(Socket s:all)s.close();}});
   go(()->{OutputStream o=b.getOutputStream();while(true){Object[] x=q.take();int n=(Integer)x[1];long w=(Long)x[2]-System.nanoTime();if(w>0)Thread.sleep(w/1_000_000,(int)(w%1_000_000));if(n<0){b.shutdownOutput();return;}o.write((byte[])x[0],0,n);if(count&&slow>0)Thread.sleep(slow);}});
  }
  public void close()throws IOException{door.close();for(Socket s:all)s.close();}
 }
 static int streams;static File dir;static void check(boolean b,String s){if(!b){System.out.println("FAILED: "+s);System.exit(1);}}
 static String go(String name,int[] sizes,int wait,long cut,int full)throws Exception{
  File in=new File(dir,name+"-in"),out=new File(dir,name+"-out");in.mkdirs();out.mkdirs();List<Carry.Item> l=new ArrayList<>();Random r=new Random(7);long all=0;
  for(int i=0;i<sizes.length;i++){byte[] b=new byte[sizes[i]];r.nextBytes(b);Files.write(new File(in,""+i).toPath(),b);Carry.Item t=new Carry.Item();t.name="f"+i;t.size=b.length;l.add(t);all+=b.length;}
  ServerSocket door=new ServerSocket(0);Shelf shelf=new Shelf(out);shelf.full=full;Carry.In side=new Carry.In(door,"123456",shelf);Relay way=new Relay(door.getLocalPort(),wait,cut);
  Carry.Out o=new Carry.Out(()->new Socket("127.0.0.1",way.door.getLocalPort()),i->FileChannel.open(new File(in,""+i).toPath()),"123456","me",l);o.patience=20_000_000_000L;
  long t=System.nanoTime();String said=o.run();double s=(System.nanoTime()-t)/1e9;
  System.out.printf(Locale.ROOT,"%-12s %-6s %4d files %4d MB %6.2f s %5.0f MB/s  streams %d, open at once %d%n",name,said,sizes.length,all>>20,s,all/1048576.0/s,o.want,shelf.most);
  streams=o.want;if(said.equals("kept")){check(Carry.moved(l)==all,"counted "+Carry.moved(l)+" of "+all);check(shelf.done.get()==1&&shelf.lost.get()==0&&shelf.opened.get()==sizes.length,"shelf");for(int i=0;i<sizes.length;i++)check(Files.mismatch(new File(in,""+i).toPath(),new File(out,""+i).toPath())==-1,name+" file "+i);}
  side.close();way.close();return said;
 }
 static int[] same(int n,int size){int[] a=new int[n];Arrays.fill(a,size);return a;}
 public static void main(String[] a)throws Exception{
  dir=Files.createTempDirectory("carry").toFile();
  int M=1<<20;
  check(go("mixed",new int[]{0,1,2*M,2*M+1,7*M+3,0,65536},1,0,-1).equals("kept"),"mixed");
  check(go("empty",new int[]{0},1,0,-1).equals("kept"),"empty");
  check(go("photos",same(400,150000),4,0,-1).equals("kept"),"photos");
  check(go("film",new int[]{300*M},4,0,-1).equals("kept"),"film");
  check(go("cut",new int[]{60*M,40*M,3000},3,50L*M,-1).equals("kept"),"cut");
  check(go("full",new int[]{20*M,20*M},2,0,1).equals("space"),"full");
  Relay.slow=5;check(go("narrow",new int[]{180*M},1,0,-1).equals("kept"),"narrow");check(streams>Carry.STREAMS,"more streams where they help: "+streams);
  System.out.println("Carry is right");System.exit(0);
 }
}
