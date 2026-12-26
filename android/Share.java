package app.sahab.video;
import android.app.Activity;
import android.content.*;
import android.os.*;
import android.widget.Toast;

/** «مشاركة ← سحاب» in any app: the download starts at once and the person stays where they are. */
public class Share extends Activity {
 public void onCreate(Bundle b){
  super.onCreate(b);
  SharedPreferences p=getSharedPreferences("local",0);
  java.util.List<String> all=Engine.links(getIntent().getStringExtra(Intent.EXTRA_TEXT));String link=all.isEmpty()?null:String.join(" ",all);
  boolean first=Build.VERSION.SDK_INT>=33&&!p.getBoolean("asked",false)&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0;
  if(link==null)Toast.makeText(this,"لم أجد رابطًا فيما شاركته.",Toast.LENGTH_LONG).show();
  else if(first||p.getInt("now",1)==0)
   // the first time the app opens to ask for notifications; later only if «التحميل فور المشاركة» is off
   startActivity(new Intent(this,Main.class).setAction(p.getInt("now",1)==0?"fill":"add").putExtra("link",link).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP));
  else{
   boolean busy=Work.running;
   boolean one=false;for(String l:all)one|=Work.add(this,l,Main.quality(p));
   Toast.makeText(this,!one?"هذا الرابط في قائمة التحميل.":busy?"أُضيف إلى قائمة التحميل.":Main.quality(p).equals("text")?"يبحث سحاب عن النص.":Main.quality(p).equals("audio")?"بدأ تحميل الصوت في سحاب.":"بدأ التحميل في سحاب.",Toast.LENGTH_SHORT).show();
  }
  finish();
 }
}
