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
import java.util.regex.*;
import org.json.*;

public class Main extends Activity {
 final int mint=0xff65efd0, dark=0xff08191f, card=0xff143039, muted=0xffe2f0fa;
 LinearLayout root,history,actions;
 EditText input;
 TextView status,quality;
 SharedPreferences prefs;
 JSONArray archive;
 String previous="",title="",height="best";
 boolean busy,readClip,shared;
 Uri pending;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(18));return g;
 }
 LinearLayout box(boolean row){
  LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);l.setGravity(Gravity.CENTER_VERTICAL);return l;
 }
 void add(LinearLayout l,View v,int weight){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(l.getOrientation()==0?(weight>0?0:-2):-1,-2,weight);
  p.setMargins(dp(3),dp(5),dp(3),dp(5));l.addView(v,p);
 }
 Typeface medium,bold;
 CharSequence styled(String value,Typeface face){
  android.text.SpannableString text=new android.text.SpannableString(value);
  text.setSpan(new android.text.style.TypefaceSpan(face),0,value.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  return text;
 }
 CharSequence[] choices(String[] items){
  CharSequence[] rows=new CharSequence[items.length];
  for(int i=0;i<items.length;i++)rows[i]=styled(items[i],medium);
  return rows;
 }
 TextView label(String s,int size,int color){
  TextView t=new TextView(this);t.setTypeface(medium);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);t.setPadding(dp(6),dp(5),dp(6),dp(5));return t;
 }
 int ink,orange,accent,page;
 boolean night,fx,moving;
 ProgressBar meter;
 LinearLayout home,settings,nav;
 TextView section,caption,shareButton;
 ScrollView scroll;
 String[] tabs={"الرئيسية","التحميلات","الأرشيف","الإعدادات"};
 String[] modes={"تلقائي","صباحي","مسائي"};
 Drawable symbol(int id){
  int size=dp(id<4?24:21);
  Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(b);c.scale(size/24f,size/24f);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Color.WHITE);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.85f);
  p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
  Path path=new Path();
  switch(id){
   case 0:
    path.moveTo(3,10);path.quadTo(3,8.5f,4.5f,7.5f);path.lineTo(10,3.5f);
    path.quadTo(12,2,14,3.5f);path.lineTo(19.5f,7.5f);path.quadTo(21,8.5f,21,10);
    path.lineTo(21,17);path.quadTo(21,21,17,21);path.lineTo(7,21);path.quadTo(3,21,3,17);path.close();
    c.drawLine(9.5f,16.7f,14.5f,16.7f,p);break;
   case 1:
    c.drawLine(12,3,12,14,p);path.moveTo(7,10);path.lineTo(12,15);path.lineTo(17,10);
    path.moveTo(3,15);path.quadTo(3,21,8,21);path.lineTo(16,21);path.quadTo(21,21,21,15);break;
   case 2:
    c.drawRoundRect(2,4,22,9,2,2,p);
    path.moveTo(4,9);path.lineTo(4,17);path.quadTo(4,21,8,21);path.lineTo(16,21);path.quadTo(20,21,20,17);path.lineTo(20,9);
    c.drawLine(10,13,14,13,p);break;
   case 3:
    for(int i=0;i<2;i++){float x=8+i*8,y=7+i*10;
     c.drawLine(2.5f,y,x-3,y,p);c.drawLine(x+3,y,21.5f,y,p);c.drawCircle(x,y,3,p);}
    break;
   case 4:
    c.drawCircle(12,12,4.5f,p);
    for(int i=0;i<8;i++){c.drawLine(12,2,12,4,p);c.rotate(45,12,12);}break;
   case 5:
    path.moveTo(10,3);path.cubicTo(6,11,13,18,21,14);path.cubicTo(18,25,2,22,3,11);path.quadTo(4,5,10,3);path.close();
    c.drawLine(17,3,17,8,p);c.drawLine(14.5f,5.5f,19.5f,5.5f,p);break;
  }
  c.drawPath(path,p);
  BitmapDrawable d=new BitmapDrawable(getResources(),b);d.setBounds(0,0,size,size);return d;
 }
 ImageButton themeButton(){
  ImageButton v=new ImageButton(this);v.setImageDrawable(symbol(night?4:5));
  v.setColorFilter(night?0xffffae70:Color.WHITE);
  GradientDrawable disk=new GradientDrawable();disk.setShape(GradientDrawable.OVAL);
  disk.setColor(night?0x22ff964c:0x22082b51);disk.setStroke(dp(1),0x62ffffff);
  v.setBackground(new InsetDrawable(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x55ffffff),disk,null),dp(6)));
  v.setPadding(0,0,0,0);v.setScaleType(ImageView.ScaleType.CENTER);
  v.setContentDescription(night?"تفعيل الوضع النهاري":"تفعيل الوضع الداكن");
  v.setOnClickListener(view->{prefs.edit().putInt("mode",night?1:2).apply();render();});
  return v;
 }
 Bitmap[] clouds=new Bitmap[3];
 class Sky extends View{
  RectF dst=new RectF();
  final long epoch=SystemClock.uptimeMillis();

  Paint p=new Paint(1);
  float[] stars=new float[144];
  Sky(){super(Main.this);p.setFilterBitmap(true);
   for(int i=0;i<3;i++)if(clouds[i]==null)try(InputStream data=getAssets().open("cloud"+i+".png")){clouds[i]=BitmapFactory.decodeStream(data);}catch(IOException ignored){}
   java.util.Random random=new java.util.Random(80);for(int i=0;i<stars.length;i++)stars[i]=random.nextFloat();
   setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,night?new int[]{0xff050f22,0xff102143,0xff20395d,0xff0e1b36}:new int[]{0xff1267ab,0xff96c8eb,0xffabd7f3,0xffe6eff8}));}
  protected void onDraw(Canvas c){
   int w=getWidth(),h=getHeight();
   if(night){
    double sec=fx?(SystemClock.uptimeMillis()-epoch)*.001:0;
    for(int i=0;i<stars.length;i+=2){
     float x=w*stars[i],y=h*stars[i+1];
     float light=(float)(.5+.5*Math.sin(sec*(.65+stars[(i+4)%stars.length]*.87)+i*2.32));
     float radius=dp(1)*(.43f+stars[(i+7)%stars.length]*.5f);
     p.setColor(0xffb4dfff);p.setAlpha((int)(7+light*20));c.drawCircle(x,y,3*radius,p);
     p.setColor(Color.WHITE);p.setAlpha((int)(65+light*145));c.drawCircle(x,y,radius,p);
    }
   }
   float t=moving?(SystemClock.uptimeMillis()-epoch)/1000f:0;
   for(int i=0;i<6;i++){
    Bitmap cloud=clouds[i%3];if(cloud==null)continue;
    float size=w*(.55f+.17f*(i%3)),left=((.52f+i*.59f+t*(.012f+.004f*(i%3)))%2f-1f)*w;
    float top=h*(.21f+i*.112f);
    p.setAlpha(night?32:(i<3?86:192));dst.set(left,top,left+size,top+size*.5f);
    c.drawBitmap(cloud,null,dst,p);
   }
   for(int i=0;i<5;i++){
    Bitmap cloud=clouds[(i+1)%3];if(cloud==null)continue;
    float size=w*(.78f+.18f*(i%2)),x=w*(-.51f+i*.31f+.065f*(float)Math.sin(.068*t+i)),y=h*(.63f+.06f*(i%3));
    p.setAlpha(night?65:192);dst.set(x,y,x+size,y+size*.52f);c.drawBitmap(cloud,null,dst,p);
   }
   if((moving||(night&&fx))&&isShown()&&hasWindowFocus())postInvalidateDelayed(65);
  }
  public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)invalidate();}
 }
 GradientDrawable metal(boolean hot){
  int[] base=night?new int[]{0xc5475b79,0xc12e415f,0xd6233552,0xcc3e506c}:new int[]{0xeaffffff,0xbfeef7ff,0xb9e1effa,0xd6ffffff};
  int[] lit={0xffff9739,0xffff720d,0xfffa4900,0xffff6419};
  GradientDrawable d=new GradientDrawable(hot?GradientDrawable.Orientation.TL_BR:GradientDrawable.Orientation.TOP_BOTTOM,hot?lit:base);
  d.setCornerRadius(dp(36));d.setStroke(dp(1),hot?0x7affcc98:night?0x52d9ebff:0xbfffffff);return d;
 }
 int secondary(){return night?0xffc5d5e9:0xff415977;}
 void panel(View v){
  v.setBackground(metal(false));v.setElevation(dp(4));v.setOutlineSpotShadowColor(0x99214168);
 }
 class SlidingNav extends LinearLayout {
  final GradientDrawable marker=metal(true);
  float position=page;
  android.animation.ValueAnimator slide;
  SlidingNav(){super(Main.this);setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);}
  void move(int index){
   if(slide!=null)slide.cancel();
   if(!fx||!isLaidOut()||position==index){position=index;invalidate();return;}
   slide=android.animation.ValueAnimator.ofFloat(position,index);
   slide.setDuration(310);
   slide.setInterpolator(new android.view.animation.PathInterpolator(.22f,.8f,.27f,1));
   slide.addUpdateListener(a->{position=(float)a.getAnimatedValue();invalidate();});
   slide.start();
  }
  protected void dispatchDraw(Canvas c){
   int i=(int)position;
   View from=getChildAt(i),to=getChildAt(Math.min(3,i+1));
   float f=position-i;
   int x=Math.round(from.getLeft()*(1-f)+to.getLeft()*f);
   marker.setBounds(x,from.getTop(),x+from.getWidth(),from.getBottom());
   marker.draw(c);super.dispatchDraw(c);
  }
  protected void onDetachedFromWindow(){if(slide!=null)slide.cancel();super.onDetachedFromWindow();}
 }
 Bitmap sheet;
 Mark mark;
 class Mark extends ImageView {
  android.animation.ValueAnimator pulse;
  float power;
  final Paint light=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Path amber=new Path(),blue=new Path();
  Mark(){
   super(Main.this);setContentDescription("سحاب");setScaleType(ScaleType.FIT_CENTER);
   if(sheet==null)try(InputStream data=getAssets().open("calm.png")){
    BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=2;sheet=BitmapFactory.decodeStream(data,null,opt);
   }catch(IOException ignored){}
   if(sheet!=null){
    int h=sheet.getHeight()/2;
    setImageBitmap(Bitmap.createBitmap(sheet,0,night?0:h,sheet.getWidth(),h));
   }else setImageResource(getApplicationInfo().icon);
   setOnClickListener(v->spark());
   bolt(amber,54,13,53,20,55,26,53,30,54,35,50,41,51,45,46,51,47,55,42,57,39,64);
   bolt(amber,54,35,59,32,60,29,65,27);
   bolt(amber,47,55,39,52,36,54,31,51,26,53);
   bolt(blue,79,43,74,44,72,48,67,47,64,52,58,50,54,54,55,61,52,66,54,72,50,78,51,83);
   bolt(blue,64,52,67,57,71,58,73,63,79,65,81,62,86,60);
   light.setStyle(Paint.Style.STROKE);light.setStrokeJoin(Paint.Join.ROUND);light.setStrokeCap(Paint.Cap.ROUND);
  }
  void bolt(Path path,float... xy){path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);}
  void spark(){
   if(!fx||sheet==null||(pulse!=null&&pulse.isRunning()))return;
   pulse=android.animation.ValueAnimator.ofFloat(0,1,.72f,.48f,.29f,.12f,0);
   pulse.setDuration(740);pulse.setInterpolator(new android.view.animation.LinearInterpolator());
   pulse.addUpdateListener(a->{power=(float)a.getAnimatedValue();setColorFilter(Color.argb((int)(65*power),245,251,255),PorterDuff.Mode.SRC_ATOP);invalidate();});
   pulse.start();
  }
  void trace(Canvas c,Path path,int color){
   light.setColor(color);
   for(int k=4;k>0;k--){light.setAlpha((int)(power*190/(k*k)));light.setStrokeWidth(.68f*k);c.drawPath(path,light);}
   light.setColor(Color.WHITE);light.setAlpha((int)(255*power));light.setStrokeWidth(.38f);c.drawPath(path,light);
  }
  protected void onDraw(Canvas c){
   super.onDraw(c);if(power<=0)return;
   c.save();c.concat(getImageMatrix());c.scale(getDrawable().getIntrinsicWidth()/100f,getDrawable().getIntrinsicHeight()/100f);
   trace(c,amber,0xffff872d);trace(c,blue,0xff19caff);c.restore();
  }
  protected void onDetachedFromWindow(){if(pulse!=null)pulse.cancel();super.onDetachedFromWindow();}
 }
 void select(int n){
  ((SlidingNav)nav).move(n);
  page=n;
  home.setVisibility(n==0?0:8);actions.setVisibility(n<2?0:8);shareButton.setVisibility(n==0?0:8);
  caption.setVisibility(n==1?0:8);caption.setText(title.isEmpty()?(url().isEmpty()?"لا يوجد تحميل نشط":url()):title);
  history.setVisibility(n==2?0:8);settings.setVisibility(n==3?0:8);
  section.setVisibility(n==0?8:0);section.setText(tabs[n]);
  for(int j=0;j<4;j++){
   TextView v=(TextView)nav.getChildAt(j);v.setTextColor(n==j?Color.WHITE:secondary());v.setSelected(n==j);v.getCompoundDrawables()[1].setTint(v.getCurrentTextColor());
  }
  scroll.scrollTo(0,0);
  if(fx){root.setAlpha(.55f);root.animate().alpha(1).setDuration(230).start();}
 }
 static final Uri packageUri=Uri.parse("content://app.sahab.video.updates/Sahab.apk");
 static final String mime="application/vnd.android.package-archive";
 public static class UpdateFile extends ContentProvider{
  public boolean onCreate(){return true;}
  public String getType(Uri uri){return packageUri.equals(uri)?mime:null;}
  public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
   if(!packageUri.equals(uri)||!"r".equals(mode))throw new FileNotFoundException();
   return ParcelFileDescriptor.open(new File(getContext().getCacheDir(),"verified.apk"),ParcelFileDescriptor.MODE_READ_ONLY);
  }
  public android.database.Cursor query(Uri uri,String[] cols,String s,String[] a,String sort){
   if(!packageUri.equals(uri))return null;
   if(cols==null)cols=new String[]{"_display_name","_size"};
   android.database.MatrixCursor c=new android.database.MatrixCursor(cols);
   android.database.MatrixCursor.RowBuilder r=c.newRow();
   for(String col:cols)r.add("_display_name".equals(col)?"Sahab.apk":"_size".equals(col)?Long.valueOf(new File(getContext().getCacheDir(),"verified.apk").length()):null);
   return c;
  }
  public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
  public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
  public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 }
 String version;long code;
 boolean updating,waitingPermission;
 TextView updateState;
 String source(){return prefs.getString("feed","https://github.com/sahabjathr-prog/Sahab/releases/latest/download/sahab.json");}
 void about(){
  LinearLayout card=group("معلومات التطبيق");
  TextView app=label("سحاب  •  "+version,19,ink);app.setTypeface(bold);app.setGravity(Gravity.CENTER);card.addView(app);
  TextView credit=label("من إصدارات شركة جذر ستوديو",16,ink);credit.setGravity(Gravity.CENTER);card.addView(credit);
  ImageView brand=new ImageView(this);brand.setContentDescription("جذر ستوديو");
  try(InputStream in=getAssets().open(night?"JathrDark.png":"JathrLight.png")){
   BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=4;brand.setImageBitmap(BitmapFactory.decodeStream(in,null,opt));
  }catch(IOException ignored){}
  brand.setScaleType(ImageView.ScaleType.FIT_CENTER);brand.setPadding(dp(12),dp(6),dp(12),dp(6));
  card.addView(brand,-1,dp(90));
  add(card,button("سجل التغييرات",false,()->new AlertDialog.Builder(this).setTitle(styled("سجل التغييرات",bold))
   .setMessage(styled("4.2   محرك تحميل أحدث يدعم تغيّرات المواقع\n\n4.1   ربط التحديثات بمستودع سحاب على GitHub\n\n4.0   التحقق من التحديثات ومعلومات جذر ستوديو\n\n3.9   التحميل المتوازي وتنظيم الإعدادات\n\n3.8   أيقونة التطبيق الجديدة\n\n3.7   حركة التنقل ووميض الشعار",medium)).setPositiveButton("إغلاق",null).show()),0);
  LinearLayout box=group("تحديثات سحاب");
  setting(box,"auto","فحص يومي عند فتح التطبيق",null,1);
  setting(box,"wifi","تنزيل التحديث عبر Wi-Fi فقط",null,1);
  updateState=label(updating?"جارٍ العمل…":source().isEmpty()?"لم يُضبط مصدر التحديثات بعد.":"المصدر  "+Uri.parse(source()).getHost(),14,secondary());box.addView(updateState);
  add(box,button("التحقق من التحديثات",true,()->checkUpdate(true)),0);
  add(box,button("مصدر التحديثات",false,this::configure),0);
 }
 void configure(){
  if(updating)return;
  EditText e=field("https://…/sahab.json");e.setText(source());e.setTextDirection(View.TEXT_DIRECTION_LTR);
  new AlertDialog.Builder(this).setTitle(styled("مصدر التحديثات",bold)).setMessage("استخدم رابط الشركة الموثوق لملف JSON أو مستودع GitHub العام. اتركه فارغًا لإلغاء الربط.").setView(e)
  .setPositiveButton("حفظ",(d,w)->{
   String url=e.getText().toString().trim();
   if(url.matches("https://github[.]com/[A-Za-z0-9._-]+/[A-Za-z0-9._-]+/?"))url=url.replaceAll("/$","")+"/releases/latest/download/sahab.json";
   if(!url.isEmpty()&&!valid(url)){updateState.setText("أدخل رابط HTTPS صحيحًا.");return;}
   prefs.edit().putString("feed",url).remove("checked").apply();
   updateState.setText(url.isEmpty()?"لم يُضبط مصدر التحديثات بعد.":"تم حفظ المصدر");
   if(!url.isEmpty())checkUpdate(true);
  }).setNegativeButton("إلغاء",null).show();
 }
 boolean valid(String s){
  try{URI u=new URI(s);return "https".equals(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null;}catch(Exception e){return false;}
 }
 void fetch(String url,OutputStream out,int limit,boolean apk)throws Exception{
  android.net.Network net=null;
  if(apk&&prefs.getInt("wifi",1)==1){
   android.net.ConnectivityManager cm=getSystemService(android.net.ConnectivityManager.class);
   net=cm.getActiveNetwork();android.net.NetworkCapabilities caps=cm.getNetworkCapabilities(net);
   if(caps==null||!caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI))throw new NoWifi();
  }
  for(int i=0;i<6;i++){
   if(!valid(url))throw new IOException();
   URL u=new URL(url);
   HttpURLConnection c=(HttpURLConnection)(net==null?u.openConnection():net.openConnection(u));
   try{
    c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(30000);c.setUseCaches(false);
    int status=c.getResponseCode();
    if(status>=300&&status<400){url=new URL(u,c.getHeaderField("Location")).toString();continue;}
    if(status!=200||c.getContentLengthLong()>limit)throw new IOException();
    try(InputStream in=c.getInputStream()){
     byte[] buf=new byte[65536];int n,total=0,previous=0;
     while((n=in.read(buf))!=-1){
      total+=n;if(total>limit)throw new IOException();out.write(buf,0,n);
      if(apk&&total-previous>=1048576){previous=total;int mb=total/1048576;runOnUiThread(()->updateState.setText("تنزيل التحديث  "+mb+" MB"));}
     }
    }
    return;
   }finally{c.disconnect();}
  }
  throw new IOException();
 }
 static class NoWifi extends IOException{}
 void checkUpdate(boolean manual){
  if(updating)return;
  if(source().isEmpty()){if(manual)configure();return;}
  if(!manual&&(prefs.getInt("auto",1)==0||System.currentTimeMillis()-prefs.getLong("checked",0)<86400000L))return;
  updating=true;updateState.setText("جارٍ التحقق…");String endpoint=source();
  new Thread(()->{
   try{
    ByteArrayOutputStream data=new ByteArrayOutputStream();fetch(endpoint,data,65536,false);
    JSONObject j=new JSONObject(data.toString("UTF-8"));
    long next=j.getLong("versionCode");String name=j.getString("versionName"),url=j.getString("url"),hash=j.getString("sha256");
    if(next<1||!valid(url)||!hash.matches("[a-fA-F0-9]{64}")||!name.matches("[0-9.]{1,20}"))throw new IOException();
    runOnUiThread(()->{
     updating=false;if(isFinishing()||isDestroyed())return;
     prefs.edit().putLong("checked",System.currentTimeMillis()).apply();
     if(next<=code){updateState.setText("لا يوجد إصدار أحدث في هذا المصدر.");return;}
     updateState.setText("يتوفر سحاب "+name);
     new AlertDialog.Builder(this).setTitle(styled("تحديث سحاب إلى "+name,bold)).setMessage(styled("الإصدار الحالي "+version+"\n"+j.optString("notes")+"\n\nسيطلب أندرويد موافقتك قبل التثبيت.",medium))
      .setPositiveButton("تحديث الآن",(d,w)->downloadUpdate(next,url,hash)).setNegativeButton("لاحقًا",null).show();
    });
   }catch(Exception e){runOnUiThread(()->{updating=false;updateState.setText("تعذّر التحقق. راجع الاتصال ومصدر التحديثات.");});}
  }).start();
 }
 void downloadUpdate(long next,String url,String hash){
  if(updating)return;updating=true;updateState.setText("جارٍ تنزيل التحديث…");
  Toast.makeText(this,"بدأ تنزيل التحديث. أبقِ سحاب مفتوحًا.",Toast.LENGTH_LONG).show();
  new Thread(()->{
   File tmp=new File(getCacheDir(),"incoming.apk");
   try{
    java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
    try(OutputStream out=new java.security.DigestOutputStream(new FileOutputStream(tmp),digest)){fetch(url,out,250*1024*1024,true);}
    StringBuilder hex=new StringBuilder();for(byte b:digest.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
    if(!hash.equalsIgnoreCase(hex.toString()))throw new SecurityException();
    android.content.pm.PackageManager pm=getPackageManager();int flags=android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES;
    android.content.pm.PackageInfo info=pm.getPackageArchiveInfo(tmp.getPath(),flags);
    if(info==null||!getPackageName().equals(info.packageName)||info.getLongVersionCode()!=next||next<=code||info.signingInfo==null||
     !java.util.Arrays.equals(info.signingInfo.getApkContentsSigners(),pm.getPackageInfo(getPackageName(),flags).signingInfo.getApkContentsSigners()))throw new SecurityException();
    if(!tmp.renameTo(new File(getCacheDir(),"verified.apk")))throw new IOException();
    runOnUiThread(()->{updating=false;updateState.setText("تم التحقق من التحديث.");installUpdate();});
   }catch(Exception e){
    tmp.delete();String msg=e instanceof NoWifi?"اتصل بشبكة Wi-Fi أو غيّر إعداد التنزيل.":e instanceof SecurityException?"رُفض التحديث لتعذّر التحقق من الملف أو التوقيع.":"تعذّر تنزيل التحديث. حاول مجددًا.";
    runOnUiThread(()->{updating=false;updateState.setText(msg);Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});
   }
  }).start();
 }
 void installUpdate(){
  try{
   if(!getPackageManager().canRequestPackageInstalls()){
    waitingPermission=true;startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));return;
   }
   startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(packageUri,mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }catch(Exception e){waitingPermission=false;updateState.setText("تعذّر فتح مثبّت أندرويد.");}
 }
 LinearLayout group(String name){
  LinearLayout card=box(false);panel(card);card.setPadding(dp(10),dp(8),dp(10),dp(9));
  TextView heading=label(name,17,orange);heading.setTypeface(bold);card.addView(heading);
  add(settings,card,0);return card;
 }
 void setting(LinearLayout group,String key,String name,String[] values,int def){
  int index=prefs.getInt(key,def);
  if(group.getChildCount()>1){
   View rule=new View(this);rule.setBackgroundColor(night?0x33ffffff:0x220f3551);
   group.addView(rule,-1,dp(1));
  }
  LinearLayout row=box(true);row.setMinimumHeight(dp(54));
  row.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x27ff7822),null,bg(Color.WHITE)));
  TextView titleView=label(name,16,ink);row.addView(titleView,new LinearLayout.LayoutParams(0,-2,1));
  if(values==null){
   Switch toggle=new Switch(this);toggle.setChecked(index==1);
   toggle.setContentDescription(name);toggle.setThumbTintList(android.content.res.ColorStateList.valueOf(index==1?accent:0xffbac3cf));
   toggle.setTrackTintList(android.content.res.ColorStateList.valueOf(index==1?0x88ff833d:0x60748596));
   toggle.setOnCheckedChangeListener((v,on)->{prefs.edit().putInt(key,on?1:0).apply();render();});
   row.setOnClickListener(v->toggle.toggle());row.addView(toggle);
  }else{
   TextView value=label(values[index]+"  ▾",15,secondary());row.addView(value);
   row.setOnClickListener(view->new AlertDialog.Builder(this).setTitle(styled(name,bold)).setSingleChoiceItems(choices(values),index,(d,i)->{
    d.dismiss();prefs.edit().putInt(key,i).apply();render();
   }).show());
  }
  group.addView(row);
 }
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 public void onBackPressed(){if(page!=0)select(0);else super.onBackPressed();}
 class Key extends View{
  boolean play;
  Key(boolean play,Runnable r){
   super(Main.this);this.play=play;setLayerType(LAYER_TYPE_SOFTWARE,null);
   setContentDescription(play?"تشغيل الفيديو":"تحميل الفيديو");setOnClickListener(v->r.run());
  }
  protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
  protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),r=Math.min(w,h)*.315f;
   Paint p=new Paint(3);
   c.translate(w/2,h/2+(isPressed()?dp(2):0));
   if(isPressed())c.scale(.94f,.94f);
   p.setColor(0xffff9859);p.setShadowLayer(dp(7),0,dp(2),0x92ff6928);
   c.drawCircle(0,0,r+dp(2),p);p.clearShadowLayer();
   if(night){p.setColor(0xff273854);c.drawCircle(0,0,r,p);r-=dp(3);}
   p.setShader(new LinearGradient(-r,-r,r,r,night?0xffff9833:Color.WHITE,night?0xffff4500:0xffeef2fc,Shader.TileMode.CLAMP));
   c.drawCircle(0,0,r,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
   p.setColor(night?Color.WHITE:0xfff05a0a);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(r*.095f);
   Path path=new Path();
   if(play){path.moveTo(-r*.12f,-r*.27f);path.lineTo(r*.25f,0);path.lineTo(-r*.12f,r*.27f);path.close();p.setStyle(Paint.Style.FILL_AND_STROKE);}
   else{path.moveTo(0,-r*.34f);path.lineTo(0,r*.15f);path.moveTo(-r*.22f,-r*.04f);path.lineTo(0,r*.18f);path.lineTo(r*.22f,-r*.04f);path.moveTo(-r*.29f,r*.38f);path.lineTo(r*.29f,r*.38f);}
   c.drawPath(path,p);
  }
 }
 LinearLayout deck(LinearLayout body,boolean play,Runnable task){
  LinearLayout frame=box(true);GradientDrawable glass=metal(false);glass.setCornerRadius(dp(21));frame.setBackground(glass);frame.setClipToOutline(true);frame.setElevation(dp(5));
  body.setPadding(dp(10),dp(6),dp(10),dp(6));body.setMinimumHeight(dp(100));
  frame.addView(body,new LinearLayout.LayoutParams(0,-2,1));
  frame.addView(new Key(play,task),new LinearLayout.LayoutParams(dp(84),-1));return frame;
 }
 TextView button(String s,boolean primary,Runnable r){
  TextView t=label(s,16,primary?Color.WHITE:ink);t.setGravity(Gravity.CENTER);t.setTypeface(bold);
  t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x40000000),metal(primary),null));
  if(primary){t.setShadowLayer(dp(2),0,dp(1),0x99542701);t.setOutlineSpotShadowColor(accent);t.setOutlineAmbientShadowColor(accent);}
  t.setElevation(dp(5));t.setMinHeight(dp(52));t.setPadding(dp(14),0,dp(14),0);t.setOnClickListener(v->{if(fx){v.setScaleX(.964f);v.setScaleY(.95f);v.animate().scaleX(1).scaleY(1).setDuration(180).start();}r.run();});return t;
 }
 EditText field(String hint){
  EditText e=new EditText(this);e.setHint(hint);e.setSingleLine();e.setInputType(17);e.setTypeface(medium);e.setTextSize(16);e.setHintTextColor(secondary());e.setTextColor(ink);e.setBackground(null);e.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);e.setPadding(dp(4),0,dp(11),0);
  int px=dp(21);Bitmap link=Bitmap.createBitmap(px,px,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(link);c.scale(px/24f,px/24f);c.rotate(45,12,12);
  Paint p=new Paint(3);p.setColor(secondary());p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);
  c.drawRoundRect(7.5f,1,16.5f,10.5f,4,4,p);c.drawRoundRect(7.5f,13.5f,16.5f,23,4,4,p);c.drawLine(12,8,12,16,p);
  BitmapDrawable icon=new BitmapDrawable(getResources(),link);icon.setBounds(0,0,px,px);
  e.setCompoundDrawables(null,null,icon,null);e.setCompoundDrawablePadding(dp(7));
  return e;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);
  medium=Typeface.createFromAsset(getAssets(),"Tajawal-Medium.ttf");
  bold=Typeface.createFromAsset(getAssets(),"Tajawal-Bold.ttf");
  prefs=getSharedPreferences("local",0);prefs.edit().remove("server").apply();
  try{archive=new JSONArray(prefs.getString("archive","[]"));}catch(Exception e){archive=new JSONArray();}
  try{android.content.pm.PackageInfo self=getPackageManager().getPackageInfo(getPackageName(),0);version=self.versionName;code=self.getLongVersionCode();}catch(Exception e){throw new IllegalStateException(e);}
  render();receive(getIntent());
 }
 void render(){
  String old=input==null?"":input.getText().toString(),message=status==null?"جاهز للتحميل":status.getText().toString();
  int progress=meter==null?0:meter.getProgress();
  int mode=prefs.getInt("mode",0);
  night=mode==2||(mode==0&&(getResources().getConfiguration().uiMode&48)==32);
  accent=0xffff622c;
  ink=night?0xfff5faff:0xff102038;orange=night?0xffff9056:0xffa4320e;
  fx=prefs.getInt("fx",1)==1&&android.animation.ValueAnimator.areAnimatorsEnabled();
  moving=prefs.getInt("motion",1)==1&&android.animation.ValueAnimator.areAnimatorsEnabled();
  FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  stage.addView(new Sky());LinearLayout shell=box(false);stage.addView(shell);
  shell.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  scroll=new ScrollView(this);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  root=box(false);root.setPadding(dp(14),dp(22),dp(14),dp(20));scroll.addView(root);
  LinearLayout top=box(true);top.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);top.setPadding(dp(10),0,dp(10),dp(10));
  top.addView(new Space(this),dp(48),dp(48));
  mark=new Mark();top.addView(mark,new LinearLayout.LayoutParams(0,dp(116),1));
  top.addView(themeButton(),dp(48),dp(48));add(root,top,0);
  section=label("",22,ink);section.setTypeface(bold);add(root,section,0);
  home=box(false);add(root,home,0);
  add(home,label("انسخ رابط الفيديو أو شاركه مع سحاب",16,ink),0);
  LinearLayout line=box(true);panel(line);line.setPadding(dp(5),dp(3),dp(3),dp(3));
  input=field("رابط الفيديو");input.setText(old);input.setEnabled(!busy);
  line.addView(input,new LinearLayout.LayoutParams(0,dp(48),1));
  TextView paste=button("لصق",true,()->clip(true));paste.setMinHeight(dp(40));paste.setElevation(dp(3));paste.setMinWidth(dp(64));
  line.addView(paste);add(home,line,0);
  quality=button("الجودة   ·   "+(height.equals("best")?"أفضل جودة متاحة":height+"p")+"   ▾",false,this::choose);quality.setTypeface(medium);quality.setEnabled(!busy);add(home,quality,0);
  caption=label("",15,ink);caption.setMaxLines(3);add(root,caption,0);
  LinearLayout body=box(false);
  TextView action=label("تحميل الفيديو",21,ink);action.setTypeface(bold);body.addView(action);
  meter=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  GradientDrawable rail=bg(night?0x55b6cbe4:0x30234263),fill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff57a6ff,0xffc6b6bb,0xffff7526});fill.setCornerRadius(dp(8));
  LayerDrawable tracks=new LayerDrawable(new Drawable[]{rail,new ScaleDrawable(fill,Gravity.LEFT,1f,-1f)});
  tracks.setId(0,android.R.id.background);tracks.setId(1,android.R.id.progress);meter.setProgressDrawable(tracks);
  meter.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(7));mp.setMargins(dp(6),dp(4),dp(6),dp(4));body.addView(meter,mp);
  status=label("جاهز للتحميل",14,secondary());body.addView(status);body.setOnClickListener(v->download(false));
  actions=deck(body,false,()->download(false));add(root,actions,0);
  status.setText(message);meter.setProgress(progress);
  shareButton=button("تحميل ومشاركة",true,()->download(true));add(root,shareButton,0);
  for(View item:new View[]{quality,shareButton}){
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)item.getLayoutParams();lp.topMargin=dp(11);
  }
  history=box(false);add(root,history,0);
  settings=box(false);add(root,settings,0);
  LinearLayout speed=group("التحميل");
  setting(speed,"parts","الأجزاء المتزامنة",new String[]{"جزء واحد","جزآن","٤ أجزاء","٨ أجزاء"},2);
  speed.addView(label("يعمل مع فيديوهات HLS وDASH المجزّأة. يُطبّق على التحميل التالي.",14,secondary()));
  LinearLayout appearance=group("المظهر والحركة");
  setting(appearance,"mode","مظهر التطبيق",modes,0);
  setting(appearance,"motion","حركة السحب",null,1);
  setting(appearance,"fx","المؤثرات البصرية",null,1);
  about();
  nav=new SlidingNav();panel(nav);nav.setPadding(dp(3),dp(2),dp(3),dp(2));
  nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  for(int j=0;j<4;j++){
   int index=j;TextView tab=label(tabs[j],16,ink);tab.setCompoundDrawables(null,symbol(j),null,null);tab.setCompoundDrawablePadding(dp(4));tab.setMaxLines(2);tab.setGravity(Gravity.CENTER);tab.setTypeface(medium);tab.setMinHeight(dp(58));tab.setPadding(0,dp(4),0,dp(3));
   tab.setOnClickListener(v->select(index));add(nav,tab,1);
  }
  LinearLayout.LayoutParams bottom=new LinearLayout.LayoutParams(-1,-2);bottom.setMargins(dp(14),dp(4),dp(14),dp(14));shell.addView(nav,bottom);
  setContentView(stage);refresh();select(page);
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void afterTextChanged(android.text.Editable e){height="best";quality.setText("الجودة   ·   أفضل جودة متاحة   ▾");title="";meter.setProgress(0);status.setText("جاهز للتحميل");}
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
  });

 }
 void receive(Intent i){
  if(Intent.ACTION_SEND.equals(i.getAction())&&!busy){select(0);shared=true;fill(i.getStringExtra(Intent.EXTRA_TEXT),true);}
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);receive(i);}
 protected void onResume(){super.onResume();readClip=!shared;shared=false;refresh();
  if(waitingPermission){waitingPermission=false;if(getPackageManager().canRequestPackageInstalls())installUpdate();else updateState.setText("لم يُسمح بالتثبيت.");}
  else checkUpdate(false);
 }
 public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f&&readClip&&!busy){readClip=false;clip(false);}}
 void clip(boolean manual){
  if(busy)return;
  try{
   ClipData c=getSystemService(ClipboardManager.class).getPrimaryClip();
   if(c!=null&&c.getItemCount()>0){fill(c.getItemAt(0).getText(),manual);return;}
  }catch(Exception ignored){}
  if(manual)status.setText("الصق الرابط داخل الحقل.");
 }
 void fill(CharSequence text,boolean manual){
  Matcher m=Pattern.compile("https?://[^\\s<>\"]+").matcher(text==null?"":text);
  if(m.find()){
   String url=m.group().replaceFirst("[،.,)]+$","");
   if(manual||!previous.equals(url)){previous=url;input.setText(url);input.setSelection(0);}
  }else if(manual)status.setText("لم أجد رابطًا في النص.");
 }
 void wipe(File f){
  File[] files=java.nio.file.Files.isSymbolicLink(f.toPath())?null:f.listFiles();
  if(files!=null)for(File x:files)wipe(x);
  f.delete();
 }
 synchronized File runtime() throws Exception {
  String id;try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("engine.id")))){id=r.readLine();}
  File dir=new File(getFilesDir(),"runtime2"),marker=new File(dir,"ready-"+id);
  if(marker.exists())return dir;
  wipe(dir);
  runOnUiThread(()->status.setText("جارٍ تجهيز محرك التحميل…"));
  dir.mkdirs();
  try(java.util.zip.ZipInputStream z=new java.util.zip.ZipInputStream(new BufferedInputStream(getAssets().open("runtime.zip")))){
   java.util.zip.ZipEntry e;byte[] buf=new byte[65536];
   while((e=z.getNextEntry())!=null){
    File f=new File(dir,e.getName());
    if(!f.getCanonicalPath().startsWith(dir.getCanonicalPath()+"/"))throw new IOException();
    f.getParentFile().mkdirs();
    try(OutputStream out=new FileOutputStream(f)){int n;while((n=z.read(buf))!=-1)out.write(buf,0,n);}
   }
  }
  try(BufferedReader r=new BufferedReader(new FileReader(new File(dir,"links")))){
   String line;while((line=r.readLine())!=null){
    String[] a=line.split("\t");File f=new File(dir,a[0]);f.delete();android.system.Os.symlink(a[1],f.getPath());
   }
  }
  marker.createNewFile();return dir;
 }
 File work(){return new File(getCacheDir(),"job");}
 void clearJob(){File[] files=work().listFiles();if(files!=null)for(File f:files)f.delete();}
 JSONObject runEngine(String mode,String url)throws Exception{
  File dir=runtime();String bin=getApplicationInfo().nativeLibraryDir;
  work().mkdirs();clearJob();
  String home=dir+"/python/usr";
  ProcessBuilder pb=new ProcessBuilder(bin+"/libpython.so",dir+"/engine.py",bin,mode,height,url,Integer.toString(1 << prefs.getInt("parts",2)));
  pb.directory(work());pb.redirectErrorStream(true);
  java.util.Map<String,String> env=pb.environment();
  env.put("LD_LIBRARY_PATH",home+"/lib:"+dir+"/ffmpeg/usr/lib:"+bin);
  env.put("PYTHONHOME",home);env.put("HOME",getFilesDir().getPath());
  env.put("TMPDIR",getCacheDir().getPath());env.put("SSL_CERT_FILE",dir+"/certifi/cacert.pem");
  env.put("PYTHONUTF8","1");env.put("PATH",bin+":"+env.get("PATH"));
  runOnUiThread(()->status.setText("جارٍ فحص الفيديو…"));
  java.lang.Process proc=pb.start();JSONObject result=null;String last="";
  try(BufferedReader r=new BufferedReader(new InputStreamReader(proc.getInputStream(),"UTF-8"))){
   String l;while((l=r.readLine())!=null){
    if(l.startsWith("RESULT "))result=new JSONObject(l.substring(7));
    if(l.contains("PROGRESS "))l=l.substring(l.lastIndexOf("PROGRESS "));if(l.startsWith("PROGRESS ")&&!l.equals(last)){last=l;String p=l.substring(9);runOnUiThread(()->{status.setText("جارٍ التحميل  "+p);if(p.matches("[0-9]+%"))meter.setProgress(Integer.parseInt(p.replace("%","")),fx);});}
   }
  }
  if(proc.waitFor()!=0||result==null)throw new IOException();
  return result;
 }
 String url(){return input.getText().toString().trim();}
 boolean direct(String u){String p=Uri.parse(u).getPath();return p!=null&&p.toLowerCase().endsWith(".mp4");}
 boolean ready(){
  if(busy)return false;
  if(!url().matches("https?://\\S+")){status.setText("أدخل رابط فيديو أولًا.");return false;}
return true;
 }
 void lock(boolean b){
  busy=b;input.setEnabled(!b);if(b)meter.setProgress(0);quality.setEnabled(!b);setRequestedOrientation(b?14:-1);
 }
 void fail(){runOnUiThread(()->{lock(false);status.setText("تعذّر جلب الفيديو. تأكد أن الرابط عام وأن الاتصال والمساحة كافيان. قد تتطلب المنصة تسجيل الدخول.");});}
 void choose(){
  if(!ready())return;
  String u=url();if(direct(u)){status.setText("الملف المباشر متاح بجودته الأصلية.");return;}
  lock(true);mark.spark();status.setText("جارٍ البحث عن الجودات…");
  new Thread(()->{
   try{
    JSONObject obj=runEngine("info",u);JSONArray list=obj.getJSONArray("heights");
    String[] names=new String[list.length()+1];names[0]="أفضل جودة متاحة";
    for(int j=1;j<names.length;j++)names[j]=list.getInt(j-1)+"p";
    runOnUiThread(()->{lock(false);title=obj.optString("title");status.setText(title);
     new AlertDialog.Builder(this).setTitle(styled("اختر الجودة",bold)).setItems(choices(names),(d,i)->{height=i==0?"best":list.optString(i-1);quality.setText("الجودة   ·   "+names[i]+"   ▾");}).show();});
   }catch(Exception e){fail();}
  }).start();
 }
 void download(boolean share){
  if(!ready())return;String u=url();lock(true);mark.spark();status.setText("جارٍ تجهيز الفيديو… أبقِ التطبيق مفتوحًا.");
  new Thread(()->{
   Uri item=null;
   try{
    JSONObject result=runEngine("save",u);
    title=result.optString("title");
    File video=null;
    for(File f:work().listFiles())if(f.getName().matches("clip[.](mp4|webm|mkv|mov|m4v|3gp|ts)"))video=f;
    if(video==null)throw new IOException();
    String ext=video.getName().substring(5);
    String type=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
    if(type==null)type=ext.equals("mkv")?"video/x-matroska":"video/mp4";
    runOnUiThread(()->status.setText("جارٍ حفظ الفيديو…"));
    String name=title.isEmpty()?"سحاب "+android.text.format.DateFormat.format("yyyy-MM-dd HH.mm.ss",System.currentTimeMillis()):title;
    ContentValues v=new ContentValues();v.put("_display_name",name.replaceAll("[^\\p{L}\\p{N} ._-]","_").substring(0,Math.min(65,name.replaceAll("[^\\p{L}\\p{N} ._-]","_").length()))+"."+ext);
    v.put("mime_type",type.split(";")[0]);v.put("relative_path","Movies/Sahab");v.put("is_pending",1);
    ContentResolver cr=getContentResolver();item=cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,v);
    long total=0,last=0;
    try(InputStream in=new FileInputStream(video);OutputStream out=cr.openOutputStream(item)){
     byte[] bytes=new byte[65536];int n;while((n=in.read(bytes))!=-1){out.write(bytes,0,n);total+=n;
      if(total-last>1048576){last=total;long mb=total/1048576;runOnUiThread(()->status.setText("جارٍ التحميل… "+mb+" MB"));}}
    }
    if(total==0||video.length()!=total)throw new IOException();
    v.clear();v.put("is_pending",0);cr.update(item,v,null,null);
    Uri done=item;JSONObject entry=new JSONObject().put("uri",done.toString()).put("name",name);
    runOnUiThread(()->{archive.put(entry);prefs.edit().putString("archive",archive.toString()).apply();lock(false);meter.setProgress(100);status.setText("✓  تم الحفظ في الأرشيف");if(fx){status.setScaleX(.7f);status.setScaleY(.7f);status.animate().scaleX(1).scaleY(1).setDuration(400).setInterpolator(new android.view.animation.OvershootInterpolator()).start();}refresh();if(share)open(done,true);});
   }catch(Exception e){if(item!=null)try{getContentResolver().delete(item,null,null);}catch(Exception ignored){}fail();}
   finally{clearJob();}
  }).start();
 }
 void open(Uri uri,boolean share){
  Intent i=new Intent(share?Intent.ACTION_SEND:Intent.ACTION_VIEW);
  if(share){i.setType("video/*");i.putExtra(Intent.EXTRA_STREAM,uri);i.setClipData(ClipData.newRawUri("video",uri));}
  else i.setDataAndType(uri,"video/*");
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  try{startActivity(share?Intent.createChooser(i,"مشاركة الفيديو"):i);}catch(Exception e){Toast.makeText(this,"تعذر فتح الفيديو",0).show();}
 }
 void refresh(){
  history.removeAllViews();
  for(int j=archive.length()-1;j>=0;j--){
   JSONObject row=archive.optJSONObject(j);Uri uri=Uri.parse(row.optString("uri"));
   try{if(getContentResolver().getType(uri)==null)continue;}catch(Exception e){continue;}
   LinearLayout body=box(false);TextView name=label(row.optString("name"),16,ink);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setTypeface(bold);
   name.setOnClickListener(v->open(uri,false));body.addView(name);
   TextView send=label("مشاركة الفيديو",15,orange);send.setTypeface(bold);send.setMinHeight(dp(48));send.setOnClickListener(v->open(uri,true));body.addView(send);
   add(history,deck(body,true,()->open(uri,false)),0);
  }
  if(history.getChildCount()==0){TextView empty=label("ستظهر هنا الفيديوهات التي تحمّلها",15,ink);empty.setGravity(Gravity.CENTER);empty.setBackground(metal(false));empty.setMinHeight(dp(92));add(history,empty,0);}
 }
}
