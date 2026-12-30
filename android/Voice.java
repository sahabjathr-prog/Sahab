package app.sahab.video;
import android.content.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.json.*;

/** Writes what is said in a saved file, on the phone itself: FFmpeg gives the sound to `libwrite.so` (voice/, TinyASR), which gives the words with their times.
 What it needs for Arabic is fetched once. What is written stays in the job's folder at every step, so it goes on after a stop. */
final class Voice{
 static final String PACK="voice-ar-1.zip",SHA="fcabaeebd199bd09681b2367e76d0fa6c08172392161787a24f25b5000c93fd6";static final long SIZE=33236744;
 static final String[] FROM={Engine.HOMES[0]+"download/voice/"};
 static final String MODEL="ar.tzf",EAR="silero_vad.onnx";
 static File home(Context c){return new File(c.getFilesDir(),"voice/ar-1");}
 static boolean has(Context c){return home(c).isDirectory();}
 /** A recitation is not written: a wrong letter in the Quran is not a small mistake. A lesson about it is. */
 static boolean recited(String name){
  String s=" "+Words.fold(name==null?"":name,null)+" ";
  return s.matches(".*[^\\p{L}](ال)?(سوره|سور|تلاوه|تلاوات|قران|مصحف|ترتيل|مرتل|رقيه|قاري|surah|sura|quran|qur'an|recitation)[^\\p{L}].*")&&!s.matches(".*(تفسير|شرح|درس|دروس|محاضر|خطبه|تدبر|اسباب|قصه|قصص|تعليم|احكام|لماذا|كيف|برنامج|lesson|tafsir).*");
 }
 /** How long it takes on this phone, from what it did before: seconds. */
 static int needs(Context c,long seconds){return (int)Math.ceil(seconds/Math.max(.5f,c.getSharedPreferences("local",0).getFloat("voice",6)));}
 static String about(int s){
  if(s<50)return "أقل من دقيقة";int m=Math.max(1,Math.round(s/60f));
  return "نحو "+(m==1?"دقيقة":m==2?"دقيقتين":m<11?m+" دقائق":m<60?m+" دقيقة":m<90?"ساعة":m<150?"ساعتين":Math.round(m/60f)+" ساعات");
 }
 /** Fetches what it writes with, checks it and puts it in place as a whole. */
 static void fetch(Context c,Work.Job j,File dir)throws Exception{
  File zip=new File(dir,PACK),to=home(c),made=new File(to.getPath()+".new");j.say("يتصل…");
  for(int i=0;;i++)try{Engine.receive(Engine.open(FROM[i]+PACK,zip.length(),null),zip,j);break;}
  catch(Engine.Fail e){if(i+1==FROM.length)throw new Engine.Fail("pack");}
  j.say("يجهّز ملف العربية…");
  java.security.MessageDigest d=java.security.MessageDigest.getInstance("SHA-256");
  try(InputStream in=new FileInputStream(zip)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}
  StringBuilder hex=new StringBuilder();for(byte b:d.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
  if(!hex.toString().equals(SHA)){zip.delete();throw new Engine.Fail("pack");}
  Engine.wipe(made);made.mkdirs();
  try(ZipFile z=new ZipFile(zip)){for(String n:new String[]{MODEL,EAR})try(InputStream in=new GZIPInputStream(z.getInputStream(z.getEntry(n+".gz")),65536);OutputStream o=new FileOutputStream(new File(made,n))){byte[] b=new byte[65536];int k;while((k=in.read(b))>0)o.write(b,0,k);}}
  if(!made.renameTo(to))throw new IOException();zip.delete();j.percent=0;
 }
 static void run(Context c,Work.Job j,File dir)throws Exception{
  dir.mkdirs();if(!has(c))fetch(c,j,dir);if(j.cancelled)throw new Engine.Cancelled();
  run(c,j,dir,Engine.runtime(c,j),c.getApplicationInfo().nativeLibraryDir,home(c));
 }
 static void run(Context c,Work.Job j,File dir,File home,String bin,File with)throws Exception{
  j.say("يفتح الملف…");String in=Edit.path(c,j,dir);File kept=new File(dir,"said.tsv"),err=new File(dir,"ffmpeg.txt");
  List<String[]> all=new ArrayList<>();double at=before(kept,all),from=at;long began=android.os.SystemClock.elapsedRealtime();show(j,all);
  ProcessBuilder f=new ProcessBuilder(bin+"/libffmpeg.so","-hide_banner","-nostdin","-loglevel","error","-ss",String.format(Locale.ROOT,"%.2f",at),"-i",in,"-map","0:a:0","-ac","1","-ar","16000","-f","s16le","pipe:1");
  f.environment().put("LD_LIBRARY_PATH",home+"/ffmpeg/usr/lib:"+home+"/python/usr/lib:"+bin);f.environment().put("TMPDIR",dir.getPath());f.redirectError(err);
  ProcessBuilder w=new ProcessBuilder(bin+"/libwrite.so",with+"/"+MODEL,with+"/"+EAR,"ar");w.redirectError(new File(dir,"write.txt"));
  java.lang.Process sound,p;synchronized(j){if(j.cancelled)throw new Engine.Cancelled();sound=f.start();try{p=j.process=w.start();}catch(IOException e){sound.destroyForcibly();throw e;}}
  new Thread(()->{try(InputStream i=sound.getInputStream();OutputStream o=p.getOutputStream()){byte[] b=new byte[65536];int n;while((n=i.read(b))>0)o.write(b,0,n);}catch(IOException ignored){}},"sound").start();
  int code;
  try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"));Writer o=new OutputStreamWriter(new FileOutputStream(kept,true),"UTF-8")){
   String l;StringBuilder piece=new StringBuilder();List<String[]> now=new ArrayList<>();j.say("يسمع…");
   while((l=r.readLine())!=null){
    if(j.cancelled)throw new Engine.Cancelled();
    if(l.startsWith("@ ")){
     at=from+Double.parseDouble(l.substring(2));o.write(piece+"@ "+at+"\n");o.flush();piece.setLength(0);
     if(!now.isEmpty()){all.addAll(now);now.clear();show(j,all);}
     double spent=(android.os.SystemClock.elapsedRealtime()-began)/1000.0,pace=(at-from)/Math.max(.1,spent);
     if(at-from>30&&spent>2)c.getSharedPreferences("local",0).edit().putFloat("voice",(float)pace).apply();
     if(j.length>0){j.percent=(int)Math.min(99,at*100/j.length);j.say("كتب "+Look.time((long)at)+" من "+Look.time(j.length)+(at-from>10?"  ·  بقي "+about((int)Math.max(0,(j.length-at)/pace)):""));}else j.say("كتب "+Look.time((long)at));
     if(Work.link()||Work.fresher())throw new Engine.Aside(); // a link is not kept waiting; it goes on from here after it
    }else if(!l.startsWith("#")&&!l.startsWith("!")){
     String[] x=l.split("\t",4);if(x.length<4)continue;
     x[0]=ms(x[0],from);x[1]=ms(x[1],from);now.add(x);piece.append(String.join("\t",x)).append('\n');
    }
   }
   all.addAll(now);code=p.waitFor();
  }finally{synchronized(j){j.process=null;}p.destroy();sound.destroy();}
  if(j.cancelled)throw new Engine.Cancelled();
  if(code!=0)throw new Engine.Fail("voice");
  if(sound.waitFor()!=0&&all.isEmpty())throw new Engine.Fail(new String(java.nio.file.Files.readAllBytes(err.toPath()),"UTF-8").contains("matches no streams")?"mute":"voice");
  JSONArray lines=lines(all);if(lines.length()==0)throw new Engine.Fail("silent");
  File out=new File(dir,"words.json");java.nio.file.Files.write(out.toPath(),new JSONObject().put("title",j.title).put("lang","ar").put("auto",true).put("made",true).put("lines",lines).toString().getBytes("UTF-8"));
  Words.put(c,j.key,j.item,out);
 }
 private static String ms(String s,double from){return String.valueOf(Math.round((Double.parseDouble(s)+from)*1000));}
 private static void show(Work.Job j,List<String[]> all)throws JSONException{if(!all.isEmpty())j.live=Words.of(new JSONObject().put("lines",lines(all)));}
 /** What was written before a stop, up to the last whole piece; where it goes on, in seconds. */
 static double before(File f,List<String[]> all)throws IOException{
  if(!f.exists())return 0;double at=0;List<String[]> now=new ArrayList<>();StringBuilder good=new StringBuilder(),piece=new StringBuilder();
  for(String l:java.nio.file.Files.readAllLines(f.toPath())){
   piece.append(l).append('\n');
   if(l.startsWith("@ ")){try{at=Double.parseDouble(l.substring(2));}catch(NumberFormatException e){break;}all.addAll(now);now.clear();good.append(piece);piece.setLength(0);}
   else{String[] x=l.split("\t",4);if(x.length==4)now.add(x);}
  }
  java.nio.file.Files.write(f.toPath(),good.toString().getBytes("UTF-8"));return at;
 }
 /** Words made into lines that can be read over a film: a line ends with its sentence, at a silence, or before it grows long. */
 static JSONArray lines(List<String[]> all)throws JSONException{
  JSONArray out=new JSONArray();StringBuilder b=new StringBuilder();int from=0,to=0;
  for(int i=0;i<all.size();i++){
   String[] w=all.get(i);int a=Integer.parseInt(w[0]),z=Math.max(a+60,Integer.parseInt(w[1]));
   if(b.length()==0)from=a;else if(!w[2].equals("1"))b.append(' ');
   b.append(w[3].replaceAll("(\\p{L})\\1{3,}","$1$1$1"));to=z; // a cry drawn out: three letters say it
   int n=b.length(),next=i+1<all.size()?Integer.parseInt(all.get(i+1)[0]):Integer.MAX_VALUE;char c=b.charAt(n-1);
   boolean stop=".؟?!…".indexOf(c)>=0,rest="،,؛:".indexOf(c)>=0;String then=i+1<all.size()?all.get(i+1)[3]:"";
   boolean last=!then.isEmpty()&&".؟?!…،".indexOf(then.charAt(then.length()-1))>=0&&n+then.length()<64&&next-z<400; // the end of a sentence is not left alone on a line
   if(next-z>900||stop&&(n>12||next-z>350)||rest&&n>30||(n>48||z-from>7000)&&!last){out.put(new JSONArray().put(from).put(Math.max(from+300,Math.min(next==Integer.MAX_VALUE?z+400:Math.max(z,next-40),z+400))).put(b.toString()));b.setLength(0);}
  }
  if(b.length()>0)out.put(new JSONArray().put(from).put(to+400).put(b.toString()));
  return out;
 }
}
