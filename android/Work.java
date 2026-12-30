package app.sahab.video;
import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import java.io.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.json.*;

/** The list of downloads. It lives apart from the screen and is kept on the phone, so it goes on after leaving the app
 and continues after an interruption. The screen only shows it. */
public class Work extends Service {
 static final String WAIT="wait",RUN="run",FAIL="fail",DONE="done",ASK="ask",HOLD="hold";
 static class Job{
  String id,url,q,state=WAIT,title="",why="",kind="",line="";
  int percent;long length,size;Bitmap pic;Uri uri;String type="video/mp4";
  /** One of several in the same page; a file to save as it is; what the user is asked to choose from. */
  int item;boolean file;JSONArray choice;String subs="";
  /** For the words alone (q "text"): which language, and what to make of them: txt, srt, or nothing but keeping them for the player. */
  String lang="",form="";
  /** Which list it came from and its place there, so that the player can go on to the next. */
  String list="",listed="";int place;/** Which of a short list are marked, while its card is on the page. */boolean[] on;
  /** Saved by itself for something that is followed: told once with the rest, not one by one. */
  boolean quiet;
  /** How it can be watched before it is saved, and since when: see Early. */
  volatile JSONObject early;long since;
  /** A new file made of a saved one (q "edit"): of which, from and to in thousandths (to = 0: all of it), not larger than limit
   (0 = as it is), and whether it is offered for sending when it is ready. `words` = where its words are kept. */
  /** What the phone's own browser was given, after the site refused the engine; the engine's own words about a failure. */
  Browse.Page page;boolean looked,counted,here;String detail="",first="";
  Uri src;int from,to;long limit;boolean send;String key="",pick="";
  /** What is taken away ("from-to,from-to"), or how long each piece of a series is; and all the pieces when they are saved. */
  String parts="";int each;List<Uri> pieces=new ArrayList<>();boolean series(){return each>0;}
  boolean edit(){return "edit".equals(q)||write();}
  /** The words written from the sound of a saved file (q "write"), and those that are ready so far. */
  boolean write(){return "write".equals(q);}volatile Words live;
  /** Put off: "wifi", or "night" with the moment it may begin. */
  String when="";long at;
  /** Who it is by, and its picture on the net: for the sound's own tags. */
  String artist="",cover="";
  volatile boolean cancelled,paused;java.lang.Process process;
  /** Told to end, for good or for now. */
  boolean ends(){return cancelled||paused;}
  /** How much was here when it was paused. */
  String held="";
  /** Its chapters: [second, name] each. */
  JSONArray chapters;
  void say(String s){line=s;changed();}
  /** The app's own update: it goes through the same list, but is shown in the settings. */
  boolean sound(){return "audio".equals(q);}
  boolean words(){return "text".equals(q);}
  boolean app(){return "app".equals(q);}
  boolean video(){return type.startsWith("video");}
  String name(){return title.isEmpty()?Uri.parse(url).getHost():title;}
 }
 static final List<Job> jobs=new CopyOnWriteArrayList<>();
 static volatile boolean visible,running;
 static boolean loaded;
 /** The screen, while it exists. Called on the main thread. */
 static Runnable screen;
 /** The player, while it waits for the words. */
 static Runnable second;
 static final Handler main=new Handler(Looper.getMainLooper());
 static void changed(){main.post(()->{if(Early.job!=null)Early.check(Play.app());if(screen!=null)screen.run();if(second!=null)second.run();});}

