package app.sahab.video;
import android.content.Context;
import android.os.SystemClock;
import java.io.File;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.*;

/** The look at a shared link while its window is open. The window never waits for it: a touch ends the look, and what it had
 already read goes with the download. */
final class Peek{
 /** The last links that were looked at, while the app lives. */
 private static final Map<String,JSONObject> seen=Collections.synchronizedMap(new LinkedHashMap<String,JSONObject>(){protected boolean removeEldestEntry(Map.Entry<String,JSONObject> e){return size()>20;}});
 final String url;final File dir;String want="look";volatile boolean over;java.lang.Process process;boolean done;
 private Peek(Context c,String url){this.url=url;dir=new File(c.getFilesDir(),"peek/"+Long.toString(System.nanoTime(),36));}
 interface Told{void told(JSONObject what);}
 /** One look without a window; the caller waits. */
 static JSONObject once(Context c,String url,String want,java.util.function.BooleanSupplier stop){
  Peek k=new Peek(c.getApplicationContext(),url);k.want=want;long till=SystemClock.elapsedRealtime()+90000;
  Thread watch=new Thread(()->{while(!k.done&&!k.over){if(stop.getAsBoolean()||SystemClock.elapsedRealtime()>till){k.end();return;}SystemClock.sleep(500);}});watch.start();
  try{
   JSONObject o=Engine.look(c,k,null);
   // a hidden browser only while the person is here
   if(!k.over&&Work.visible&&o!=null&&o.optString("fail").matches("other|login")){Browse.Page p=Browse.look(c,url,()->k.over);if(p!=null&&!k.over)o=Engine.look(c,k,p);}
   return o;
  }finally{k.done=true;Engine.wipe(k.dir);}
 }
 static JSONObject known(String url){return seen.get(url);}
 /** Sites of sound alone: known by the address, before anything is asked. */
 static boolean heard(String url){return host(url).matches("(.+\\.)?(bandcamp\\.com|soundcloud\\.com|mixcloud\\.com|audiomack\\.com)|podcasts\\.apple\\.com")&&!host(url).equals("daily.bandcamp.com");}
 static String host(String url){return String.valueOf(android.net.Uri.parse(url).getHost()).toLowerCase(Locale.ROOT);}
 /** Where a site itself tells the name and the picture of a link in one short answer (oEmbed). Asked of that site only. */
 static final String[] NAMES={"youtube.com|youtu.be","https://www.youtube.com/oembed?format=json&url=","tiktok.com","https://www.tiktok.com/oembed?url=","vimeo.com","https://vimeo.com/api/oembed.json?url=",
  "dailymotion.com|dai.ly","https://www.dailymotion.com/services/oembed?format=json&url=","soundcloud.com","https://soundcloud.com/oembed?format=json&url=","mixcloud.com","https://app.mixcloud.com/oembed/?format=json&url=",
  "reddit.com","https://www.reddit.com/oembed?url=","pinterest.com","https://www.pinterest.com/oembed.json?url=","ted.com","https://www.ted.com/services/v1/oembed.json?url=","streamable.com","https://api.streamable.com/oembed.json?url="};
 /** What the «share» button of a site gives instead of the address itself: these answers need the address. */
 static final String SHORT="(vm|vt)\\.tiktok\\.com|dai\\.ly|on\\.soundcloud\\.com|pin\\.it|redd\\.it|(www\\.)?(tiktok\\.com/t|reddit\\.com/r/[^/]+/s)/.*";
 static boolean brief(String url){android.net.Uri u=android.net.Uri.parse(url);return host(url).matches(SHORT)||(host(url)+u.getPath()).matches(SHORT);}
 /** Where such an address leads, without asking for the page itself. */
 static String whole(String url)throws java.io.IOException{
  for(int i=0;i<5&&brief(url);i++){
   java.net.HttpURLConnection h=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();
   try{h.setInstanceFollowRedirects(false);h.setConnectTimeout(8000);h.setReadTimeout(8000);int code=h.getResponseCode();String to=h.getHeaderField("Location");if(code<300||code>399||to==null)break;String next=new java.net.URL(new java.net.URL(url),to).toString();if(!next.startsWith("https://"))break;url=next;}
   finally{h.disconnect();}
  }
  return url;
 }
 /** The address without what was put behind it to follow the one who shares; YouTube keeps the film itself there. */
 static String clean(String url){return host(url).matches("(.+\\.)?(tiktok|vimeo|dailymotion|soundcloud|pinterest|reddit)\\.com")?url.split("[?#]")[0]:url;}
 static String namer(String url){for(int i=0;i<NAMES.length;i+=2)if(host(url).matches("(.+\\.)?("+NAMES[i].replace(".","\\.")+")"))return NAMES[i+1]+android.net.Uri.encode(url);return null;}
 /** What is most likely wanted, by the address alone: 0 film, 1 sound, 3 files. Only which button is lit; nothing is put out by it. */
 static int guess(String url){
  if(heard(url))return 1;
  String p=String.valueOf(android.net.Uri.parse(url).getLastPathSegment()).toLowerCase(Locale.ROOT);
  if(p.matches(".*\\.(mp3|m4a|aac|ogg|opus|flac|wav)"))return 1;
  return p.matches(".*\\.(pdf|docx?|xlsx?|pptx?|epub|zip|rar|7z|csv|txt|apk|jpe?g|png|webp|gif|svg)")?3:0;
 }
 static Peek start(Context c,String url,Told t){
  Peek k=new Peek(c.getApplicationContext(),url);Context app=c.getApplicationContext();
  if(brief(url)||namer(url)!=null)new Thread(()->{try{String namer=namer(clean(whole(url)));if(namer==null)return;JSONObject o=new JSONObject(new String(Engine.get(namer,262144),"UTF-8")),n=new JSONObject().put("type","name").put("title",o.isNull("title")?"":o.optString("title").trim()).put("pic",o.isNull("thumbnail_url")?"":o.optString("thumbnail_url"));Work.main.post(()->{if(!k.over&&!k.done)t.told(n);});}catch(Exception e){}}).start(); // the look tells it a little later
  Work.main.postDelayed(()->{if(!k.over&&!k.done){k.end();t.told(null);}},60000); // not longer than this
  new Thread(()->{
   File[] old=k.dir.getParentFile().listFiles();if(old!=null)for(File f:old)if(System.currentTimeMillis()-f.lastModified()>3600000L)Engine.wipe(f);
   JSONObject o=Engine.look(app,k,null);
   // a site that lets only a real browser in: the phone's own one opens the page, as it does for a download
   if(!k.over&&o!=null&&o.optString("fail").matches("other|login")){
    Browse.Page p=Browse.look(app,url,()->k.over);JSONObject again=p==null||k.over?null:Engine.look(app,k,p);
    if(again!=null&&!again.has("fail")){o=again;Browse.keep(url,p);}
   }
   final JSONObject said=o;boolean went;synchronized(k){went=k.over;k.done=o!=null&&!went;}
   if(went||o==null)Engine.wipe(k.dir);if(went)return;
   if(o!=null&&!o.has("fail"))seen.put(url,o);Work.main.post(()->{if(!k.over)t.told(said);});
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
