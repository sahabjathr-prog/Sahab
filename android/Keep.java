package app.sahab.video;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

/** «مشاركة ← سحاب» with a file, from Telegram or any other app: into the archive, or on to a phone near by. Only what the other app
 itself gives away comes here. While it is copied the window stays, for the other app lends the file only as long as it is open. */
public class Keep extends Look{
 List<Uri> given;Sheet sheet;boolean busy;volatile boolean stop;
 public void onCreate(Bundle b){
  super.onCreate(b);look();given=Send.given(getIntent());
  if(given.isEmpty()){Toast.makeText(this,"لم أجد ملفًا فيما شاركته.",Toast.LENGTH_LONG).show();finish();return;}
  sheet=new Sheet(given.size()==1?"ماذا تريد من الملف؟":"ماذا تريد؟  ·  "+Archive.files(given.size()));
  sheet.view(pair(new int[]{BOX,NEAR},new String[]{"احفظه في سحاب","جوال قريب"},new String[]{"في أرشيفك","فيه سحاب"},128,k->{if(k==0)keep();else send();}));
  sheet.setOnDismissListener(d->{if(!busy)finish();});sheet.show();
 }
 void render(){}
 void send(){try{startActivity(new Intent(getIntent()).setClass(this,Send.class).setComponent(new ComponentName(this,Send.class)).setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(RuntimeException e){}sheet.dismiss();}
 void keep(){
  busy=true;sheet.dismiss();sheet=new Sheet("يحفظ في الأرشيف");sheet.setCancelable(false);sheet.setCanceledOnTouchOutside(false);
  ProgressBar p=bar();LinearLayout hold=box(false);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,dp(8));q.setMargins(dp(6),dp(12),dp(6),dp(6));hold.addView(p,q);TextView t=label("يفتح الملف…",15,secondary());sheet.view(hold).view(t).buttons(null,null,"إلغاء",()->{stop=true;finish();});sheet.show();
  new Thread(()->{
   List<org.json.JSONObject> in=new ArrayList<>();List<Near.Thing> l=new ArrayList<>();String no="";
   try{
    long all=0,done=0;
    for(Uri u:given){Near.Thing x=null;try{x=Send.thing(this,u);}catch(IOException|RuntimeException e){}if(x!=null){l.add(x);all+=x.size;}}
    if(l.isEmpty())no="لم يعطِ التطبيق الآخر هذا الملف. احفظه منه أولًا ثم شاركه.";
    else if(new StatFs(Environment.getExternalStorageDirectory().getPath()).getAvailableBytes()<all+(50L<<20))no=Engine.why("space");
    else for(Near.Thing x:l){in.add(copy(x,all,done,(at,of)->runOnUiThread(()->{p.setProgress((int)(at*100/Math.max(1,of)));t.setText(Engine.mb(at)+" من "+Engine.mb(of));})));done+=x.size;}
    if(l.size()<given.size()&&no.isEmpty())no="حُفظ "+Archive.files(l.size())+"، وتعذّر فتح الباقي.";
   }catch(Exception e){no="تعذّر حفظه. أعد المحاولة.";drop(in);}
   for(Near.Thing x:l)if("file".equals(x.uri.getScheme()))new File(x.uri.getPath()).delete(); // what came as a stream
   if(stop)drop(in);for(int i=in.size()-1;i>=0;i--)Work.record(this,in.get(i)); // the first of them on top
   String said=no;runOnUiThread(()->{if(!stop&&!isDestroyed())done(in,said);});
  },"sahab-keep").start();
 }
 private void drop(List<org.json.JSONObject> in){for(org.json.JSONObject o:in)try{getContentResolver().delete(Uri.parse(o.optString("uri")),null,null);}catch(RuntimeException x){}in.clear();}
 interface Along{void at(long done,long all);}
 org.json.JSONObject copy(Near.Thing x,long all,long before,Along along)throws Exception{
  ContentResolver r=getContentResolver();Uri u=Near.room(this,x.name,x.type);
  try{
   long n=0,told=0;
   try(InputStream i=r.openInputStream(x.uri);OutputStream o=r.openOutputStream(u)){
    byte[] b=new byte[1<<18];int k;while((k=i.read(b))>0){if(stop)throw new IOException();o.write(b,0,k);n+=k;long now=SystemClock.elapsedRealtime();if(now-told>150){told=now;along.at(before+n,all);}}
   }
   if(n==0)throw new IOException();
   ContentValues v=new ContentValues();v.put("is_pending",0);r.update(u,v,null,null);
   if(x.length==0&&x.type.matches("(video|audio)/.*"))try(android.media.MediaMetadataRetriever m=new android.media.MediaMetadataRetriever()){m.setDataSource(this,u);x.length=Long.parseLong(m.extractMetadata(9))/1000;}catch(Exception e){}
   return new org.json.JSONObject().put("uri",u.toString()).put("name",x.name).put("url","").put("item",0).put("type",x.type).put("sound",x.type.startsWith("audio")).put("time",System.currentTimeMillis()).put("size",n).put("length",x.length);
  }catch(Exception e){try{r.delete(u,null,null);}catch(RuntimeException z){}throw e;}
 }
 void done(List<org.json.JSONObject> in,String no){
  sheet.dismiss();busy=false;boolean one=in.size()==1&&no.isEmpty();sheet=new Sheet(in.isEmpty()?"لم يُحفظ":"✓ حُفظ في الأرشيف");
  TextView t=label(!no.isEmpty()?no:one?in.get(0).optString("name"):Archive.files(in.size()),16,ink);t.setMaxLines(4);t.setEllipsize(android.text.TextUtils.TruncateAt.END);sheet.view(t);
  if(in.isEmpty())sheet.buttons(null,null,"حسنًا");
  else sheet.buttons(one?"افتحه":"افتح الأرشيف",()->{org.json.JSONObject o=in.get(0);try{startActivity(one?Archive.show(this,Uri.parse(o.optString("uri")),o.optString("name"),o.optString("type"),"",0,o.optLong("length")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK):new Intent(this,Main.class).setAction("page1").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));}catch(RuntimeException e){}},"تم");
  sheet.setOnDismissListener(d->finish());sheet.show();
 }
 protected void onDestroy(){stop=true;super.onDestroy();}
}
