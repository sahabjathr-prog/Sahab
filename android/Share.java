package app.sahab.video;
import android.app.Activity;
import android.content.*;
import android.os.*;
import android.widget.Toast;

/** «مشاركة ← سحاب» in any app: `Ask` asks what is wanted, or (as set) the download starts at once; the person stays where they are. */
public class Share extends Activity {
 public void onCreate(Bundle b){
  super.onCreate(b);
  SharedPreferences p=getSharedPreferences("local",0);
  java.util.List<String> all=Engine.links(getIntent().getStringExtra(Intent.EXTRA_TEXT));String link=all.isEmpty()?null:String.join(" ",all);
  boolean first=Build.VERSION.SDK_INT>=33&&!p.getBoolean("asked",false)&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0;
  if(link==null)Toast.makeText(this,"لم أجد رابطًا فيما شاركته.",Toast.LENGTH_LONG).show();
  else if(p.getInt("now",0)==0||all.size()==1&&Engine.gram(all.get(0))!=null&&!"tg".equals(Engine.gram(all.get(0)))||all.size()==1&&Work.have(this,all.get(0),Main.quality(p))!=null)startActivity(new Intent(this,Ask.class).putExtra("link",link).putExtra("have",p.getInt("now",0)==0?null:Main.quality(p)));
  else if(first) // the app opens once, to ask for notifications
   startActivity(new Intent(this,Main.class).setAction("add").putExtra("link",link).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP));
  else go(this,link,Main.quality(p));
  finish();
 }
 static void go(Context c,String link,String q){go(c,link,q,"");}
 static void go(Context c,String link,String q,String when){
  boolean busy=Work.running,one=false;for(String l:Engine.links(link))one|=Work.add(c,l,q,when);
  Toast.makeText(c,!one?"هذا الرابط في قائمة التحميل.":!when.isEmpty()?Look.later(when)+".":busy?"أُضيف إلى قائمة التحميل.":q.equals("text")?"يبحث سحاب عن النص.":q.equals("files")?"يبحث سحاب عن الملفات.":q.equals("audio")?"بدأ تحميل الصوت في سحاب.":"بدأ التحميل في سحاب.",Toast.LENGTH_SHORT).show();
 }
}
