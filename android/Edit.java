package app.sahab.video;
import android.content.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.util.*;

/** Makes a new file out of a saved one: a part of it, the whole without some parts, a series of pieces, or a smaller one for sending. The saved one is never touched. */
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
    a.addAll(Arrays.asList("-vf","scale='if(gt(iw,ih),-2,trunc(min("+p.side+",iw)/2)*2)':'if(gt(iw,ih),trunc(min("+p.side+",ih)/2)*2,-2)',format=yuv420p","-fpsmax",""+p.rate,"-c:v","libx264","-preset",p.side<=360?"medium":p.side<=480?"fast":p.side<=720?"veryfast":"superfast","-b:v",v+"k","-maxrate",v*2+"k","-bufsize",v*4+"k","-g",""+p.rate*8));
   }
   a.addAll(Arrays.asList("-c:a","aac","-b:a",Math.max(16,p.audio)+"k"));if(p.mono)a.addAll(Arrays.asList("-ac","1"));if(p.audio<40)a.addAll(Arrays.asList("-ar","24000"));
  }else if(picture){
   // a long part is taken as it is, from the nearest whole picture before it; a short one is exact
   if(seconds>600)a.addAll(Arrays.asList("-c:v","copy","-avoid_negative_ts","make_zero"));
   else a.addAll(Arrays.asList("-vf","scale=trunc(iw/2)*2:trunc(ih/2)*2,format=yuv420p","-c:v","libx264","-preset","veryfast","-crf","19"));
   if(f.sound.equals("aac")&&seconds>600)a.addAll(Arrays.asList("-c:a","copy"));else a.addAll(Arrays.asList("-c:a","aac","-b:a","160k"));
  }else if(f.sound.matches("aac|mp3"))a.addAll(Arrays.asList("-c:a","copy"));else a.addAll(Arrays.asList("-c:a","aac","-b:a","160k"));
  if(!out(f,limit).endsWith("mp3"))a.addAll(Arrays.asList("-movflags","+faststart"));
  a.add("OUT");return a;
 }
 static String out(Film f,long limit){return !f.picture.isEmpty()?"clip.mp4":limit==0&&f.sound.equals("mp3")?"clip.mp3":"clip.m4a";}
 static String left(long ms){long m=Math.round(ms/60000.0);return ms<50000?"بقي أقل من دقيقة":m<=1?"بقي نحو دقيقة":m==2?"بقي نحو دقيقتين":m<=10?"بقي نحو "+m+" دقائق":"بقي نحو "+m+" دقيقة";}

 /** What is left of the film when the parts in `out` are taken away: [from,to] in thousandths. */
 static List<int[]> rest(List<int[]> out,int all){
  List<int[]> l=new ArrayList<>();int at=0;
  for(int[] o:join(out)){if(o[0]-at>=200)l.add(new int[]{at,o[0]});at=Math.max(at,o[1]);}
  if(all-at>=200)l.add(new int[]{at,all});return l;
 }
 /** In their order, those that touch each other as one. */
 static List<int[]> join(List<int[]> l){
  List<int[]> a=new ArrayList<>(),r=new ArrayList<>();for(int[] x:l)a.add(x.clone());a.sort((x,y)->x[0]-y[0]);
  for(int[] x:a){int[] z=r.isEmpty()?null:r.get(r.size()-1);if(z!=null&&x[0]<=z[1]+200)z[1]=Math.max(z[1],x[1]);else r.add(x);}
  return r;
 }
 static List<int[]> parts(String s){List<int[]> l=new ArrayList<>();for(String x:s.split(","))if(!x.isEmpty()){String[] p=x.split("-");l.add(new int[]{Integer.parseInt(p[0]),Integer.parseInt(p[1])});}return l;}
 static String parts(List<int[]> l){StringBuilder b=new StringBuilder();for(int[] x:l)b.append(b.length()>0?",":"").append(x[0]).append('-').append(x[1]);return b.toString();}
 /** The film without some of its parts, exact to the picture: every part that stays is opened by itself, and they are joined into one. */
 static List<String> without(Film f,List<int[]> keep){
  List<String> a=new ArrayList<>();boolean picture=!f.picture.isEmpty(),sound=!f.sound.isEmpty();StringBuilder g=new StringBuilder(),in=new StringBuilder();int n=0;
  for(int[] k:keep){
   double d=(k[1]-k[0])/1000.0;a.addAll(Arrays.asList("-ss",sec(k[0]),"-t",sec(k[1]-k[0]),"-i","IN"));
   if(picture){g.append("[").append(n).append(":V:0]setpts=PTS-STARTPTS,scale=trunc(iw/2)*2:trunc(ih/2)*2,format=yuv420p[v").append(n).append("];");in.append("[v").append(n).append("]");}
   // a breath of a hundredth at each seam, so that it does not click; the sound is made as long as its picture
   if(sound){g.append("[").append(n).append(":a:0]asetpts=PTS-STARTPTS,aresample=async=1,apad=whole_dur=").append(sec(k[1]-k[0])).append(",atrim=0:").append(sec(k[1]-k[0])).append(",afade=t=in:d=0.012,afade=t=out:d=0.012:st=").append(String.format(Locale.ROOT,"%.3f",Math.max(0,d-.012))).append("[a").append(n).append("];");in.append("[a").append(n).append("]");}
   n++;
  }
  g.append(in).append("concat=n=").append(n).append(":v=").append(picture?1:0).append(":a=").append(sound?1:0).append(picture?"[v]":"").append(sound?"[a]":"");
  a.addAll(Arrays.asList("-filter_complex",g.toString()));if(picture)a.addAll(Arrays.asList("-map","[v]","-c:v","libx264","-preset","veryfast","-crf","19"));if(sound)a.addAll(Arrays.asList("-map","[a]","-c:a","aac","-b:a","160k"));
  a.addAll(Arrays.asList("-map_metadata","-1","-map_chapters","-1","-movflags","+faststart","OUT"));return a;
 }
 static String sec(int ms){return String.format(Locale.ROOT,"%.3f",ms/1000.0);}
 /** The largest number of pieces: what WhatsApp takes at once. */
 static final int MOST=30;
 /** Good places to cut: [when, how good]. The end of a sentence is best, then a silence, then the end of any line. */
 static List<int[]> places(Words w,String said,int from){
  List<int[]> l=new ArrayList<>();
  if(w!=null)for(int i=0;i<w.said.length;i++){
   String t=w.said[i].trim();int next=i+1<w.said.length?w.from[i+1]:w.to[i]+2000,gap=next-w.to[i];boolean stop=!t.isEmpty()&&".؟?!…".indexOf(t.charAt(t.length()-1))>=0;
   // automatic lines run into each other: the end of one is then the beginning of the next
   l.add(new int[]{gap>0?w.to[i]+Math.min(gap/2,300):next,stop?300:gap>=400?200:100});
  }
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("silence_end: ([\\d.]+) \\| silence_duration: ([\\d.]+)").matcher(said);
  while(m.find()){double z=Double.parseDouble(m.group(1)),d=Double.parseDouble(m.group(2));l.add(new int[]{from+(int)((z-Math.min(d/2,.4))*1000),(w==null?150:110)+(int)Math.min(120,d*60)});}
  return l;
 }
 /** A second less than what WhatsApp takes, so that it never cuts the end of a piece itself and nothing is lost between two. */
 static final int SPARE=1000;
 /** Pieces of at most `each`, one after the other, nothing lost between them; the last is never a mere scrap. */
 static List<int[]> split(int from,int to,int each,List<int[]> places){
  List<int[]> l=new ArrayList<>();int max=each-SPARE,at=from;
  while(to-at>max){
   int most=at+max,least=at+max*55/100,best=-1;double top=-1;
   if(to-most<8000)most=Math.max(least+1000,to-8000);
   for(int[] p:places)if(p[0]>=least&&p[0]<=most){double s=p[1]-200.0*(most-p[0])/max;if(s>top||best<0){top=s;best=p[0];}}
   if(best<0)best=most;l.add(new int[]{at,best});at=best;
  }
  l.add(new int[]{at,to});return l;
 }

 /** The new file, in dir. */
 static File run(Context c,Work.Job j,File dir)throws Exception{return new Maker(c,j,dir,Engine.runtime(c,j),c.getApplicationInfo().nativeLibraryDir).one();}
 static File run(Context c,Work.Job j,File dir,File home,String bin)throws Exception{return new Maker(c,j,dir,home,bin).one();}
 static final class Piece{File file;int from,to;}
 /** The film cut into pieces that WhatsApp's status takes, each small enough to go as it is. */
 static List<Piece> series(Context c,Work.Job j,File dir)throws Exception{return new Maker(c,j,dir,Engine.runtime(c,j),c.getApplicationInfo().nativeLibraryDir).series();}

 static final class Maker{
  final Context c;final Work.Job j;final File dir,home;final String bin;String in;Film f;final StringBuilder said=new StringBuilder();
  /** Where this order stands in the whole work, and when the work began. */
  double done,share=1;long start;
  Maker(Context c,Work.Job j,File dir,File home,String bin){this.c=c;this.j=j;this.dir=dir;this.home=home;this.bin=bin;}
  void open()throws Exception{
   Engine.wipe(dir);dir.mkdirs();j.say("يفتح الملف…");in=path(c,j,dir);
   ffmpeg(home,bin,dir,j,Arrays.asList("-i",in),l->said.append(l).append('\n'));
   f=read(said.toString());if(j.limit<0){if(f.sound.isEmpty()&&f.seconds>0)throw new Engine.Fail("mute");f.picture="";}
   if(f.seconds<=0||f.picture.isEmpty()&&f.sound.isEmpty())throw new Engine.Fail("edit");
   if(j.to>f.seconds*1000)j.to=(int)(f.seconds*1000);start=System.nanoTime();
  }
  void order(List<String> orders,File out,double seconds,String verb,boolean again)throws Exception{
   List<String> a=new ArrayList<>(Arrays.asList("-y","-progress","pipe:1","-nostats"));for(String s:orders)a.add(s.equals("IN")?in:s.equals("OUT")?out.getPath():s);
   int code=ffmpeg(home,bin,dir,j,a,l->{
    said.append(l).append('\n');if(said.length()>20000)said.delete(0,10000);
    if(!l.startsWith("out_time_us=")||j.cancelled)return;long us;try{us=Long.parseLong(l.substring(12).trim());}catch(NumberFormatException e){return;}
    double part=done+share*Math.max(0,Math.min(1,us/1e6/seconds));long ms=(System.nanoTime()-start)/1000000;j.percent=(int)(part*90);
    j.say(again?"يضبط الحجم…":verb+(part>.03&&ms>4000?"  ·  "+Edit.left((long)(ms/part*(1-part))):"…"));
   });
   if(code!=0||!out.exists()||out.length()==0)throw new Engine.Fail(said.toString().toLowerCase(Locale.ROOT).contains("no space left")?"space":"edit");
  }
  /** A part of it, not larger than the limit when there is one. */
  void part(int from,int to,long limit,File out,String verb)throws Exception{
   double all=to>0?(to-from)/1000.0:f.seconds,less=1;
   if(limit>0&&plan(limit,all,!f.picture.isEmpty(),!f.sound.isEmpty(),f.side()).grade==0)throw new Engine.Fail("small");
   for(int turn=0;;turn++){
    order(orders(f,from,to,limit,less),out,all,verb,turn>0);
    if(limit<=0||out.length()<=limit)return;
    if(turn==2)throw new Engine.Fail("small");
    less*=Math.min(.97,limit*.96/out.length());if(share==1){start=System.nanoTime();j.percent=0;}
   }
  }
  File one()throws Exception{
   open();double all=j.to>0?(j.to-j.from)/1000.0:f.seconds;File out;
   if(!j.parts.isEmpty()){
    List<int[]> keep=rest(Edit.parts(j.parts),(int)(f.seconds*1000));if(keep.isEmpty())throw new Engine.Fail("edit");
    long n=0;for(int[] k:keep)n+=k[1]-k[0];all=n/1000.0;out=new File(dir,f.picture.isEmpty()?"clip.m4a":"clip.mp4");order(without(f,keep),out,all,"يحذف ويصل",false);
   }else{out=new File(dir,out(f,j.limit));part(j.from,j.to,j.limit,out,j.limit<0?"يستخرج الصوت":j.limit>0?"يصغّر الملف":"يقص المقطع");}
   j.type=out.getName().endsWith("mp4")?"video/mp4":out.getName().endsWith("mp3")?"audio/mpeg":"audio/mp4";j.length=Math.round(all);return out;
  }
  List<Piece> series()throws Exception{
   open();if(f.picture.isEmpty())throw new Engine.Fail("edit");int end=j.to>0?j.to:(int)(f.seconds*1000);StringBuilder quiet=new StringBuilder();
   if(!f.sound.isEmpty()&&end-j.from>j.each){
    j.say("يبحث عن مواضع القص…");
    ffmpeg(home,bin,dir,j,Arrays.asList("-ss",sec(j.from),"-t",sec(end-j.from),"-i",in,"-map","0:a:0","-af","silencedetect=n=-32dB:d=0.35","-f","null","-"),l->{if(l.contains("silence_end"))quiet.append(l).append('\n');});
   }
   List<int[]> cuts=split(j.from,end,j.each,places(Words.get(c,j.key,j.item),quiet.toString(),j.from));if(cuts.size()>MOST)cuts=cuts.subList(0,MOST);
   List<Piece> l=new ArrayList<>();start=System.nanoTime();double total=cuts.get(cuts.size()-1)[1]-j.from;
   for(int[] k:cuts){
    Piece p=new Piece();p.from=k[0];p.to=k[1];p.file=new File(dir,"piece"+l.size()+"/clip.mp4");p.file.getParentFile().mkdirs();done=(k[0]-j.from)/total;share=(k[1]-k[0])/total;
    part(k[0],k[1],Archive.LIMITS[0],p.file,"المقطع "+(l.size()+1)+" من "+cuts.size());l.add(p);
   }
   j.type="video/mp4";j.length=Math.round(total/1000);return l;
  }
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
 /** Gives a sound its name, its maker and its picture, as music apps show them; nothing of the sound itself changes. What has a name
  of its own keeps it, and when anything goes wrong the file stays as it was. */
 static File tag(Context c,Work.Job j,File f)throws Exception{return tag(c,j,f,Engine.runtime(c,j),c.getApplicationInfo().nativeLibraryDir);}
 static File tag(Context c,Work.Job j,File f,File home,String bin)throws Exception{
  if(!f.getName().matches(".*[.](m4a|mp3)"))return f;File dir=f.getParentFile(),cover=new File(dir,"cover.jpg"),meta=new File(dir,"names.txt"),out=new File(dir,"named."+f.getName().substring(f.getName().lastIndexOf('.')+1));
  try{
   StringBuilder said=new StringBuilder();ffmpeg(home,bin,dir,j,Arrays.asList("-i",f.getPath()),l->said.append(l).append('\n'));
   if(java.util.regex.Pattern.compile("(?m)^\\s+title\\s*: \\S").matcher(said).find())return f;
   String by=j.artist;android.graphics.Bitmap b=null;
   if(j.cover.startsWith("https://"))try{byte[] d=Engine.get(j.cover,8<<20);b=android.graphics.BitmapFactory.decodeByteArray(d,0,d.length);}catch(Exception e){}
   if(j.src!=null)try(android.media.MediaMetadataRetriever m=new android.media.MediaMetadataRetriever()){
    m.setDataSource(c,j.src);if(by.isEmpty()&&m.extractMetadata(2)!=null)by=m.extractMetadata(2);byte[] d=b==null?m.getEmbeddedPicture():null;if(d!=null)b=android.graphics.BitmapFactory.decodeByteArray(d,0,d.length);
    if(b==null&&m.extractMetadata(17)!=null)b=m.getScaledFrameAtTime(1000000,2,720,720);
   }catch(Exception e){}
   if(b==null)b=j.pic;
   if(b!=null){int most=Math.max(b.getWidth(),b.getHeight());if(most>1000)b=android.graphics.Bitmap.createScaledBitmap(b,Math.max(1,b.getWidth()*1000/most),Math.max(1,b.getHeight()*1000/most),true);try(OutputStream o=new FileOutputStream(cover)){b.compress(android.graphics.Bitmap.CompressFormat.JPEG,88,o);}}
   java.nio.file.Files.write(meta.toPath(),(";FFMETADATA1\ntitle="+plain(j.title)+"\n"+(by.isEmpty()?"":"artist="+plain(by)+"\n")).getBytes("UTF-8"));
   List<String> a=new ArrayList<>(Arrays.asList("-y","-loglevel","error","-i",f.getPath(),"-f","ffmetadata","-i",meta.getPath()));if(b!=null)Collections.addAll(a,"-i",cover.getPath());Collections.addAll(a,"-map","0:a:0");if(b!=null)Collections.addAll(a,"-map","2:v:0","-disposition:v:0","attached_pic");
   Collections.addAll(a,"-c","copy","-id3v2_version","3","-map_metadata","1","-movflags","+faststart",out.getPath());
   if(ffmpeg(home,bin,dir,j,a,l->{})!=0||out.length()<f.length()*9/10)return f;
   if(!f.delete()||!out.renameTo(f))return out.exists()?out:f;return f;
  }catch(Engine.Cancelled e){throw e;}catch(Exception e){return f;}
  finally{cover.delete();meta.delete();}
 }
 private static String plain(String s){return s.replaceAll("[\\r\\n]+"," ").replaceAll("([=;#\\\\])","\\\\$1");}
 static int ffmpeg(File home,String bin,File dir,Work.Job j,List<String> a,java.util.function.Consumer<String> line)throws Exception{
  List<String> all=new ArrayList<>(Arrays.asList(bin+"/libffmpeg.so","-hide_banner","-nostdin"));all.addAll(a);
  ProcessBuilder pb=new ProcessBuilder(all);pb.directory(dir);pb.redirectErrorStream(true);
  pb.environment().put("LD_LIBRARY_PATH",home+"/ffmpeg/usr/lib:"+home+"/python/usr/lib:"+bin);pb.environment().put("TMPDIR",dir.getPath());
  java.lang.Process p;synchronized(j){if(j.cancelled)throw new Engine.Cancelled();p=j.process=pb.start();}
  try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){String l;while((l=r.readLine())!=null)line.accept(l);int code=p.waitFor();if(j.cancelled)throw new Engine.Cancelled();return code;}
  finally{synchronized(j){j.process=null;}if(p.isAlive())p.destroy();}
 }
}
