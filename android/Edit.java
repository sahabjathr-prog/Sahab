package app.sahab.video;
import android.content.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.util.*;

/** Makes a new file out of a saved one: only a part of it, or a smaller one for sending. The saved one is never touched. */
final class Edit{
 /** What is known of the file, from FFmpeg's own words. */
 static final class Film{double seconds,rate;int w,h,kbps;String picture="",sound="";int side(){return Math.min(w,h);}}
 static Film read(String said){
  Film f=new Film();java.util.regex.Matcher m=java.util.regex.Pattern.compile("Duration: (\\d+):(\\d+):([\\d.]+)").matcher(said);
  if(m.find())f.seconds=Integer.parseInt(m.group(1))*3600+Integer.parseInt(m.group(2))*60+Double.parseDouble(m.group(3));
  m=java.util.regex.Pattern.compile("bitrate: (\\d+) kb/s").matcher(said);if(m.find())f.kbps=Integer.parseInt(m.group(1));
  for(String l:said.split("\n")){
   if(l.contains("Video: ")&&!l.contains("attached pic")&&f.picture.isEmpty()){
    f.picture=l.replaceFirst("^.*?Video: (\\w+).*$","$1");m=java.util.regex.Pattern.compile("[ ,](\\d{2,5})x(\\d{2,5})[ ,\\[]").matcher(l+" ");if(m.find()){f.w=Integer.parseInt(m.group(1));f.h=Integer.parseInt(m.group(2));}
    m=java.util.regex.Pattern.compile("([\\d.]+) fps").matcher(l);if(m.find())f.rate=Double.parseDouble(m.group(1));
   }else if(l.contains("Audio: ")&&f.sound.isEmpty())f.sound=l.replaceFirst("^.*?Audio: (\\w+).*$","$1");
  }
  return f;
 }
 /** How the room is shared between the picture and the sound, in kilobits a second, and how large the picture may be. */
 static final class Plan{
  int video,audio,side,rate;boolean mono;
  /** 3 clear, 2 good, 1 soft, 0 does not fit. */
  int grade;
 }
 static Plan plan(long limit,double seconds,boolean picture,boolean sound,int side){
  Plan p=new Plan();double all=limit*8/Math.max(1,seconds)/1000*.96;
  if(!picture){p.audio=(int)Math.min(160,all-3);p.mono=p.audio<56;p.grade=p.audio>=80?3:p.audio>=48?2:p.audio>=24?1:0;return p;}
  p.audio=!sound?0:all<150?32:all<320?48:all<1000?64:128;p.mono=p.audio<64;
  p.video=(int)(all-p.audio-7);p.grade=p.video>=700?3:p.video>=260?2:p.video>=70?1:0;
  p.side=p.video<130?240:p.video<300?360:p.video<800?480:p.video<2200?720:1080;if(side>0)p.side=Math.min(p.side,side);
  p.rate=p.video<130?15:p.video<300?24:30;return p;
 }
 /** The orders for FFmpeg. from and to in thousandths, to = 0: up to the end; limit = 0: as good as it is, -1: only the sound, untouched when it can be. */
 static List<String> orders(Film f,int from,int to,long limit,double less){
  List<String> a=new ArrayList<>();boolean picture=!f.picture.isEmpty(),cut=to>0;double seconds=cut?(to-from)/1000.0:f.seconds;
  if(cut)a.addAll(Arrays.asList("-ss",String.format(Locale.ROOT,"%.3f",from/1000.0)));
  a.addAll(Arrays.asList("-i","IN"));if(cut)a.addAll(Arrays.asList("-t",String.format(Locale.ROOT,"%.3f",seconds)));
  if(picture)a.addAll(Arrays.asList("-map","0:V:0"));a.addAll(Arrays.asList("-map","0:a:0?","-sn","-dn","-map_metadata","-1","-map_chapters","-1"));
  if(limit>0){
   Plan p=plan((long)(limit*less),seconds,picture,!f.sound.isEmpty(),f.side());
   if(picture){
    int v=f.kbps>0?Math.min(p.video,Math.max(300,f.kbps*5/4)):p.video;v=Math.max(40,v);
    a.addAll(Arrays.asList("-vf","scale='if(gt(iw,ih),-2,min("+p.side+",iw))':'if(gt(iw,ih),min("+p.side+",ih),-2)',format=yuv420p","-fpsmax",""+p.rate,"-c:v","libx264","-preset",p.side<=360?"medium":p.side<=480?"fast":p.side<=720?"veryfast":"superfast","-b:v",v+"k","-maxrate",v*2+"k","-bufsize",v*4+"k","-g",""+p.rate*8));
   }
   a.addAll(Arrays.asList("-c:a","aac","-b:a",Math.max(16,p.audio)+"k"));if(p.mono)a.addAll(Arrays.asList("-ac","1"));if(p.audio<40)a.addAll(Arrays.asList("-ar","24000"));
  }else if(picture){
   // a long part is taken as it is, from the nearest whole picture before it; a short one is exact
   if(seconds>600)a.addAll(Arrays.asList("-c:v","copy","-avoid_negative_ts","make_zero"));
   else a.addAll(Arrays.asList("-vf","format=yuv420p","-c:v","libx264","-preset","veryfast","-crf","19"));
   if(f.sound.equals("aac")&&seconds>600)a.addAll(Arrays.asList("-c:a","copy"));else a.addAll(Arrays.asList("-c:a","aac","-b:a","160k"));
  }else if(f.sound.matches("aac|mp3"))a.addAll(Arrays.asList("-c:a","copy"));else a.addAll(Arrays.asList("-c:a","aac","-b:a","160k"));
  if(!out(f,limit).endsWith("mp3"))a.addAll(Arrays.asList("-movflags","+faststart"));
  a.add("OUT");return a;
 }
 static String out(Film f,long limit){return !f.picture.isEmpty()?"clip.mp4":limit==0&&f.sound.equals("mp3")?"clip.mp3":"clip.m4a";}
 static String left(long ms){long m=Math.round(ms/60000.0);return ms<50000?"بقي أقل من دقيقة":m<=1?"بقي نحو دقيقة":m==2?"بقي نحو دقيقتين":m<=10?"بقي نحو "+m+" دقائق":"بقي نحو "+m+" دقيقة";}