 // ---- the list
 private static Context app;
 static synchronized void load(Context c){
  app=c.getApplicationContext();
  if(loaded)return;loaded=true;
  try{
   JSONArray a=new JSONArray(c.getSharedPreferences("local",0).getString("queue","[]"));
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i);Job j=new Job();
    j.id=o.getString("id");j.url=o.getString("url");j.q=o.getString("q");j.title=o.optString("title");
    j.kind=o.optString("kind");j.item=o.optInt("item");j.file=o.optBoolean("file");j.choice=o.optJSONArray("choice");j.lang=o.optString("lang");j.form=o.optString("form");j.list=o.optString("list");j.listed=o.optString("listed");j.place=o.optInt("place");j.length=o.optLong("length");
    j.when=o.optString("when");j.at=o.optLong("at");j.pick=o.optString("pick");j.quiet=o.optBoolean("quiet");if(o.has("src")){j.src=Uri.parse(o.optString("src"));j.from=o.optInt("from");j.to=o.optInt("to");j.limit=o.optLong("limit");j.send=o.optBoolean("send");j.key=o.optString("key");j.parts=o.optString("parts");j.each=o.optInt("each");}
    boolean held=HOLD.equals(o.optString("state"));if(held||!j.when.isEmpty()){j.percent=o.optInt("percent");j.line=o.optString("line");}
    j.state=held?HOLD:FAIL.equals(o.optString("state"))?FAIL:j.choice!=null?ASK:WAIT;j.why=Engine.why(j.kind);j.counted=j.state==FAIL;
    jobs.add(j);
   }
  }catch(JSONException ignored){}
  // leftovers of downloads that are no longer in the list, and of older versions
  File[] dirs=new File(c.getFilesDir(),"jobs").listFiles();
  if(dirs!=null)for(File d:dirs)if(find(d.getName())==null)Engine.wipe(d);
  Engine.wipe(new File(c.getCacheDir(),"job"));
 }
 static synchronized void keep(Context c){
  JSONArray a=new JSONArray();
  try{for(Job j:jobs)if(j.state!=DONE)a.put(new JSONObject().put("id",j.id).put("url",j.url).put("q",j.q).put("title",j.title).put("kind",j.kind).put("state",j.state).put("item",j.item).put("file",j.file).put("length",j.length).put("choice",j.choice).put("lang",j.lang).put("form",j.form).put("list",j.list).put("listed",j.listed).put("place",j.place).put("quiet",j.quiet?true:null).put("src",j.src==null?null:j.src.toString()).put("from",j.from).put("to",j.to).put("limit",j.limit).put("send",j.send).put("key",j.key).put("parts",j.parts).put("each",j.each).put("pick",j.pick).put("when",j.when.isEmpty()?null:j.when).put("at",j.at==0?null:j.at).put("percent",j.state==HOLD||!j.when.isEmpty()?j.percent:null).put("line",j.state==HOLD?j.line:null));}catch(JSONException ignored){}
  c.getSharedPreferences("local",0).edit().putString("queue",a.toString()).commit();
 }
 static Job find(String id){for(Job j:jobs)if(j.id.equals(id))return j;return null;}
 static File dir(Context c,Job j){return new File(c.getFilesDir(),"jobs/"+j.id);}
 static boolean pending(){for(Job j:jobs)if(ready(j))return true;return false;}
 /** It waits, and nothing holds it back any more. */
 static boolean ready(Job j){return j.state==WAIT&&(j.when.isEmpty()||(j.when.equals("wifi")?app!=null&&Follow.wifi(app):System.currentTimeMillis()>=j.at));}
 /** Puts one off until then, also when it has begun; "" = now. */
 static void later(Context c,Job j,String when){
  j.when=when;j.at=when.equals("night")?night(System.currentTimeMillis()):0;
  if(j.state==RUN){if(!when.isEmpty())pause(c,j);return;}
  if(j.state==HOLD||j.state==FAIL){int p=j.percent;retry(c,j);j.percent=p;}
  keep(c);Later.plan(c);changed();go(c);
 }
 /** The next two o'clock in the night. */
 static long night(long now){Calendar d=Calendar.getInstance();d.setTimeInMillis(now);d.set(Calendar.HOUR_OF_DAY,2);d.set(Calendar.MINUTE,0);d.set(Calendar.SECOND,0);d.set(Calendar.MILLISECOND,0);if(d.getTimeInMillis()<=now)d.add(Calendar.DAY_OF_YEAR,1);return d.getTimeInMillis();}
 /** Paused, or put off while it ran. */
 private static void rest(Context c,Job j){if(j.when.isEmpty()){j.state=HOLD;j.line=j.held;}else{j.paused=false;j.state=WAIT;j.line="";}keep(c);Later.plan(c);}
 /** What the archive has of this link in the kind that is wanted, when the file is still in the phone. */
 static JSONObject have(Context c,String url,String q){
  if(q.equals("files"))return null;String same=Engine.same(url);
  try{
   JSONArray a=new JSONArray(c.getSharedPreferences("local",0).getString("archive","[]"));
   for(int i=a.length()-1;i>=0;i--){
    JSONObject o=a.getJSONObject(i);if(o.optString("url").isEmpty()||o.optInt("item")!=0||o.optBoolean("file")||!Engine.same(o.optString("url")).equals(same))continue;
    Uri u=Uri.parse(o.optString("uri"));String t=c.getContentResolver().getType(u);if(t==null||!(q.equals("text")?t.matches("text/plain|application/x-subrip"):t.startsWith(q.equals("audio")?"audio":"video")))continue;
    try(ParcelFileDescriptor f=c.getContentResolver().openFileDescriptor(u,"r")){if(f!=null)return new JSONObject(o.toString()).put("type",t);}catch(Exception ignored){}
   }
  }catch(Exception ignored){}
  return null;
 }
 /** A link waits: the app's own update is never in its way. */
 static boolean link(){for(Job j:jobs)if(ready(j)&&!j.app()&&!j.write())return true;return false;}
 static boolean fresher(){for(Job j:jobs)if(ready(j)&&j.app())return true;return false;}
 static int waiting(){int n=0;for(Job j:jobs)if(ready(j)&&!j.app())n++;return n;}
 /** The last links that were given to Sahab, as numbers only, so that the clipboard does not offer them again. */
 static boolean known(Context c,String url){return (" "+c.getSharedPreferences("local",0).getString("links","")+" ").contains(" "+Engine.same(url).hashCode()+" ");}
 private static void know(Context c,String url){
  if(known(c,url))return;SharedPreferences p=c.getSharedPreferences("local",0);List<String> l=new ArrayList<>(Arrays.asList(p.getString("links","").split(" ")));l.add(String.valueOf(Engine.same(url).hashCode()));
  p.edit().putString("links",String.join(" ",l.subList(Math.max(0,l.size()-30),l.size())).trim()).apply();
 }
 /** False when the link is already in the list. */
 static boolean add(Context c,String url,String q){return add(c,url,q,"");}
 static boolean add(Context c,String url,String q,String when){
  url=Engine.plain(url);
  load(c);know(c,url);
  for(Job j:jobs)if(j.url.equals(url)&&j.item==0&&j.state!=DONE){if((j.state==HOLD||j.state==WAIT&&!j.when.equals(when))&&j.q.equals(q)||j.state==FAIL){j.q=q;later(c,j,when);return true;}if(j.q.equals(q))return false;}
  for(Job j:jobs)if(j.state==DONE)jobs.remove(j);
  Job j=fresh();j.url=url;j.q=q;
  jobs.add(j);if(when.isEmpty()){keep(c);changed();go(c);}else later(c,j,when);return true;
 }
 /** The language and the form were chosen. */
 static void words(Context c,Job j,String lang,String form){j.lang=lang;j.form=form;j.choice=null;retry(c,j);}
 /** Fetches the words of a saved video for the player, without asking and without a new file. */
 static void fetch(Context c,String url,int item,String title){
  load(c);Job j=fetching(url,item);
  if(j!=null){if(j.state==FAIL)retry(c,j);return;}
  j=fresh();j.url=url;j.item=item;j.q="text";j.lang="best";j.title=title;jobs.add(j);keep(c);changed();go(c);
 }
 static Job fetching(String url,int item){for(Job j:jobs)if(j.words()&&j.form.isEmpty()&&j.lang.equals("best")&&j.url.equals(url)&&j.item==item)return j;return null;}
 /** Writes the words of a saved file from its sound. */
 static void write(Context c,Uri src,String name,String type,String key,int item,long length){
  load(c);Job j=writing(key,item);if(j!=null){if(j.state==FAIL)retry(c,j);return;}
  for(Job x:jobs)if(x.state==DONE)jobs.remove(x);
  j=fresh();j.q="write";j.url="";j.src=src;j.title=name;j.type=type;j.key=key;j.item=item;j.length=length;jobs.add(j);keep(c);changed();go(c);
 }
 static Job writing(String key,int item){for(Job j:jobs)if(j.write()&&j.state!=DONE&&j.key.equals(key)&&j.item==item)return j;return null;}
 /** The last whose words were written while the app was open, until it is told. */
 static volatile Job wrote;
 /** A part of a saved file, or a smaller one; the work goes through the same list. Null when it is there already. */
 static Job edit(Context c,Uri src,String name,String type,String key,int item,int from,int to,long limit,boolean send){return edit(c,src,name,type,key,item,from,to,limit,send,"",0);}
 static Job edit(Context c,Uri src,String name,String type,String key,int item,int from,int to,long limit,boolean send,String parts,int each){
  load(c);for(Job x:jobs)if(x.edit()&&!x.write()&&x.state!=DONE&&x.src.equals(src)&&x.from==from&&x.to==to&&x.limit==limit&&x.parts.equals(parts)&&x.each==each){if(x.state==FAIL){retry(c,x);return x;}return null;}
  for(Job x:jobs)if(x.state==DONE)jobs.remove(x);
  Job j=fresh();j.q="edit";j.url="";j.src=src;j.title=name;j.type=type;j.key=key;j.item=item;j.from=from;j.to=to;j.limit=limit;j.send=send;j.parts=parts;j.each=each;jobs.add(j);keep(c);changed();go(c);return j;
 }
 /** The film of this link in the archive, when it is still in the phone. */
 static Uri saved(Context c,String url){
  try{
   JSONArray a=new JSONArray(c.getSharedPreferences("local",0).getString("archive","[]"));
   for(int i=a.length()-1;i>=0;i--){JSONObject o=a.getJSONObject(i);if(url.isEmpty()||!o.optString("url").equals(url)||o.optInt("item")!=0||o.optBoolean("file"))continue;
    Uri u=Uri.parse(o.optString("uri"));String t=c.getContentResolver().getType(u);if(t==null||!t.startsWith("video"))continue;
    try(ParcelFileDescriptor f=c.getContentResolver().openFileDescriptor(u,"r")){if(f!=null)return u;}catch(Exception ignored){}
   }
  }catch(Exception ignored){}
  return null;
 }
 private static int made;
 private static Job fresh(){Job j=new Job();j.id=Long.toString(System.currentTimeMillis(),36)+"-"+made++;return j;}
 /** Puts what was chosen of a list in its place. */
 static void take(Context c,Job list,List<JSONObject> chosen){
  List<Job> all=new ArrayList<>();
  for(JSONObject o:chosen){
   Job j=fresh();j.url=o.optString("url");j.item=o.optInt("item");j.file=o.optBoolean("file");j.q=list.q;if(j.words()){j.lang="best";j.form="txt";}j.length=o.optLong("length");j.quiet=list.quiet;
   j.title=o.optString("title");if(j.title.isEmpty())j.title=chosen.size()>1?list.title+" "+(all.size()+1):list.title;
   if(list.choice!=null&&list.choice.length()>1){j.list=list.url;j.listed=list.title;for(int k=0;k<list.choice.length();k++)if(list.choice.opt(k)==o)j.place=k;}
   boolean twice=false;for(Job x:jobs)twice|=x.url.equals(j.url)&&x.item==j.item&&x.q.equals(j.q)&&(x.state==WAIT||x.state==RUN);
   if(!twice)all.add(j);
  }
  for(Job x:jobs)if(x.state==DONE)jobs.remove(x);
  jobs.addAll(all);jobs.remove(list);keep(c);changed();go(c);
 }
 static void drop(Context c){for(Job j:jobs)if(ready(j)&&!j.app()){jobs.remove(j);Engine.wipe(dir(c,j));}keep(c);changed();}
 /** What a list still has that is not in the archive. */
 static List<JSONObject> news(Context c,Job list){
  Set<String> have=new HashSet<>();List<JSONObject> out=new ArrayList<>();
  try{JSONArray a=new JSONArray(c.getSharedPreferences("local",0).getString("archive","[]"));for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);if(o.optBoolean("sound")==list.sound()&&!o.has("form"))have.add(Engine.same(o.optString("url"))+" "+o.optInt("item"));}}catch(JSONException ignored){}
  for(int i=0;i<list.choice.length();i++){JSONObject o=list.choice.optJSONObject(i);if(o!=null&&!have.contains(Engine.same(o.optString("url"))+" "+o.optInt("item")))out.add(o);}
  return out;
 }
 static Job update(){for(Job j:jobs)if(j.app())return j;return null;}
 static void getUpdate(Context c,String name){
  load(c);Job j=update();
  if(j!=null){if(j.state==FAIL)retry(c,j);return;}
  j=new Job();j.id="update";j.q="app";j.url="";j.title=name;jobs.add(0,j);keep(c);changed();go(c);
 }
 /** Set when an update is in place and the app is in front: Android's installer opens at once. */
 static volatile boolean arrived;
 static void retry(Context c,Job j){j.looked=false;j.page=null;j.state=WAIT;j.cancelled=j.paused=false;j.percent=0;j.line="";keep(c);changed();go(c);}
 /** Only what comes from the net, and only while it still comes. */
 static boolean holds(Job j){return j.state==RUN&&!j.edit()&&!j.app()&&!j.ends()&&j.percent<90;}
 private static void end(java.lang.Process p){
  if(p==null)return;p.destroy();
  // The engine closes its own helpers on a polite stop; this is only for one that does not answer.
  main.postDelayed(()->{if(p.isAlive())p.destroyForcibly();},4000);
 }
 /** For now: what is here of it stays, until `resume`. */
 static void pause(Context c,Job j){
  java.lang.Process p;synchronized(j){if(!holds(j))return;j.paused=true;p=j.process;}
  if(!j.line.matches("[\\d.].*"))j.held="";else j.held=j.line;j.say("يتوقف…");end(p);
 }
 static void resume(Context c,Job j){if(j.state!=HOLD)return;j.when="";int p=j.percent;retry(c,j);j.percent=p;}
 static void cancel(Context c,Job j){
  if(j.state==RUN){
   java.lang.Process p;
   synchronized(j){if(j.cancelled)return;j.cancelled=true;p=j.process;}
   j.say("يلغي…");end(p);
   return;
  }
  jobs.remove(j);keep(c);Engine.wipe(dir(c,j));changed();
 }
 /** Starts whatever waits. The app must be in front, or Android refuses. */
 static void go(Context c){
  load(c);if(running?!quietly||!visible:!pending())return;
  try{c.startForegroundService(new Intent(c,Work.class).setAction("go"));}catch(RuntimeException ignored){}
 }

 // ---- the service
 /** Android lets nothing begin in front from behind. While the daily job runs, the list is worked through quietly, bound to that job;
  when the app is opened in the meantime it goes on in front as ever. */
 static volatile boolean quietly;
 public IBinder onBind(Intent i){load(this);if(!running&&pending()){running=quietly=true;new Thread(this::loop).start();}return new Binder();}
 public boolean onUnbind(Intent i){if(quietly){over=true;Job j=now;if(j!=null){java.lang.Process p;synchronized(j){p=j.process;}if(p!=null)p.destroy();}}return false;}
 public void onCreate(){
  super.onCreate();
  NotificationManager nm=getSystemService(NotificationManager.class);
  NotificationChannel run=new NotificationChannel(RUN,"التحميل الجاري",NotificationManager.IMPORTANCE_LOW);
  run.setShowBadge(false);nm.createNotificationChannel(run);
  nm.createNotificationChannel(new NotificationChannel(DONE,"انتهاء التحميل",NotificationManager.IMPORTANCE_DEFAULT));
 }
 Job now;long shown;
 PendingIntent open(int page){
  return PendingIntent.getActivity(this,10+page,new Intent(this,Main.class).setAction("page"+page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 Notification.Builder note(String channel,String head,String text){
  return new Notification.Builder(this,channel).setContentTitle(head).setContentText(text).setColor(0xffff622c).setShowWhen(false);
 }
 Notification card(){
  Job j=now;int more=waiting();
  Notification.Builder n=note(RUN,j==null?"سحاب":j.name(),(j==null||j.line.isEmpty()?"يجهّز التحميل…":(j.percent>0?j.percent+"%  ·  ":"")+j.line)).setSmallIcon(android.R.drawable.stat_sys_download)
   .setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_PROGRESS).setProgress(100,j==null?0:j.percent,j==null||j.percent==0).setContentIntent(open(0));
  if(more>0)n.setSubText(more+" في الانتظار");
  if(j!=null&&holds(j))n.addAction(new Notification.Action.Builder(null,"إيقاف مؤقت",PendingIntent.getService(this,2,new Intent(this,Work.class).setAction("hold"),PendingIntent.FLAG_IMMUTABLE)).build());
  if(j!=null&&!j.ends())n.addAction(new Notification.Action.Builder(null,"إلغاء",PendingIntent.getService(this,1,new Intent(this,Work.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)).build());
  if(Build.VERSION.SDK_INT>=31)n.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
  return n.build();
 }
 final Runnable tick=new Runnable(){public void run(){
  if(!running)return;
  getSystemService(NotificationManager.class).notify(1,card());main.postDelayed(this,1000);
 }};
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&i.getAction()!=null&&i.getAction().matches("stop|hold")){
   Job j=now;if(j!=null){if("hold".equals(i.getAction()))pause(this,j);else cancel(this,j);}else if(!running)stopSelf(id);
   return START_NOT_STICKY;
  }
  load(this);Count.me(this);
  startForeground(1,card(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
  if(running&&quietly)main.postDelayed(tick,1000);quietly=false;
  if(!running){running=true;main.postDelayed(tick,1000);new Thread(this::loop).start();}
  return START_NOT_STICKY;
 }
 /** Android 15 ends this kind of service after six hours in a day. What is left stays in the list. */
 public void onTimeout(int id,int type){
  Job j=now;over=true;
  if(j!=null){java.lang.Process p;synchronized(j){p=j.process;}if(p!=null)p.destroy();}
  stopForeground(true);stopSelf();
 }
 volatile boolean over;
 static int turn(Job j){return j.write()?2:j.app()?1:0;}
 void loop(){
  PowerManager.WakeLock wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"sahab:download");
  wake.acquire(6*3600000L);
  try{
   while(!over){
    Job next=null;for(Job j:jobs)if(ready(j)&&(next==null||turn(j)<turn(next)))next=j; // links before the update, and both before writing
    if(next==null)break;
    now=next;next.state=RUN;next.line=next.write()?"يفتح الملف…":"يجهّز التحميل…";keep(this);changed();
    work(next);
    now=null;keep(this);changed();
   }
  }finally{if(wake.isHeld())wake.release();}
  main.post(()->{
   running=false;
   // one that was added while the last was closing
   if(!over&&pending()){running=true;if(!quietly)main.postDelayed(tick,1000);new Thread(this::loop).start();return;}
   quietly=false;stopForeground(true);stopSelf();changed();
  });
 }
 void work(Job j){
  int tries=0;boolean renewed=false;
  // the page that the phone's browser opened for this link a moment ago; if it no longer does, it is opened again as ever
  if(!j.edit()&&!j.app()&&!j.file&&j.page==null&&(j.page=Browse.kept(j.url))!=null)j.first="other";
  while(true){
   try{
    if(j.app()){
     Engine.update(this,j,dir(this,j));Engine.wipe(dir(this,j));jobs.remove(j);
     if(visible)arrived=true;else tell(j);
     return;
    }
    if(j.write()){Voice.run(this,j,dir(this,j));jobs.remove(j);Engine.wipe(dir(this,j));j.state=DONE;if(visible)wrote=j;else tell(j);return;}
    save(j);if(j.state!=ASK&&!j.edit()&&!j.here&&!j.counted){j.counted=true;Tally.count(this,j.url,null,"");}if(j.state==RUN){jobs.remove(j);return;}tell(j);return;
   }
   catch(Throwable e){
    if(over||e instanceof Engine.Aside){j.state=WAIT;j.line="";return;}
    if(j.paused&&!j.cancelled){rest(this,j);return;}
    if(j.cancelled||e instanceof Engine.Cancelled){jobs.remove(j);Engine.wipe(dir(this,j));return;}
    String kind=Engine.kind(this,e);
    // writing needs no network, once it has what it writes with
    if(j.write())kind=e instanceof Engine.Fail?e.getMessage():kind.equals("space")?kind:Voice.has(this)?"voice":"net";
    if(j.app()&&kind.equals("other"))kind=e instanceof java.net.SocketException||e instanceof java.net.SocketTimeoutException||e instanceof java.net.UnknownHostException||e instanceof EOFException||e instanceof java.net.ProtocolException?"net":"app";
    j.detail=e instanceof Engine.Fail?((Engine.Fail)e).said:String.valueOf(e);
    if(kind.equals("net")&&j.when.equals("wifi")&&!Follow.wifi(this)){j.state=WAIT;j.line="";keep(this);Later.plan(this);return;} // it goes on with the Wi-Fi
    if(kind.equals("net")&&(!j.edit()||j.write())&&++tries<=5&&back(j,tries))continue;
    if(j.paused&&!j.cancelled){rest(this,j);return;}
    if(j.cancelled){jobs.remove(j);Engine.wipe(dir(this,j));return;}
    if((kind.equals("other")||kind.equals("link"))&&!renewed&&!j.edit()){
     renewed=true;j.say("يحدّث محرك التحميل…");
     if(Engine.renew(this))continue;
    }
    if(!j.looked&&Engine.gram(j.url)==null&&!j.edit()&&!j.app()&&!j.file&&kind.matches("other|link|files|wait|login|words")&&Engine.online(this)){
     j.looked=true;j.first=kind;j.percent=0;j.say("يفتح الصفحة بمتصفح الجوال…");String was=j.detail;j.page=Browse.look(this,j);Browse.keep(j.url,j.page);if(j.cancelled){jobs.remove(j);Engine.wipe(dir(this,j));return;}
     if(j.paused){rest(this,j);return;}
     if(j.page!=null)continue;j.detail=was;
    }
    // what the site itself said first is truer than what the browser's page lacks
    if(j.page!=null&&kind.matches("other|link|files|login"))kind=j.first;
    if(!j.edit()&&!j.app()&&!j.counted){j.counted=true;Tally.count(this,j.url,kind,j.detail);}
    if(kind.matches("other|link|gone|login")&&"tg".equals(Engine.gram(j.url)))kind="tg";
    j.state=FAIL;j.kind=kind;j.why=Engine.why(kind);j.line="";tell(j);return;
   }
  }
 }
 /** Waits for the connection, up to half an hour. */
 boolean back(Job j,int tries){
  long end=SystemClock.elapsedRealtime()+1800000L;j.say("ينتظر عودة الاتصال…");
  SystemClock.sleep(1500L*tries);
  while(!Engine.online(this)){
   if(j.ends()||over||SystemClock.elapsedRealtime()>end)return false;
   SystemClock.sleep(2000);
  }
  return !j.ends();
 }
 void save(Job j)throws Exception{
  SharedPreferences prefs=getSharedPreferences("local",0);File dir=dir(this,j);
  if(j.series()){series(j,dir,Edit.series(this,j,dir));return;}
  if(j.edit()){File made=Edit.run(this,j,dir);store(j,made,dir);return;}
  // the film is here already: its own sound, without the network. Not from TikTok: up to 5.4.1 its films could be saved with the music in place of their sound
  Uri film=j.sound()&&j.item==0&&!j.file&&!j.url.matches("(?i)https?://([\\w-]+\\.)*(tiktok|douyin)\\.com/.*")?saved(this,j.url):null;
  if(film!=null&&own(j,film,dir)){j.here=true;return;}
  String gram=Engine.gram(j.url);if(gram!=null&&!gram.equals("tg"))throw new Engine.Fail(gram);
  JSONObject result=Engine.run(this,j,dir,new int[]{1,4,8}[Math.max(0,Math.min(2,prefs.getInt("speed",1)))]);
  String title=result.optString("title");if(!title.isEmpty()&&(!j.file||j.title.isEmpty()))j.title=title;
  JSONArray entries=result.optJSONArray("entries");
  if(entries!=null){
   j.choice=entries;j.line="";j.percent=0;
   if(entries.length()>0)Engine.picture(j,entries.getJSONObject(0).optString("pic"));
   Engine.wipe(dir);j.state=ASK;return;
  }
  j.subs=result.optString("subs");j.chapters=result.optJSONArray("chapters");
  File said=new File(dir,"words.json");
  if(said.exists()){
   Words.put(this,j.url,j.item,said);
   if(j.words()){
    Engine.wipe(dir);
    if(j.form.isEmpty())return; // only for the player: nothing more to show
    Words w=Words.get(this,j.url,j.item);if(w==null)throw new Engine.Fail("words");
    j.type=j.form.equals("srt")?"application/x-subrip":"text/plain";
    byte[] bytes=(j.form.equals("srt")?w.srt():w.text()).getBytes("UTF-8");
    j.uri=Words.save(this,j.title,j.form,bytes,j.url,j.item);j.size=bytes.length;
    for(Job x:jobs)if(x.state==DONE)jobs.remove(x);
    j.percent=100;j.state=DONE;return;
   }
  }
  File video=null;File[] files=dir.listFiles();
  if(result.has("file"))video=new File(dir,new File(result.getString("file")).getName());
  else if(files!=null)for(File f:files)if(f.getName().matches("clip[.]("+(j.sound()?"":"mp4|webm|mkv|mov|m4v|3gp|ts|")+"m4a|mp3|aac|opus|ogg|oga|flac|wav"+")"))video=f;
  if(video==null||!video.exists())throw new Engine.Fail(j.sound()?"mute":"link");
  String ext=video.getName().substring(5),found=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
  // a site of songs gives sound whatever was asked
  j.type=ext.equals("m4a")?"audio/mp4":ext.equals("mp3")?"audio/mpeg":ext.matches("opus|ogg|oga")?"audio/ogg":ext.matches("aac|flac|wav")?"audio/"+ext:(found!=null?found:ext.equals("mkv")?"video/x-matroska":"video/mp4").split(";")[0];
  if(result.has("file"))j.type=result.optString("mime","application/octet-stream");
  store(j,video,dir);
 }
 private boolean own(Job j,Uri film,File dir)throws Exception{
  try{j.src=film;j.from=j.to=0;j.limit=-1;store(j,Edit.run(this,j,dir),dir);return true;}
  catch(Engine.Fail e){if(e.getMessage().equals("mute")||e.getMessage().equals("space"))throw e;Engine.wipe(dir);j.percent=0;return false;}
  finally{if(j.state!=DONE){j.src=null;j.limit=0;}}
 }
 /** Which of the two sounds: "own" the film's, "music" what the site has beside it. */
 static void pick(Context c,Job j,String which){j.pick=which;j.choice=null;if(which.equals("music"))j.length=0;retry(c,j);}
 /** The pieces of a series: all of them or none, and in the archive a group of their own, in their order. */
 private void series(Job j,File dir,List<Edit.Piece> l)throws Exception{
  List<JSONObject> in=new ArrayList<>();long size=0,length=j.length;String title=j.title,list="series:"+j.id;j.pieces.clear();
  try{
   for(int i=0;i<l.size();i++){
    Edit.Piece p=l.get(i);j.percent=90;j.title=title.substring(0,Math.min(48,title.length())).trim()+(l.size()>1?" "+(i+1)+" من "+l.size():"");
    JSONObject e=put(j,p.file);e.put("list",list).put("listed","سلسلة "+title).put("place",i).put("length",Math.round((p.to-p.from)/1000.0));in.add(e);j.pieces.add(Uri.parse(e.getString("uri")));size+=j.size;p.file.delete();
   }
  }catch(Throwable e){for(JSONObject o:in)try{getContentResolver().delete(Uri.parse(o.optString("uri")),null,null);}catch(Exception ignored){}j.pieces.clear();throw e;}
  finally{j.title=title;}
  for(int i=0;i<in.size();i++){record(this,in.get(i));Words.part(this,j.key,j.item,in.get(i).getString("uri"),l.get(i).from,l.get(i).to);}
  j.size=size;j.length=length;done(j,dir,j.pieces.get(0),title);
 }
 /** Into the phone's own folders and the archive. */
 void store(Job j,File video,File dir)throws Exception{
  if(j.type.startsWith("audio")&&!j.file)video=Edit.tag(this,j,video);
  JSONObject entry=put(j,video);group(this,entry);record(this,entry);String at=entry.getString("uri");
  if(j.edit()){if(j.parts.isEmpty())Words.part(this,j.key,j.item,at,j.from,j.to);else Words.without(this,j.key,j.item,at,Edit.rest(Edit.parts(j.parts),Integer.MAX_VALUE));}
  done(j,dir,Uri.parse(at),entry.getString("name"));
 }
 private static void done(Job j,File dir,Uri item,String name){
  Engine.wipe(dir);for(Job x:jobs)if(x.state==DONE)jobs.remove(x);
  j.percent=100;j.uri=item;j.title=name;j.state=DONE;
 }
 /** One file into the phone; what the archive is to know of it. */
 private JSONObject put(Job j,File video)throws Exception{
  String ext=video.getName().substring(5);
  j.percent=Math.max(j.percent,90);j.say("يحفظ في الجوال…");
  String name=j.title.isEmpty()?"سحاب "+android.text.format.DateFormat.format("yyyy-MM-dd HH.mm.ss",System.currentTimeMillis()):j.title;
  int kind=j.type.startsWith("video")?0:j.type.startsWith("audio")?1:j.type.startsWith("image")?2:3;
  ContentResolver cr=getContentResolver();ContentValues v=new ContentValues();
  v.put("_display_name",file(name)+"."+ext);v.put("mime_type",j.type);v.put("relative_path",(kind==0?"Movies":kind==1?"Music":kind==2?"Pictures":"Download")+"/Sahab");v.put("is_pending",1);
  Uri item=cr.insert(new Uri[]{MediaStore.Video.Media.EXTERNAL_CONTENT_URI,MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,MediaStore.Images.Media.EXTERNAL_CONTENT_URI,MediaStore.Downloads.EXTERNAL_CONTENT_URI}[kind],v);
  if(item==null)throw new IOException();
  try{
   long total=0;
   try(InputStream in=new FileInputStream(video);OutputStream out=cr.openOutputStream(item)){
    byte[] bytes=new byte[65536];int n;while((n=in.read(bytes))!=-1){if(j.cancelled)throw new Engine.Cancelled();out.write(bytes,0,n);total+=n;
     int p=90+(int)(total*10/Math.max(1,video.length()));if(p!=j.percent){j.percent=p;j.say("يحفظ في الجوال  "+Engine.mb(total)+" من "+Engine.mb(video.length()));}
    }
   }
   if(total==0||video.length()!=total)throw new IOException();
   v.clear();v.put("is_pending",0);cr.update(item,v,null,null);
   j.size=total;
  }catch(Throwable e){try{cr.delete(item,null,null);}catch(Exception ignored){}throw e;}
  return new JSONObject().put("uri",item.toString()).put("name",name).put("url",j.url).put("item",j.edit()?0:j.item).put("file",j.file).put("sound",j.edit()?j.type.startsWith("audio"):j.sound()).put("time",System.currentTimeMillis()).put("size",j.size).put("length",j.length).put("list",j.list).put("listed",j.listed).put("place",j.place).put("chapters",j.chapters==null||j.chapters.length()<2?null:j.chapters);
 }
 /** The rest of a list goes where the owner put its first ones. */
 static void group(Context c,JSONObject e){
  String l=e.optString("list");if(l.isEmpty())return;
  try{JSONArray a=new JSONArray(c.getSharedPreferences("local",0).getString("archive","[]"));for(int i=a.length()-1;i>=0;i--){JSONObject o=a.getJSONObject(i);if(o.optString("list").equals(l)){if(o.has("group"))e.put("group",o.optString("group"));return;}}}catch(JSONException ignored){}
 }
 static void record(Context c,JSONObject entry){
  synchronized(Work.class){
   SharedPreferences prefs=c.getSharedPreferences("local",0);
   JSONArray archive;try{archive=new JSONArray(prefs.getString("archive","[]"));}catch(JSONException e){archive=new JSONArray();}
   archive.put(entry);prefs.edit().putString("archive",archive.toString()).commit();
  }
 }
 static String file(String name){
  String s=name.replaceAll("[^\\p{L}\\p{N} ._-]","_").trim();
  return s.substring(0,Math.min(65,s.length()));
 }
 static Intent send(Uri uri,String type){
  Intent i=new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  i.setClipData(ClipData.newRawUri("video",uri));return Intent.createChooser(i,"مشاركة");
 }
 /** Several at once, in their order. */
 static Intent send(List<Uri> l,String type){
  if(l.size()==1)return send(l.get(0),type);
  Intent i=new Intent(Intent.ACTION_SEND_MULTIPLE).setType(type).putParcelableArrayListExtra(Intent.EXTRA_STREAM,new ArrayList<>(l)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  ClipData c=ClipData.newRawUri("files",l.get(0));for(int k=1;k<l.size();k++)c.addItem(new ClipData.Item(l.get(k)));i.setClipData(c);return Intent.createChooser(i,"مشاركة");
 }
 void tell(Job j){
  if(visible||j.quiet)return;
  if(j.app()&&j.state!=FAIL){
   getSystemService(NotificationManager.class).notify("done",7,note(DONE,j.title+" جاهز","المس للتثبيت").setAutoCancel(true).setSmallIcon(android.R.drawable.stat_sys_download_done)
    .setContentIntent(PendingIntent.getActivity(this,7,new Intent(this,Main.class).setAction("install").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)).build());
   return;
  }
  if(j.state==ASK){
   getSystemService(NotificationManager.class).notify("done",j.id.hashCode(),note(DONE,j.name(),"المس لتختار ما تحمّله").setAutoCancel(true).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentIntent(open(0)).build());
   return;
  }
  boolean ok=j.state==DONE;int id=j.id.hashCode();
  if(j.write()){
   Intent at=Main.show(this,j.src,j.title,j.type,j.key.startsWith("http")?j.key:"",j.item,j.length);
   getSystemService(NotificationManager.class).notify("done",id,note(DONE,ok?"النص جاهز":"لم يكتمل النص",ok?j.name():j.why).setAutoCancel(true).setSmallIcon(ok?android.R.drawable.stat_sys_download_done:android.R.drawable.stat_notify_error)
    .setContentIntent(PendingIntent.getActivity(this,id,at,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build());return;
  }
  Notification.Builder n=note(DONE,ok?j.series()?"السلسلة جاهزة، "+Archive.clips(j.pieces.size()):j.edit()?j.limit<0?"حُفظ الصوت":j.limit>0?"صار الملف أصغر":"حُفظ المقطع":"اكتمل التحميل":j.edit()?"لم يكتمل تجهيز الملف":"لم يكتمل التحميل",ok?j.name():j.why).setAutoCancel(true).setContentIntent(open(ok?1:j.app()?2:0))
   .setSmallIcon(ok?android.R.drawable.stat_sys_download_done:android.R.drawable.stat_notify_error);
  if(ok){
   int f=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
   Intent play=Main.show(this,j.uri,j.title,j.type,j.url,j.item,j.length);
   if(j.edit())play=Main.show(this,j.uri,j.title,j.type,"",0,j.length);
   n.addAction(new Notification.Action.Builder(null,j.video()||j.type.startsWith("audio")?"تشغيل":"فتح",PendingIntent.getActivity(this,id,play,f)).build());
   n.addAction(new Notification.Action.Builder(null,"مشاركة",PendingIntent.getActivity(this,id+1,j.series()?send(j.pieces,j.type):send(j.uri,j.type),f)).build());
  }
  getSystemService(NotificationManager.class).notify("done",id,n.build());
 }
 static void seen(Context c){
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  for(android.service.notification.StatusBarNotification s:nm.getActiveNotifications())if("done".equals(s.getTag()))nm.cancel("done",s.getId());
 }
}
