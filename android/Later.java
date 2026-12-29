package app.sahab.video;
import android.app.job.*;
import android.content.*;
import android.os.*;

/** Begins what was put off, with the app closed: Android wakes this when the Wi-Fi is there, or in the night, and gives it about ten
 minutes; what is not finished by then goes on from its place the next time. */
public class Later extends JobService{
 static final int WIFI=9,NIGHT=10;
 static void plan(Context c){
  JobScheduler s=c.getSystemService(JobScheduler.class);if(s==null)return;long at=0;boolean wifi=false;
  for(Work.Job j:Work.jobs)if(j.state==Work.WAIT){if(j.when.equals("wifi"))wifi=true;else if(j.when.equals("night")&&(at==0||j.at<at))at=j.at;}
  ComponentName me=new ComponentName(c,Later.class);
  if(!wifi)s.cancel(WIFI);else if(s.getPendingJob(WIFI)==null)s.schedule(new JobInfo.Builder(WIFI,me).setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).setBackoffCriteria(30000,JobInfo.BACKOFF_POLICY_LINEAR).setPersisted(true).build());
  long left=Math.max(0,at-System.currentTimeMillis());
  if(at==0)s.cancel(NIGHT);else s.schedule(new JobInfo.Builder(NIGHT,me).setMinimumLatency(left).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setBackoffCriteria(30000,JobInfo.BACKOFF_POLICY_LINEAR).setPersisted(true).build());
 }
 private static boolean left(){for(Work.Job j:Work.jobs)if(j.state==Work.WAIT&&!j.when.isEmpty())return true;return false;}
 private volatile boolean stop;
 public boolean onStartJob(JobParameters a){
  stop=false;Work.load(this);
  if(Work.visible){Work.go(this);jobFinished(a,left());return true;}
  new Thread(()->{try{go();}catch(RuntimeException ignored){}if(!stop)jobFinished(a,left());}).start();return true;
 }
 public boolean onStopJob(JobParameters a){stop=true;return left();}
 private void go(){
  if(Work.running||!Work.link())return;
  ServiceConnection w=new ServiceConnection(){public void onServiceConnected(ComponentName n,IBinder b){}public void onServiceDisconnected(ComponentName n){}};
  if(!bindService(new Intent(this,Work.class),w,Context.BIND_AUTO_CREATE))return;
  long till=SystemClock.elapsedRealtime()+9*60000L;SystemClock.sleep(3000);
  while(!stop&&Work.running&&SystemClock.elapsedRealtime()<till)SystemClock.sleep(1000);
  unbindService(w);
 }
}
