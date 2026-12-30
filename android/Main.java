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

public class Main extends Archive {
 int page;
 LinearLayout root,home,list,carry;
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
 static final String[] tabs={"الرئيسية","الأرشيف","النقل","الإعدادات"};
 static final int[] tabIcons={HOME,BOX,NEAR,TUNE};
 static final String[] qualities={"best","1080","720","480"};
 /** What is wanted of a link: the video in a quality, only its sound, only its words, or the files of a page. */
 static final String[] kinds={"video","audio","text","files"};
 static String quality(SharedPreferences p){int k=p.getInt("kind",0);return k>0&&k<4?kinds[k]:qualities[Math.max(0,Math.min(3,p.getInt("quality",0)))];}
 static String video(SharedPreferences p){return qualities[Math.max(0,Math.min(3,p.getInt("quality",0)))];}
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
  boolean dot;void dot(boolean on){if(on!=dot){dot=on;getChildAt(3).setContentDescription(tabs[3]+(on?"، يتوفر تحديث":""));invalidate();}}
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
    if(i==3&&dot){Paint d=new Paint(1);d.setColor(on>.5f?Color.WHITE:accent);c.drawCircle(x-dp(1),mid-dp(9),dp(4),d);}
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
  hideSnack();if(n!=1||go){stop();stop();}
  nav.move(n);page=n;
  home.setVisibility(n==0?0:8);history.setVisibility(n==1?0:8);carry.setVisibility(n==2?0:8);settings.setVisibility(n==3?0:8);if(n==2)moves();
  if(n>0)section.setText(tabs[n]);
  if(shrink!=null)shrink.cancel();float to=n==0?0:1;
  if(!go||!fx||small==to)head(to);
  else{shrink=android.animation.ValueAnimator.ofFloat(small,to);shrink.setDuration(260);shrink.setInterpolator(new android.view.animation.DecelerateInterpolator());shrink.addUpdateListener(a->head((float)a.getAnimatedValue()));shrink.start();}
  if(!go)return;
  scroll.scrollTo(0,0);
  View body=n==0?home:n==1?history:n==2?carry:settings;
  if(fx){body.setAlpha(.45f);body.animate().alpha(1).setDuration(230).start();}
 }
 // ---- from one phone to another
 String moved="";
 void moves(){
  JSONArray a=Near.past(this);String now=a.toString()+Calendar.getInstance().get(Calendar.DAY_OF_YEAR);if(now.equals(moved))return;moved=now;carry.removeAllViews();
  add(carry,pair(new int[]{PUT,GET},new String[]{"إرسال","استلام"},new String[]{"أي شيء من جوالك","من جوال قريب"},150,k->startActivity(k==0?Send.of(this,null):Send.get(this))),0);
  if(a.length()==0){TextView t=label("بلا إنترنت، مباشرة بين الجوالين.\nفي الجوال الآخر افتح سحاب والمس «النقل».",15,night?0xffe4eefa:Color.WHITE);t.setLineSpacing(0,1.25f);t.setGravity(Gravity.CENTER);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(22);carry.addView(t,p);return;}
  TextView h=label("آخر ما نُقل",17,night?orange:Color.WHITE);h.setTypeface(bold);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(12);carry.addView(h,q);
  for(int i=a.length()-1;i>=0;i--){
   JSONObject o=a.optJSONObject(i);if(o==null)continue;boolean out=o.optBoolean("out");int n=o.optInt("n");String who=o.optString("who"),what=n==1?o.optString("name"):o.optBoolean("pics")?n==2?"صورتان":n<=10?n+" صور":n+" صورة":files(n);
   LinearLayout c=box(true);panel(c);c.setPadding(dp(12),dp(10),dp(12),dp(10));ImageView s=new ImageView(this);s.setImageDrawable(symbol(out?PUT:GET,22,out?orange:night?0xff7fc0ff:0xff1c6fc0));s.setScaleType(ImageView.ScaleType.CENTER);s.setBackground(metal(false));c.addView(s,dp(46),dp(46));
   LinearLayout w=box(false);TextView x=label((out?"إلى ":"من ")+(who.isEmpty()?"جوال قريب":who),16,ink),y=label(what,14,secondary()),z=label("  ·  "+Engine.mb(o.optLong("size")),14,secondary());x.setTypeface(bold);x.setPadding(dp(4),0,dp(12),0);w.addView(x,-1,-2);
   LinearLayout under=box(true);under.setPadding(0,0,dp(12),0);y.setPadding(0,dp(2),0,dp(2));z.setPadding(0,dp(2),0,dp(2));for(TextView t:new TextView[]{x,y}){t.setMaxLines(1);t.setEllipsize(android.text.TextUtils.TruncateAt.END);}under.addView(y,-2,-2);under.addView(z,-2,-2);w.addView(under,-1,-2);c.addView(w,new LinearLayout.LayoutParams(0,-2,1));
   TextView d=label(when(o.optLong("time")).replaceFirst(" \\d+:.*",""),13,secondary());z.setMaxLines(1);z.measure(0,0);d.measure(0,0);y.setMaxWidth(Math.max(dp(40),getResources().getDisplayMetrics().widthPixels-dp(150)-z.getMeasuredWidth()-d.getMeasuredWidth()));c.addView(d,-2,-2);add(carry,c,0);
  }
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
 /** What is known of a newer version, or null. */
 JSONObject newer(){try{JSONObject u=new JSONObject(prefs.getString("update","{}"));return u.optLong("versionCode")>code?u:null;}catch(JSONException e){return null;}}
 boolean fetched(){JSONObject u=newer();return u!=null&&prefs.getLong("ready",0)==u.optLong("versionCode")&&Engine.ready(this).exists();}
 void checkUpdate(boolean manual){
  if(updating||Work.update()!=null)return;
  if(!manual&&(prefs.getInt("auto",1)==0||System.currentTimeMillis()-prefs.getLong("checked",0)<6*3600000L))return;
  updating=true;news="يتحقق…";updates();
  new Thread(()->{
   String engine=Engine.renew(this)?"تجدد محرك التحميل. ":"",said="";JSONObject found=null;
   try{
    found=Fresh.look(this);
    if(newer()==null)said="لديك أحدث إصدار.";
   }catch(Exception e){
    said=e instanceof FileNotFoundException?"لم يُنشر أي إصدار بعد.":!Engine.online(this)||e instanceof UnknownHostException||e instanceof SocketException||e instanceof SocketTimeoutException?"لا يوجد اتصال بالإنترنت.":"تعذّر التحقق. حاول بعد قليل.";
   }
   String text=engine+said;JSONObject j=found;
   runOnUiThread(()->{
    updating=false;news=text;if(isFinishing()||isDestroyed())return;
    updates();
    if(!manual&&j!=null&&newer()!=null&&page!=3)snack("يتوفر سحاب "+j.optString("versionName"),"عرض",()->{select(3);scroll.post(()->scroll.requestChildFocus(updateBox,updateBox));},null);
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
  if(j.state==Work.FAIL){boolean mute=j.words()&&"words".equals(j.kind);add(foot,button(mute?DOWN:AGAIN,mute?"حمّل الفيديو":"أعد المحاولة",true,()->{if(mute){j.q=video(prefs);j.lang="";j.form="";}Work.retry(this,j);}),1);}
  else{
   upBar=bar();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(8));p.setMargins(dp(6),dp(8),dp(6),dp(4));updateBox.addView(upBar,p);
   upPercent=label("",22,ink);upPercent.setTypeface(bold);foot.addView(upPercent,new LinearLayout.LayoutParams(0,-2,1));
  }
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(60),dp(50));cp.setMargins(dp(4),dp(5),dp(3),dp(5));foot.addView(tap(CROSS,"إلغاء",false,()->Work.cancel(this,j)),cp);updateBox.addView(foot);progress(j);
 }
 void progress(Work.Job j){
  upLine.setText(j.state==Work.FAIL?j.why:j.state==Work.WAIT?(Work.running?j.percent>0?"توقف عند "+j.percent+"%، ويكمل بعد تحميل روابطك":"يبدأ بعد تحميل روابطك":"يبدأ الآن…"):j.line);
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
 String text(String name){try(InputStream in=getAssets().open(name)){ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))>0)o.write(b,0,n);return o.toString("UTF-8");}catch(IOException e){return "";}}
 /** What others made and Sahab stands on. */
 void licences(){
  Sheet s=new Sheet("التراخيص");LinearLayout row=box(true);
  for(String n:new String[]{"GPL-3","LGPL-2.1","Apache-2.0"})add(row,button(n,false,()->{Sheet f=new Sheet(n);TextView t=label(text("licences/"+n+".txt"),13,ink);t.setTextDirection(View.TEXT_DIRECTION_LTR);t.setGravity(Gravity.LEFT);t.setTextIsSelectable(true);f.view(t).show();}),1);
  for(String part:text("licences.txt").trim().split("\n\n")){String[] p=part.split("\n",2);if(p.length==1){s.view(label(p[0],15,ink));continue;}TextView h=label(p[0],16,ink);h.setTypeface(bold);h.setPadding(0,dp(10),0,0);s.view(h);TextView t=label(p[1],14,secondary());t.setLineSpacing(dp(3),1);android.text.util.Linkify.addLinks(t,android.text.util.Linkify.WEB_URLS|android.text.util.Linkify.EMAIL_ADDRESSES);t.setLinkTextColor(orange);s.view(t);}
  s.view(row).show();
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
  TextView right=label("احفظ ما تملكه أو ما أذن لك صاحبه. لا يفتح سحاب المحتوى المدفوع ولا المحمي.\nبلا إعلانات ولا حساب، ولا يجمع شيئًا عنك. يعدّ الجوالات التي تستعمله مرة في اليوم، دون اسم ولا رقم ولا رابط. وإن سجّلت الدخول في موقع بقي دخولك في جوالك.",14,secondary());right.setGravity(Gravity.CENTER);right.setLineSpacing(dp(3),1);right.setPadding(dp(8),0,dp(8),dp(10));card.addView(right);
  add(card,button("التراخيص",false,this::licences),0);
  TextView news=label("6.6   اكتب النص من الصوت: زر تحت الفيديو أو الصوت الذي لا نص له، يسمع الكلام العربي ويكتبه على جوالك وبلا إنترنت، فتبحث فيه وتقرؤه ويظهر على الشاشة.\n•  صحّح أي سطر بلمس القلم بجانبه.\n•  احفظ في سحاب ملفًا من تليجرام أو أي تطبيق: شاركه واختر سحاب.\n•  روابط تليجرام: تحميل من القنوات العامة، ورسالة واضحة لما لا يُحمَّل.\n\n6.5   أوقف التحميل وأكمله من مكانه، أو أجّله إلى الواي فاي أو الليل بلمس الساعة.\n•  «النقل» صار قسمًا في الشريط: إرسال واستلام بين جوالين بلا إنترنت.\n•  المجلد الخاص: لا يفتحه إلا بصمتك أو قفل جوالك. تجده في خيارات الملف.\n•  فصول الفيديو تحت المشغّل: اذهب إلى الفصل أو احفظه وحده.\n•  «شغّل الكل» للمجموعات، ومؤقت النوم للفيديو أيضًا.\n•  زر سحاب في إعدادات جوالك السريعة: يحمّل الرابط الذي نسخته. أضفه من الإعدادات.\n•  الأصوات باسمها وصورتها في تطبيقات الموسيقى.\n•  إن كان الرابط في أرشيفك يخبرك قبل أن يحمّله ثانية.\n\n6.4   صار سحاب يعدّ الجوالات التي تستعمله، دون أن يعرف أصحابها ولا ما يحفظونه. وتستطيع إيقاف ذلك من الإعدادات.\n•  تابِع قناة أو قائمة، فيخبرك سحاب حين ينزل فيها جديد، أو يحفظه وحده.\n•  يظهر اسم الرابط القصير أسرع، وتُعرض مقاطع مقالات باندكامب.\n•  ملفات الصفحة تظهر بأسمائها، فتختار واحدًا أو أكثر، ومنها ما تخفيه الصفحة خلف زر أو عدّاد.\n•  تحميل أسرع للملفات الكبيرة، و«شاهد الآن» قبل أن يكتمل الفيديو.\n•  كرّر جزءًا من الفيديو أو الصوت: اسحب بدايته ونهايته، واختر كم مرة.\n•  اضغط مطوّلًا على أي رمز ليظهر اسمه.\n•  «المساعدة» في أول الإعدادات: أجوبة الأسئلة ودليل الرموز.\n\n6.3   يظهر اسم الرابط وصورته أسرع، ويعرف سحاب ما في المواقع التي لا تفتح إلا لمتصفح، مثل باندكامب.\n\n6.2   عند المشاركة يعرف سحاب ما في الرابط ويعرض اسمه، ويبهت ما ليس فيه. ولا تنتظر الفحص: اختر متى شئت.\n\n6.1   إشعار حين تتوفر نسخة جديدة من سحاب، ولو كان مغلقًا. مرة واحدة لكل نسخة، ويمكن إيقافه من الإعدادات.\nروابطك أولًا: لا تنتظر حتى ينتهي تنزيل تحديث سحاب.\nبطاقة ما حُفظ تغادر الرئيسية حين تعود إليها، وعليها × لإخفائها. ولا يعرض سحاب رابطًا أعطيته له من قبل.\n\n6.0   سجّل الدخول في موقع يتطلبه، في صفحته نفسها داخل سحاب، فيحفظ لك ما يراه حسابك. يظهر الزر على بطاقة التحميل، والخروج من الإعدادات.\nإصلاح زر × الذي كان لا يزيل البطاقة أحيانًا.\n\n5.9   محرك أقوى: يخاطب المواقع كما يخاطبها المتصفح، فيفتح مواقع كانت ترفضه مثل ديلي موشن. وإن رفض موقع الرابط أول مرة، يجرّب بهذه الطريقة وحده.\nمقاطع السلسلة أقصر من حد واتساب بثانية، فلا يضيع شيء بين مقطع وآخر.\n\n5.8   المقص في المشغّل صار محررًا بسيطًا: احفظ مقطعًا، أو احذف أجزاء من الوسط، أو قسّم الفيديو إلى سلسلة لحالة واتساب تُقص عند نهاية الجملة أو السكوت.\n\n5.7   «نجاح الروابط» في الإعدادات: كم رابطًا نجح من أول مرة في كل موقع. يبقى العدّ في جوالك.\nإن تعطل محرك متجدد، يعود سحاب وحده إلى المحرك السليم.\nللتحديثات عنوان ثانٍ إن تعذّر الأول.\n\n5.6   نقل أسرع بين الجوالين، خصوصًا الصور الكثيرة، مع سطر يبين سبب البطء إن حدث.\nنسخة من سحاب للجوالات القديمة (32 بت)، ويحدّث كل جوال نفسه بالنسخة التي تناسبه.\nعلامات المشغل انتقلت إلى أعلى الفيديو فلا تغطيه.\n\n5.5   أرسل أي شيء من جوالك إلى جوال قريب: صور وفيديو وتطبيقات وملفات، ومن أي تطبيق بزر المشاركة. والتطبيق الذي يصلك يُثبَّت بلمسة.\n\n5.4.2   في المشغل: اضغط مطوّلًا يسار الفيديو ليسرع، ويمينه ليرجع، واسحب إصبعك وأنت ضاغط لتزيد السرعة أو تنقصها.\nإصلاح فيديوهات من تيك توك كانت تنزل بموسيقى بدل صوتها. حمّلها من جديد من قائمة الملف في الأرشيف.\n«حفظ الصوت وحده» يأخذ صوت الفيديو المحفوظ نفسه وبلا إنترنت، وإن كان مع الفيديو موسيقى منفصلة كما في تيك توك، يسألك أيهما تريد.\n\n5.4.1   جلب النص من مواقع كان سحاب يقول إنه لا نص فيها، مثل النص الآلي في تيك توك.\n\n5.4   إصلاح فيديوهات تيك توك ومواقع أخرى كانت ترفض التحميل: إن رفض الموقع، يجرّب سحاب نسخة أخرى من الفيديو، ثم يفتح الصفحة بمتصفح الجوال.\nقص مقطع من فيديو أو صوت وحفظه وحده. وتصغير الملف للإرسال إلى 16 أو 50 م.ب أو نصف الحجم.\n\n5.3   مكتبة مرتبة: كل قائمة تحمّلها مجموعة وحدها وتكمل من حيث وقفت، ومجموعات تصنعها أنت. بحث في الأسماء وداخل الكلام. ضغط مطوّل يختار أكثر من ملف. وصفحة للمساحة. وتحميل كل ملفات PDF أو Word أو غيرها من صفحة واحدة. واختيار واضح: فيديو أو صوت أو نص أو ملفات. والقوائم تعرض صور مقاطعها.\n\n5.2   إرسال من سحاب إلى سحاب مباشرة دون إنترنت. وتكرار مقطع، والتالي من القائمة وحده، وحفظ لقطة من الفيديو.\n\n5.1   مشغّل فيديو وصوت يتذكر مكانك، والنص يمشي مع الكلام. سحب للتقديم والصوت والإضاءة. نافذة صغيرة فوق التطبيقات، والصوت يكمل والشاشة مقفلة، وصورة مصغّرة عند تمرير الشريط، وطرق لعرض الفيديو، وعرضه على شاشة خارجية. وتضيف ملف ترجمة من جوالك وتضبط توقيته. وحفظ النص والترجمة وحدهما.\n\n5.0   قوائم التشغيل: الكل أو ما تختاره. صور وملفات. وترجمة داخل الفيديو، وبرق في السحابة ما دام التحميل يعمل.\n\n4.6   تحميل الصوت وحده. شريط تقدّم للتحديث ويكمل في الخلفية، وتقدّم لتجهيز المحرك والحفظ\n\n4.5   يبدأ التحميل فور المشاركة، وعدة روابط معًا، ويكمل ما انقطع. أرشيف بالصور مع حذف وتراجع. محرك يتحدّث وحده.\n\n4.3   يكمل التحميل بعد الخروج من سحاب، وزر للإلغاء\n\n4.2   محرك تحميل أحدث\n\n4.1   التحديث من داخل التطبيق",15,ink);
  news.setVisibility(8);news.setLineSpacing(dp(3),1);
  TextView more=button("ما الجديد   ▾",false,null);
  more.setOnClickListener(v->{boolean on=news.getVisibility()!=0;news.setVisibility(on?0:8);more.setText(on?"ما الجديد   ▴":"ما الجديد   ▾");});
  add(card,more,0);card.addView(news);
 }
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 public void onBackPressed(){if(page==1&&back())return;if(page!=0)select(0);else super.onBackPressed();}
 // ---- the downloads on the home page
 class Card{
  ImageView put;
  Work.Job job;View hold;TextView name,line,percent,early;ProgressBar bar;Thumb pic;
  LinearLayout view(Work.Job j){
   job=j;LinearLayout card=box(false);panel(card);card.setPadding(dp(12),dp(12),dp(12),dp(12));
   LinearLayout top=box(true);boolean done=j.state==Work.DONE,plays=done&&(j.video()||j.type.startsWith("audio"));pic=new Thumb(plays);top.addView(pic,dp(88),dp(58));
   // saved: its picture opens it, as in the archive
   if(done){
    if(!j.video()&&!j.type.startsWith("image")&&!j.type.startsWith("audio")){pic.pic.setImageDrawable(symbol(j.words()?TEXT:PAGE,28,Color.WHITE));pic.pic.setScaleType(ImageView.ScaleType.CENTER);}
    card.setContentDescription((j.words()?"قراءة ":plays?"تشغيل ":"فتح ")+j.name());card.setOnClickListener(v->{if(j.uri!=null)Main.this.view(j.uri,j.title,j.type,j.series()?"":j.url,j.series()?0:j.item,j.series()?0:j.length);});
   }
   LinearLayout words=box(false);name=label("",16,ink);name.setTypeface(bold);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
   line=label("",14,j.state==Work.FAIL?red():j.state==Work.DONE?green():j.state==Work.HOLD?orange:secondary());
   for(TextView t:new TextView[]{name,line}){t.setPadding(dp(4),dp(2),dp(11),dp(2));words.addView(t,-1,-2);}
   String answer=j.state==Work.FAIL&&!j.edit()&&!j.app()?Help.of(j.kind):null;
   if(answer!=null){TextView w=label("لماذا؟ وماذا أفعل؟",14,orange);w.setTypeface(bold);w.setPaintFlags(w.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);w.setPadding(dp(4),0,dp(11),0);w.setMinHeight(dp(40));w.setGravity(Gravity.CENTER_VERTICAL);w.setBackground(touch());w.setOnClickListener(v->startActivity(Help.at(Main.this,answer)));words.addView(w,-2,-2);}
   top.addView(words,new LinearLayout.LayoutParams(0,-2,1));
   if(done)top.addView(corner(SHARE,j.series()?"شارك الكل":"مشاركة",()->{
    if(!j.series()){share(j.uri,j.title,j.type);return;}
    List<Film> l=new ArrayList<>();for(Uri u:j.pieces){Film f=new Film();f.uri=u;f.name=j.title;f.type=j.type;f.url="";l.add(f);}share(l);}),dp(46),dp(48));
   if((j.state==Work.RUN||j.state==Work.HOLD||j.state==Work.WAIT)&&!j.edit()){put=corner(CLOCK,"تأجيل",()->Main.this.later(w->Work.later(Main.this,j,w)).show());top.addView(put,dp(46),dp(48));}
   top.addView(corner(CROSS,done?"إخفاء البطاقة، ويبقى الملف في الأرشيف":j.state==Work.RUN||j.state==Work.HOLD?"إلغاء":"إزالة من القائمة",()->Work.cancel(Main.this,j)),dp(48),dp(48));
   card.addView(top);
   if(j.state==Work.ASK&&Follow.can(j)){
    boolean is=Follow.of(Main.this,j.url)!=null,row=j.url.matches(".*([?&]list=|/playlists?[/?]|/sets/|/album/|/showcase/).*");
    add(card,button(is?OK:BELL,is?"تتابعها":row?"تابِع القائمة":"تابِع القناة",false,()->{
     if(Follow.of(Main.this,j.url)!=null){mine();return;}ask();
     if(!Follow.add(Main.this,j)){snack("تتابع "+Follow.MOST+"، وهذا أقصى عدد. ألغِ واحدة لتضيف غيرها.","متابعاتي",Main.this::mine,null);return;}
     shape="";sync();snack("يخبرك سحاب حين ينزل فيها جديد.","تراجع",()->{Follow.One f=Follow.of(Main.this,j.url);if(f!=null)Follow.drop(Main.this,f);shape="";sync();},null);
    }),0);
   }
   LinearLayout foot=box(true);
   if(j.state==Work.RUN||j.state==Work.HOLD){
    bar=bar();if(j.state==Work.HOLD)bar.setProgressTintList(android.content.res.ColorStateList.valueOf(night?0xff9fb2cb:0xff7f97b3));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(8));p.setMargins(dp(2),dp(12),dp(2),dp(4));card.addView(bar,p);
    percent=label("",22,ink);percent.setTypeface(bold);foot.addView(percent,new LinearLayout.LayoutParams(0,-2,8));
    early=button(PLAY,"شاهد الآن",true,()->{
     Runnable go=()->{if(Early.can(j))startActivity(Early.show(Main.this,j));};
     if(Early.more(j)&&!Follow.wifi(Main.this))snack("تُعرض نسخة أخف، وتستهلك من بياناتك فوق التحميل.","شاهد",go,null);else go.run();});early.setVisibility(8);add(foot,early,16);
    hold=j.state==Work.HOLD?tap(DOWN,"أكمل التحميل",true,()->Work.resume(Main.this,j)):tap(PAUSE,"إيقاف مؤقت",false,()->Work.pause(Main.this,j));
    LinearLayout.LayoutParams h=new LinearLayout.LayoutParams(dp(60),dp(50));h.setMargins(dp(4),dp(5),dp(3),dp(5));foot.addView(hold,h);
   }else if(j.state==Work.WAIT&&!Work.ready(j))add(foot,button(DOWN,"ابدأ الآن",false,()->Work.later(Main.this,j,"")),1);
   else if(j.state==Work.FAIL){
    boolean site=!j.edit()&&Sites.can(j.url),asks=site&&"login".equals(j.kind),maybe=site&&!asks&&Sites.known(Sites.site(j.url))!=null&&j.kind.matches("other|gone|link");
    if(asks)add(foot,button(LOCK,"سجّل الدخول",true,()->sign(Sites.site(j.url),j)),1);
    boolean wait="wait".equals(j.kind);if(wait)add(foot,button(LINK,"افتح الصفحة",true,()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(j.url)).addCategory(Intent.CATEGORY_BROWSABLE));}catch(ActivityNotFoundException e){snack("لا يوجد متصفح في جوالك.",null,null,null);}}),1);
    {boolean mute=j.words()&&"words".equals(j.kind);add(foot,button(mute?DOWN:AGAIN,mute?"حمّل الفيديو":"أعد المحاولة",!asks&&!wait,()->{if(mute){j.q=video(prefs);j.lang="";j.form="";}Work.retry(Main.this,j);}),1);}
    if(maybe)add(card,button(LOCK,"قد يتطلب حسابًا، سجّل الدخول",false,()->sign(Sites.site(j.url),j)),0);
    if(!j.edit()&&!asks&&!wait)add(foot,button(FLAG,"أبلغنا",false,()->report(j)),1);
   }else if(j.state==Work.ASK){
    List<JSONObject> left=Work.news(Main.this,j);int all=j.choice.length();
    if(words(j)){languages(card,j);
     add(foot,button(TEXT,"نص للقراءة",true,()->{ask();Work.words(Main.this,j,j.lang,"txt");}),1);
     add(foot,button(CC,"ملف ترجمة",false,()->{ask();Work.words(Main.this,j,j.lang,"srt");}),1);
    }else if(sounds(j)){
     add(foot,button(NOTE,"صوت الفيديو",true,()->{ask();Work.pick(Main.this,j,"own");}),1);
     add(foot,button(NOTE,"الموسيقى",false,()->{ask();Work.pick(Main.this,j,"music");}),1);
    }else if(all==1&&!files(j))add(foot,button(DOWN,"احفظ الصورة",true,()->Work.take(Main.this,j,every(j))),1);
    else if(files(j)&&all>1)types(card,foot,j);
    else if(all<=5)inside(card,foot,j);
    else{
     boolean some=!left.isEmpty()&&left.size()<all;
     add(foot,button(DOWN,some?"الجديد  ·  "+left.size():"حمّل الكل",true,()->{ask();Work.take(Main.this,j,some?left:every(j));}),1);
     add(foot,button(OK,"اختر",false,()->choose(j)),1);
    }
   }
   if(foot.getChildCount()>0)card.addView(foot);
   // shared out of a list: this one comes at once, the rest by a touch
   String from=j.state==Work.FAIL||j.state==Work.ASK||j.item>0?null:Engine.list(j.url);
   if(from!=null){boolean there=false;for(Work.Job x:Work.jobs)there|=x.url.equals(from);if(!there)add(card,button(BOX,"القائمة كلها",false,()->start(from,j.q)),0);}
   show();return card;
  }
  void show(){
   name.setText(job.name());
   line.setText(job.state==Work.FAIL?!"login".equals(job.kind)?job.why:Sites.google(Sites.site(job.url))?"يطلب يوتيوب تسجيل الدخول، ولا تسمح به جوجل داخل التطبيقات.":Sites.in(Main.this,Sites.site(job.url))?"حسابك لا يرى هذا الفيديو، أو انتهى دخولك.":job.why:job.state==Work.ASK?(sounds(job)?"فيه صوتان، أيهما تريد؟"+(job.choice.optJSONObject(1).optString("title").isEmpty()?"":"\nالموسيقى: "+job.choice.optJSONObject(1).optString("title")):words(job)?job.choice.length()==1?"وجدت نصًا واحدًا":"وجدت "+job.choice.length()+" نصوص، اختر":files(job)?"في الصفحة "+Archive.files(job.choice.length()):pictures(job)?job.choice.length()==1?"لا فيديو هنا، وفيه صورة":"لا فيديو هنا، وفيه "+job.choice.length()+" صور":"قائمة  ·  "+(job.choice.length()==200?"أول ":"")+clips(job.choice.length())):job.state==Work.HOLD?"متوقف"+(job.line.isEmpty()?"":"  ·  "+job.line):job.state==Work.WAIT?(!Work.ready(job)?(job.percent>0?later(job.when).replace("يبدأ","يكمل"):later(job.when)):job.percent>0?"يكمل من "+job.percent+"%":job.line.isEmpty()?"في الانتظار":job.line):job.state==Work.DONE?(job.series()?"✓ "+clips(job.pieces.size())+" بالترتيب  ·  ":!job.parts.isEmpty()?"✓ حُفظ الملف الجديد  ·  ":job.edit()?job.limit<0?"✓ حُفظ الصوت  ·  ":job.limit>0?"✓ صار أصغر  ·  ":"✓ حُفظ المقطع  ·  ":job.words()?"✓ حُفظ النص  ·  ":job.type.startsWith("audio")?"✓ حُفظ الصوت  ·  ":!job.subs.isEmpty()?"✓ حُفظ مع الترجمة  ·  ":"✓ حُفظ  ·  ")+Engine.mb(job.size):job.line);
   if(bar!=null){bar.setProgress(job.percent,fx);percent.setText(job.percent>0?job.percent+"%":"");}
   if(hold!=null&&job.state==Work.RUN)hold.setVisibility(Work.holds(job)?0:job.edit()?8:4);
   if(put!=null&&job.state==Work.RUN)put.setVisibility(Work.holds(job)?0:4);
   if(early!=null)early.setVisibility(Early.can(job)?0:8);
   if(job.pic!=null)pic.pic.setImageBitmap(job.pic);else if(job.uri!=null)pic.load(job.uri);else if(job.src!=null&&!job.type.startsWith("audio"))pic.load(job.src);
   pic.length(job.length);
  }
 }
 /** A short list is chosen from in its own card: all of it is marked, a touch takes one out. */
 void inside(LinearLayout card,LinearLayout foot,Work.Job j){
  List<JSONObject> all=every(j);if(j.on==null)j.on=marked(j);TextView[] go={null};
  Runnable count=()->{int n=0;for(boolean b:j.on)if(b)n++;String s=n==0?"لم تختر شيئًا":n==all.size()?"حمّل الكل":"حمّل "+some(n,j);sign(go[0],DOWN,s);go[0].setEnabled(n>0);go[0].setAlpha(n>0?1:.5f);};
  LinearLayout rows=box(false);rows.setPadding(0,dp(6),0,dp(2));
  for(int i=0;i<all.size();i++){int n=i;Row r=new Row(j,all.get(i),i);r.mark(j.on[n]);r.view.setOnClickListener(v->{j.on[n]=!j.on[n];r.mark(j.on[n]);count.run();});rows.addView(r.view,-1,-2);r.load();}
  card.addView(rows);
  go[0]=button(DOWN,"حمّل الكل",true,()->{List<JSONObject> l=new ArrayList<>();for(int i=0;i<j.on.length;i++)if(j.on[i])l.add(all.get(i));ask();Work.take(this,j,l);});add(foot,go[0],1);count.run();
 }
 /** What is not in the archive yet is marked; when nothing is new, all of it. The files of a page are marked by the person: one of them is wanted as often as many. */
 boolean[] marked(Work.Job j){List<JSONObject> all=every(j),fresh=Work.news(this,j);boolean[] on=new boolean[all.size()];if(files(j)&&on.length>1)return on;for(int i=0;i<on.length;i++)on[i]=fresh.isEmpty()||fresh.contains(all.get(i));return on;}
 static String some(int n,Work.Job j){boolean pics=pictures(j);return files(j)?n==1?"ملفًا واحدًا":n==2?"ملفين":Archive.files(n):pics?n==1?"صورة واحدة":n==2?"صورتين":n<=10?n+" صور":n+" صورة":n==1?"مقطعًا واحدًا":n==2?"مقطعين":clips(n);}
 /** One of a list: its picture, name, length and mark. */
 class Row{
  final LinearLayout view=box(true);final Thumb pic=new Thumb(false);final ImageView mark=new ImageView(Main.this);final String url;boolean asked;
  Row(Work.Job j,JSONObject o,int i){
   url=o.optString("pic").isEmpty()&&o.optBoolean("file")?o.optString("url"):o.optString("pic");String title=o.optString("title");boolean have=!Work.news(Main.this,j).contains(o);
   view.setMinimumHeight(dp(60));view.setPadding(dp(4),dp(5),dp(4),dp(5));view.setBackground(touch());
   pic.length(o.optLong("length"));String ext=o.optString("ext");boolean doc=o.optBoolean("file")&&!PICS.contains(ext);if(!o.optBoolean("file")||doc)pic.pic.setImageDrawable(symbol(doc?PAGE:j.sound()?NOTE:PLAY,doc?24:20,0xccffffff));pic.pic.setScaleType(ImageView.ScaleType.CENTER);view.addView(pic,dp(76),dp(48));
   LinearLayout w=box(false);TextView t=label((i+1)+"  ·  "+(title.isEmpty()?o.optBoolean("file")?"صورة":"مقطع":title),15,ink);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setPadding(dp(4),0,dp(10),0);w.addView(t,-1,-2);
   if(o.optBoolean("file")){TextView h=label(what(o),13,secondary());h.setMaxLines(1);h.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);h.setPadding(dp(4),0,dp(10),0);w.addView(h,-1,-2);}
   if(have){TextView h=label("في الأرشيف",13,green());h.setPadding(dp(4),0,dp(10),0);w.addView(h,-1,-2);}
   view.addView(w,new LinearLayout.LayoutParams(0,-2,1));mark.setScaleType(ImageView.ScaleType.CENTER);view.addView(mark,dp(40),dp(40));view.setContentDescription(t.getText()+(o.optBoolean("file")?"، "+what(o):"")+(have?"، في الأرشيف":""));
  }
  void mark(boolean on){mark.setImageDrawable(tick(on));view.setSelected(on);}
  /** Its picture, once, when it comes into sight. */
  void load(){if(asked)return;asked=true;pic.web(url);}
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
 static final Set<String> PICS=new HashSet<>(Arrays.asList("","jpg","png","webp","gif","bmp","svg","heic","avif","tif"));
 /** Only pictures, or things of a page with a file among them. */
 static boolean pictures(Work.Job j){for(JSONObject o:every(j))if(!o.optBoolean("file")||!PICS.contains(o.optString("ext")))return false;return j.choice.length()>0;}
 static boolean files(Work.Job j){JSONObject o=j.choice.optJSONObject(0);return o!=null&&o.optBoolean("file")&&!pictures(j);}
 /** The kind of a file as people say it. */
 static String type(String ext){
  if(PICS.contains(ext))return "صور";
  switch(ext){case "doc":case "docx":case "docm":case "odt":case "rtf":return "Word";case "xls":case "xlsx":case "xlsm":case "xlsb":case "ods":case "csv":return "Excel";case "ppt":case "pptx":case "pptm":case "pps":case "ppsx":case "odp":return "PowerPoint";
   case "mp3":case "m4a":case "aac":case "ogg":case "opus":case "oga":case "wav":case "flac":case "wma":return "صوت";case "mp4":case "webm":case "mkv":case "mov":case "m4v":case "avi":case "3gp":case "flv":case "wmv":return "فيديو";case "zip":case "rar":case "7z":return "مضغوط";}
  return ext.toUpperCase(Locale.ROOT);
 }
 /** Its kind and, when the page calls it something else, the name of the file itself. */
 static String what(JSONObject o){
  String ext=o.optString("ext"),name=String.valueOf(Uri.parse(o.optString("url")).getLastPathSegment()),bare=name.replaceFirst("[.][^.]*$",""),kind=ext.isEmpty()?"صورة":ext.toUpperCase(Locale.ROOT);
  return name.equals("null")||bare.replace('_',' ').trim().equalsIgnoreCase(o.optString("title").trim())||!name.contains(".")?kind:kind+"  ·  \u2068"+name+"\u2069";
 }
 /** Which kind of files is shown, by the download it belongs to; "" = all. */
 final Map<String,String> only=new HashMap<>();
 static List<Integer> of(List<JSONObject> all,String kind){List<Integer> l=new ArrayList<>();for(int i=0;i<all.size();i++)if(kind.isEmpty()||type(all.get(i).optString("ext")).equals(kind))l.add(i);return l;}
 /** The kinds of a page's files: a touch shows only these. Null when there is one kind. */
 View kinds(Work.Job j,List<JSONObject> all,Runnable then){
  Map<String,Integer> by=new LinkedHashMap<>();for(JSONObject o:all)by.merge(type(o.optString("ext")),1,Integer::sum);if(by.size()<2)return null;
  Flow row=new Flow(this,dp(8));List<Runnable> paint=new ArrayList<>();by.put("",all.size());List<String> names=new ArrayList<>(by.keySet());names.remove("");names.add(0,"");
  for(String k:names){
   TextView t=label((k.isEmpty()?"الكل":k)+"  "+by.get(k),15,ink);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(14),0,dp(14),0);
   t.setOnClickListener(v->{only.put(j.id,k);for(Runnable r:paint)r.run();then.run();});
   paint.add(()->{boolean on=only.getOrDefault(j.id,"").equals(k);t.setBackground(metal(on));t.setTextColor(on?Color.WHITE:ink);t.setSelected(on);});row.addView(t);
  }
  for(Runnable r:paint)r.run();row.setPadding(dp(3),dp(8),dp(3),dp(6));return row;
 }
 /** The files of a page by their names; a touch marks one. The rest of a long list is one touch away. */
 static final int SHOWN=6;
 void types(LinearLayout card,LinearLayout foot,Work.Job j){
  List<JSONObject> all=every(j);if(j.on==null)j.on=marked(j);TextView[] go={null},every={null},more={null};LinearLayout rows=box(false);Runnable[] fill={null};
  Runnable count=()->{int n=0;for(boolean b:j.on)if(b)n++;sign(go[0],DOWN,n==0?"اختر ملفًا":"حمّل "+some(n,j));go[0].setEnabled(n>0);go[0].setAlpha(n>0?1:.5f);
   List<Integer> l=of(all,only.getOrDefault(j.id,""));boolean full=true;for(int i:l)full&=j.on[i];every[0].setText(full?"أزل التحديد":"حدّد الكل");};
  fill[0]=()->{rows.removeAllViews();List<Integer> l=of(all,only.getOrDefault(j.id,""));int n=l.size()>SHOWN+1?SHOWN:l.size();
   for(int i:l.subList(0,n)){Row r=new Row(j,all.get(i),i);r.mark(j.on[i]);r.view.setOnClickListener(v->{j.on[i]=!j.on[i];r.mark(j.on[i]);count.run();});rows.addView(r.view,-1,-2);r.load();}
   more[0].setVisibility(l.size()>n?0:8);sign(more[0],PAGE,"بقية الملفات  ·  "+(l.size()-n));count.run();};
  View k=kinds(j,all,()->fill[0].run());if(k!=null)card.addView(k,-1,-2);card.addView(rows);
  more[0]=button("",false,()->choose(j));add(card,more[0],0);
  go[0]=button(DOWN,"حمّل",true,()->{List<JSONObject> l=new ArrayList<>();for(int i=0;i<j.on.length;i++)if(j.on[i])l.add(all.get(i));ask();Work.take(this,j,l);});add(foot,go[0],2);
  every[0]=button("",false,()->{List<Integer> l=of(all,only.getOrDefault(j.id,""));boolean full=true;for(int i:l)full&=j.on[i];for(int i:l)j.on[i]=!full;fill[0].run();});add(foot,every[0],1);fill[0].run();
 }
 /** Cells that go on in the next row when a row is full, from the right. */
 static class Flow extends ViewGroup{
  final int gap;Flow(Context c,int gap){super(c);this.gap=gap;}
  int run(int w,boolean put){int x=w-getPaddingRight(),y=getPaddingTop(),h=0;for(int i=0;i<getChildCount();i++){View v=getChildAt(i);int a=v.getMeasuredWidth(),b=v.getMeasuredHeight();if(x-a<getPaddingLeft()&&h>0){x=w-getPaddingRight();y+=h+gap;h=0;}if(put)v.layout(x-a,y,x,y+b);x-=a+gap;h=Math.max(h,b);}return y+h+getPaddingBottom();}
  protected void onMeasure(int w,int h){int z=MeasureSpec.getSize(w);for(int i=0;i<getChildCount();i++)getChildAt(i).measure(MeasureSpec.makeMeasureSpec(z-getPaddingLeft()-getPaddingRight(),MeasureSpec.AT_MOST),MeasureSpec.UNSPECIFIED);setMeasuredDimension(z,run(z,false));}
  protected void onLayout(boolean c,int l,int t,int r,int b){run(r-l,true);}
 }
 static boolean sounds(Work.Job j){return j.choice!=null&&j.choice.length()==2&&j.choice.optJSONObject(0).has("pick");}
 static List<JSONObject> every(Work.Job j){List<JSONObject> l=new ArrayList<>();for(int i=0;i<j.choice.length();i++)l.add(j.choice.optJSONObject(i));return l;}
 /** Which of a list to download: a touch marks or unmarks, what is already in the archive starts unmarked. */
 void choose(Work.Job j){
  List<JSONObject> all=every(j);boolean[] on=j.on!=null?j.on.clone():marked(j);
  Sheet s=new Sheet(j.name());TextView[] go={null};List<Row> rows=new ArrayList<>();
  TextView head=label("الكل",16,orange);head.setTypeface(bold);head.setMinHeight(dp(50));head.setPadding(dp(12),0,dp(10),0);head.setBackground(touch());head.setCompoundDrawablePadding(dp(12));
  Runnable count=()->{int n=0;for(boolean b:on)if(b)n++;go[0].setText(n==0?"لم تختر شيئًا":"حمّل "+some(n,j));go[0].setEnabled(n>0);go[0].setAlpha(n>0?1:.5f);boolean full=true;for(int i:of(all,files(j)?only.getOrDefault(j.id,""):""))full&=on[i];head.setCompoundDrawables(null,null,tick(full),null);head.setSelected(full);};
  head.setOnClickListener(v->{List<Integer> l=of(all,files(j)?only.getOrDefault(j.id,""):"");boolean full=true;for(int i:l)full&=on[i];for(int i:l){on[i]=!full;rows.get(i).mark(!full);}count.run();});
  Runnable[] load={()->{}};Runnable show=()->{List<Integer> l=of(all,files(j)?only.getOrDefault(j.id,""):"");for(int i=0;i<rows.size();i++)rows.get(i).view.setVisibility(l.contains(i)?0:8);count.run();load[0].run();};
  if(files(j)){View k=kinds(j,all,show);if(k!=null)s.view(k);}s.view(head);
  for(int i=0;i<all.size();i++){int n=i;Row r=new Row(j,all.get(i),i);r.mark(on[n]);r.view.setOnClickListener(v->{on[n]=!on[n];r.mark(on[n]);count.run();});rows.add(r);s.view(r.view);}
  ScrollView roll=(ScrollView)s.body.getParent();load[0]=()->{int a=roll.getScrollY()-roll.getHeight()/2,b=roll.getScrollY()+roll.getHeight()*3/2;for(Row r:rows)if(r.view.getVisibility()==0&&r.view.getBottom()>a&&r.view.getTop()<b)r.load();};
  roll.setOnScrollChangeListener((v,x,y,ox,oy)->load[0].run());roll.addOnLayoutChangeListener((v,q,w,e,r,t,y,u,i)->load[0].run());
  LinearLayout line=box(true);go[0]=button("",true,()->{List<JSONObject> chosen=new ArrayList<>();for(int i=0;i<on.length;i++)if(on[i])chosen.add(all.get(i));s.dismiss();ask();Work.take(this,j,chosen);});
  add(line,go[0],2);add(line,button("إلغاء",false,s::dismiss),1);((LinearLayout)((View)roll).getParent()).addView(line,-1,-2);
  show.run();if(files(j))s.setOnDismissListener(d->{if(Work.jobs.contains(j)&&j.on!=null){System.arraycopy(on,0,j.on,0,on.length);shape="";sync();}});s.show();
 }
 // ---- one line for all that is followed
 LinearLayout follows;String told="";
 void mine(){startActivity(new Intent(this,Mine.class));}
 void following(){
  if(follows==null)return;List<Follow.One> l=Follow.all(this);int n=Follow.news(this);String s=l.size()+" "+n;if(s.equals(told))return;told=s;follows.removeAllViews();if(l.isEmpty())return;
  LinearLayout r=box(true);panel(r);r.setPadding(dp(14),dp(8),dp(12),dp(8));r.setMinimumHeight(dp(64));ImageView b=new ImageView(this);b.setImageDrawable(symbol(BELL,24,ink));r.addView(b,dp(26),dp(26));
  LinearLayout w=box(false);TextView t=label("متابعاتي",16,ink),x=label(n>0?Follow.fresh(n):"لا جديد",14,secondary());t.setTypeface(bold);for(TextView v:new TextView[]{t,x}){v.setPadding(dp(4),dp(1),dp(11),dp(1));w.addView(v,-1,-2);}r.addView(w,new LinearLayout.LayoutParams(0,-2,1));
  if(n>0){TextView c=label(String.valueOf(n),15,Color.WHITE);c.setTypeface(bold);c.setGravity(Gravity.CENTER);c.setPadding(0,0,0,0);c.setBackground(metal(true));c.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);r.addView(c,dp(32),dp(32));}
  r.setOnClickListener(v->mine());add(follows,r,0);
 }
 final Map<String,Card> works=new HashMap<>();
 String shape="",lit;Runnable own;
 /** Shows what the list says; the cards are made anew only when one comes, goes or changes its state. */
 void sync(){
  StringBuilder b=new StringBuilder();int done=0;
  for(Work.Job j:Work.jobs){if(j.app())continue;b.append(j.id).append(j.state).append(j.when).append(Work.ready(j)).append(' ');if(j.state==Work.DONE)done++;}
  if(!b.toString().equals(shape)){
   shape=b.toString();list.removeAllViews();works.clear();
   List<Work.Job> order=new ArrayList<>();
   for(String s:new String[]{Work.RUN,Work.HOLD,Work.ASK,Work.DONE,Work.FAIL,Work.WAIT})for(Work.Job j:Work.jobs)if(j.state==s&&!j.app())order.add(j);
   int waits=0,all=Work.waiting(),show=all>3?2:3;
   for(Work.Job j:order){
    if(Work.ready(j)&&++waits>show)continue;
    Card c=new Card();works.put(j.id,c);add(list,c.view(j),0);
   }
   // a long list does not fill the page
   if(all>show){
    LinearLayout more=box(true);panel(more);more.setPadding(dp(6),dp(4),dp(12),dp(4));more.setMinimumHeight(dp(56));
    TextView t=label("و"+(waitsFiles()?Archive.files(all-show):clips(all-show))+" في الانتظار",16,ink);t.setTypeface(bold);more.addView(t,new LinearLayout.LayoutParams(0,-2,1));
    TextView x=label("إلغاء الكل",15,red());x.setGravity(Gravity.CENTER);x.setMinHeight(dp(48));x.setPadding(dp(12),0,dp(12),0);x.setBackground(touch());
    x.setOnClickListener(v->new Sheet("إلغاء ما في الانتظار؟").buttons("إلغاء الكل",()->Work.drop(this),"رجوع").show());more.addView(x);add(list,more,0);
   }
   if(done>0){refresh();for(Work.Job j:order)if(j.state==Work.DONE&&!j.id.equals(lit)){if(lit!=null)mark.calm();lit=j.id;}}
   if(lit==null)lit="";
   rest();
   for(Work.Job j:order)if(j.state==Work.DONE&&j.send){j.send=false;if(page==0&&Work.visible&&hasWindowFocus())share(null,j.title,()->startActivity(Send.of(this,j.uri)),()->open(j.uri,j.type,true));}
  }else for(Card c:works.values())c.show();
  int p=-1;for(Work.Job j:Work.jobs)if(j.state==Work.RUN&&!j.app())p=j.percent;
  mark.now(p);following();
  nav.progress(p);updates();
  if(Work.wrote!=null&&Work.visible){Work.Job w=Work.wrote;Work.wrote=null;snack("النص جاهز: "+w.name(),"افتح",()->startActivity(show(this,w.src,w.title,w.type,w.key.startsWith("http")?w.key:"",w.item,w.length)),null);}
  if(Work.arrived&&Work.visible){Work.arrived=false;installUpdate();}
 }
 static boolean waitsFiles(){for(Work.Job j:Work.jobs)if(Work.ready(j)&&!j.file)return false;return true;}
 /** To the site's own page. What it means is said once, before the first time. */
 void sign(String site,Work.Job j){
  Runnable go=()->startActivity(Sign.of(this,site,j));if(prefs.getBoolean("signing",false)){go.run();return;}
  Sheet s=new Sheet("قبل أن تسجّل الدخول");
  for(String x:new String[]{"تكتب كلمة السر في صفحة الموقع نفسه، ولا يقرؤها سحاب ولا يحفظها.","يبقى دخولك في جوالك وحده، ولا يُرسل إلا إلى الموقع نفسه. وتخرج منه متى شئت من الإعدادات.","قد يوقف بعض المواقع حسابًا يحمّل كثيرًا. الأفضل أن تستعمل حسابًا ثانويًا.","يفتح لك ما يراه حسابك فقط، لا المحمي."}){TextView t=label(x,16,ink);t.setLineSpacing(dp(3),1);t.setPadding(dp(6),dp(8),dp(6),dp(8));s.view(t);}
  s.buttons("افتح الصفحة",()->{prefs.edit().putBoolean("signing",true).apply();go.run();},"رجوع").show();
 }
 TextView signs;
 void signed(LinearLayout card){
  rule(card);LinearLayout r=box(true);r.setMinimumHeight(dp(54));r.addView(label("تسجيل الدخول في المواقع",16,ink),new LinearLayout.LayoutParams(0,-2,1));signs=label("",16,ink);r.addView(signs,-2,-2);
  r.setBackground(touch());r.setOnClickListener(x->accounts());card.addView(r,-1,-2);count();
 }
 void count(){if(signs==null)return;int n=Sites.all(this).size();signs.setText(n==0?"لا شيء":n==1?"موقع واحد":n==2?"موقعان":n<11?n+" مواقع":n+" موقعًا");signs.setTextColor(n==0?secondary():ink);((View)signs.getParent()).setContentDescription("تسجيل الدخول في المواقع، "+signs.getText());}
 void accounts(){
  Set<String> in=Sites.all(this),l=new LinkedHashSet<>(in);for(String[] k:Sites.KNOWN)l.add(k[0]);Sheet s=new Sheet("تسجيل الدخول في المواقع");
  for(String x:l){
   boolean on=in.contains(x);LinearLayout r=box(true);r.setMinimumHeight(dp(56));LinearLayout w=box(false);TextView a=label(x,16,ink);a.setTypeface(bold);a.setTextDirection(View.TEXT_DIRECTION_LTR);a.setGravity(Gravity.RIGHT);w.addView(a,-1,-2);
   if(on){TextView t=label("مسجّل في هذا الجوال",13,green());t.setPadding(dp(6),0,dp(6),dp(4));w.addView(t,-1,-2);}r.addView(w,new LinearLayout.LayoutParams(0,-2,1));
   TextView b=label(on?"خروج":"دخول",15,on?red():orange);b.setTypeface(bold);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(48));b.setMinWidth(dp(76));b.setBackground(touch());b.setContentDescription((on?"الخروج من ":"الدخول إلى ")+x);
   b.setOnClickListener(v->{s.dismiss();if(on){Sites.out(this,x);count();snack("خرجت من "+x+" في سحاب.",null,null,null);}else sign(x,null);});r.addView(b);s.view(r);
  }
  TextView t=label("أي موقع آخر يطلب الدخول يظهر زره على بطاقة التحميل نفسها. ولا تسمح جوجل بالدخول إلى يوتيوب داخل التطبيقات.",13,secondary());t.setLineSpacing(dp(3),1);t.setPadding(dp(6),dp(10),dp(6),dp(6));s.view(t);s.buttons(null,null,"إغلاق").show();
 }
 /** How many links were saved at the first try. */
 /** The button among the phone's quick settings. */
 void tile(LinearLayout card){
  rule(card);TextView t=label("زر سحاب في الإعدادات السريعة",16,ink);t.setMinHeight(dp(54));t.setCompoundDrawables(symbol(ADD,20,secondary()),null,null,null);t.setBackground(touch());
  t.setOnClickListener(v->{Runnable there=()->snack("الزر هناك: انسخ رابطًا ثم المسه.",null,null,null);if(Quick.can())Quick.offer(this,there);else new Sheet("زر سحاب").view(label("اسحب شاشة جوالك من أعلاها، ثم المس القلم وأضف «سحاب». بعدها انسخ أي رابط والمس الزر، فيبدأ تحميله دون فتح التطبيق.",16,ink)).buttons(null,null,"حسنًا").show();});card.addView(t,-1,-2);
 }
 void tally(LinearLayout card){
  int[] n=Tally.sum(Tally.read(this));rule(card);LinearLayout r=box(true);r.setMinimumHeight(dp(54));
  TextView t=label("نجاح الروابط",16,ink);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));TextView v=label(n[1]==0?"لم يبدأ بعد":n[0]+" من "+n[1],16,n[1]==0?secondary():ink);if(n[1]>0)v.setTypeface(bold);v.setCompoundDrawables(null,null,null,null);r.addView(v,-2,-2);
  r.setBackground(touch());r.setContentDescription("نجاح الروابط، "+v.getText());r.setOnClickListener(x->tallies());card.addView(r,-1,-2);
 }
 void tallies(){
  List<Tally.Site> l=Tally.read(this);int[] n=Tally.sum(l);Sheet s=new Sheet("نجاح الروابط");
  if(n[1]==0){s.view(label("يبدأ العدّ مع أول رابط تحمّله من الآن، ويبقى في جوالك وحده.",16,ink)).show();return;}
  TextView big=label(Math.round(n[0]*100f/n[1])+"%",34,ink);big.setTypeface(bold);big.setGravity(Gravity.CENTER);s.view(big);
  TextView t=label("نجح "+n[0]+" من "+n[1]+" من أول مرة",15,secondary());t.setGravity(Gravity.CENTER);s.view(t);
  int shown=0;for(Tally.Site x:l){
   if(shown++==30)break;LinearLayout c=box(false);c.setPadding(dp(4),dp(8),dp(4),dp(4));LinearLayout r=box(true);TextView a=label(x.name,16,ink);a.setTypeface(bold);a.setTextDirection(View.TEXT_DIRECTION_LTR);a.setGravity(Gravity.RIGHT);r.addView(a,new LinearLayout.LayoutParams(0,-2,1));r.addView(label(x.ok+" من "+x.all(),15,secondary()),-2,-2);c.addView(r,-1,-2);
   ProgressBar b=bar();b.setMax(x.all());b.setProgress(x.ok);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(6));p.setMargins(dp(8),dp(2),dp(8),dp(2));c.addView(b,p);if(x.no>0)c.addView(label("آخر سبب: "+Engine.why(x.why),13,secondary()),-1,-2);s.view(c);
  }
  TextView w=label("لا يُحسب انقطاع الإنترنت ولا الفيديو المحذوف أو المحمي. ولا يصل إلينا شيء إلا إن ضغطت «أبلغنا».",13,secondary());w.setLineSpacing(dp(3),1);w.setPadding(dp(4),dp(12),dp(4),dp(6));s.view(w);
  LinearLayout foot=box(true);
  if(n[1]>n[0])add(foot,button(FLAG,"أبلغنا",true,()->{StringBuilder o=new StringBuilder("نجح "+n[0]+" من "+n[1]+"\n\n");for(Tally.Site x:l)if(x.no>0)o.append(x.name).append(": ").append(x.ok).append(" من ").append(x.all()).append("  (").append(x.why).append(") ").append(x.detail).append("\n");mail("سحاب: نجاح الروابط",o.toString());}),1);
  add(foot,button(AGAIN,"عدّ جديد",false,()->{String was=prefs.getString("tally","{}");prefs.edit().remove("tally").commit();s.dismiss();render();snack("بدأ العدّ من جديد","تراجع",()->{prefs.edit().putString("tally",was).commit();render();},null);}),1);s.view(foot).show();
 }
 void report(Work.Job j){
  String text="الرابط: "+j.url+"\nالسبب: "+j.why+" ("+j.kind+")"+(j.detail.isEmpty()?"":"\nالتفصيل: "+j.detail)+"\n";mail("سحاب: رابط لا يعمل",text);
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
  void home(){select(0);}
 void again(Film f){start(f.url,f.sound()?"audio":f.words()?"text":video(prefs));select(0);}
 void words(Film f){if(f.item==0)start(f.url,"text");else Work.fetch(this,f.url,f.item,f.name);select(0);}
 void sound(Film f){if(f.url.isEmpty()||f.item!=0||f.file)Work.edit(this,f.uri,Work.file(f.name).trim(),f.type,f.key(),f.item,0,0,-1,false);else start(f.url,"audio");select(0);}
 void bars(boolean on){nav.setVisibility(on?0:4);head.setVisibility(on?0:4);if(mini!=null)mini.setAlpha(on?1:0);}
 // ---- the page
 public void onCreate(Bundle b){
  super.onCreate(b);
  look();
  if(!prefs.contains("speed")&&prefs.contains("parts"))prefs.edit().putInt("speed",new int[]{0,0,1,2}[Math.max(0,Math.min(3,prefs.getInt("parts",2)))]).apply();
  if(prefs.getInt("quality",0)>3)prefs.edit().putInt("kind",prefs.getInt("quality",0)-3).putInt("quality",0).apply();
  if(prefs.contains("feed"))prefs.edit().remove("feed").apply();
  try{android.content.pm.PackageInfo self=getPackageManager().getPackageInfo(getPackageName(),0);version=self.versionName;code=self.getLongVersionCode();}catch(Exception e){throw new IllegalStateException(e);}
  if(prefs.getLong("ready",0)>0&&prefs.getLong("ready",0)<=code){prefs.edit().remove("ready").apply();Engine.wipe(Engine.ready(this).getParentFile());}
  // Android (the installer's «open», then the icon) may start the app a second time over itself: the first one is still there, under it
  if(b==null&&!isTaskRoot()&&Intent.ACTION_MAIN.equals(getIntent().getAction())&&getIntent().hasCategory(Intent.CATEGORY_LAUNCHER)){own=()->{};finish();return;}
  if(newer()==null)getSystemService(NotificationManager.class).cancel(Fresh.NEW,Fresh.ID);
  Work.load(this);Engine.warm(getApplicationContext());Count.me(this);Play.ears.add(ear);own=this::sync;Work.screen=own;
  render();if(b==null)receive(getIntent());
 }
 protected void onDestroy(){Play.ears.remove(ear);if(Work.screen==own)Work.screen=null;super.onDestroy();}
 protected void onPause(){super.onPause();Work.visible=false;hideSnack();}
 void hint(String s,boolean bad){hint.setText(s);hint.setTextColor(bad?(night?0xffffb08a:0xff8f2a08):secondary());hint.setTypeface(bad?bold:medium);if(bad)hint.announceForAccessibility(s);}
 void rest(){hint(busy()?"يكمل التحميل ولو خرجت من سحاب":"أسرع طريقة: شارك من أي تطبيق إلى سحاب",false);}
 void render(){
  String old=input==null?"":input.getText().toString();int seen=scroll==null?0:scroll.getScrollY();
  hideSnack();shape="";films="";body=null;if(above!=null){above=below=null;chosen=null;}
  look();
  FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  sky=new Sky();stage.addView(sky);LinearLayout shell=box(false);stage.addView(shell);
  shell.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  area=new FrameLayout(this);shell.addView(area,new LinearLayout.LayoutParams(-1,0,1));
  scroll=slim(new ScrollView(this));area.addView(scroll,-1,-1);
  root=box(false);root.setPadding(dp(14),dp(14),dp(14),dp(90));scroll.addView(root);
  head=new FrameLayout(this);head.setClipChildren(false);root.setClipChildren(false);root.addView(head,-1,dp(122));
  mark=new Mark();FrameLayout.LayoutParams m=new FrameLayout.LayoutParams(dp(190),dp(116),Gravity.TOP|Gravity.CENTER_HORIZONTAL);mark.setPivotX(dp(95));mark.setPivotY(0);head.addView(mark,m);
  section=label("",24,Color.WHITE);section.setTypeface(bold);section.setShadowLayer(dp(3),0,dp(1),0x55102a48);section.setMaxLines(1);section.setAutoSizeTextTypeUniformWithConfiguration(14,26,1,2);
  head.addView(section,new FrameLayout.LayoutParams((getResources().getDisplayMetrics().widthPixels-dp(28))/2-dp(46),dp(50),Gravity.TOP|Gravity.RIGHT));
  head.addView(themeButton(),new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.LEFT));

  home=box(false);add(root,home,0);
  LinearLayout line=box(true);panel(line);line.setPadding(dp(5),dp(4),dp(4),dp(4));
  input=field("الرابط");input.setText(old);line.addView(input,new LinearLayout.LayoutParams(0,dp(50),1));
  TextView paste=button("لصق",true,()->clip(true));paste.setMinHeight(dp(48));paste.setElevation(dp(2));paste.setMinWidth(dp(68));line.addView(paste);add(home,line,0);
  FrameLayout how=new FrameLayout(this);Runnable[] turn={null};
  add(home,seg(new Object[]{"فيديو","صوت","نص","ملفات"},new String[]{"فيديو","الصوت فقط","النص فقط","ملفات الصفحة"},prefs.getInt("kind",0),i->{prefs.edit().putInt("kind",i).apply();turn[0].run();}),0);
  // the second row keeps its place: the qualities, or what will be saved
  View deep=seg(new Object[]{"أفضل","1080","720","480"},new String[]{"أفضل جودة","جودة 1080","جودة 720","جودة 480"},prefs.getInt("quality",0),i->prefs.edit().putInt("quality",i).apply());
  TextView only=label("",15,secondary());only.setGravity(Gravity.CENTER);how.addView(deep,-1,-2);how.addView(only,-1,dp(54));add(home,how,0);
  turn[0]=()->{int k=prefs.getInt("kind",0);deep.setVisibility(k==0?0:4);only.setVisibility(k==0?4:0);only.setText(k==1?"الصوت وحده دون الصورة":k==2?"الكلام المكتوب دون الفيديو":"مثل PDF وWord والصور من صفحة واحدة");if(k==0||!fx)return;only.setAlpha(0);only.animate().alpha(1).setDuration(180).start();};turn[0].run();
  TextView go=button(DOWN,"تحميل",true,()->download(""));go.setTextSize(20);go.setMinHeight(dp(60));go.setOnLongClickListener(v->{List<String> all=Engine.links(input.getText());if(all.isEmpty())hint("ضع الرابط أولًا.",true);else later(w->download(w)).show();return true;});add(home,go,0);
  hint=label("",15,secondary());hint.setGravity(Gravity.CENTER);add(home,hint,0);
  list=box(false);home.addView(list,-1,-2);follows=box(false);home.addView(follows,-1,-2);told="";
  history=box(false);add(root,history,0);

  carry=box(false);add(root,carry,0);moved="";
  settings=box(false);add(root,settings,0);
  LinearLayout help=box(true);panel(help);help.setPadding(dp(12),dp(10),dp(12),dp(10));TextView q=label("؟",25,Color.WHITE);q.setTypeface(bold);q.setGravity(Gravity.CENTER);q.setPadding(0,0,0,0);q.setBackground(metal(true));q.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);help.addView(q,dp(46),dp(46));
  LinearLayout said=box(false);for(TextView t:new TextView[]{label("المساعدة",17,ink),label("ماذا يفعل سحاب، والأسئلة، ودليل الرموز",14,secondary())}){t.setPadding(dp(4),dp(1),dp(12),dp(1));said.addView(t,-1,-2);}((TextView)said.getChildAt(0)).setTypeface(bold);help.addView(said,new LinearLayout.LayoutParams(0,-2,1));help.setOnClickListener(v->startActivity(new Intent(this,Help.class)));add(settings,help,0);
  LinearLayout speed=group("التحميل");
  pick(speed,"speed","السرعة",new Drawable[]{signs(BOLT,1,Color.WHITE),signs(BOLT,2,Color.WHITE),signs(BOLT,3,Color.WHITE)},new String[]{"عادية","سريعة","أسرع"},1,()->{});
  pick(speed,"now","عند المشاركة",new Object[]{"يسألني","فورًا"},new String[]{"يسألني ماذا أريد","يبدأ التحميل فورًا"},0,()->{});toggle(speed,"subs","ترجمة داخل الفيديو إن وُجدت",0);tile(speed);signed(speed);tally(speed);
  LinearLayout look=group("المظهر والحركة");
  pick(look,"mode","المظهر",new Drawable[]{symbol(AUTO),symbol(SUN),symbol(MOON)},new String[]{"تلقائي","صباحي","مسائي"},0,()->clock.postDelayed(this::render,fx?320:0));
  toggle(look,"motion","حركة السحب");toggle(look,"fx","المؤثرات البصرية");
  LinearLayout play=group("المشغّل");toggle(play,"behind","الفيديو يكمل صوتًا عند قفل الشاشة");toggle(play,"next","التالي من القائمة يبدأ وحده");toggle(play,"float","نافذة صغيرة عند الخروج من سحاب");
  LinearLayout up=group("تحديثات سحاب");
  toggle(up,"tell","إشعار عند توفر نسخة جديدة");toggle(up,"auto","فحص عند فتح سحاب");toggle(up,"wifi","تنزيل التحديث عبر Wi-Fi فقط");toggle(up,"count","يُعدّ جوالي بين مستخدمي سحاب");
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
  if(act.matches("page[0-3]"))select(act.charAt(4)-'0');
  else if(act.equals("new")){select(3);scroll.post(()->scroll.requestChildFocus(updateBox,updateBox));}
  else if(act.equals("follows")){select(0);mine();}
  else if(act.equals("install")){select(3);if(fetched())installUpdate();}
  else if(link!=null&&(act.equals("add")||act.equals("fill"))){
   given=true;select(0);
   if(act.equals("add"))for(String l:Engine.links(link))start(l);else{previous=link;input.setText(link);}
  }
 }
 /** What was saved and seen on the home page has gone to the archive when the person comes back. */
 final Set<Work.Job> met=new HashSet<>();
 protected void onStop(){super.onStop();if(page==0&&!isChangingConfigurations())for(Work.Job j:Work.jobs)if(j.state==Work.DONE&&works.containsKey(j.id)&&!j.app())met.add(j);}
 protected void onStart(){super.onStart();Work.jobs.removeAll(met);met.clear();}
 protected void onNewIntent(Intent i){super.onNewIntent(i);receive(i);}
 protected void onResume(){super.onResume();Work.screen=own;Work.visible=true;Work.seen(this);readClip=!given;given=false;refresh();if(page==2)moves();sync();count();mini();Work.go(this);
  if(waitingPermission){waitingPermission=false;if(getPackageManager().canRequestPackageInstalls())installUpdate();else{news="لم يُسمح لسحاب بالتثبيت.";updates();}}
  else checkUpdate(false);
  Fresh.plan(this);Follow.look(this,false);getSystemService(NotificationManager.class).cancel(Follow.TOLD,Follow.ID);
 }
 public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f&&readClip){readClip=false;clip(false);}}
 void clip(boolean manual){
  CharSequence text=null;
  try{ClipData c=getSystemService(ClipboardManager.class).getPrimaryClip();if(c!=null&&c.getItemCount()>0)text=c.getItemAt(0).getText();}catch(Exception ignored){}
  String link=String.join(" ",Engine.links(text));
  if(link.isEmpty()){if(manual)hint(text==null?"انسخ الرابط أولًا ثم الصقه.":"ما نسخته ليس رابطًا.",true);return;}
  if(!manual){boolean all=true;for(String l:Engine.links(link))all&=Work.known(this,l);if(all)return;}
  if(manual||!previous.equals(link)){previous=link;input.setText(link);input.setSelection(0);}
 }
 void download(String when){
  List<String> all=Engine.links(input.getText());
  if(all.isEmpty()){hint("ضع الرابط أولًا.",true);return;}
  Sheet no=all.size()==1?gram(all.get(0)):null;if(no!=null){no.show();return;}
  JSONObject o=all.size()==1?Work.have(this,all.get(0),quality(prefs)):null;
  if(o!=null){here(o,()->fetch(all,when)).show();return;}
  fetch(all,when);
 }
 void fetch(List<String> all,String when){
  boolean one=false;for(String l:all)one|=start(l,quality(prefs),when);
  if(one){previous=String.join(" ",all);input.setText("");rest();}
 }
 boolean start(String link){return start(link,quality(prefs));}
 boolean start(String link,String q){return start(link,q,"");}
 boolean start(String link,String q,String when){
  mark.spark();ask();
  if(!Work.add(this,link,q,when)){hint("هذا الرابط في القائمة.",true);return false;}
  rest();return true;
 }
 /** Asks once for notifications, at the first download. */
 void ask(){
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!prefs.getBoolean("asked",false)){
   prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
  }
 }
}
