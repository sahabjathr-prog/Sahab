package app.sahab.video;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;

/** What is wanted of a shared link: one touch, over the app it came from. */
public class Ask extends Look{
 public void onCreate(Bundle b){
  super.onCreate(b);look();render();
 }
 /** Notifications are asked for once, after the first choice. */
 boolean first;
 public void onRequestPermissionsResult(int q,String[] p,int[] r){super.onRequestPermissionsResult(q,p,r);finish();}
 void render(){
  String link=String.valueOf(getIntent().getStringExtra("link"));Sheet s=new Sheet("ماذا تريد من الرابط؟");LinearLayout l=box(true);
  int[] icon={PLAY,NOTE,TEXT,PAGE};String[] name={"فيديو","صوت","نص","ملفات"};
  for(int i=0;i<4;i++){
   int k=i;TextView t=label(name[i],16,i==0?0xffffffff:ink);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setBackground(metal(i==0));t.setElevation(dp(3));t.setCompoundDrawables(null,symbol(icon[i],28,i==0?0xffffffff:ink),null,null);t.setCompoundDrawablePadding(dp(8));t.setPadding(dp(2),dp(18),dp(2),dp(12));t.setMinHeight(dp(96));t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(11,16,1,2);
   t.setOnClickListener(v->{Share.go(this,link,k==0?Main.video(prefs):Main.kinds[k]);first=Build.VERSION.SDK_INT>=33&&!prefs.getBoolean("asked",false)&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0;s.dismiss();});add(l,t,1);
  }
  s.view(l);s.setOnDismissListener(d->{if(!first){finish();return;}prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);});s.show();
 }
}