 /** The new file, in dir. */
 static File run(Context c,Work.Job j,File dir)throws Exception{return run(c,j,dir,Engine.runtime(c,j),c.getApplicationInfo().nativeLibraryDir);}
 static File run(Context c,Work.Job j,File dir,File home,String bin)throws Exception{
  Engine.wipe(dir);dir.mkdirs();j.say("يفتح الملف…");
  String in=path(c,j,dir);StringBuilder said=new StringBuilder();
  ffmpeg(home,bin,dir,j,Arrays.asList("-i",in),l->said.append(l).append('\n'));
  Film f=read(said.toString());if(j.limit<0){if(f.sound.isEmpty()&&f.seconds>0)throw new Engine.Fail("mute");f.picture="";}
  if(f.seconds<=0||f.picture.isEmpty()&&f.sound.isEmpty())throw new Engine.Fail("edit");
  if(j.to>f.seconds*1000)j.to=(int)(f.seconds*1000);
  File out=new File(dir,out(f,j.limit));double all=j.to>0?(j.to-j.from)/1000.0:f.seconds,less=1;String verb=j.limit<0?"يستخرج الصوت":j.limit>0?"يصغّر الملف":"يقص المقطع";
  if(j.limit>0&&plan(j.limit,all,!f.picture.isEmpty(),!f.sound.isEmpty(),f.side()).grade==0)throw new Engine.Fail("small");
  for(int turn=0;;turn++){
   List<String> a=new ArrayList<>(Arrays.asList("-y","-progress","pipe:1","-nostats"));for(String s:orders(f,j.from,j.to,j.limit,less))a.add(s.equals("IN")?in:s.equals("OUT")?out.getPath():s);
   long start=System.nanoTime();boolean again=turn>0;j.percent=0;
   int code=ffmpeg(home,bin,dir,j,a,l->{
    said.append(l).append('\n');if(said.length()>20000)said.delete(0,10000);
    if(!l.startsWith("out_time_us=")||j.cancelled)return;long us;try{us=Long.parseLong(l.substring(12).trim());}catch(NumberFormatException e){return;}
    double part=Math.max(0,Math.min(1,us/1e6/all));long ms=(System.nanoTime()-start)/1000000;j.percent=(int)(part*90);
    j.say(again?"يضبط الحجم…":verb+(part>.03&&ms>4000?"  ·  "+left((long)(ms/part*(1-part))):"…"));
   });
   if(code!=0||!out.exists()||out.length()==0)throw new Engine.Fail(said.toString().toLowerCase(Locale.ROOT).contains("no space left")?"space":"edit");
   if(j.limit<=0||out.length()<=j.limit)break;
   if(turn==2)throw new Engine.Fail("small");
   less*=Math.min(.97,j.limit*.96/out.length());
  }
  j.type=out.getName().endsWith("mp4")?"video/mp4":out.getName().endsWith("mp3")?"audio/mpeg":"audio/mp4";j.length=Math.round(all);return out;
 }
 /** The file itself when Android lets it be read by its path, else a copy for the time of the work. */
 private static String path(Context c,Work.Job j,File dir)throws Exception{
  try(android.database.Cursor q=c.getContentResolver().query(j.src,new String[]{"_data"},null,null,null)){
   if(q!=null&&q.moveToFirst()&&q.getString(0)!=null){File f=new File(q.getString(0));try(FileInputStream i=new FileInputStream(f)){if(i.read()>=0)return f.getPath();}catch(IOException ignored){}}
  }catch(RuntimeException ignored){}
  File f=new File(dir,"source");
  try(InputStream i=c.getContentResolver().openInputStream(j.src);OutputStream o=new FileOutputStream(f)){if(i==null)throw new FileNotFoundException();byte[] b=new byte[1<<18];int n;while((n=i.read(b))>0){if(j.cancelled)throw new Engine.Cancelled();o.write(b,0,n);}}
  catch(FileNotFoundException|SecurityException e){throw new Engine.Fail("lost");}
  return f.getPath();
 }
 static int ffmpeg(File home,String bin,File dir,Work.Job j,List<String> a,java.util.function.Consumer<String> line)throws Exception{
  List<String> all=new ArrayList<>(Arrays.asList(bin+"/libffmpeg.so","-hide_banner","-nostdin"));all.addAll(a);
  ProcessBuilder pb=new ProcessBuilder(all);pb.directory(dir);pb.redirectErrorStream(true);
  pb.environment().put("LD_LIBRARY_PATH",home+"/ffmpeg/usr/lib:"+home+"/python/usr/lib:"+bin);pb.environment().put("TMPDIR",dir.getPath());
  java.lang.Process p;synchronized(j){if(j.cancelled)throw new Engine.Cancelled();p=j.process=pb.start();}
  try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){String l;while((l=r.readLine())!=null)line.accept(l);int code=p.waitFor();if(j.cancelled)throw new Engine.Cancelled();return code;}
  finally{synchronized(j){j.process=null;}if(p.isAlive())p.destroy();}
 }
}
