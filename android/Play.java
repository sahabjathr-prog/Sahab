package app.sahab.video;
import android.app.*;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.net.Uri;
import android.os.*;
import android.view.Surface;
import java.util.*;
import java.util.concurrent.CopyOnWriteArraySet;
import org.json.*;

/** The one player of the app. The pages only show it and give it orders; for a sound the service keeps it going with the screen off. */
public class Play extends Service{
 static class Track{Uri uri;String name="",type="",url="";int item;/** Where to begin, when it was found by a word: ms. */int from;long length;/** A video that is only heard now. */boolean heard;/** Of the private folder: its name is not told outside. */boolean secret;String said(){return secret?"سحاب":name;}boolean sound(){return type.startsWith("audio");}}
 static Track now;static MediaPlayer mp;static boolean ready,wants;static String why="";
 static int width,height;static float speed=1;
 /** Who shows it. Called on the main thread. */
 static final Set<Runnable> ears=new CopyOnWriteArraySet<>();
 static final Handler main=new Handler(Looper.getMainLooper());
 private static Context app;private static MediaSession session;private static AudioFocusRequest focus;private static boolean lost,starting;
 private static Surface surface;private static int aim=-1;private static boolean seeking;
 static void tell(){for(Runnable r:ears)r.run();}

 static void open(Context c,Track t){
  if(now!=null&&now.uri.equals(t.uri)&&mp!=null&&why.isEmpty()){if(t.from>0){now.from=t.from;if(ready){go(t.from);if(!wants)play();}}return;}
  drop();if(follows!=t)boost=100;app=c.getApplicationContext();now=t;why="";ready=false;wants=true;width=height=0;
  speed=app.getSharedPreferences("local",0).getFloat("rate",1);
  mp=new MediaPlayer();MediaPlayer me=mp;
  try{
   mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(t.sound()?AudioAttributes.CONTENT_TYPE_MUSIC:AudioAttributes.CONTENT_TYPE_MOVIE).build());
   if(Early.is(t.uri)){Early.set(app,mp,t.uri);main.postDelayed(()->{if(mp==me&&!ready)bad();},25000);}else mp.setDataSource(app,t.uri);mp.setWakeMode(app,PowerManager.PARTIAL_WAKE_LOCK);
   if(surface!=null&&!t.sound())mp.setSurface(surface);
   mp.setOnVideoSizeChangedListener((m,w,h)->{if(m==mp){width=w;height=h;tell();}});
   mp.setOnPreparedListener(m->{
    if(m!=mp)return;ready=true;if(boost>100)boost(boost);if(m.getDuration()>0)now.length=m.getDuration()/1000;
    int at=place(app,now.uri.toString());if(now.from>0)go(now.from);else if(at>3000&&at<m.getDuration()-5000)go(at);
    if(wants)play();else tell();
   });
   mp.setOnSeekCompleteListener(m->{if(m!=mp)return;seeking=false;if(aim>=0){int a=aim;aim=-1;go(a);}else{state();tell();}});
   mp.setOnCompletionListener(m->{
    if(m!=mp)return;
    if(b>0){if(more()){go(a);if(wants)play();return;}a=-1;b=0;main.removeCallbacks(again);}
    wants=false;keep(true);boolean stop=sleep==-1;if(stop)sleep=0;
    next=stop||app.getSharedPreferences("local",0).getInt("next",1)!=1?null:after(app,now);
    // a video that is being watched gives a moment to say no
    if(next!=null)main.postDelayed(on,now.sound()||now.heard||!Work.visible?0:5000);
    state();tell();
   });
   mp.setOnErrorListener((m,x,y)->{if(m==mp)bad();return true;});
   mp.prepareAsync();
  }catch(Exception e){bad();}
  tell();
 }
 /** Louder than the phone goes: 100 = as it is, 300 = three times. Android's own loudener holds the peaks back, so that it does not crackle.
  It stays for the rest of a row and ends with the player, so that the next sound does not startle. */
 static final int LOUDEST=300;static int boost=100;private static android.media.audiofx.LoudnessEnhancer loud;
 static int gain(int p){return (int)Math.round(2000*Math.log10(Math.max(100,p)/100.0));}
 /** False when this phone does not do it. */
 static boolean boost(int p){
  p=Math.max(100,Math.min(LOUDEST,p));if(mp==null)return false;
  try{if(loud==null){if(p==100){boost=100;return true;}loud=new android.media.audiofx.LoudnessEnhancer(mp.getAudioSessionId());}loud.setTargetGain(gain(p));loud.setEnabled(p>100);boost=p;return true;}
  catch(RuntimeException|LinkageError e){quiet();boost=100;return false;}
 }
 private static void quiet(){if(loud!=null)try{loud.release();}catch(RuntimeException ignored){}loud=null;}
 /** What comes after this one in its list or group; null when there is none. */
 static Track next;
 static Track follows;
 static final Runnable on=()->{Track t=next;if(t!=null)onto(t);};
 /** Goes on to another one of the row; the page that shows the first follows it. */
 static void onto(Track t){t.heard=now!=null&&now.heard;follows=t;open(app,t);}
 static void stay(){next=null;main.removeCallbacks(on);tell();}
 private static JSONArray archive(Context c){try{return new JSONArray(c.getSharedPreferences("local",0).getString("archive","[]"));}catch(JSONException e){return new JSONArray();}}
 /** What the archive knows of a file. */
 static JSONObject entry(Context c,Uri u){JSONArray a=archive(c);for(int i=a.length()-1;i>=0;i--){JSONObject o=a.optJSONObject(i);if(o!=null&&o.optString("uri").equals(u.toString()))return o;}return null;}
 private static String group(JSONObject o){return (o.has("group")?o.optString("group"):o.optString("list").isEmpty()?"":o.optString("listed")).trim();}
 /** Those that belong together with this one, in the order the archive shows them: a list by its places, a group made by hand by time. */
 static List<JSONObject> row(Context c,Uri u){
  List<JSONObject> l=new ArrayList<>();JSONObject me=entry(c,u);if(me==null)return l;String g=group(me),in=me.optString("list");if(g.isEmpty()&&in.isEmpty())return l;
  JSONArray a=archive(c);boolean one=!in.isEmpty();
  for(int i=a.length()-1;i>=0;i--){
   JSONObject o=a.optJSONObject(i);if(o==null||o.has("form")||Archive.hidden.contains(o.optString("uri"))||!(g.isEmpty()?o.optString("list").equals(in):group(o).equals(g)))continue;
   l.add(o);one&=o.optString("list").equals(in);
  }
  if(one)l.sort((x,y)->x.optInt("place")-y.optInt("place"));return l;
 }
 /** To play it: null when it is no longer in the phone, or is not of the same kind. */
 static Track track(Context c,JSONObject o,boolean sound){
  Track n=new Track();n.uri=Uri.parse(o.optString("uri"));try{n.type=c.getContentResolver().getType(n.uri);}catch(RuntimeException e){return null;}
  if(n.type==null||!n.type.startsWith(sound?"audio":"video"))return null;
  n.name=o.optString("name");n.url=o.optString("url");n.item=o.optInt("item");n.length=o.optLong("length");return n;
 }
 static Track after(Context c,Track t){
  boolean past=false;for(JSONObject o:row(c,t.uri)){if(past){Track n=track(c,o,t.sound());if(n!=null)return n;}past|=o.optString("uri").equals(t.uri.toString());}
  return null;
 }
 /** A part that is said again and again: from, to. b = 0 is none, a = -1 is not begun. */
 static int a=-1,b;
 /** How often it is played: 0 = until it is told to stop. Then the film goes on by itself. */
 static int times(Context c){return c.getSharedPreferences("local",0).getInt("times",0);}
 static void times(Context c,int n){c.getSharedPreferences("local",0).edit().putInt("times",n).apply();done=0;tell();}
 private static int done;private static boolean inside;
 private static boolean more(){int n=times(app);inside=false;return n==0||++done<n;}
 static void part(int from,int to){a=from;b=to;done=0;inside=false;main.removeCallbacks(again);if(to>0){if(at()<from||at()>=to)go(from);main.post(again);}tell();}
 private static final Runnable again=new Runnable(){public void run(){if(b<=0)return;if(playing()&&run==0&&!seeking){if(at()<b)inside=true;else if(!inside||more())go(a);else{part(-1,0);return;}}main.postDelayed(this,40);}};
 static Context app(){return app;}
 private static void bad(){boolean early=now!=null&&Early.is(now.uri);why=early?"لا يُعرض هذا الفيديو قبل اكتماله. ابقَ هنا، فيبدأ حين يكتمل.":"لا يستطيع مشغّل الجوال فتح هذا الملف.";if(early){Early.last=Math.max(at(),Early.last);if(Early.now!=null)Early.now.close();}ready=false;wants=false;if(mp!=null)mp.release();mp=null;tell();}
 static boolean playing(){return ready&&wants;}
 static int at(){try{return run!=0?(int)place:aim>=0?aim:ready?mp.getCurrentPosition():0;}catch(IllegalStateException e){return 0;}}
 static int length(){try{return ready?Math.max(0,mp.getDuration()):now==null?0:(int)now.length*1000;}catch(IllegalStateException e){return 0;}}
 static void toggle(){if(playing())pause();else play();}
 static void play(){
  wants=true;if(!ready){if(mp==null&&now!=null&&why.isEmpty())open(app,now);tell();return;}
  AudioManager am=app.getSystemService(AudioManager.class);
  if(focus==null)focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
   .setOnAudioFocusChangeListener(f->{
    if(f==AudioManager.AUDIOFOCUS_LOSS||f==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT){boolean was=playing();pause();lost=was&&f==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT;}
    else if(f==AudioManager.AUDIOFOCUS_GAIN&&lost){lost=false;play();}
   },main).build();
  if(am.requestAudioFocus(focus)==AudioManager.AUDIOFOCUS_REQUEST_FAILED){wants=false;tell();return;}
  try{
   if(length()>0&&at()>length()-800)go(0);
   mp.start();rate();
  }catch(IllegalStateException e){bad();return;}
  session();state();main.removeCallbacks(beat);main.postDelayed(beat,5000);
  if(self==null)try{starting=true;app.startForegroundService(new Intent(app,Play.class));}catch(RuntimeException e){starting=false;}
  tell();
 }
 static void pause(){
  wants=false;lost=false;if(ready)try{mp.pause();}catch(IllegalStateException ignored){}
  keep(false);state();tell();
 }
 private static void rate(){try{if(mp.isPlaying())mp.setPlaybackParams(mp.getPlaybackParams().setSpeed(speed));}catch(RuntimeException ignored){}}
 static void speed(float f,boolean stay){speed=f;if(stay)app.getSharedPreferences("local",0).edit().putFloat("rate",f).apply();if(playing())rate();state();tell();}
 /** While a finger holds: forward up to 4 it simply plays faster; faster than that, backwards, or in a paused film the pictures are run
  through in silence. 0 = the finger is up. */
 private static float run;private static double place;private static long last;
 static void rush(float r){
  boolean was=run!=0,now=ready&&r!=0&&(r<0||r>4||!wants);if(!ready)return;
  if(now){if(!was){place=at();try{mp.pause();}catch(IllegalStateException ignored){}}run=r;last=SystemClock.uptimeMillis();main.removeCallbacks(roll);main.post(roll);return;}
  main.removeCallbacks(roll);run=0;if(!was)return;
  go((int)place);if(wants)try{mp.start();rate();}catch(IllegalStateException e){bad();}
  tell();
 }
 private static final Runnable roll=new Runnable(){public void run(){
  if(run==0||!ready)return;long t=SystemClock.uptimeMillis();place=Math.max(b>0?a:0,Math.min(b>0?b:Math.max(0,length()-300),place+(t-last)*run));last=t;
  if(!seeking||aim!=(int)place)go((int)place);main.postDelayed(this,40);
 }};
 static boolean rushing(){return run!=0;}
 /** Exact, and never two at once: while one runs only the last wish is kept, so dragging stays smooth. */
 static void go(int ms){
  if(!ready)return;ms=Math.max(0,Math.min(Early.now!=null?Early.limit(length()):length(),ms));
  if(seeking){aim=ms;return;}
  try{seeking=true;mp.seekTo(ms,Math.abs(run)>4?run<0?MediaPlayer.SEEK_PREVIOUS_SYNC:MediaPlayer.SEEK_CLOSEST_SYNC:MediaPlayer.SEEK_CLOSEST);}catch(IllegalStateException e){seeking=false;}
  main.removeCallbacks(stuck);main.postDelayed(stuck,2500);
 }
 private static final Runnable stuck=()->{seeking=false;aim=-1;};
 static void step(int ms){go(at()+ms);tell();}
 static void show(Surface s){surface=s;if(mp!=null&&now!=null&&!now.sound())try{mp.setSurface(s);}catch(RuntimeException ignored){}}
 /** Lets go of the file alone; the service and the phone's controls stay for the one that follows. */
 private static void drop(){
  if(mp!=null)keep(false);Early.end();quiet();if(mp!=null)mp.release();
  run=0;main.removeCallbacks(roll);mp=null;now=null;next=null;ready=wants=seeking=false;aim=-1;why="";a=-1;b=0;main.removeCallbacks(beat);main.removeCallbacks(on);main.removeCallbacks(again);
 }
 /** Forgets it: the page of a video was left, or the small bar was closed. */
 static void close(){
  drop();sleep(0);boost=100;
  if(app!=null){if(focus!=null)app.getSystemService(AudioManager.class).abandonAudioFocusRequest(focus);if(!starting)app.stopService(new Intent(app,Play.class));app.getSystemService(NotificationManager.class).cancel(2);}
  if(session!=null){session.release();session=null;}
  tell();
 }
 // ---- where it was left
 private static final Runnable beat=new Runnable(){public void run(){if(playing()){keep(false);main.postDelayed(this,5000);}}};
 private static JSONObject places(Context c){try{return new JSONObject(c.getSharedPreferences("local",0).getString("places","{}"));}catch(JSONException e){return new JSONObject();}}
 private static void keep(boolean end){
  if(now==null||app==null||!end&&!ready||Early.is(now.uri))return;int all=length(),at=end?all:at();if(all<=0||at<3000)return;
  JSONObject o=places(app);String key=now.uri.toString();
  try{
   if(!o.has(key)&&o.length()>=300){Iterator<String> i=o.keys();if(i.hasNext()){i.next();i.remove();}}
   JSONArray was=o.optJSONArray(key);boolean done=at>=all*.95f||was!=null&&finished(was);
   o.remove(key);o.put(key,new JSONArray().put(at).put(all).put(System.currentTimeMillis()).put(done?1:0));
  }catch(JSONException ignored){}
  app.getSharedPreferences("local",0).edit().putString("places",o.toString()).apply();
 }
 static int place(Context c,String uri){JSONArray a=places(c).optJSONArray(uri);return a==null?0:a.optInt(0);}
 private static boolean finished(JSONArray a){return a.optInt(3)==1||a.optInt(1)>0&&a.optInt(0)>=a.optInt(1)*.95f;}
 /** Of each file: where it was left, its length, when it was opened last (0 = before 5.3), and 1 when it was once seen to its end. */
 static Map<String,long[]> seen(Context c){
  Map<String,long[]> m=new HashMap<>();JSONObject o=places(c);
  for(Iterator<String> i=o.keys();i.hasNext();){String k=i.next();JSONArray a=o.optJSONArray(k);if(a!=null&&a.optInt(1)>0)m.put(k,new long[]{a.optInt(0),a.optInt(1),a.optLong(2),finished(a)?1:0});}
  return m;
 }
 // ---- the sleep timer: minutes, -1 = at the end of this one, 0 = none
 static int sleep;static long wakes;private static int faint;
 static final int[] NIGHTS={0,15,30,60,-1};
 /** The last seconds grow quieter, so that the end wakes nobody. */
 private static final Runnable night=new Runnable(){public void run(){
  if(playing()&&faint<20){faint++;loud(1-faint/20f);main.postDelayed(this,400);return;}
  sleep=0;pause();faint=0;loud(1);tell();
 }};
 private static void loud(float f){if(mp!=null)try{mp.setVolume(f,f);}catch(IllegalStateException ignored){}}
 static void sleep(int minutes){sleep=minutes;main.removeCallbacks(night);if(faint>0){faint=0;loud(1);}if(minutes>0){wakes=SystemClock.elapsedRealtime()+minutes*60000L;main.postDelayed(night,minutes*60000L-8000);}}
 /** What is left of it, in words; "" when it is not set. */
 static String nap(){return sleep==0?"":sleep<0?"بعد نهاية المقطع":"بعد "+Math.max(1,(wakes-SystemClock.elapsedRealtime()+59999)/60000)+" د";}
 // ---- the phone's own controls
 private static void session(){
  if(session==null){
  session=new MediaSession(app,"sahab");session.setActive(true);
  session.setCallback(new MediaSession.Callback(){
   public void onPlay(){play();}public void onPause(){pause();}public void onStop(){close();}
   public void onSeekTo(long p){go((int)p);tell();}public void onFastForward(){step(10000);}public void onRewind(){step(-10000);}
   public void onSkipToNext(){step(10000);}public void onSkipToPrevious(){step(-10000);}
  },main);}
  session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,now.said()).putString(MediaMetadata.METADATA_KEY_ARTIST,"سحاب").putLong(MediaMetadata.METADATA_KEY_DURATION,length()).build());
 }
 private static Play self;
 private static void state(){
  if(session!=null)session.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_SEEK_TO|PlaybackState.ACTION_FAST_FORWARD|PlaybackState.ACTION_REWIND|PlaybackState.ACTION_STOP)
   .setState(playing()?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,at(),speed).build());
  if(self!=null&&now!=null)self.card();
 }
 private final BroadcastReceiver noisy=new BroadcastReceiver(){public void onReceive(Context c,Intent i){pause();}};
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){
  super.onCreate();self=this;
  NotificationChannel ch=new NotificationChannel("play","التشغيل",NotificationManager.IMPORTANCE_LOW);ch.setShowBadge(false);getSystemService(NotificationManager.class).createNotificationChannel(ch);
  registerReceiver(noisy,new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
 }
 public void onDestroy(){self=null;unregisterReceiver(noisy);super.onDestroy();}
 private Notification.Action act(int icon,String name,String what){
  return new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,icon),name,PendingIntent.getService(this,what.hashCode(),new Intent(this,Play.class).setAction(what),PendingIntent.FLAG_IMMUTABLE)).build();
 }
 private Notification note(){
  Notification.Builder b=new Notification.Builder(this,"play").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(now==null?"سحاب":now.said()).setContentText("سحاب").setColor(0xffff622c).setShowWhen(false).setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(playing())
   .addAction(act(android.R.drawable.ic_media_rew,"رجوع 10 ثوانٍ","back"))
   .addAction(act(playing()?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing()?"إيقاف":"تشغيل","toggle"))
   .addAction(act(android.R.drawable.ic_media_ff,"تقديم 10 ثوانٍ","ahead"));
  if(now!=null)b.setContentIntent(PendingIntent.getActivity(this,20,Main.show(this,now.uri,now.name,now.type,now.url,now.item,now.length).putExtra("secret",now.secret),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
  Notification.MediaStyle style=new Notification.MediaStyle().setShowActionsInCompactView(0,1,2);if(session!=null)style.setMediaSession(session.getSessionToken());
  return b.setStyle(style).build();
 }
 private void card(){
  if(playing())try{startForeground(2,note(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);}catch(IllegalStateException e){getSystemService(NotificationManager.class).notify(2,note());} // called back from behind other apps
  else{stopForeground(STOP_FOREGROUND_DETACH);getSystemService(NotificationManager.class).notify(2,note());}
 }
 public int onStartCommand(Intent i,int flags,int id){
  starting=false;String a=i==null?null:i.getAction();
  startForeground(2,note(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
  if(now==null){stopForeground(true);stopSelf();return START_NOT_STICKY;}
  if("back".equals(a))step(-10000);else if("ahead".equals(a))step(10000);else if("toggle".equals(a))toggle();
  if(!playing())card();
  return START_NOT_STICKY;
 }
 public void onTaskRemoved(Intent i){if(!playing())close();}
}
