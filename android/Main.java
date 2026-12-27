package app.sahab.video;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.IntConsumer;
import org.json.*;

public class Main extends Look {
 int page;
 LinearLayout root,home,list,history;
 Bar nav;
 // One head for all pages: the word stands in the middle and the look button at the side, and neither moves. Only on the
 // home page is the word large.
 FrameLayout head;float small;android.animation.ValueAnimator shrink;
 void head(float at){
  small=at;ViewGroup.LayoutParams p=head.getLayoutParams();p.height=dp(Math.round(122-64*at));head.setLayoutParams(p);
  float k=1-.56f*at;mark.setScaleX(k);mark.setScaleY(k);section.setAlpha(at);section.setVisibility(at==0?4:0);
 }
 TextView section,hint;
 EditText input;
 ScrollView scroll;
 static final String[] tabs={"الرئيسية","الأرشيف","الإعدادات"};
 static final int[] tabIcons={0,2,3};
 static final String[] qualities={"best","1080","720","480","audio","text"};
 static String quality(SharedPreferences p){return qualities[Math.max(0,Math.min(5,p.getInt("quality",0)))];}
 /** The pages, floating over the content: only the open one says its name, beside its sign, in a lit pill.
  One movement drives the pill, the names and the widths. A ring round the home sign shows a running download. */
 class Bar extends ViewGroup{
  final GradientDrawable pill=metal(true);final Drawable[] signs=new Drawable[tabs.length];
  final float[] names=new float[tabs.length];final Paint ink=new Paint(3),ring=new Paint(3);
  float at;int progress=-1;android.animation.ValueAnimator go;
  Bar(int page){
   super(Main.this);at=page;setWillNotDraw(false);
   GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,night?new int[]{0xfa3b5273,0xfa22365a}:new int[]{0xfcffffff,0xfae3f0fb});g.setCornerRadius(dp(28));g.setStroke(dp(1),night?0x66d9ebff:0xffffffff);
   setBackground(g);setElevation(dp(8));setOutlineSpotShadowColor(0x99214168);pill.setCornerRadius(dp(23));
   ink.setTypeface(bold);ink.setTextSize(16*getResources().getDisplayMetrics().scaledDensity);ink.setTextAlign(Paint.Align.RIGHT);
   ring.setStyle(Paint.Style.STROKE);ring.setStrokeWidth(dp(2)+.5f);ring.setStrokeCap(Paint.Cap.ROUND);
   for(int i=0;i<tabs.length;i++){
    int index=i;signs[i]=symbol(tabIcons[i],24,Color.WHITE).mutate();names[i]=ink.measureText(tabs[i]);
    View v=new View(Main.this);v.setContentDescription(tabs[i]);v.setOnClickListener(x->select(index));addView(v);
   }
  }
  protected void onMeasure(int w,int h){
   int full=MeasureSpec.getSize(w),room=full-dp(8+60*(tabs.length-1)+30+28+8);
   for(int i=0;i<tabs.length;i++)if(names[i]>room){ink.setTextSize(ink.getTextSize()*room/names[i]);for(int j=0;j<tabs.length;j++)names[j]=ink.measureText(tabs[j]);}
   setMeasuredDimension(full,dp(62));
  }
  /** The right edge of cell i when page k is open. */
  float edge(int i,int k){
   float in=getWidth()-dp(8),wide=Math.max(in*.42f,names[k]+dp(30+28+8)),slim=(in-wide)/(tabs.length-1);
   return getWidth()-dp(4)-(i<=k?i*slim:wide+(i-1)*slim);
  }
  float edge(int i){int k=(int)at;float f=at-k;return edge(i,k)*(1-f)+edge(i,Math.min(tabs.length-1,k+1))*f;}
  protected void onLayout(boolean c,int l,int t,int r,int b){if(getWidth()>0)for(int i=0;i<tabs.length;i++)getChildAt(i).layout(Math.round(edge(i+1)),0,Math.round(edge(i)),getHeight());}
  void move(int k){
   for(int i=0;i<tabs.length;i++)getChildAt(i).setSelected(i==k);
   if(go!=null)go.cancel();
   if(!fx||!isLaidOut()||at==k){at=k;requestLayout();invalidate();return;}
   go=android.animation.ValueAnimator.ofFloat(at,k);go.setDuration(320);go.setInterpolator(new android.view.animation.PathInterpolator(.22f,.8f,.27f,1));
   go.addUpdateListener(a->{at=(float)a.getAnimatedValue();onLayout(true,0,0,0,0);invalidate();});go.start();
  }
  boolean dot;void dot(boolean on){if(on!=dot){dot=on;getChildAt(2).setContentDescription(tabs[2]+(on?"، يتوفر تحديث":""));invalidate();}}
  void progress(int p){if(p!=progress){progress=p;invalidate();}}
  protected void onDraw(Canvas c){
   int k=(int)at;float f=at-k,l=edge(k+1)*(1-f)+(k+1<tabs.length?edge(k+2)*f:0),r=edge(k)*(1-f)+(k+1<tabs.length?edge(k+1)*f:0);
   pill.setBounds(Math.round(l),dp(5),Math.round(r),getHeight()-dp(5));pill.draw(c);
   float mid=getHeight()/2f;int s=dp(24);
   for(int i=0;i<tabs.length;i++){
    float on=Math.max(0,1-Math.abs(at-i)),word=(names[i]+dp(8))*on,x=(edge(i)+edge(i+1))/2+(s+word)/2;
    int color=blend(secondary(),Color.WHITE,on);
    signs[i].setTint(color);signs[i].setBounds(Math.round(x)-s,Math.round(mid)-s/2,Math.round(x),Math.round(mid)-s/2+s);signs[i].draw(c);
    if(i==0&&progress>=0){
     float rr=dp(17),cx=x-s/2f;ring.setColor(color);ring.setAlpha(60);c.drawCircle(cx,mid,rr,ring);
     ring.setColor(on>.5f?Color.WHITE:accent);c.drawArc(cx-rr,mid-rr,cx+rr,mid+rr,-90,Math.max(8,3.6f*progress),false,ring);
    }
    if(i==2&&dot){Paint d=new Paint(1);d.setColor(on>.5f?Color.WHITE:accent);c.drawCircle(x-dp(1),mid-dp(9),dp(4),d);}
    if(on>0){
     // with the ring the name keeps clear of it
     float from=x-s-dp(8)-(i==0&&progress>=0?dp(4):0);
     c.save();c.clipRect(from-names[i]*on,0,from+dp(2),getHeight());ink.setColor(Color.WHITE);ink.setAlpha((int)(255*on));
     c.drawText(tabs[i],from,mid-(ink.ascent()+ink.descent())/2,ink);c.restore();
    }
   }
  }
  protected void onDetachedFromWindow(){if(go!=null)go.cancel();super.onDetachedFromWindow();}
 }
 static int blend(int a,int b,float f){return Color.rgb((int)(Color.red(a)*(1-f)+Color.red(b)*f),(int)(Color.green(a)*(1-f)+Color.green(b)*f),(int)(Color.blue(a)*(1-f)+Color.blue(b)*f));}
 void select(int n){select(n,true);}
 void select(int n,boolean go){
  hideSnack();
  nav.move(n);page=n;
  home.setVisibility(n==0?0:8);history.setVisibility(n==1?0:8);settings.setVisibility(n==2?0:8);
  if(n>0)section.setText(tabs[n]);
  if(shrink!=null)shrink.cancel();float to=n==0?0:1;
  if(!go||!fx||small==to)head(to);
  else{shrink=android.animation.ValueAnimator.ofFloat(small,to);shrink.setDuration(260);shrink.setInterpolator(new android.view.animation.DecelerateInterpolator());shrink.addUpdateListener(a->head((float)a.getAnimatedValue()));shrink.start();}
  if(!go)return;
  scroll.scrollTo(0,0);
  View body=n==0?home:n==1?history:settings;
  if(fx){body.setAlpha(.45f);body.animate().alpha(1).setDuration(230).start();}
 }
 static final Uri packageUri=Uri.parse("content://app.sahab.video.updates/Sahab.apk");
 static final String mime="application/vnd.android.package-archive";
 public static class UpdateFile extends ContentProvider{
  public boolean onCreate(){return true;}
  public String getType(Uri uri){return packageUri.equals(uri)?mime:null;}
  public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
   if(!packageUri.equals(uri)||!"r".equals(mode))throw new FileNotFoundException();
   return ParcelFileDescriptor.open(Engine.ready(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
  }
  public android.database.Cursor query(Uri uri,String[] cols,String s,String[] a,String sort){
   if(!packageUri.equals(uri))return null;
   if(cols==null)cols=new String[]{"_display_name","_size"};
   android.database.MatrixCursor c=new android.database.MatrixCursor(cols);
   android.database.MatrixCursor.RowBuilder r=c.newRow();
   for(String col:cols)r.add("_display_name".equals(col)?"Sahab.apk":"_size".equals(col)?Long.valueOf(Engine.ready(getContext()).length()):null);
   return c;
  }
  public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
  public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
  public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 }
 String version;long code;
 boolean updating,waitingPermission;
 static final String feed="https://github.com/sahabjathr-prog/Sahab/releases/latest/download/sahab.json";
 /** What is known of a newer version, or null. */
 JSONObject newer(){try{JSONObject u=new JSONObject(prefs.getString("update","{}"));return u.optLong("versionCode")>code?u:null;}catch(JSONException e){return null;}}
 boolean fetched(){JSONObject u=newer();return u!=null&&prefs.getLong("ready",0)==u.optLong("versionCode")&&Engine.ready(this).exists();}
 void checkUpdate(boolean manual){
  if(updating||Work.update()!=null)return;
  if(!manual&&(prefs.getInt("auto",1)==0||System.currentTimeMillis()-prefs.getLong("checked",0)<86400000L))return;
  updating=true;news="يتحقق…";updates();
  new Thread(()->{
   Engine.renew(this);
   String said="";JSONObject found=null;
   try{
    JSONObject j=new JSONObject(new String(Engine.get(feed,65536),"UTF-8"));
    if(j.getLong("versionCode")<1||!j.getString("url").startsWith("https://")||!j.getString("sha256").matches("[a-fA-F0-9]{64}")||!j.getString("versionName").matches("[0-9.]{1,20}"))throw new IOException();
    found=j;prefs.edit().putLong("checked",System.currentTimeMillis()).putString("update",j.toString()).commit();
    if(newer()==null)said="لديك أحدث إصدار.";
   }catch(Exception e){
    said=e instanceof FileNotFoundException?"لم يُنشر أي إصدار بعد.":!Engine.online(this)||e instanceof UnknownHostException||e instanceof SocketException||e instanceof SocketTimeoutException?"لا يوجد اتصال بالإنترنت.":"تعذّر التحقق. حاول بعد قليل.";
   }
   String text=said;JSONObject j=found;
   runOnUiThread(()->{
    updating=false;news=text;if(isFinishing()||isDestroyed())return;
    updates();
    if(!manual&&j!=null&&newer()!=null&&page!=2)snack("يتوفر سحاب "+j.optString("versionName"),"عرض",()->{select(2);scroll.post(()->scroll.requestChildFocus(updateBox,updateBox));},null);
   });
  }).start();
 }
 // The place of the update in the settings: looking, found, coming, ready or failed, always one main button.
 LinearLayout updateBox;String news="",updateShape="";TextView upLine,upPercent;ProgressBar upBar;
 void updates(){
  if(updateBox==null)return;
  Work.Job j=Work.update();JSONObject u=newer();boolean ready=fetched();
  nav.dot(u!=null);
  String shape=(j==null?"":j.state)+ready+updating+news+(u==null?"":u.optString("versionName"));
  if(shape.equals(updateShape)&&updateBox.getChildCount()>0){if(j!=null)progress(j);return;}
  updateShape=shape;updateBox.removeAllViews();upBar=null;upPercent=null;
  if(u!=null){
   TextView t=label("سحاب "+u.optString("versionName")+(ready?" جاهز للتثبيت":j==null?" متاح":""),18,ink);t.setTypeface(bold);updateBox.addView(t);
   if(j==null)updateBox.addView(label(u.optString("notes")+(ready?"\nسيطلب أندرويد موافقتك.":""),15,secondary()));
  }
  if(j==null){
   if(!news.isEmpty())updateBox.addView(label(news,14,secondary()));
   if(ready)add(updateBox,button("ثبّت الآن",true,this::installUpdate),0);
   else if(u!=null)add(updateBox,button(DOWN,"حدّث الآن",true,()->{news="";ask();Work.getUpdate(this,"سحاب "+u.optString("versionName"));}),0);
   else add(updateBox,button("التحقق من التحديثات",true,()->checkUpdate(true)),0);
   return;
  }
  upLine=label("",14,j.state==Work.FAIL?red():secondary());updateBox.addView(upLine);
  LinearLayout foot=box(true);
  if(j.state==Work.FAIL)add(foot,button(AGAIN,"أعد المحاولة",true,()->Work.retry(this,j)),1);
  else{
   upBar=bar();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(8));p.setMargins(dp(6),dp(8),dp(6),dp(4));updateBox.addView(upBar,p);
   upPercent=label("",22,ink);upPercent.setTypeface(bold);foot.addView(upPercent,new LinearLayout.LayoutParams(0,-2,1));
  }
  add(foot,button(CROSS,"إلغاء",false,()->Work.cancel(this,j)),1);updateBox.addView(foot);progress(j);
 }
 void progress(Work.Job j){
  upLine.setText(j.state==Work.FAIL?j.why:j.state==Work.WAIT?(Work.running?"يبدأ بعد التحميل الجاري":"يبدأ الآن…"):j.line);
  if(upBar!=null){upBar.setProgress(j.percent,fx);upPercent.setText(j.percent>0?j.percent+"%":"");}
 }
 void installUpdate(){
  try{
   if(!getPackageManager().canRequestPackageInstalls()){
    waitingPermission=true;startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));return;
   }
   startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(packageUri,mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }catch(Exception e){waitingPermission=false;news="تعذّر فتح مثبّت أندرويد.";updates();}
 }
 void about(){
  LinearLayout card=group("معلومات التطبيق");
  TextView app=label("سحاب  •  "+version,19,ink);app.setTypeface(bold);app.setGravity(Gravity.CENTER);card.addView(app);
  TextView eng=label("محرك التحميل  "+Engine.versionName(this),14,secondary());eng.setGravity(Gravity.CENTER);card.addView(eng);
  ImageView brand=new ImageView(this);brand.setContentDescription("من إصدارات استوديو جذر");
  try(InputStream in=getAssets().open(night?"JathrDark.png":"JathrLight.png")){
   BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=4;brand.setImageBitmap(BitmapFactory.decodeStream(in,null,opt));
  }catch(IOException ignored){}
  brand.setScaleType(ImageView.ScaleType.FIT_CENTER);brand.setPadding(dp(12),dp(6),dp(12),dp(6));card.addView(brand,-1,dp(90));
  TextView news=label("5.2   إرسال من سحاب إلى سحاب مباشرة دون إنترنت. وتكرار مقطع، والتالي من القائمة وحده، وحفظ لقطة من الفيديو.\n\n5.1   مشغّل فيديو وصوت يتذكر مكانك، والنص يمشي مع الكلام. سحب للتقديم والصوت والإضاءة. نافذة صغيرة فوق التطبيقات، والصوت يكمل والشاشة مقفلة، وصورة مصغّرة عند تمرير الشريط، وطرق لعرض الفيديو، وعرضه على شاشة خارجية. وتضيف ملف ترجمة من جوالك وتضبط توقيته. وحفظ النص والترجمة وحدهما.\n\n5.0   قوائم التشغيل: الكل أو ما تختاره. صور وملفات. وترجمة داخل الفيديو، وبرق في السحابة ما دام التحميل يعمل.\n\n4.6   تحميل الصوت وحده. شريط تقدّم للتحديث ويكمل في الخلفية، وتقدّم لتجهيز المحرك والحفظ\n\n4.5   يبدأ التحميل فور المشاركة، وعدة روابط معًا، ويكمل ما انقطع. أرشيف بالصور مع حذف وتراجع. محرك يتحدّث وحده.\n\n4.3   يكمل التحميل بعد الخروج من سحاب، وزر للإلغاء\n\n4.2   محرك تحميل أحدث\n\n4.1   التحديث من داخل التطبيق",15,ink);
  news.setVisibility(8);news.setLineSpacing(dp(3),1);
  TextView more=button("ما الجديد   ▾",false,null);
  more.setOnClickListener(v->{boolean on=news.getVisibility()!=0;news.setVisibility(on?0:8);more.setText(on?"ما الجديد   ▴":"ما الجديد   ▾");});
  add(card,more,0);card.addView(news);
 }
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 public void onBackPressed(){if(page!=0)select(0);else super.onBackPressed();}
 // ---- the downloads on the home page
 class Card{
  Work.Job job;TextView name,line,percent;ProgressBar bar;Thumb pic;
  LinearLayout view(Work.Job j){
   job=j;LinearLayout card=box(false);panel(card);card.setPadding(dp(12),dp(12),dp(12),dp(12));
   LinearLayout top=box(true);pic=new Thumb(false);top.addView(pic,dp(88),dp(58));
   LinearLayout words=box(false);name=label("",16,ink);name.setTypeface(bold);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
   line=label("",14,j.state==Work.FAIL?red():j.state==Work.DONE?green():secondary());
   for(TextView t:new TextView[]{name,line}){t.setPadding(dp(4),dp(2),dp(11),dp(2));words.addView(t,-1,-2);}
   top.addView(words,new LinearLayout.LayoutParams(0,-2,1));
   if(j.state==Work.WAIT||j.state==Work.FAIL||j.state==Work.ASK)top.addView(corner(CROSS,"إزالة من القائمة",()->Work.cancel(Main.this,j)),dp(48),dp(48));
   card.addView(top);
   LinearLayout foot=box(true);
   if(j.state==Work.RUN){
    bar=bar();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(8));p.setMargins(dp(2),dp(12),dp(2),dp(4));card.addView(bar,p);
    percent=label("",22,ink);percent.setTypeface(bold);foot.addView(percent,new LinearLayout.LayoutParams(0,-2,1));
    add(foot,button(CROSS,"إلغاء",false,()->Work.cancel(Main.this,j)),1);
   }else if(j.state==Work.FAIL){
    add(foot,button(AGAIN,"أعد المحاولة",true,()->Work.retry(Main.this,j)),1);
    add(foot,button(FLAG,"أبلغنا",false,()->report(j)),1);
   }else if(j.state==Work.ASK){
    List<JSONObject> left=Work.news(Main.this,j);int all=j.choice.length();
    if(words(j)){languages(card,j);
     add(foot,button(TEXT,"نص للقراءة",true,()->{ask();Work.words(Main.this,j,j.lang,"txt");}),1);
     add(foot,button(CC,"ملف ترجمة",false,()->{ask();Work.words(Main.this,j,j.lang,"srt");}),1);
    }else if(all==1)add(foot,button(DOWN,"احفظ الصورة",true,()->Work.take(Main.this,j,every(j))),1);
    else{
     boolean some=!left.isEmpty()&&left.size()<all;
     add(foot,button(DOWN,some?"الجديد  ·  "+left.size():"حمّل الكل",true,()->{ask();Work.take(Main.this,j,some?left:every(j));}),1);
     add(foot,button(OK,"اختر",false,()->choose(j)),1);
    }
   }else if(j.state==Work.DONE){
    add(foot,button(j.words()?TEXT:PLAY,j.words()?"اقرأ":j.video()||j.type.startsWith("audio")?"تشغيل":"فتح",true,()->Main.this.view(j.uri,j.title,j.type,j.url,j.item,j.length)),1);
    add(foot,button(SHARE,"مشاركة",false,()->share(j.uri,j.title,j.type)),1);
   }
   if(foot.getChildCount()>0)card.addView(foot);
   // shared out of a list: this one comes at once, the rest by a touch
   String from=j.state==Work.FAIL||j.state==Work.ASK||j.item>0?null:Engine.list(j.url);
   if(from!=null){boolean there=false;for(Work.Job x:Work.jobs)there|=x.url.equals(from);if(!there)add(card,button(BOX,"القائمة كلها",false,()->start(from,j.q)),0);}
   show();return card;
  }
  void show(){
   name.setText(job.name());
   line.setText(job.state==Work.FAIL?job.why:job.state==Work.ASK?(words(job)?job.choice.length()==1?"وجدت نصًا واحدًا":"وجدت "+job.choice.length()+" نصوص، اختر":pictures(job)?job.choice.length()==1?"لا فيديو هنا، وفيه صورة":"لا فيديو هنا، وفيه "+job.choice.length()+" صور":"قائمة  ·  "+(job.choice.length()==200?"أول ":"")+clips(job.choice.length())):job.state==Work.WAIT?(job.line.isEmpty()?"في الانتظار":job.line):job.state==Work.DONE?(job.words()?"✓ حُفظ النص  ·  ":job.type.startsWith("audio")?"✓ حُفظ الصوت في الأرشيف  ·  ":!job.subs.isEmpty()?"✓ حُفظ مع الترجمة  ·  ":"✓ حُفظ في الأرشيف  ·  ")+Engine.mb(job.size):job.line);
   if(bar!=null){bar.setProgress(job.percent,fx);percent.setText(job.percent>0?job.percent+"%":"");}
   if(job.pic!=null)pic.pic.setImageBitmap(job.pic);else if(job.uri!=null)pic.load(job.uri);
   pic.length(job.length);
  }
 }
 static boolean words(Work.Job j){JSONObject o=j.choice.optJSONObject(0);return o!=null&&o.optBoolean("words");}
 /** Which language of the words: one of them is lit. */
 void languages(LinearLayout card,Work.Job j){
  List<JSONObject> all=every(j);if(j.lang.isEmpty())j.lang=all.get(0).optString("lang");
  List<TextView> rows=new ArrayList<>();Runnable paint=()->{for(int i=0;i<rows.size();i++){boolean on=all.get(i).optString("lang").equals(j.lang);rows.get(i).setCompoundDrawables(null,null,tick(on),null);rows.get(i).setSelected(on);}};
  for(JSONObject o:all){
   TextView t=label(o.optString("title")+(o.optBoolean("auto")?"  ·  آلية، قد تخطئ":"  ·  مكتوبة"),16,ink);t.setMinHeight(dp(48));t.setPadding(dp(6),0,dp(6),0);t.setCompoundDrawablePadding(dp(12));t.setBackground(touch());
   t.setOnClickListener(v->{j.lang=o.optString("lang");paint.run();});rows.add(t);card.addView(t,-1,-2);
  }
  paint.run();
 }
 static boolean pictures(Work.Job j){JSONObject o=j.choice.optJSONObject(0);return o!=null&&o.optBoolean("file");}
 static List<JSONObject> every(Work.Job j){List<JSONObject> l=new ArrayList<>();for(int i=0;i<j.choice.length();i++)l.add(j.choice.optJSONObject(i));return l;}
 /** Which of a list to download: a touch marks or unmarks, what is already in the archive starts unmarked. */
 void choose(Work.Job j){
  List<JSONObject> all=every(j);List<JSONObject> fresh=Work.news(this,j);
  boolean[] on=new boolean[all.size()];for(int i=0;i<on.length;i++)on[i]=fresh.isEmpty()||fresh.contains(all.get(i));
  boolean pics=pictures(j);
  Sheet s=new Sheet(j.name());TextView[] go={null};List<Runnable> marks=new ArrayList<>();
  Runnable count=()->{int n=0;for(boolean b:on)if(b)n++;go[0].setText(n==0?"لم تختر شيئًا":"حمّل "+(pics?n==1?"صورة واحدة":n==2?"صورتين":n<=10?n+" صور":n+" صورة":n==1?"مقطعًا واحدًا":n==2?"مقطعين":clips(n)));go[0].setEnabled(n>0);go[0].setAlpha(n>0?1:.5f);};
  TextView head=label("الكل",16,orange);head.setTypeface(bold);head.setMinHeight(dp(50));head.setPadding(dp(8),0,dp(10),0);head.setBackground(touch());head.setCompoundDrawablePadding(dp(12));
  head.setOnClickListener(v->{boolean full=true;for(boolean b:on)full&=b;Arrays.fill(on,!full);for(Runnable m:marks)m.run();count.run();});s.view(head);
  marks.add(()->{boolean full=true;for(boolean b:on)full&=b;head.setCompoundDrawables(null,null,tick(full),null);head.setSelected(full);});
  for(int i=0;i<all.size();i++){
   int n=i;JSONObject o=all.get(i);long sec=o.optLong("length");String title=o.optString("title");
   TextView t=label((i+1)+".  "+(title.isEmpty()?pics?"صورة":"مقطع":title)+(fresh.contains(o)?"":"  ·  محفوظ"),16,ink);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
   if(sec>0)t.setText(t.getText()+"  ·  "+time(sec));
   t.setMinHeight(dp(50));t.setPadding(dp(8),dp(4),dp(10),dp(4));t.setBackground(touch());t.setCompoundDrawablePadding(dp(12));
   t.setOnClickListener(v->{on[n]=!on[n];marks.get(0).run();marks.get(n+1).run();count.run();});
   marks.add(()->{t.setCompoundDrawables(null,null,tick(on[n]),null);t.setSelected(on[n]);});s.view(t);
  }
  LinearLayout line=box(true);go[0]=button("",true,()->{List<JSONObject> chosen=new ArrayList<>();for(int i=0;i<on.length;i++)if(on[i])chosen.add(all.get(i));s.dismiss();ask();Work.take(this,j,chosen);});
  add(line,go[0],2);add(line,button("إلغاء",false,s::dismiss),1);((LinearLayout)((View)s.body.getParent()).getParent()).addView(line,-1,-2);
  for(Runnable m:marks)m.run();count.run();s.show();
 }
 final Map<String,Card> cards=new HashMap<>();
 String shape="",lit;Runnable own;
 /** Shows what the list says; the cards are made anew only when one comes, goes or changes its state. */
 void sync(){
  StringBuilder b=new StringBuilder();int done=0;
  for(Work.Job j:Work.jobs){if(j.app())continue;b.append(j.id).append(j.state).append(' ');if(j.state==Work.DONE)done++;}
  if(!b.toString().equals(shape)){
   shape=b.toString();list.removeAllViews();cards.clear();
   List<Work.Job> order=new ArrayList<>();
   for(String s:new String[]{Work.RUN,Work.ASK,Work.DONE,Work.FAIL,Work.WAIT})for(Work.Job j:Work.jobs)if(j.state==s&&!j.app())order.add(j);
   int waits=0,all=Work.waiting(),show=all>3?2:3;
   for(Work.Job j:order){
    if(j.state==Work.WAIT&&++waits>show)continue;
    Card c=new Card();cards.put(j.id,c);add(list,c.view(j),0);
   }
   // a long list does not fill the page
   if(all>show){
    LinearLayout more=box(true);panel(more);more.setPadding(dp(6),dp(4),dp(12),dp(4));more.setMinimumHeight(dp(56));
    TextView t=label("و"+clips(all-show)+" في الانتظار",16,ink);t.setTypeface(bold);more.addView(t,new LinearLayout.LayoutParams(0,-2,1));
    TextView x=label("إلغاء الكل",15,red());x.setGravity(Gravity.CENTER);x.setMinHeight(dp(48));x.setPadding(dp(12),0,dp(12),0);x.setBackground(touch());
    x.setOnClickListener(v->new Sheet("إلغاء ما في الانتظار؟").buttons("إلغاء الكل",()->Work.drop(this),"رجوع").show());more.addView(x);add(list,more,0);
   }
   if(done>0){refresh();for(Work.Job j:order)if(j.state==Work.DONE&&!j.id.equals(lit)){if(lit!=null)mark.calm();lit=j.id;}}
   if(lit==null)lit="";
   rest();
  }else for(Card c:cards.values())c.show();
  int p=-1;for(Work.Job j:Work.jobs)if(j.state==Work.RUN&&!j.app())p=j.percent;
  mark.now(p);
  nav.progress(p);updates();
  if(Work.arrived&&Work.visible){Work.arrived=false;installUpdate();}
 }
 void report(Work.Job j){
  String text="الرابط: "+j.url+"\nالسبب: "+j.why+" ("+j.kind+")\nسحاب "+version+" · المحرك "+Engine.versionName(this)+" · أندرويد "+Build.VERSION.RELEASE+"\n";
  try{startActivity(new Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:support@jathr.studio?subject="+Uri.encode("سحاب: رابط لا يعمل")+"&body="+Uri.encode(text))));}
  catch(Exception e){snack("لا يوجد تطبيق بريد في الجوال.",null,null,null);}
 }
 // ---- the archive
 static class Film{boolean sound(){return type!=null&&type.startsWith("audio");}boolean video(){return type.startsWith("video");}boolean page(){return !video()&&!sound()&&!type.startsWith("image");}Uri uri;String name,url,type;long time,size,length;int item;boolean file;String form="";int at;boolean words(){return !form.isEmpty();}}
 final Set<String> hidden=new HashSet<>();
 String films="";int turn;
 JSONArray archive(){try{return new JSONArray(prefs.getString("archive","[]"));}catch(Exception e){return new JSONArray();}}
 void refresh(){
  int me=++turn;
  new Thread(()->{
   List<Film> all=new ArrayList<>();JSONArray a=archive();Map<String,int[]> seen=Play.seen(this);
   for(int i=a.length()-1;i>=0;i--){
    JSONObject o=a.optJSONObject(i);if(o==null)continue;
    Film f=new Film();f.uri=Uri.parse(o.optString("uri"));f.name=o.optString("name");f.url=o.optString("url");f.form=o.optString("form");f.item=o.optInt("item");f.file=o.optBoolean("file");f.time=o.optLong("time");f.size=o.optLong("size");f.length=o.optLong("length");
    try{f.type=getContentResolver().getType(f.uri);if(f.type==null)continue;}catch(Exception e){continue;}
    try(android.database.Cursor c=getContentResolver().query(f.uri,new String[]{"_size","duration","date_added"},null,null,null)){
     if(c!=null&&c.moveToFirst()){if(c.getLong(0)>0)f.size=c.getLong(0);if(c.getLong(1)>0)f.length=c.getLong(1)/1000;if(f.time==0)f.time=c.getLong(2)*1000;}
    }catch(Exception ignored){}
    int[] s=seen.get(f.uri.toString());if(s!=null){f.at=s[0];if(f.length==0)f.length=s[1]/1000;}
    all.add(f);
   }
   runOnUiThread(()->{if(me==turn&&!isDestroyed())films(all);});
  }).start();
 }
 static String count(int n){return n==1?"فيديو واحد":n==2?"فيديوهان":n<=10?n+" فيديوهات":n+" فيديو";}
 static String clips(int n){return n==1?"مقطع واحد":n==2?"مقطعان":n<=10?n+" مقاطع":n+" مقطعًا";}
 void films(List<Film> all){
  StringBuilder b=new StringBuilder().append(when(System.currentTimeMillis()).length()>0?Calendar.getInstance().get(Calendar.DAY_OF_YEAR):0);int n=0;long size=0;boolean mixed=false;
  for(Film f:all)if(!hidden.contains(f.uri.toString())){n++;size+=f.size;mixed|=!f.video();b.append(f.uri).append(f.name).append(f.at/1000);}
  if(b.toString().equals(films)&&history.getChildCount()>0)return;
  films=b.toString();history.removeAllViews();
  if(n==0){
   TextView t=label("ستظهر هنا ما تحمّله من فيديو وصوت وصور وملفات",15,ink);t.setGravity(Gravity.CENTER);t.setBackground(metal(false));t.setMinHeight(dp(92));add(history,t,0);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(48));p.gravity=Gravity.CENTER_HORIZONTAL;p.topMargin=dp(8);history.addView(getButton(),p);return;
  }
  TextView sum=label((mixed?n==1?"ملف واحد":n==2?"ملفان":n<=10?n+" ملفات":n+" ملف":count(n))+(size>0?"  ·  "+Engine.mb(size):""),14,night?0xffe4eefa:Color.WHITE);LinearLayout line=box(true);line.addView(sum,new LinearLayout.LayoutParams(0,-2,1));line.addView(getButton(),-2,dp(48));history.addView(line,-1,-2);
  for(Film f:all)if(!hidden.contains(f.uri.toString()))add(history,film(f),0);
 }
 View film(Film f){
  LinearLayout card=box(true);panel(card);card.setPadding(dp(2),dp(10),dp(10),dp(10));card.setMinimumHeight(dp(88));
  Thumb t=new Thumb(f.video());t.length(f.length);if(f.sound()||f.page()){t.pic.setImageDrawable(symbol(f.words()?TEXT:f.page()?PAGE:NOTE,30,Color.WHITE));t.pic.setScaleType(ImageView.ScaleType.CENTER);}else t.load(f.uri);card.addView(t,dp(104),dp(66));
  LinearLayout words=box(false);TextView name=label(f.name,16,ink);name.setTypeface(bold);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
  String d=when(f.time);TextView info=label(d+(d.isEmpty()||f.size==0?"":"  ·  ")+(f.size>0?Engine.mb(f.size):""),14,secondary());
  boolean left=f.at>0&&f.length>0&&f.at<f.length*950;
  TextView stop=label(left?"وقفت عند "+time(f.at/1000):"",14,orange);if(left)t.seen(f.at/(f.length*1000f));
  for(TextView x:left?new TextView[]{name,stop,info}:new TextView[]{name,info}){x.setPadding(dp(2),dp(2),dp(11),dp(2));words.addView(x,-1,-2);}
  card.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  card.addView(corner(DOTS,"خيارات "+f.name,()->menu(f)),dp(48),dp(48));
  String act=f.words()?"قراءة":f.video()||f.sound()?"تشغيل":"فتح";card.setContentDescription(act+" "+f.name);
  card.setOnClickListener(v->view(f));card.setOnLongClickListener(v->{menu(f);return true;});
  return new Swipe(card,()->remove(f));
 }
 void menu(Film f){
  Sheet s=new Sheet(f.name).line(f.words()?TEXT:f.page()?PAGE:PLAY,f.words()?"قراءة":f.video()||f.sound()?"تشغيل":"فتح",ink,()->view(f)).line(SHARE,"مشاركة",ink,()->share(f.uri,f.name,f.type));
  if((f.video()||f.sound())&&!f.url.isEmpty()||Words.get(this,f.url.isEmpty()?f.uri.toString():f.url,f.item)!=null)s.line(TEXT,"الترجمة والنص",ink,()->{
   String key=f.url.isEmpty()?f.uri.toString():f.url;if(Words.get(this,key,f.item)!=null)startActivity(Read.of(this,f.uri,f.name,key,f.item));
   else{if(f.item==0)start(f.url,"text");else{Work.fetch(this,f.url,f.item,f.name);}select(0);}
  });
  if(!f.words())s.line(BOX,"فتح بتطبيق آخر",ink,()->open(f.uri,f.type,false));
  s.line(PEN,"تغيير الاسم",ink,()->rename(f));
  if(!f.url.isEmpty()&&f.item==0&&!f.file)s.line(AGAIN,"تحميله من جديد",ink,()->{start(f.url,f.sound()?"audio":f.words()?"text":prefs.getInt("quality",0)>3?"best":quality(prefs));select(0);});
  s.line(BIN,"حذف من الجوال",red(),()->remove(f)).show();
 }
 void change(Film f,String name){
  synchronized(Work.class){
   JSONArray a=archive(),b=new JSONArray();
   for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;
    if(o.optString("uri").equals(f.uri.toString())){if(name==null)continue;try{o.put("name",name);}catch(JSONException ignored){}}
    b.put(o);}
   prefs.edit().putString("archive",b.toString()).commit();
  }
 }
 void rename(Film f){
  EditText e=field("الاسم");e.setCompoundDrawables(null,null,null,null);e.setText(f.name);e.setSelection(e.length());e.setInputType(1);
  LinearLayout frame=box(false);frame.setBackground(metal(false));frame.setPadding(dp(8),0,dp(8),0);frame.addView(e,-1,dp(52));
  new Sheet("تغيير الاسم").view(frame).buttons("حفظ",()->{
   String n=e.getText().toString().trim();if(n.isEmpty()||n.equals(f.name))return;
   try{
    String path=null;try(android.database.Cursor c=getContentResolver().query(f.uri,new String[]{"_display_name"},null,null,null)){if(c!=null&&c.moveToFirst())path=c.getString(0);}
    int dot=path==null?-1:path.lastIndexOf('.');
    ContentValues v=new ContentValues();v.put("_display_name",Work.file(n)+(dot<0?".mp4":path.substring(dot)));getContentResolver().update(f.uri,v,null,null);
   }catch(Exception ignored){} // a file from before a reinstall keeps its own name; the archive still shows the new one
   change(f,n);refresh();
  },"إلغاء").show();
 }
 /** Out of sight at once; out of the phone when «تراجع» is gone. */
 void remove(Film f){
  String key=f.uri.toString();hideSnack();hidden.add(key);refresh();
  snack("حُذف «"+f.name+"»","تراجع",()->{hidden.remove(key);refresh();},()->{
   try{getContentResolver().delete(f.uri,null,null);change(f,null);hidden.remove(key);pictures.remove(key);}
   catch(SecurityException e){
    // saved by a Sahab that was since removed: Android itself asks
    hidden.remove(key);
    if(Build.VERSION.SDK_INT>=30)try{startIntentSenderForResult(MediaStore.createDeleteRequest(getContentResolver(),Collections.singletonList(f.uri)).getIntentSender(),7,null,0,0,0);}catch(Exception ignored){}
    refresh();
   }
  });
 }
 protected void onActivityResult(int q,int result,Intent i){super.onActivityResult(q,result,i);refresh();}
 /** A card that a pull to the left deletes. */
 class Swipe extends FrameLayout{
  final View card;final Runnable out;float x,y;boolean pull;
  final int slop=ViewConfiguration.get(Main.this).getScaledTouchSlop();
  Swipe(View card,Runnable out){
   super(Main.this);this.card=card;this.out=out;
   LinearLayout under=box(true);under.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);GradientDrawable g=bg(0xffd63a2f);g.setCornerRadius(dp(R));under.setBackground(g);under.setPadding(dp(20),0,dp(20),0);
   ImageView i=new ImageView(Main.this);i.setImageDrawable(symbol(BIN,24,Color.WHITE));under.addView(i);TextView t=label("حذف",16,Color.WHITE);t.setTypeface(bold);under.addView(t);under.setVisibility(4);
   under.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   addView(under,new LayoutParams(-1,-1));addView(card,new LayoutParams(-1,-2));
  }
  protected void onMeasure(int w,int h){
   card.measure(w,MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));int hh=card.getMeasuredHeight();
   getChildAt(0).measure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(w),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(hh,MeasureSpec.EXACTLY));setMeasuredDimension(MeasureSpec.getSize(w),hh);
  }
  public boolean onInterceptTouchEvent(MotionEvent e){
   if(e.getAction()==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();pull=false;}
   else if(e.getAction()==MotionEvent.ACTION_MOVE){
    float dx=e.getRawX()-x,dy=e.getRawY()-y;
    if(dx<-slop&&-dx>1.5f*Math.abs(dy)){pull=true;x-=slop;getChildAt(0).setVisibility(0);getParent().requestDisallowInterceptTouchEvent(true);return true;}
   }
   return false;
  }
  public boolean onTouchEvent(MotionEvent e){
   if(!pull)return false;
   float dx=Math.min(0,e.getRawX()-x);
   if(e.getAction()==MotionEvent.ACTION_MOVE){card.setTranslationX(dx);getChildAt(0).setClipBounds(new Rect((int)(getWidth()+dx)-dp(R),0,getWidth(),getHeight()));}
   else if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL){
    pull=false;boolean go=e.getAction()==MotionEvent.ACTION_UP&&-dx>getWidth()*.35f;
    card.animate().translationX(go?-getWidth()-dp(20):0).setDuration(fx?180:0).withEndAction(()->{if(go)out.run();else getChildAt(0).setVisibility(4);}).start();
   }
   return true;
  }
 }
 TextView getButton(){TextView t=button(GET,"استلام",false,()->startActivity(Send.get(this)));t.setContentDescription("استلام من جوال قريب");t.setPadding(dp(16),0,dp(16),0);return t;}
 /** To a phone near by, or by any other app. */
 void share(Uri uri,String name,String type){
  Sheet s=new Sheet(name);LinearLayout l=box(true);
  for(int k=0;k<2;k++){boolean near=k==0;LinearLayout b=box(false);b.setGravity(Gravity.CENTER);b.setBackground(metal(near));b.setPadding(dp(6),dp(14),dp(6),dp(14));b.setMinimumHeight(dp(128));int col=near?Color.WHITE:ink;
   ImageView i=new ImageView(this);i.setImageDrawable(symbol(near?NEAR:SHARE,34,col));b.addView(i,dp(40),dp(40));TextView t=label(near?"جوال قريب":"تطبيق آخر",17,col);t.setTypeface(bold);t.setGravity(Gravity.CENTER);b.addView(t,-2,-2);TextView d=label(near?"فيه سحاب":"واتساب وغيره",13,near?0xffffffff:secondary());d.setGravity(Gravity.CENTER);d.setPadding(0,0,0,0);b.addView(d,-2,-2);
   b.setContentDescription(near?"إرسال إلى جوال قريب فيه سحاب":"مشاركة بتطبيق آخر");b.setOnClickListener(v->{s.dismiss();if(near)startActivity(Send.of(this,uri));else open(uri,type,true);});add(l,b,1);}
  s.view(l).show();
 }
 /** Where a saved thing opens: the player, the reader, or another app. */
 static Intent show(Context c,Uri uri,String name,String type,String url,int item,long length){
  if(type.startsWith("video")||type.startsWith("audio"))return new Intent(c,Watch.class).setData(uri).putExtra("name",name).putExtra("type",type).putExtra("url",url).putExtra("item",item).putExtra("length",length);
  if(type.equals("text/plain")||type.equals("application/x-subrip"))return Read.of(c,uri,name,url,item);
  return new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
 }
 void view(Film f){if(Play.now!=null&&Play.now.uri.equals(f.uri)&&!Play.playing())Play.play();view(f.uri,f.name,f.type,f.url,f.item,f.length);}
 void view(Uri uri,String name,String type,String url,int item,long length){
  try{startActivity(show(this,uri,name,type,url,item,length));}catch(Exception e){snack("لا يوجد تطبيق يفتح هذا الملف.",null,null,null);}
 }
 // ---- the small bar of a sound that goes on while its page is closed
 LinearLayout mini;TextView miniName;ImageView miniPlay;ProgressBar miniBar;
 final Runnable ear=this::mini,second=new Runnable(){public void run(){mini();if(Play.playing()&&Work.visible)clock.postDelayed(this,1000);}};
 void mini(){
  if(mini==null)return;boolean on=Play.now!=null&&(Play.now.sound()||Play.now.heard)&&Play.why.isEmpty();
  if(on!=(mini.getVisibility()==0)){mini.setVisibility(on?0:8);foot=on?152:84;root.setPadding(dp(14),dp(14),dp(14),dp(on?160:90));}
  if(!on)return;
  miniName.setText(Play.now.name);boolean p=Play.playing();
  if(!Boolean.valueOf(p).equals(miniPlay.getTag())){miniPlay.setTag(p);miniPlay.setImageDrawable(symbol(p?PAUSE:PLAY,22,Color.WHITE));miniPlay.setContentDescription(p?"إيقاف":"تشغيل");clock.removeCallbacks(second);if(p)clock.postDelayed(second,1000);}
  miniBar.setProgress((int)(Play.at()*100L/Math.max(1,Play.length())));
 }
 void miniBar(){
  mini=box(true);GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,night?new int[]{0xfa3b5273,0xfa22365a}:new int[]{0xfcffffff,0xfae3f0fb});g.setCornerRadius(dp(24));g.setStroke(dp(1),night?0x66d9ebff:0xffffffff);
  mini.setBackground(g);mini.setElevation(dp(8));mini.setPadding(dp(4),dp(6),dp(7),dp(6));mini.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  miniPlay=new ImageView(this);miniPlay.setScaleType(ImageView.ScaleType.CENTER);miniPlay.setBackground(metal(true));miniPlay.setOnClickListener(v->Play.toggle());mini.addView(miniPlay,dp(50),dp(50));
  LinearLayout words=box(false);miniName=label("",15,ink);miniName.setTypeface(bold);miniName.setMaxLines(1);miniName.setEllipsize(android.text.TextUtils.TruncateAt.END);miniName.setPadding(dp(4),0,dp(10),dp(4));words.addView(miniName,-1,-2);
  miniBar=bar();LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(-1,dp(6));b.setMargins(dp(4),0,dp(10),0);words.addView(miniBar,b);
  mini.addView(words,new LinearLayout.LayoutParams(0,-2,1));mini.addView(corner(CROSS,"إغلاق المشغّل",Play::close),dp(48),dp(50));
  mini.setOnClickListener(v->{Play.Track t=Play.now;if(t!=null)view(t.uri,t.name,t.type,t.url,t.item,t.length);});
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);p.setMargins(dp(14),0,dp(14),dp(82));area.addView(mini,p);mini.setVisibility(8);foot=84;mini();
 }
 void open(Uri uri,String type,boolean share){
  try{startActivity(share?Work.send(uri,type):new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}
  catch(Exception e){snack("لا يوجد تطبيق يفتح هذا الملف.",null,null,null);}
 }
 // ---- the page
 public void onCreate(Bundle b){
  super.onCreate(b);
  look();
  if(!prefs.contains("speed")&&prefs.contains("parts"))prefs.edit().putInt("speed",new int[]{0,0,1,2}[Math.max(0,Math.min(3,prefs.getInt("parts",2)))]).apply();
  if(prefs.contains("feed"))prefs.edit().remove("feed").apply();
  try{android.content.pm.PackageInfo self=getPackageManager().getPackageInfo(getPackageName(),0);version=self.versionName;code=self.getLongVersionCode();}catch(Exception e){throw new IllegalStateException(e);}
  if(prefs.getLong("ready",0)>0&&prefs.getLong("ready",0)<=code){prefs.edit().remove("ready").apply();Engine.wipe(Engine.ready(this).getParentFile());}
  Work.load(this);Play.ears.add(ear);own=this::sync;Work.screen=own;
  render();if(b==null)receive(getIntent());
 }
 protected void onDestroy(){Play.ears.remove(ear);if(Work.screen==own)Work.screen=null;super.onDestroy();}
 protected void onPause(){super.onPause();Work.visible=false;hideSnack();}
 void hint(String s,boolean bad){hint.setText(s);hint.setTextColor(bad?(night?0xffffb08a:0xff8f2a08):secondary());hint.setTypeface(bad?bold:medium);if(bad)hint.announceForAccessibility(s);}
 void rest(){hint(quality(prefs).equals("text")?"يُحفظ الكلام المكتوب دون الفيديو":quality(prefs).equals("audio")?"سيُحفظ الصوت وحده دون الصورة":busy()?"يكمل التحميل ولو خرجت من سحاب":"أسرع طريقة: شارك الفيديو من أي تطبيق إلى سحاب",false);}
 void render(){
  String old=input==null?"":input.getText().toString();int seen=scroll==null?0:scroll.getScrollY();
  hideSnack();shape="";films="";
  look();
  FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  sky=new Sky();stage.addView(sky);LinearLayout shell=box(false);stage.addView(shell);
  shell.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  area=new FrameLayout(this);shell.addView(area,new LinearLayout.LayoutParams(-1,0,1));
  scroll=new ScrollView(this);area.addView(scroll,-1,-1);
  root=box(false);root.setPadding(dp(14),dp(14),dp(14),dp(90));scroll.addView(root);
  head=new FrameLayout(this);head.setClipChildren(false);root.setClipChildren(false);root.addView(head,-1,dp(122));
  mark=new Mark();FrameLayout.LayoutParams m=new FrameLayout.LayoutParams(dp(190),dp(116),Gravity.TOP|Gravity.CENTER_HORIZONTAL);mark.setPivotX(dp(95));mark.setPivotY(0);head.addView(mark,m);
  section=label("",24,Color.WHITE);section.setTypeface(bold);section.setShadowLayer(dp(3),0,dp(1),0x55102a48);section.setMaxLines(1);section.setAutoSizeTextTypeUniformWithConfiguration(14,26,1,2);
  head.addView(section,new FrameLayout.LayoutParams((getResources().getDisplayMetrics().widthPixels-dp(28))/2-dp(46),dp(50),Gravity.TOP|Gravity.RIGHT));
  head.addView(themeButton(),new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.LEFT));

  home=box(false);add(root,home,0);
  LinearLayout line=box(true);panel(line);line.setPadding(dp(5),dp(4),dp(4),dp(4));
  input=field("رابط الفيديو");input.setText(old);line.addView(input,new LinearLayout.LayoutParams(0,dp(50),1));
  TextView paste=button("لصق",true,()->clip(true));paste.setMinHeight(dp(48));paste.setElevation(dp(2));paste.setMinWidth(dp(68));line.addView(paste);add(home,line,0);
  add(home,seg(new Object[]{"أفضل","1080","720","480",symbol(NOTE,23,Color.WHITE),symbol(TEXT,23,Color.WHITE)},new String[]{"أفضل جودة","جودة 1080","جودة 720","جودة 480","صوت فقط","نص فقط"},prefs.getInt("quality",0),i->{prefs.edit().putInt("quality",i).apply();rest();}),0);
  TextView go=button(DOWN,"تحميل",true,this::download);go.setTextSize(20);go.setMinHeight(dp(60));add(home,go,0);
  hint=label("",15,secondary());hint.setGravity(Gravity.CENTER);add(home,hint,0);
  list=box(false);home.addView(list,-1,-2);
  history=box(false);add(root,history,0);

  settings=box(false);add(root,settings,0);
  LinearLayout speed=group("التحميل");
  pick(speed,"speed","السرعة",new Drawable[]{signs(BOLT,1,Color.WHITE),signs(BOLT,2,Color.WHITE),signs(BOLT,3,Color.WHITE)},new String[]{"عادية","سريعة","أسرع"},1,()->{});
  toggle(speed,"now","التحميل فور المشاركة");toggle(speed,"subs","ترجمة داخل الفيديو إن وُجدت",0);
  LinearLayout look=group("المظهر والحركة");
  pick(look,"mode","المظهر",new Drawable[]{symbol(AUTO),symbol(SUN),symbol(MOON)},new String[]{"تلقائي","صباحي","مسائي"},0,()->clock.postDelayed(this::render,fx?320:0));
  toggle(look,"motion","حركة السحب");toggle(look,"fx","المؤثرات البصرية");
  LinearLayout play=group("المشغّل");toggle(play,"behind","الفيديو يكمل صوتًا عند قفل الشاشة");toggle(play,"next","التالي من القائمة يبدأ وحده");toggle(play,"float","نافذة صغيرة عند الخروج من سحاب");
  LinearLayout up=group("تحديثات سحاب");
  toggle(up,"auto","فحص يومي عند فتح التطبيق");toggle(up,"wifi","تنزيل التحديث عبر Wi-Fi فقط");
  updateBox=box(false);updateShape="";up.addView(updateBox);
  about();

  nav=new Bar(page);FrameLayout.LayoutParams foot=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);foot.setMargins(dp(14),0,dp(14),dp(12));area.addView(nav,foot);miniBar();
  setContentView(stage);rest();sync();refresh();select(page,false);
  if(seen>0)scroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
   public void onLayoutChange(View v,int a,int b,int c,int d,int e,int f,int g,int h){v.removeOnLayoutChangeListener(this);v.scrollTo(0,seen);}
  });
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void afterTextChanged(android.text.Editable e){rest();}
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
  });
 }
 String previous="";boolean readClip,given;
 void receive(Intent i){
  String act=String.valueOf(i.getAction()),link=i.getStringExtra("link");
  if(act.matches("page[0-2]"))select(act.charAt(4)-'0');
  else if(act.equals("install")){select(2);if(fetched())installUpdate();}
  else if(link!=null&&(act.equals("add")||act.equals("fill"))){
   given=true;select(0);
   if(act.equals("add"))for(String l:Engine.links(link))start(l);else{previous=link;input.setText(link);}
  }
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);receive(i);}
 protected void onResume(){super.onResume();Work.visible=true;Work.seen(this);readClip=!given;given=false;refresh();sync();mini();Work.go(this);
  if(waitingPermission){waitingPermission=false;if(getPackageManager().canRequestPackageInstalls())installUpdate();else{news="لم يُسمح لسحاب بالتثبيت.";updates();}}
  else checkUpdate(false);
 }
 public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f&&readClip){readClip=false;clip(false);}}
 void clip(boolean manual){
  CharSequence text=null;
  try{ClipData c=getSystemService(ClipboardManager.class).getPrimaryClip();if(c!=null&&c.getItemCount()>0)text=c.getItemAt(0).getText();}catch(Exception ignored){}
  String link=String.join(" ",Engine.links(text));
  if(link.isEmpty()){if(manual)hint(text==null?"انسخ رابط الفيديو أولًا ثم الصقه.":"ما نسخته ليس رابطًا.",true);return;}
  if(manual||!previous.equals(link)){previous=link;input.setText(link);input.setSelection(0);}
 }
 void download(){
  List<String> all=Engine.links(input.getText());
  if(all.isEmpty()){hint("ضع رابط الفيديو أولًا.",true);return;}
  boolean one=false;for(String l:all)one|=start(l);
  if(one){previous=String.join(" ",all);input.setText("");rest();}
 }
 boolean start(String link){return start(link,quality(prefs));}
 boolean start(String link,String q){
  mark.spark();ask();
  if(!Work.add(this,link,q)){hint("هذا الرابط في القائمة.",true);return false;}
  rest();return true;
 }
 /** Asks once for notifications, at the first download. */
 void ask(){
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!prefs.getBoolean("asked",false)){
   prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
  }
 }
}
