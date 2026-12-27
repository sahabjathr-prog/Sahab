package app.sahab.video;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Apps that go from phone to phone: the ones installed here, put into one file, and an app that came put into the phone.
 This page is only what is seen while one is installed; Android itself asks for the yes. */
public class Apps extends Look{
 static final String APK="application/vnd.android.package-archive",DONE="app.sahab.video.INSTALLED";
 static boolean is(String name,String type){return APK.equals(type)||name.toLowerCase(Locale.ROOT).endsWith(".apks");}

 // ---- those of this phone
 /** What its owner put in, not what came with the phone: that would not go into another one. */
 static List<Near.Thing> all(Context c){
  PackageManager m=c.getPackageManager();List<Near.Thing> l=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(ResolveInfo r:m.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
   ApplicationInfo a=r.activityInfo.applicationInfo;if((a.flags&ApplicationInfo.FLAG_SYSTEM)!=0||a.sourceDir==null||!seen.add(a.packageName))continue;
   Near.Thing t=new Near.Thing();t.parts.add(new File(a.sourceDir));if(a.splitSourceDirs!=null)for(String s:a.splitSourceDirs)t.parts.add(new File(s));
   for(File f:t.parts)t.size+=f.length();if(t.size==0)continue;
   t.name=String.valueOf(m.getApplicationLabel(a));boolean one=t.parts.size()==1;t.type=one?APK:"application/octet-stream";if(!one)t.name=t.name.replaceAll("[\\\\/:*?\"<>|]"," ").trim()+".apks";
   t.uri=one?Uri.fromFile(t.parts.get(0)):Uri.parse("app:"+a.packageName);t.pack=a.packageName;l.add(t);
  }
  java.text.Collator k=java.text.Collator.getInstance(new Locale("ar"));l.sort((x,y)->k.compare(x.name,y.name));return l;
 }
 static File shelf(Context c){return new File(c.getCacheDir(),"send");}
 static void wipe(Context c){Engine.wipe(shelf(c));}
 /** An app that Play gave in several parts goes as one file. */
 static void join(Context c,Near.Thing t)throws IOException{
  if(t.parts.size()<2||"file".equals(t.uri.getScheme())&&new File(t.uri.getPath()).length()==t.size)return;
  long n=0;for(File f:t.parts)n+=f.length();File dir=shelf(c);dir.mkdirs();if(dir.getUsableSpace()<n+(100L<<20))throw new IOException("ENOSPC");
  File out=new File(dir,t.pack+".apks");
  try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(out),1<<18))){
   z.setLevel(0);byte[] b=new byte[1<<18]; // they are packed already
   for(File f:t.parts){z.putNextEntry(new ZipEntry(f.getName()));try(InputStream i=new FileInputStream(f)){int k;while((k=i.read(b))>0)z.write(b,0,k);}z.closeEntry();}
  }
  t.uri=Uri.fromFile(out);t.size=out.length();
 }

 // ---- one that came
 static Intent of(Context c,Uri uri,String name){return new Intent(c,Apps.class).setData(uri).putExtra("name",name);}
 Sheet sheet;boolean asked;
 static final String PAGE="https://github.com/sahabjathr-prog/Sahab/releases/latest";
 /** Whether the app has something this phone's Android can run; an app without any such part runs everywhere. */
 static boolean fits(Set<String> has,String[] can){if(has.isEmpty())return true;for(String a:can)if(has.contains(a))return true;return false;}
 /** The kinds of phone an app is made for. */
 static Set<String> kinds(ZipFile z){Set<String> l=new HashSet<>();for(Enumeration<? extends ZipEntry> e=z.entries();e.hasMoreElements();){String[] p=e.nextElement().getName().split("/");if(p.length>2&&p[0].equals("lib"))l.add(p[1]);}return l;}
 void unfit(boolean own){
  say(own?"هذه نسخة سحاب للجوالات الأحدث. لجوالك نسخة أخرى في صفحة التحميل باسم Sahab-32.":"نسخة هذا التطبيق لا تناسب جوالك.",own?"افتح الصفحة":"حسنًا",()->{if(own)try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(PAGE)));}catch(RuntimeException e){}finish();});
 }
 public void onCreate(Bundle b){super.onCreate(b);look();if(b!=null){finish();return;}begin();}
 void render(){}
 void say(String s,String yes,Runnable go){
  Sheet old=sheet;String n=getIntent().getStringExtra("name");sheet=new Sheet(n==null?"تثبيت تطبيق":n.replaceFirst("\\.apks$",""));TextView t=label(s,16,ink);t.setGravity(android.view.Gravity.CENTER);sheet.view(t);
  if(yes==null){ProgressBar p=new ProgressBar(this);p.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accent));sheet.view(p);}else{LinearLayout l=box(true);boolean[] stay={false};Sheet mine=sheet;add(l,button(yes,true,()->{stay[0]=true;mine.dismiss();go.run();}),1);sheet.view(l);sheet.setOnDismissListener(d->{if(!stay[0])finish();});}
  if(yes==null)sheet.setCancelable(false);sheet.show();if(old!=null){old.setOnDismissListener(null);old.dismiss();}
 }
 void begin(){
  if(!getPackageManager().canRequestPackageInstalls()){say("يطلب أندرويد إذنك مرة واحدة ليثبّت سحاب التطبيقات التي تصلك.","اسمح",()->{asked=true;try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}catch(RuntimeException e){finish();}});return;}
  say("يجهّز التطبيق…",null,null);Uri u=getIntent().getData();Context c=getApplicationContext();
  new Thread(()->{int id=-1;PackageInstaller in=c.getPackageManager().getPackageInstaller();
   try{
    id=in.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));int n;
    try(PackageInstaller.Session s=in.openSession(id)){
     try(InputStream i=c.getContentResolver().openInputStream(u)){n=write(i,(name,from)->{try(OutputStream o=s.openWrite(name,0,-1)){copy(from,o);s.fsync(o);}});}
     if(n==0)throw new IOException("empty");
     s.commit(PendingIntent.getActivity(c,40,new Intent(c,Apps.class).setAction(DONE).putExtra("name",getIntent().getStringExtra("name")),PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0)).getIntentSender());
    }
   }catch(Exception e){int k=id;if(k>=0)try{in.abandonSession(k);}catch(RuntimeException x){}boolean full=String.valueOf(e).contains("ENOSPC");runOnUiThread(()->{if(isDestroyed())return;if(e instanceof Unfit)unfit("سحاب".equals(getIntent().getStringExtra("name")));else say(full?"لا توجد مساحة كافية في الجوال.":"هذا الملف ليس تطبيقًا كاملًا.","حسنًا",this::finish);});}
  }).start();
 }
 static class Unfit extends IOException{}
 interface Part{void take(String name,InputStream from)throws IOException;}
 static void copy(InputStream i,OutputStream o)throws IOException{byte[] b=new byte[1<<18];int n;while((n=i.read(b))>0)o.write(b,0,n);}
 /** One app file as it is, or each part of one that came as a pack. Both are zips; only a pack has app files inside. */
 static int write(InputStream in,Part to)throws IOException{
  File f=File.createTempFile("app","");int n=0;
  try{
   try(OutputStream o=new FileOutputStream(f)){copy(in,o);}
   try(ZipFile z=new ZipFile(f)){
    if(z.getEntry("AndroidManifest.xml")!=null){if(!fits(kinds(z),Build.SUPPORTED_ABIS))throw new Unfit();try(InputStream i=new FileInputStream(f)){to.take("base.apk",i);}return 1;}
    for(Enumeration<? extends ZipEntry> e=z.entries();e.hasMoreElements();){ZipEntry x=e.nextElement();if(!x.getName().endsWith(".apk")||x.isDirectory())continue;try(InputStream i=z.getInputStream(x)){to.take("part"+n+++".apk",i);}}
   }
   return n;
  }finally{f.delete();}
 }
 protected void onResume(){super.onResume();if(asked){asked=false;if(getPackageManager().canRequestPackageInstalls())begin();else finish();}}
 protected void onNewIntent(Intent i){
  super.onNewIntent(i);if(!DONE.equals(i.getAction()))return;int s=i.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
  if(s==PackageInstaller.STATUS_PENDING_USER_ACTION){Intent ask=i.getParcelableExtra(Intent.EXTRA_INTENT);try{startActivity(ask);}catch(RuntimeException e){finish();}return;}
  if(s==PackageInstaller.STATUS_FAILURE_ABORTED){finish();return;}
  if(s==PackageInstaller.STATUS_SUCCESS){Intent go=getPackageManager().getLaunchIntentForPackage(String.valueOf(i.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)));say("ثُبّت التطبيق.",go==null?"تم":"افتحه",()->{if(go!=null)startActivity(go);finish();});return;}
  if(s==PackageInstaller.STATUS_FAILURE_INCOMPATIBLE){unfit(getPackageName().equals(i.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)));return;}
  say(s==PackageInstaller.STATUS_FAILURE_CONFLICT?"عندك هذا التطبيق من مصدر آخر. احذفه أولًا إن أردت هذه النسخة.":s==PackageInstaller.STATUS_FAILURE_STORAGE?"لا توجد مساحة كافية في الجوال.":"لم يقبل الجوال هذا التطبيق.","حسنًا",this::finish);
 }
}
