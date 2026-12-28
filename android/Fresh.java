package app.sahab.video;
import android.app.*;
import android.app.job.*;
import android.content.*;
import java.io.*;
import org.json.*;

/** Once a day, with the app closed: is there a newer Sahab? One notification for each version, never the same one twice. Android chooses
 the time, and keeps nothing of Sahab awake in between. */
public class Fresh extends JobService{
 static final String NEW="new";static final int ID=6;
 /** Follows the switch in the settings; called whenever the app is opened. */
 static void plan(Context c){
  JobScheduler s=c.getSystemService(JobScheduler.class);if(s==null)return;
  if(c.getSharedPreferences("local",0).getInt("tell",1)==0&&Follow.all(c).isEmpty()){s.cancel(ID);return;}
  if(s.getPendingJob(ID)==null)s.schedule(new JobInfo.Builder(ID,new ComponentName(c,Fresh.class)).setPeriodic(86400000L).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
 }
 /** Reads what the studio published last, and remembers it. */
 static JSONObject look(Context c)throws Exception{
  JSONObject j=Engine.mine(new JSONObject(new String(Engine.fetch(Engine.VERSION,"sahab.json",65536,new int[1]),"UTF-8")),Engine.wide());if(j==null)throw new FileNotFoundException();
  if(j.getLong("versionCode")<1||!j.getString("url").startsWith("https://")||!j.getString("sha256").matches("[a-fA-F0-9]{64}")||!j.getString("versionName").matches("[0-9.]{1,20}"))throw new IOException();
  c.getSharedPreferences("local",0).edit().putLong("checked",System.currentTimeMillis()).putString("update",j.toString()).commit();return j;
 }
 static void tell(Context c,JSONObject j)throws Exception{
  SharedPreferences p=c.getSharedPreferences("local",0);long v=j.getLong("versionCode");
  if(v<=c.getPackageManager().getPackageInfo(c.getPackageName(),0).getLongVersionCode()||v<=p.getLong("told",0)||Work.visible||Work.update()!=null||p.getInt("tell",1)==0)return;
  NotificationManager nm=c.getSystemService(NotificationManager.class);if(!nm.areNotificationsEnabled())return;
  nm.createNotificationChannel(new NotificationChannel(NEW,"تحديثات سحاب",NotificationManager.IMPORTANCE_DEFAULT));String text=j.optString("notes");
  nm.notify(NEW,ID,new Notification.Builder(c,NEW).setContentTitle("يتوفر سحاب "+j.getString("versionName")).setContentText(text.isEmpty()?"المس لتحديثه":text).setStyle(new Notification.BigTextStyle().bigText(text.isEmpty()?"المس لتحديثه":text))
   .setColor(0xffff622c).setSmallIcon(android.R.drawable.stat_sys_download_done).setAutoCancel(true)
   .setContentIntent(PendingIntent.getActivity(c,ID,new Intent(c,Main.class).setAction("new").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)).build());
  p.edit().putLong("told",v).commit();
 }
 private volatile boolean stop;
 public boolean onStartJob(JobParameters a){
  stop=false;
  new Thread(()->{
   Work.load(this);
   if(getSharedPreferences("local",0).getInt("tell",1)!=0)try{tell(this,look(this));}catch(Exception ignored){} // tomorrow again
   try{Follow.tell(this,Follow.look(this,false,()->stop));quietly();}catch(RuntimeException ignored){}
   if(!stop)jobFinished(a,false);
  }).start();return true;
 }
 public boolean onStopJob(JobParameters a){stop=true;return false;}
 /** What was put into the list by itself is saved while this job lives (Android gives it ten minutes); the rest waits for the next time. */
 void quietly(){
  if(stop||Work.visible||Work.running||!Work.link()||!Follow.wifi(this))return;boolean any=false;for(Work.Job j:Work.jobs)any|=j.quiet&&j.state==Work.WAIT;if(!any)return;
  ServiceConnection w=new ServiceConnection(){public void onServiceConnected(ComponentName n,android.os.IBinder b){}public void onServiceDisconnected(ComponentName n){}};
  if(!bindService(new Intent(this,Work.class),w,Context.BIND_AUTO_CREATE))return;
  long till=android.os.SystemClock.elapsedRealtime()+8*60000L;android.os.SystemClock.sleep(3000);
  while(!stop&&Work.running&&android.os.SystemClock.elapsedRealtime()<till)android.os.SystemClock.sleep(1000);
  unbindService(w);
 }
}
