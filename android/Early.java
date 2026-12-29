package app.sahab.video;
import android.content.*;
import android.media.*;
import android.net.*;
import android.os.*;
import java.io.*;
import java.util.*;
import org.json.*;

/** A film that is watched while it still comes. When it is one file, what is there of it is played (engine.py writes beside it which
 pieces are there); else a lighter copy from its site. As soon as it is saved, the saved one goes on from the same place. */
final class Early extends MediaDataSource{
 static Work.Job job;static Early now;/** Where it was when it could not go on. */static int last;
 static Uri uri(Work.Job j){return Uri.parse("sahab:"+j.id);}
 static boolean is(Uri u){return u!=null&&"sahab".equals(u.getScheme());}
 /** Not for the last moments: it is saved sooner than the player is ready. */
 static boolean can(Work.Job j){return j.early!=null&&j.state==Work.RUN&&!j.ends()&&j.percent<85&&SystemClock.elapsedRealtime()-j.since>2500;}
 /** Whether watching costs more of the net than the download itself. */
 static boolean more(Work.Job j){return j.early!=null&&j.early.has("url");}
 static Intent show(Context c,Work.Job j){return new Intent(c,Watch.class).setData(uri(j)).putExtra("name",j.name()).putExtra("type","video/mp4").putExtra("url",j.url).putExtra("item",j.item).putExtra("length",j.length);}
 static void set(Context c,MediaPlayer mp,Uri u)throws IOException{
  Work.Job j=Work.find(u.getSchemeSpecificPart());if(j==null||j.early==null)throw new IOException("gone");job=j;last=0;
  if(more(j)){
   Map<String,String> h=new HashMap<>();JSONObject o=j.early.optJSONObject("headers");if(o!=null)for(Iterator<String> i=o.keys();i.hasNext();){String k=i.next();h.put(k,o.optString(k));}
   mp.setDataSource(c,Uri.parse(j.early.optString("url")),h);
  }else mp.setDataSource(now=new Early(c,j));
 }
 /** Before the player lets go: it may be waiting in here for what has not come. */
 static void end(){Early e=now;now=null;job=null;if(e!=null)e.close();}
 /** The download went on by a step: is it saved now? */
 static void check(Context c){
  Work.Job j=job;if(j==null||Play.now==null||!is(Play.now.uri)||j.state!=Work.DONE||j.uri==null)return;
  boolean was=Play.playing()||!Play.why.isEmpty()||!Play.ready;Play.Track t=new Play.Track();t.uri=j.uri;t.name=j.title;t.type=j.type;t.url=j.url;t.item=j.item;t.length=j.length;t.heard=Play.now.heard;t.from=Math.max(1,Play.ready?Play.at():last);
  Play.follows=t;Play.open(c,t);if(!was)Play.wants=false;Play.tell();
 }
 // ---- the file that grows
 private final Work.Job mine;private final File part,note,whole;private final RandomAccessFile in;private final long size;
 private volatile boolean over,all;private long read=-1;private long[][] parts={};
 Early(Context c,Work.Job j)throws IOException{
  mine=j;File dir=Work.dir(c,j);part=new File(dir,new File(j.early.optString("part")).getName());note=new File(part.getPath()+".map");whole=new File(part.getPath().replaceFirst("[.]part$",""));size=j.early.optLong("size");
  if(size<=0)throw new IOException("size");in=new RandomAccessFile(part.exists()?part:whole,"r");look();
 }
 private synchronized void look(){
  if(all)return;if(mine.state==Work.DONE||whole.exists()){all=true;return;}
  long at=note.lastModified();if(at==0||at==read)return;
  try{
   JSONArray a=new JSONObject(new String(java.nio.file.Files.readAllBytes(note.toPath()),"UTF-8")).getJSONArray("parts");long[][] p=new long[a.length()][];boolean full=true;
   for(int i=0;i<p.length;i++){JSONArray x=a.getJSONArray(i);p[i]=new long[]{x.getLong(0),x.getLong(1),x.getLong(2)};full&=p[i][2]>=p[i][1];}
   parts=p;read=at;all=full;
  }catch(IOException|JSONException e){} // just being written
 }
 /** How much is there from here on without a gap. */
 synchronized long there(long from){
  if(all)return size-from;long at=from;for(long[] p:parts)if(at>=p[0]&&at<p[1]){at=Math.max(at,p[2]);if(at<p[1])break;}
  return at-from;
 }
 public int readAt(long at,byte[] b,int off,int n)throws IOException{
  if(at>=size)return -1;if(n==0)return 0;
  while(!over){
   long k=there(at);if(k<Math.min(n,size-at)){look();k=there(at);}
   if(k>0)synchronized(in){in.seek(at);return in.read(b,off,(int)Math.min(k,Math.min(n,size-at)));}
   if(mine.ends()||mine.state==Work.FAIL||mine.state==Work.HOLD)return -1;
   try{Thread.sleep(120);}catch(InterruptedException e){return -1;}
  }
  return -1;
 }
 public long getSize(){return size;}
 public void close(){over=true;synchronized(in){try{in.close();}catch(IOException ignored){}}}
 /** The latest place in the film (of `length` ms) that can be gone to now. */
 static int limit(int length){Early e=now;if(e==null)return length;e.look();if(e.all)return length;return (int)Math.max(0,length*(double)e.there(0)/e.size-3000);}
}
