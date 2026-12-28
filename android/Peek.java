package app.sahab.video;
import android.content.Context;
import android.graphics.Bitmap;
import java.io.File;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.*;

/** The look at a shared link while its window is open. The window never waits for it: a touch ends the look, and what it had
 already read goes with the download. */
final class Peek{
 /** The last links that were looked at, while the app lives. */
 private static final Map<String,JSONObject> seen=Collections.synchronizedMap(new LinkedHashMap<String,JSONObject>(){protected boolean removeEldestEntry(Map.Entry<String,JSONObject> e){return size()>20;}});
 final String url;final File dir;volatile boolean over;java.lang.Process process;boolean done;
 private Peek(Context c,String url){this.url=url;dir=new File(c.getFilesDir(),"peek/"+Long.toString(System.nanoTime(),36));}
 interface Told{void told(JSONObject what);}
 static JSONObject known(String url){return seen.get(url);}
 /** What is most likely wanted, by the address alone: 0 film, 1 sound, 3 files. Only which button is lit; nothing is put out by it. */
 static int guess(String url){
  if(Tally.site(url).matches("bandcamp\\.com|soundcloud\\.com|mixcloud\\.com|audiomack\\.com|podcasts\\.apple\\.com"))return 1;
  String p=String.valueOf(android.net.Uri.parse(url).getLastPathSegment()).toLowerCase(Locale.ROOT);
  if(p.matches(".*\\.(mp3|m4a|aac|ogg|opus|flac|wav)"))return 1;
  return p.matches(".*\\.(pdf|docx?|xlsx?|pptx?|epub|zip|rar|7z|csv|txt|apk|jpe?g|png|webp|gif|svg)")?3:0;
 }
 static Peek start(Context c,String url,Told t){
  Peek k=new Peek(c.getApplicationContext(),url);Context app=c.getApplicationContext();
  Work.main.postDelayed(()->{if(!k.over&&!k.done){k.end();t.told(null);}},30000); // not longer than this
  new Thread(()->{
   File[] old=k.dir.getParentFile().listFiles();if(old!=null)for(File f:old)if(System.currentTimeMillis()-f.lastModified()>3600000L)Engine.wipe(f);
   JSONObject o=Engine.look(app,k);boolean went;synchronized(k){went=k.over;k.done=o!=null&&!went;}
   if(went||o==null)Engine.wipe(k.dir);if(went)return;
   if(o!=null&&!o.has("fail"))seen.put(url,o);Work.main.post(()->{if(!k.over)t.told(o);});
  }).start();return k;
 }
 /** The window is closed, or a button was touched before the end. */
 void end(){
  java.lang.Process p;synchronized(this){if(over||done)return;over=true;p=process;}
  if(p!=null){p.destroy();new Thread(()->{try{if(!p.waitFor(3,TimeUnit.SECONDS))p.destroyForcibly();}catch(InterruptedException ignored){}}).start();}
 }
 /** Hands what was read to the download of the same link. */
 void give(Context c){
  end();if(!done)return;File f=new File(dir,"look.json");
  if(f.exists())for(Work.Job j:Work.jobs)if(j.url.equals(url)&&j.state==Work.WAIT&&j.item==0){File d=Work.dir(c,j);d.mkdirs();f.renameTo(new File(d,"look.json"));break;}
  close();
 }
 void close(){end();if(done)new Thread(()->Engine.wipe(dir)).start();}
}
