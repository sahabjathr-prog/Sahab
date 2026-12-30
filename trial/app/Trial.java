package app.sahab.trial;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** A trial of writing words from sound on the phone itself; nothing leaves it. Not a part of Sahab. */
public class Trial extends Activity{
 static final int ORANGE=0xffff6a26,INK=0xffffffff,SOFT=0xffc4d3e8;
 TextView head,state,words;ProgressBar bar;Button pick,copy;ScrollView roll;String name="";long length;
 volatile int turn;volatile java.lang.Process process;
 int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));t.setLineSpacing(0,1.25f);t.setTextDirection(View.TEXT_DIRECTION_RTL);return t;}
 Button button(String s,boolean hot,Runnable run){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(17);b.setTextColor(INK);b.setTypeface(Typeface.DEFAULT_BOLD);GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,hot?new int[]{0xffff9434,0xffff4d06}:new int[]{0xff3b5273,0xff2a3f63});g.setCornerRadius(dp(18));b.setBackground(g);b.setStateListAnimator(null);b.setMinHeight(dp(54));b.setOnClickListener(v->run.run());return b;}
 public void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);l.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff071226,0xff1b3158}));
  l.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(14)+i.getSystemWindowInsetTop(),dp(16)+i.getSystemWindowInsetRight(),dp(12)+i.getSystemWindowInsetBottom());return i;});
  l.addView(head=text("تجربة النص من الصوت",24,INK,true));
  l.addView(state=text("اختر مقطعًا عربيًا من جوالك. يعمل بلا إنترنت، ولا يخرج المقطع من الجوال.",16,SOFT,false));
  bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(ORANGE));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(18));p.topMargin=dp(6);l.addView(bar,p);bar.setVisibility(4);
  roll=new ScrollView(this);words=text("",18,INK,false);words.setTextIsSelectable(true);words.setLineSpacing(0,1.45f);words.setPadding(dp(4),dp(8),dp(4),dp(20));roll.addView(words);l.addView(roll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout row=new LinearLayout(this);pick=button("اختر فيديو أو صوتًا",true,this::pick);copy=button("انسخ",false,this::copy);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,-2,2);q.setMarginEnd(dp(8));row.addView(pick,q);row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));copy.setVisibility(8);l.addView(row);
  setContentView(l);given(getIntent());
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);given(i);}
 @SuppressWarnings("deprecation") void given(Intent i){if(Intent.ACTION_SEND.equals(i.getAction())){Uri u=i.getParcelableExtra(Intent.EXTRA_STREAM);if(u!=null)start(u);}}
 void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"video/*","audio/*"});try{startActivityForResult(i,1);}catch(RuntimeException e){state.setText("لا يوجد في الجوال ما يعرض الملفات.");}}
 protected void onActivityResult(int q,int r,Intent d){super.onActivityResult(q,r,d);if(q==1&&r==RESULT_OK&&d!=null&&d.getData()!=null)start(d.getData());}
 void copy(){getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("",state.getText()+"\n"+Build.MANUFACTURER+" "+Build.MODEL+" · "+(Build.VERSION.SDK_INT>=31?Build.SOC_MODEL:Build.HARDWARE)+" · أندرويد "+Build.VERSION.RELEASE+"\n\n"+words.getText()));Toast.makeText(this,"نُسخ النص والأرقام.",Toast.LENGTH_SHORT).show();}
 static String time(double s){int x=(int)Math.round(s);return x>=3600?String.format(Locale.ROOT,"%d:%02d:%02d",x/3600,x/60%60,x%60):String.format(Locale.ROOT,"%d:%02d",x/60,x%60);}
 void say(int me,String s){runOnUiThread(()->{if(me==turn)state.setText(s);});}
 /** From the package to a file, once. */
 File file(String n)throws IOException{
  File f=new File(getFilesDir(),n);if(f.exists())return f;File t=new File(getFilesDir(),n+".part");
  try(InputStream i=new GZIPInputStream(getAssets().open(n+".pack"),1<<16);OutputStream o=new FileOutputStream(t)){byte[] b=new byte[1<<16];int k;while((k=i.read(b))>0)o.write(b,0,k);}
  if(!t.renameTo(f))throw new IOException();return f;
 }
 void start(Uri u){
  int me=++turn;java.lang.Process old=process;if(old!=null)old.destroy();words.setText("");copy.setVisibility(8);bar.setProgress(0);bar.setVisibility(0);name="";
  try(android.database.Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=String.valueOf(c.getString(0));}catch(RuntimeException e){}
  head.setText(name.isEmpty()?"المقطع":name);head.setTextSize(18);state.setText("يجهّز…");
  new Thread(()->run(u,me),"trial").start();
 }
 void run(Uri u,int me){
  try{
   File model=file("ar.tzf"),vad=file("silero_vad.onnx");
   long began=SystemClock.elapsedRealtime();
   java.lang.Process p=new ProcessBuilder(getApplicationInfo().nativeLibraryDir+"/libwrite.so",model.getPath(),vad.getPath(),"ar").redirectErrorStream(true).start();if(me!=turn){p.destroy();return;}process=p;
   String[] bad={null};double[] all={0};
   Thread feed=new Thread(()->{try(OutputStream o=new BufferedOutputStream(p.getOutputStream(),1<<16)){all[0]=decode(u,o,me);}catch(Exception e){if(!p.isAlive())return;bad[0]=e instanceof NoSound?"لا يوجد صوت في هذا المقطع.":"تعذّر فتح صوت المقطع: "+e;}},"decode");feed.start();
   StringBuilder s=new StringBuilder();double last=0,at=0,first=0;int n=0;String mem="",threads="",wrong=null;
   try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){
    String line;while((line=r.readLine())!=null){
     if(me!=turn){p.destroy();return;}
     if(line.startsWith("# memory"))mem=line.substring(9);else if(line.startsWith("# threads"))threads=line.substring(10);else if(line.startsWith("!"))wrong=line.substring(2);
     else if(line.startsWith("@ ")){
      at=Double.parseDouble(line.substring(2));double spent=(SystemClock.elapsedRealtime()-began)/1000.0;if(first==0)first=spent;String t=s.toString();double a=at;
      runOnUiThread(()->{if(me!=turn)return;boolean foot=!roll.canScrollVertically(1);words.setText(t);if(foot)roll.post(()->roll.fullScroll(View.FOCUS_DOWN));if(length>0)bar.setProgress((int)Math.min(1000,a*1000/length));state.setText("وصل إلى "+time(a)+(length>0?" من "+time(length):"")+"  ·  مضت "+time(spent));});
     }else{
      String[] w=line.split("\t",4);if(w.length<4){wrong=line;continue;}double from=Double.parseDouble(w[0]);
      if(s.length()==0||from-last>1.5||s.charAt(s.length()-1)=='.'&&from-last>.6)s.append(s.length()>0?"\n\n":"").append('[').append(time(from)).append("] ");else if(w[2].equals("0"))s.append(' ');
      s.append(w[3]);last=Double.parseDouble(w[1]);n++;
     }
    }
   }
   int code=p.waitFor();feed.join(2000);if(me!=turn)return;double spent=(SystemClock.elapsedRealtime()-began)/1000.0,len=all[0];
   String e=bad[0]!=null?bad[0]:code!=0||wrong!=null?"توقف المحرك ("+code+") "+(wrong==null?"":wrong):null,t=s.toString();
   String sum=e!=null?e:n==0?"لم أجد كلامًا في هذا المقطع. استغرق "+time(spent)+".":"✓ "+n+" كلمة  ·  المقطع "+time(len)+"  ·  كتبه في "+(spent<60?String.format(Locale.ROOT,"%.1f",spent)+" ث":time(spent))+"  ·  أسرع "+Math.round(len/spent)+" مرة  ·  الذاكرة "+(mem.isEmpty()?"؟":Integer.parseInt(mem)/1024)+" م.ب  ·  أنوية "+threads;
   runOnUiThread(()->{if(me!=turn)return;words.setText(t);state.setText(sum);bar.setProgress(1000);copy.setVisibility(0);pick.setText("مقطع آخر");});
  }catch(Exception e){say(me,"تعذّر: "+e);}
 }
 static class NoSound extends IOException{}
 /** The sound of it as 16 kHz, one channel, 16 bits. Returns its length in seconds. */
 double decode(Uri u,OutputStream o,int me)throws Exception{
  MediaExtractor x=new MediaExtractor();MediaCodec c=null;
  try{
   x.setDataSource(this,u,null);MediaFormat f=null;for(int i=0;i<x.getTrackCount();i++){MediaFormat t=x.getTrackFormat(i);if(String.valueOf(t.getString(MediaFormat.KEY_MIME)).startsWith("audio/")){x.selectTrack(i);f=t;break;}}
   if(f==null)throw new NoSound();length=f.containsKey(MediaFormat.KEY_DURATION)?f.getLong(MediaFormat.KEY_DURATION)/1000000:0;
   c=MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME));c.configure(f,null,null,0);c.start();
   int rate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE),many=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);boolean real=false,in=true;long out=0;double sum=0,have=0;MediaCodec.BufferInfo b=new MediaCodec.BufferInfo();byte[] w=new byte[8192];int k=0;
   while(me==turn){
    if(in){int i=c.dequeueInputBuffer(5000);if(i>=0){int n=x.readSampleData(c.getInputBuffer(i),0);if(n<0){c.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);in=false;}else{c.queueInputBuffer(i,0,n,x.getSampleTime(),0);x.advance();}}}
    int i=c.dequeueOutputBuffer(b,5000);
    if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){MediaFormat t=c.getOutputFormat();rate=t.getInteger(MediaFormat.KEY_SAMPLE_RATE);many=t.getInteger(MediaFormat.KEY_CHANNEL_COUNT);real=t.containsKey(MediaFormat.KEY_PCM_ENCODING)&&t.getInteger(MediaFormat.KEY_PCM_ENCODING)==AudioFormat.ENCODING_PCM_FLOAT;}
    if(i<0)continue;
    ByteBuffer d=c.getOutputBuffer(i);d.position(b.offset);d.limit(b.offset+b.size);d.order(ByteOrder.nativeOrder());int frames=b.size/(many*(real?4:2));double step=rate/16000.0;
    for(int j=0;j<frames;j++){
     double v=0;for(int h=0;h<many;h++)v+=real?d.getFloat():d.getShort()/32768.0;v/=many;
     // each new sample is the mean of the old ones it covers
     double left=1;while(have+left>=step){double part=step-have;sum+=v*part;int y=(int)Math.max(-32768,Math.min(32767,Math.round(sum/step*32768)));w[k++]=(byte)y;w[k++]=(byte)(y>>8);out++;if(k==w.length){o.write(w);k=0;}left-=part;sum=0;have=0;}
     sum+=v*left;have+=left;
    }
    c.releaseOutputBuffer(i,false);if((b.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
   }
   o.write(w,0,k);return out/16000.0;
  }finally{x.release();if(c!=null)c.release();}
 }
 protected void onDestroy(){turn++;java.lang.Process p=process;if(p!=null)p.destroy();super.onDestroy();}
}
