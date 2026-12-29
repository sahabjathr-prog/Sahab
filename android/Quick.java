package app.sahab.video;
import android.app.PendingIntent;
import android.content.*;
import android.os.Build;
import android.service.quicksettings.*;

/** Sahab's own button among the phone's quick settings: what was copied is downloaded, over the app it was copied from. */
public class Quick extends TileService{
 public void onStartListening(){Tile t=getQsTile();if(t==null)return;t.setState(Tile.STATE_INACTIVE);t.setLabel("سحاب");if(Build.VERSION.SDK_INT>=29)t.setSubtitle("حمّل المنسوخ");t.updateTile();}
 @SuppressWarnings("deprecation") public void onClick(){if(isLocked())unlockAndRun(this::go);else go();}
 private void go(){
  Intent i=new Intent(this,Ask.class).setAction("paste").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
  if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,9,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));else startActivityAndCollapse(i);
 }
 static boolean can(){return Build.VERSION.SDK_INT>=33;}
 static void offer(android.app.Activity a,Runnable there){
  a.getSystemService(android.app.StatusBarManager.class).requestAddTileService(new ComponentName(a,Quick.class),"سحاب",android.graphics.drawable.Icon.createWithResource(a,a.getResources().getIdentifier("tile","drawable",a.getPackageName())),a.getMainExecutor(),r->{if(r==1||r==2)there.run();});
 }
}
