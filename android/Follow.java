package app.sahab.video;
import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import org.json.*;

/** Channels and lists that the person follows. Once a day the first of each are read (engine quality «news»); what was not there before is
 new. It is told in one notification, or saved by itself over Wi-Fi when that was chosen. All of it stays on this phone. */
final class Follow{
 static final int MOST=20,KEEP=40,TAKE=10,ID=8;static final long DAY=20*3600000L;static final String TOLD="follow";
 static final class One{
  String url,title,kind="video";boolean auto,base;long looked,good,found;
  /** What was ever seen there, as numbers; the newest that are shown; which of them are new. */
  LinkedHashSet<Integer> known=new LinkedHashSet<>();List<JSONObject> items=new ArrayList<>();Set<String> fresh=new HashSet<>();
  int news(){return fresh.size();}
  boolean list(){return url.matches(".*([?&]list=|/playlists?[/?]|/sets/|/album/|/showcase/).*");}
 }
 private static List<One> all;
 /** The page that shows them, while it exists. */
 static Runnable ear;static volatile boolean busy;
 /** One of a list is told from the others by its address; its place there changes when something new comes. */
 static String key(JSONObject o){return o.optInt("item")==0?Engine.same(o.optString("url")):"t:"+o.optString("title");}
 static synchronized List<One> all(Context c){
  if(all!=null)return all;all=new java.util.concurrent.CopyOnWriteArrayList<>();
  try{
   JSONArray a=new JSONArray(c.getSharedPreferences("local",0).getString("follows","[]"));
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i);One f=new One();f.url=o.getString("url");f.title=o.optString("title");f.kind=o.optString("kind","video");f.auto=o.optBoolean("auto");f.base=o.optBoolean("base");f.looked=o.optLong("looked");f.good=o.optLong("good");f.found=o.optLong("found");
    for(String s:o.optString("known").split(" "))if(!s.isEmpty())f.known.add(Integer.parseInt(s));
    JSONArray l=o.optJSONArray("items");for(int k=0;l!=null&&k<l.length();k++)f.items.add(l.getJSONObject(k));l=o.optJSONArray("fresh");for(int k=0;l!=null&&k<l.length();k++)f.fresh.add(l.getString(k));
    all.add(f);
   }
  }catch(JSONException|NumberFormatException e){}
  return all;
 }
 static synchronized void keep(Context c){
  JSONArray a=new JSONArray();
  try{for(One f:all(c)){StringBuilder b=new StringBuilder();for(int n:f.known)b.append(n).append(' ');
   a.put(new JSONObject().put("url",f.url).put("title",f.title).put("kind",f.kind).put("auto",f.auto).put("base",f.base).put("looked",f.looked).put("good",f.good).put("found",f.found).put("known",b.toString().trim()).put("items",new JSONArray(f.items)).put("fresh",new JSONArray(f.fresh)));}
  }catch(JSONException e){return;}
  c.getSharedPreferences("local",0).edit().putString("follows",a.toString()).commit();changed();
 }
 static void changed(){Work.changed();Work.main.post(()->{if(ear!=null)ear.run();});}
 static One of(Context c,String url){for(One f:all(c))if(Engine.same(f.url).equals(Engine.same(url)))return f;return null;}
 static int news(Context c){int n=0;for(One f:all(c))n+=f.news();return n;}
 /** Songs of an album or parts of a page are not followed: only where each has an address of its own. */
 static boolean can(Work.Job j){
  if(j.choice==null||j.choice.length()<2||j.item!=0||j.words())return false;
  for(int i=0;i<j.choice.length();i++){JSONObject o=j.choice.optJSONObject(i);if(o==null||o.optInt("item")!=0||o.optBoolean("file")||o.has("pick")||o.has("words"))return false;}
  return !j.url.matches("(?i)https?://[^/]*bandcamp[.]com/.+");
 }
 /** False when there are too many already. */
 static boolean add(Context c,Work.Job j){
  if(of(c,j.url)!=null)return true;if(all(c).size()>=MOST)return false;
  One f=new One();f.url=j.url;f.title=j.name().replaceFirst(" - (Videos|Shorts|Live|Home|Playlists)$","");f.kind=j.sound()?"audio":"video";
  boolean tabs=false;for(int i=0;i<j.choice.length();i++){JSONObject o=j.choice.optJSONObject(i);tabs|=o.optBoolean("tab");f.known.add(key(o).hashCode());if(f.items.size()<KEEP)f.items.add(o);}
  if(tabs)f.items.clear();
  // not all of it was in that list: the first look then only learns what is there
  f.base=tabs||j.choice.length()>=200;f.looked=f.good=f.base?0:System.currentTimeMillis();
  synchronized(Follow.class){all(c).add(f);}keep(c);Fresh.plan(c);if(f.base)look(c,false);return true;
 }
 static void drop(Context c,One f){all(c).remove(f);keep(c);Fresh.plan(c);}
 static void back(Context c,One f,int at){List<One> l=all(c);l.add(Math.min(at,l.size()),f);keep(c);Fresh.plan(c);}
 /** They were seen. */
 static void seen(Context c,One f){if(!f.fresh.isEmpty()){f.fresh.clear();keep(c);}}
 static Work.Job list(Context c,One f){Work.Job j=new Work.Job();j.url=f.url;j.title=f.title;j.q=f.kind.equals("audio")?"audio":Main.video(c.getSharedPreferences("local",0));j.choice=new JSONArray(f.items);return j;}
 static List<JSONObject> fresh(One f){List<JSONObject> l=new ArrayList<>();for(JSONObject o:f.items)if(f.fresh.contains(key(o)))l.add(o);return l;}
 /** Puts what was read now to what was known. */
 static void learn(Context c,One f,JSONArray now,long time){
  List<JSONObject> come=new ArrayList<>(),rest=new ArrayList<>();Set<String> here=new HashSet<>();
  for(int i=0;i<now.length();i++){JSONObject o=now.optJSONObject(i);if(o==null)continue;String k=key(o);if(!here.add(k))continue;boolean is=f.known.add(k.hashCode())&&!f.base||f.fresh.contains(k);(is?come:rest).add(o);}
  if(here.isEmpty())return;
  for(JSONObject o:f.items)if(!here.contains(key(o)))(f.fresh.contains(key(o))?come:rest).add(o); // still waits to be seen, though it is no longer among the first
  // what was saved in the meantime by hand is not new
  Work.Job j=new Work.Job();j.url=f.url;j.q=f.kind;j.choice=new JSONArray(come);List<JSONObject> left=Work.news(c,j);for(JSONObject o:come)if(!left.contains(o))rest.add(0,o);
  int had=f.fresh.size();Set<String> fresh=new HashSet<>();List<JSONObject> items=new ArrayList<>();for(JSONObject o:left)if(items.size()<KEEP){items.add(o);fresh.add(key(o));}
  for(JSONObject o:rest)if(items.size()<KEEP)items.add(o);
  if(!f.fresh.containsAll(fresh))f.found=time;
  f.items=items;f.fresh=fresh;f.base=false;f.good=time;while(f.known.size()>2500)f.known.remove(f.known.iterator().next());
 }
 /** Reads those whose day has come (or all). What is new since is returned, by its follow. */
 static Map<One,Integer> look(Context c,boolean every,BooleanSupplier stop){
  Map<One,Integer> out=new LinkedHashMap<>();synchronized(Follow.class){if(busy)return out;busy=true;}
  try{
   changed();
   for(One f:all(c)){
    long now=System.currentTimeMillis();if(!every&&now-f.looked<DAY&&f.looked<=now)continue;if(stop.getAsBoolean()||!Engine.online(c))break;
    int had=f.news();JSONObject o=Peek.once(c,f.url,"news",stop);if(stop.getAsBoolean())break;if(!all(c).contains(f))continue;
    f.looked=System.currentTimeMillis();JSONArray a=o==null?null:o.optJSONArray("entries");if(a!=null)learn(c,f,a,f.looked);
    if(f.news()>had)out.put(f,f.news()-had);keep(c);
   }
   save(c);
  }finally{busy=false;changed();}
  return out;
 }
 /** Behind the page. */
 static void look(Context c,boolean every){Context app=c.getApplicationContext();if(busy)return;for(One f:all(app))if(every||System.currentTimeMillis()-f.looked>=DAY){new Thread(()->look(app,every,()->false)).start();return;}}
 static boolean wifi(Context c){ConnectivityManager m=c.getSystemService(ConnectivityManager.class);NetworkCapabilities n=m.getNetworkCapabilities(m.getActiveNetwork());return n!=null&&n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);}
 /** Those that are to be saved by themselves go into the list of downloads, on Wi-Fi only and not too many at once. */
 static boolean save(Context c){
  if(!wifi(c))return false;boolean any=false;
  for(One f:all(c))if(f.auto&&f.news()>0){
   Work.load(c);List<JSONObject> l=fresh(f);if(l.size()>TAKE)l=new ArrayList<>(l.subList(0,TAKE));Work.Job j=list(c,f);j.quiet=true;Work.take(c,j,l);for(JSONObject o:l)f.fresh.remove(key(o));any=true;
  }
  if(any)keep(c);return any;
 }
 static String count(int n){return n==1?"مقطع":n==2?"مقطعان":Archive.clips(n);}
 static String fresh(int n){return n==1?"مقطع جديد":n==2?"مقطعان جديدان":n<=10?n+" مقاطع جديدة":n+" مقطعًا جديدًا";}
 static void tell(Context c,Map<One,Integer> l){
  NotificationManager m=c.getSystemService(NotificationManager.class);if(l.isEmpty()||Work.visible||!m.areNotificationsEnabled())return;
  m.createNotificationChannel(new NotificationChannel(TOLD,"جديد متابعاتك",NotificationManager.IMPORTANCE_DEFAULT));
  StringBuilder b=new StringBuilder(),big=new StringBuilder();for(Map.Entry<One,Integer> e:l.entrySet()){String s=e.getKey().title+": "+count(e.getValue());b.append(b.length()>0?"  ·  ":"").append(s);big.append(big.length()>0?"\n":"").append(s).append(e.getKey().auto?"، يحفظه سحاب وحده":"");}
  m.notify(TOLD,ID,new Notification.Builder(c,TOLD).setContentTitle("جديد في متابعاتك").setContentText(b).setStyle(new Notification.BigTextStyle().bigText(big)).setColor(0xffff622c).setSmallIcon(android.R.drawable.stat_notify_more).setAutoCancel(true)
   .setContentIntent(PendingIntent.getActivity(c,ID,new Intent(c,Main.class).setAction("follows").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)).build());
 }
}
