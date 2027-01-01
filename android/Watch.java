package app.sahab.video;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** The page of the player. One finger does it all: across = the time, up and down = the sound on the right and the light on the
 left, twice at a side = ten seconds, held = double speed. The time runs from the right, like every bar in the app. */
public class Watch extends Look{
 Play.Track track;Words words;boolean full,locked,shown=true,cc,dragging;
 FrameLayout stage,screen,over;View page;LinearLayout card;TextureView video;SurfaceTexture kept;
 TextView said,tip,wait;ListView list;TextView unlock;
 final List<Panel> panels=new ArrayList<>();
 final Runnable ear=this::sync;
 int line=-2;long touched;
 public void onCreate(Bundle b){super.onCreate(b);look();take(getIntent());render();Play.ears.add(ear);Work.second=ear;screens=getSystemService(android.hardware.display.DisplayManager.class);screens.registerDisplayListener(plug,clock);}
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(mine()&&Play.now.uri.equals(i.getData())&&!finishing){Play.now.heard=false;return;}setIntent(i);finishing=false;kept=null;cutter=null;take(i);render();}
 void take(Intent i){
  Play.Track t=new Play.Track();t.uri=i.getData();t.name=String.valueOf(i.getStringExtra("name"));t.type=String.valueOf(i.getStringExtra("type"));t.url=String.valueOf(i.getStringExtra("url"));t.item=i.getIntExtra("item",0);t.length=i.getLongExtra("length",0);t.from=i.getIntExtra("at",0);i.removeExtra("at");t.secret=i.getBooleanExtra("secret",false);if(t.secret)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
  track=t;words=Words.get(this,key(),t.item);cc=prefs.getInt("cc",1)==1;Play.open(this,t);if(Play.now!=null)Play.now.heard=false;line=-2;
 }
 boolean early(){return Early.is(track.uri);}
 boolean peeks(){return !track.sound()&&!early();}
 boolean mine(){return Play.now!=null&&Play.now.uri.equals(track.uri);}
 // ---- leaving the page: in a small window over the other apps, or only heard, also with the screen locked
 boolean finishing,own,started;Surface face;
 boolean small(){return Build.VERSION.SDK_INT>=26&&isInPictureInPictureMode();}
 boolean floats(){return !track.sound()&&!track.secret&&tv==null&&getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE);}
 protected void onStart(){super.onStart();if(track.secret&&!Secret.open){finish();return;}started=true;own=false;Work.visible=true;if(mine()&&!track.sound()){Play.now.heard=false;if(face!=null)aim();}if(calling)clock.postDelayed(this::plugged,300);tick.run();}
 public void startActivityForResult(Intent i,int code,Bundle b){own=true;super.startActivityForResult(i,code,b);}
 // ---- a television or any other screen: the video fills it, the phone keeps the buttons and the text
 Television tv;boolean calling;android.hardware.display.DisplayManager screens;
 final android.hardware.display.DisplayManager.DisplayListener plug=new android.hardware.display.DisplayManager.DisplayListener(){
  public void onDisplayAdded(int id){clock.postDelayed(Watch.this::plugged,600);}public void onDisplayRemoved(int id){}public void onDisplayChanged(int id){}
 };
 Display other(){Display[] d=screens==null?new Display[0]:screens.getDisplays(android.hardware.display.DisplayManager.DISPLAY_CATEGORY_PRESENTATION);return d.length==0?null:d[0];}
 void plugged(){
  Display d=other();if(d==null||tv!=null||track.sound()||track.secret||!started)return;
  if(calling)show(d);else snack("شاشة خارجية متصلة.","اعرض عليها",()->{Display x=other();if(x!=null)show(x);},null);
 }
 void cast(){
  if(tv!=null){tv.dismiss();return;}
  Display d=other();if(d!=null){show(d);return;}
  calling=true;
  for(Intent i:new Intent[]{new Intent("android.settings.CAST_SETTINGS"),new Intent("com.samsung.wfd.LAUNCH_WFD_PICKER_DLG"),new Intent("android.settings.WIFI_DISPLAY_SETTINGS")})
   try{startActivity(i);Toast.makeText(this,"اختر شاشتك ثم ارجع إلى سحاب",Toast.LENGTH_LONG).show();return;}catch(RuntimeException ignored){}
  snack("افتح «البث» من إعدادات الجوال السريعة، ثم ارجع إلى سحاب.",null,null,null);
 }
 void show(Display d){
  calling=false;Television t=new Television(d);
  try{t.show();}catch(RuntimeException e){snack("تعذّر العرض على هذه الشاشة.",null,null,null);return;}
  tv=t;if(full)full(false);controls();asked="";sync();
 }
 /** The picture that stands there now, kept as a photograph. */
 void shot(){
  TextureView from=tv!=null&&tv.face!=null?tv.view:video;if(from==null||!Play.ready||!from.isAvailable()){snack("لم تظهر الصورة بعد.",null,null,null);return;}
  Bitmap b=null;int w=Play.width>0?Play.width:from.getWidth(),h=Play.height>0?Play.height:from.getHeight();
  try{b=from.getBitmap(w,h);}catch(RuntimeException|OutOfMemoryError e){}
  if(b==null){snack("تعذّر حفظ اللقطة.",null,null,null);return;}
  Bitmap pic=b;String name=track.name+" "+time(Play.at()/1000).replace(':','.');Play.Track t=track;
  new Thread(()->{
   android.net.Uri u=null;ContentResolver cr=getContentResolver();
   try{
    ContentValues v=new ContentValues();v.put("_display_name",Work.file(name)+".jpg");v.put("mime_type","image/jpeg");v.put("relative_path","Pictures/Sahab");v.put("is_pending",1);
    u=cr.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
    try(java.io.OutputStream o=cr.openOutputStream(u)){if(!pic.compress(Bitmap.CompressFormat.JPEG,94,o))throw new java.io.IOException();}
    v.clear();v.put("is_pending",0);cr.update(u,v,null,null);
    Work.record(this,new org.json.JSONObject().put("uri",u.toString()).put("name",name).put("url","").put("time",System.currentTimeMillis()));
    android.net.Uri at=u;runOnUiThread(()->{if(!isDestroyed())snack("حُفظت اللقطة.","مشاركة",()->startActivity(Work.send(at,"image/jpeg")),null);});
   }catch(Exception e){if(u!=null)cr.delete(u,null,null);runOnUiThread(()->{if(!isDestroyed())snack("تعذّر حفظ اللقطة.",null,null,null);});}
  }).start();
 }
 /** To which of the two screens the picture goes. */
 void aim(){Play.show(tv!=null&&tv.face!=null?tv.face:face);}
 class Television extends android.app.Presentation{
  Surface face;TextureView view;TextView said;FrameLayout all;
  Television(Display d){super(Watch.this,d);}
  protected void onCreate(Bundle b){
   super.onCreate(b);all=new FrameLayout(getContext());all.setBackgroundColor(0xff000000);view=new TextureView(getContext());all.addView(view,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
   view.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
    public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){face=new Surface(s);if(tv==Television.this)aim();fit();}
    public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
    public boolean onSurfaceTextureDestroyed(SurfaceTexture s){face=null;if(tv==Television.this)aim();return true;}
    public void onSurfaceTextureUpdated(SurfaceTexture s){}
   });
   said=new TextView(getContext());said.setTypeface(bold);said.setTextColor(Color.WHITE);said.setGravity(Gravity.CENTER);said.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);said.setBackground(shape(0xa8000000,16));said.setPadding(28,8,28,10);said.setVisibility(8);
   all.addView(said,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));setContentView(all);all.addOnLayoutChangeListener((v,x,y,c,d,e,f,g,h)->{if(c-x!=g-e||d-y!=h-f)v.post(this::fit);});
  }
  void fit(){
   int w=all.getWidth(),h=all.getHeight();if(w<=0||h<=0)return;float vw=Play.width>0?Play.width:16,vh=Play.height>0?Play.height:9;int how=prefs.getInt("shape",0);if(how>2){vw=how==3?16:4;vh=how==3?9:3;}
   float k=how==1?Math.max(w/vw,h/vh):Math.min(w/vw,h/vh);FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)view.getLayoutParams();p.width=how==2?w:Math.round(vw*k);p.height=how==2?h:Math.round(vh*k);view.setLayoutParams(p);
   said.setTextSize(0,h*.05f);((FrameLayout.LayoutParams)said.getLayoutParams()).bottomMargin=h/18;
  }
  protected void onStop(){super.onStop();if(tv==this){tv=null;Watch.this.aim();if(!isFinishing()&&!isDestroyed()){controls();asked="";sync();}}}
 }
 protected void onUserLeaveHint(){super.onUserLeaveHint();if(Build.VERSION.SDK_INT<31&&!own&&prefs.getInt("float",1)==1&&floats()&&mine()&&Play.playing())window();}
 void window(){try{enterPictureInPictureMode(params());}catch(RuntimeException e){snack("لا يسمح جوالك بالنافذة الصغيرة لسحاب.",null,null,null);}}
 String asked="";
 android.app.PictureInPictureParams params(){
  int w=Math.max(1,Play.width),h=Math.max(1,Play.height);if(Play.width<=0){w=16;h=9;}
  if(w>h*2.35f){w=235;h=100;}else if(h>w*2.35f){w=100;h=235;}
  Rect r=new Rect();if(screen!=null&&!small())screen.getGlobalVisibleRect(r);
  boolean on=Play.playing();List<android.app.RemoteAction> l=new ArrayList<>();
  l.add(remote(android.R.drawable.ic_media_rew,"رجوع 10 ثوانٍ","back"));l.add(remote(on?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,on?"إيقاف":"تشغيل","toggle"));l.add(remote(android.R.drawable.ic_media_ff,"تقديم 10 ثوانٍ","ahead"));
  android.app.PictureInPictureParams.Builder b=new android.app.PictureInPictureParams.Builder().setAspectRatio(new android.util.Rational(w,h)).setActions(l);
  if(!r.isEmpty())b.setSourceRectHint(r);
  if(Build.VERSION.SDK_INT>=31)b.setAutoEnterEnabled(on&&prefs.getInt("float",1)==1).setSeamlessResizeEnabled(true);
  return b.build();
 }
 android.app.RemoteAction remote(int icon,String name,String what){
  return new android.app.RemoteAction(Icon.createWithResource(this,icon),name,name,android.app.PendingIntent.getService(this,what.hashCode(),new Intent(this,Play.class).setAction(what),android.app.PendingIntent.FLAG_IMMUTABLE));
 }
 public void onPictureInPictureModeChanged(boolean in,android.content.res.Configuration c){
  super.onPictureInPictureModeChanged(in,c);
  if(!in&&!started){finishing=true;finish();return;} // the small window was closed
  if(in)full(full);else render();
 }
 /** Leaves the page; the video goes on as a sound, with the small bar in the app. */
 void heard(){
  if(!mine())return;Play.now.heard=true;Play.show(null);if(!Play.playing())Play.play();own=true;finish();
  if(isTaskRoot())startActivity(new Intent(this,Main.class));
 }
 protected void onStop(){
  super.onStop();started=false;Work.visible=false;clock.removeCallbacks(tick);
  if(track.secret&&!isFinishing()&&!isChangingConfigurations()){Secret.open=false;if(!track.sound())Play.pause();}
  if(tv!=null)return; // still seen on the other screen
  if(!mine()||track.sound()||Play.now.heard||isChangingConfigurations())return;
  // nobody sees the picture: only the sound goes on, or all of it stops (another page of the app was opened)
  if(own||prefs.getInt("behind",1)!=1||isFinishing())Play.pause();
  Play.show(null);
 }
 protected void onDestroy(){
  screens.unregisterDisplayListener(plug);if(tv!=null)tv.dismiss();
  if(peek!=null){peek.end();peek=null;}Play.ears.remove(ear);if(Work.second==ear)Work.second=null;
  if(isFinishing()&&mine()&&(track.secret||!track.sound()&&!Play.now.heard)){Play.show(null);Play.close();}
  super.onDestroy();
 }
 public void onBackPressed(){if(locked)return;if(cutter!=null&&!full){uncut();return;}if(full)full(false);else super.onBackPressed();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(small()){stage.post(this::place);return;}if(!track.sound()&&c.orientation==2&&c.screenHeightDp<600)full=true;render();} // turned on its side: the whole screen
 final Runnable tick=new Runnable(){public void run(){sync();clock.removeCallbacks(this);clock.postDelayed(this,Play.playing()?250:1000);}};

 String key(){return track.url.isEmpty()?track.uri.toString():track.url;}
 /** A subtitle file of the phone. */
 void pick(){try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),7);}catch(RuntimeException e){snack("لم أجد تطبيقًا لاختيار الملفات.",null,null,null);}}
 protected void onActivityResult(int code,int ok,Intent i){
  super.onActivityResult(code,ok,i);if(code!=7||ok!=RESULT_OK||i==null||i.getData()==null)return;
  int n=0;
  try(java.io.InputStream in=getContentResolver().openInputStream(i.getData())){
   java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();byte[] b=new byte[16384];int r;while((r=in.read(b))>0&&o.size()<6000000)o.write(b,0,r);
   n=Words.add(this,key(),track.item,track.name,o.toByteArray());
  }catch(Exception|OutOfMemoryError e){}
  if(n==0){snack("هذا ليس ملف ترجمة أعرفه (srt أو vtt أو ass).",null,null,null);return;}
  fresh();snack("أُضيفت الترجمة.",null,null,null);
 }
 void fresh(){words=Words.get(this,key(),track.item);cc=true;prefs.edit().putInt("cc",1).apply();line=-2;touched=0;words();sync();}
 // ---- building
 void render(){
  look();panels.clear();list=null;wait=null;card=null;
  stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  stage.addView(new Sky());area=new FrameLayout(this);foot=16;
  area.setOnApplyWindowInsetsListener((v,w)->{if(full||small())v.setPadding(0,0,0,0);else v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  LinearLayout all=box(false);page=all;all.setPadding(dp(14),dp(8),dp(14),dp(12));LinearLayout head=top(track.name);if(!track.secret)head.addView(white(CUT,"قص مقطع",this::cut),dp(48),dp(48));all.addView(head,-1,-2);area.addView(all,-1,-1);
  if(track.sound())sound(all);else picture(all);
  Panel p=new Panel();add(all,p.view(track.sound()),0);
  if(track.sound())night(all);
  LinearLayout.LayoutParams w=new LinearLayout.LayoutParams(-1,0,1);w.setMargins(dp(3),dp(6),dp(3),dp(4));
  card=box(false);all.addView(card,w);about();words();
  setContentView(stage);if(!track.sound())full(full);
  View focus=getCurrentFocus();if(focus!=null)focus.clearFocus();
  sync();
 }
 void sound(LinearLayout all){
  // the cloud is still here: it may be a recitation
  mark=new Mark();mark.setClickable(false);mark.setOnClickListener(null);mark.setClickable(false);
  boolean small=words!=null||getResources().getConfiguration().screenHeightDp<640;LinearLayout cover=box(false);cover.addView(mark,-1,dp(small?110:190));
  TextView n=label(track.name,20,ink);n.setTypeface(bold);n.setGravity(Gravity.CENTER);n.setMaxLines(2);n.setEllipsize(android.text.TextUtils.TruncateAt.END);add(cover,n,0);
  // the same finger as over a film: across, held, twice; nothing up and down
  FrameLayout f=new FrameLayout(this);f.addView(cover,-1,-2);tip=tips();f.addView(tip,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL));f.setOnTouchListener(new Finger());all.addView(f,-1,-2);
 }
 TextView tips(){TextView t=label("",15,Color.WHITE);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setBackground(round(0xa0101b2e,16));t.setPadding(dp(14),dp(4),dp(14),dp(4));t.setCompoundDrawablePadding(dp(10));t.setVisibility(8);t.setTextDirection(View.TEXT_DIRECTION_LTR);return t;}
 /** When it should stop by itself. */
 void night(LinearLayout all){
  LinearLayout row=box(true);TextView t=label("يتوقف بعد",15,ink);t.setCompoundDrawables(null,null,symbol(MOON,20,secondary()),null);t.setCompoundDrawablePadding(dp(8));row.addView(t);
  row.addView(naps(()->{}),new LinearLayout.LayoutParams(0,-2,1));add(all,row,0);
 }
 View naps(Runnable then){
  int now=0;for(int i=0;i<Play.NIGHTS.length;i++)if(Play.NIGHTS[i]==Play.sleep)now=i;
  return seg(new Object[]{"لا","15 د","30 د","ساعة","آخره"},new String[]{"لا يتوقف","بعد 15 دقيقة","بعد 30 دقيقة","بعد ساعة","بعد نهاية المقطع"},now,i->{Play.sleep(Play.NIGHTS[i]);sync();then.run();});
 }
 ImageView moon;
 void nap(){
  Sheet[] s={null};TextView t=label("يخفت الصوت قليلًا قليلًا ثم يتوقف",15,secondary());t.setGravity(Gravity.CENTER);
  s[0]=new Sheet(Play.sleep==0?"يتوقف بعد":"يتوقف "+Play.nap());s[0].view(naps(()->clock.postDelayed(()->{if(!isDestroyed())s[0].dismiss();},260))).view(t).show();
 }
 /** The room of the video in the page; the video itself lies over it, so that it can grow to the whole screen without a break. */
 View room;
 void picture(LinearLayout all){
  room=new android.widget.Space(this);all.addView(room,-1,dp(200));
  room.addOnLayoutChangeListener((v,a,b,c,d,e,f,g,h)->{if(!full)place();});
  screen=new FrameLayout(this);screen.setBackground(round(0xff000000,R));screen.setClipToOutline(true);
  video=new TextureView(this);
  video.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
   public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){
    if(kept!=null&&kept!=s){video.setSurfaceTexture(kept);return;}
    kept=s;face=new Surface(s);aim();
   }
   public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
   public boolean onSurfaceTextureDestroyed(SurfaceTexture s){return s!=kept||isFinishing();}
   public void onSurfaceTextureUpdated(SurfaceTexture s){}
  });
  screen.addView(video,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
  said=label("",17,Color.WHITE);said.setTypeface(bold);said.setGravity(Gravity.CENTER);said.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);said.setBackground(round(0xa8000000,10));said.setPadding(dp(12),dp(3),dp(12),dp(4));said.setVisibility(8);
  over=new FrameLayout(this);screen.addView(over,-1,-1);
  ride=new Ride(null);FrameLayout.LayoutParams rp=new FrameLayout.LayoutParams(-1,dp(104),Gravity.BOTTOM);screen.addView(ride,rp);
  screen.addView(said,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
  tip=tips();
  screen.addView(tip,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL)); // at the edge: the middle belongs to the film
  screen.setOnTouchListener(new Finger());screen.setContentDescription("الفيديو");
  area.addView(screen,1,1);
 }
 static GradientDrawable shape(int color,float r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(r);return g;}
 GradientDrawable round(int color,int r){return shape(color,dp(r));}
 /** Puts the video where its room is, or over everything, and keeps its proportions. */
 void place(){
  if(screen==null||room==null)return;
  int w,h;FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)screen.getLayoutParams();
  float vw=Play.width>0&&mine()?Play.width:16,vh=Play.height>0&&mine()?Play.height:9;
  boolean all=full||small();if(all){p.width=p.height=-1;p.setMargins(0,0,0,0);w=stage.getWidth();h=stage.getHeight();}
  else{
   w=page.getWidth()-page.getPaddingLeft()-page.getPaddingRight();if(w<=0)return;
   h=Math.min(Math.round(w*vh/vw),Math.round(area.getHeight()*.42f));h=Math.max(h,dp(120));
   if(room.getLayoutParams().height!=h){room.getLayoutParams().height=h;room.post(room::requestLayout);}
   p.gravity=Gravity.TOP|Gravity.LEFT;p.width=w;p.height=h;p.leftMargin=page.getPaddingLeft();p.topMargin=room.getTop();
  }
  screen.setLayoutParams(p);
  if(w>0&&h>0){
   int how=full&&!small()?shape:0;if(how>2){vw=how==3?16:4;vh=how==3?9:3;}
   float k=how==1?Math.max(w/vw,h/vh):Math.min(w/vw,h/vh);wide=how==2?w:Math.round(vw*k);high=how==2?h:Math.round(vh*k);
   FrameLayout.LayoutParams v=(FrameLayout.LayoutParams)video.getLayoutParams();if(v.width!=wide||v.height!=high){v.width=wide;v.height=high;video.setLayoutParams(v);}
   roomW=w;roomH=h;zoom(small()?1:zoom);
  }
  FrameLayout.LayoutParams s=(FrameLayout.LayoutParams)said.getLayoutParams();s.setMargins(dp(16),0,dp(16),dp(full?shown&&!locked?156:26:10));said.setLayoutParams(s);
 }
 // ---- a small picture of the place under the finger, while the bar is pulled
 Peek peek;
 class Peek{
  final android.net.Uri uri=track.uri;final int all=Play.length();final Bitmap[] got=new Bitmap[241];volatile int want=-1;volatile boolean on,over,none;
  final HandlerThread thread=new HandlerThread("peek",android.os.Process.THREAD_PRIORITY_BACKGROUND);final Handler work;android.media.MediaMetadataRetriever file;
  final LinearLayout box;final ImageView pic;final TextView at;final int w,h;
  Peek(){
   float k=Play.width>0&&Play.height>0?Play.width/(float)Play.height:16/9f;w=k>=1?dp(168):Math.round(dp(150)*k);h=k>=1?Math.round(dp(168)/k):dp(150);
   box=box(false);box.setGravity(Gravity.CENTER_HORIZONTAL);box.setPadding(dp(4),dp(4),dp(4),dp(2));box.setBackground(round(0xe6101b2e,16));box.setElevation(dp(10));
   pic=new ImageView(Watch.this);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);pic.setBackground(round(0xff22334d,12));pic.setClipToOutline(true);box.addView(pic,w,h);
   at=label("",15,Color.WHITE);at.setTypeface(bold);at.setGravity(Gravity.CENTER);at.setPadding(dp(12),dp(2),dp(12),dp(2));box.addView(at,-2,-2);
   thread.start();work=new Handler(thread.getLooper());
  }
  void at(SeekBar bar,int ms){over(bar,bar.getPaddingLeft()+(bar.getWidth()-bar.getPaddingLeft()-bar.getPaddingRight())*(1-ms/(float)all),ms);}
  /** Over a bar, at x of it. */
  void over(View bar,float at0,int ms){
   if(over||all<=0)return;on=true;
   if(box.getParent()!=stage){if(box.getParent()!=null)((ViewGroup)box.getParent()).removeView(box);stage.addView(box,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT));}
   box.setVisibility(0);at.setText(time(ms/1000));int k=(int)(ms*240L/all),near=-1;
   for(int d=0;d<=240&&near<0;d++)if(k-d>=0&&got[k-d]!=null)near=k-d;else if(k+d<=240&&got[k+d]!=null)near=k+d;
   asks=k;if(near>=0){pic.setImageBitmap(got[near]);shows=near;}else{pic.setImageDrawable(null);shows=null;}
   if(got[k]==null&&!none){want=k;work.removeCallbacks(run);work.post(run);}
   int[] b=new int[2],s=new int[2];bar.getLocationInWindow(b);stage.getLocationInWindow(s);box.measure(0,0);int bw=box.getMeasuredWidth(),bh=box.getMeasuredHeight();
   float x=b[0]-s[0]+at0-bw/2f;
   box.setTranslationX(Math.max(dp(8),Math.min(stage.getWidth()-bw-dp(8),x)));box.setTranslationY(Math.max(dp(4),b[1]-s[1]-bh-dp(2)));
  }
  void hide(){on=false;box.setVisibility(8);}
  /** First the place asked for last; then, while the finger is still down, a few over the whole film, so that far ones come at once. */
  final Runnable run=new Runnable(){public void run(){
   if(over)return;int k=want;want=-1;
   if(k<0){if(!on)return;for(int i=0;i<=240&&k<0;i+=12)if(got[i]==null)k=i;if(k<0)return;}
   if(got[k]==null){
    Bitmap b=null;
    try{
     if(file==null){file=new android.media.MediaMetadataRetriever();file.setDataSource(Watch.this,uri);}
     b=file.getScaledFrameAtTime(k*(long)all*1000/240,android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,w,h);
    }catch(RuntimeException|OutOfMemoryError e){}
    if(b==null){none=true;clock.post(()->pic.setVisibility(8));return;} // this file gives none: the time alone is shown
    got[k]=b;Bitmap ready=b;int place=k;
    clock.post(()->{if(on&&(shows==null||Math.abs(place-asks)<Math.abs(shows-asks))){pic.setImageBitmap(ready);shows=place;}});
   }
   work.post(this);
  }};
  Integer shows;int asks;
  void end(){over=true;hide();work.post(()->{if(file!=null)try{file.release();}catch(Exception ignored){}thread.quitSafely();});}
 }
 // ---- how the picture fills the screen, and two fingers that make it bigger
 static final String[] SHAPES={"أصلي","يملأ","تمدد","16:9","4:3"},SAY={"الأبعاد الأصلية كاملة","يملأ الشاشة ويُقص الزائد","يتمدد في الطول والعرض","عرض 16 إلى 9","عرض 4 إلى 3"};
 int shape,wide,high,roomW,roomH;float zoom=1,panX,panY;boolean sizes;
 void zoom(float z){
  zoom=z;float x=Math.max(0,(wide*z-roomW)/2),y=Math.max(0,(high*z-roomH)/2);panX=Math.max(-x,Math.min(x,panX));panY=Math.max(-y,Math.min(y,panY));
  video.setScaleX(z);video.setScaleY(z);video.setTranslationX(panX);video.setTranslationY(panY);
 }
 void full(boolean now){
  boolean turn=now!=full,on=now||small();full=now;if(!now)locked=false;if(turn){zoom=1;panX=panY=0;sizes=false;}shape=Math.max(0,Math.min(4,prefs.getInt("shape",0)));
  page.setVisibility(on?4:0);stage.setBackgroundColor(on?0xff000000:0);stage.getChildAt(0).setVisibility(on?4:0);
  screen.setBackground(round(0xff000000,on?0:R));said.setTextSize(on?23:17);
  if((turn||on)&&!small())setRequestedOrientation(!full?ActivityInfo.SCREEN_ORIENTATION_PORTRAIT:Play.height>Play.width?ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
  View d=getWindow().getDecorView();
  d.setSystemUiVisibility(on?View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE:0);
  if(Build.VERSION.SDK_INT>=28){WindowManager.LayoutParams a=getWindow().getAttributes();a.layoutInDisplayCutoutMode=on?WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES:WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;getWindow().setAttributes(a);}
  controls();area.requestApplyInsets();stage.post(this::place);sync();
 }
/** With large letters the hint needs the room of the words: they wait until it is read. */
 View hint;
 /** Once: that every sign can say its name. */
 void hinted(){
  if(tv!=null||prefs.getBoolean("named",false))return;
  LinearLayout l=box(true);GradientDrawable g=round(0xf7ffffff,18);l.setBackground(g);l.setElevation(dp(6));l.setPadding(dp(8),0,dp(4),0);TextView t=label("اضغط مطوّلًا على أي رمز لتعرف اسمه",15,0xff132a46),ok=label("فهمت",15,0xffa4320e);t.setTypeface(bold);ok.setTypeface(bold);ok.setGravity(Gravity.CENTER);ok.setMinHeight(dp(48));ok.setPadding(dp(12),0,dp(12),0);
  l.addView(t,new LinearLayout.LayoutParams(0,-2,1));l.addView(ok);ok.setOnClickListener(v->{prefs.edit().putBoolean("named",true).apply();over.removeView(l);});FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);p.setMargins(dp(8),dp(60),dp(8),0);over.addView(l,p);hint=getResources().getConfiguration().fontScale>1.2f?l:null;
 }
 /** What lies over the video: one button in the page, the whole panel on the full screen. */
 void controls(){
  over.removeAllViews();moon=null;while(panels.size()>1)panels.remove(1);if(small())return;
  if(!full){
   int n=tv!=null?0:1;for(int i:tv!=null?new int[]{CAST}:new int[]{CAST,EAR,FLOAT,SHOT,MOON}){if(i==FLOAT&&!floats()||track.secret&&i!=MOON)continue;
    ImageView b=corner(i,i==CAST?tv!=null?"إيقاف العرض على الشاشة الخارجية":"العرض على شاشة خارجية":i==EAR?"متابعة الصوت فقط":i==SHOT?"حفظ لقطة":i==MOON?"مؤقت النوم":"نافذة صغيرة",i==CAST?this::cast:i==EAR?this::heard:i==SHOT?this::shot:i==MOON?this::nap:this::window);if(i==MOON)moon=b;b.setImageDrawable(symbol(i,20,tv!=null?0xffff8a3c:Color.WHITE));b.setBackground(round(0x66000000,14));
    FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.LEFT);p.setMargins(dp(6+54*n++),dp(6),0,0);over.addView(b,p);}
   ImageView f=corner(FULL,"ملء الشاشة",()->full(true));f.setImageDrawable(symbol(FULL,20,Color.WHITE));f.setBackground(round(0x66000000,14));if(tv!=null){f.setVisibility(8);TextView t=label("يُعرض على "+tv.getDisplay().getName(),16,Color.WHITE);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setMaxLines(2);t.setPadding(dp(20),dp(60),dp(20),dp(10));t.setBackgroundColor(0xff0b1626);over.addView(t,0,new FrameLayout.LayoutParams(-1,-1));}FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.LEFT);p.setMargins(dp(6),dp(6),0,0);over.addView(f,p);hinted();return;}
  if(locked){
   unlock=button(LOCK,"المس مطوّلًا لفتح القفل",false,()->tip(LOCK,"اضغط مطوّلًا",-1));unlock.setTextColor(ink);unlock.setOnLongClickListener(v->{locked=false;show(true);return true;});
   FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);p.setMargins(0,0,0,dp(28));over.addView(unlock,p);unlock.setVisibility(shown?0:8);return;
  }
  LinearLayout l=box(false);l.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xb0000000,0,0,0xc8000000}));l.setPadding(dp(30),dp(14),dp(30),dp(12));
  LinearLayout head=top(track.name);
  boolean slim=stage.getWidth()<dp(600);LinearLayout tools=slim?box(true):head;
  if(floats())tools.addView(white(FLOAT,"نافذة صغيرة",this::window),dp(48),dp(48));if(!track.secret){tools.addView(white(CAST,"العرض على شاشة خارجية",this::cast),dp(48),dp(48));tools.addView(white(EAR,"متابعة الصوت فقط",this::heard),dp(48),dp(48));
  tools.addView(white(SHOT,"حفظ لقطة",this::shot),dp(48),dp(48));}tools.addView(white(SIZE,"طريقة العرض",()->{sizes=!sizes;show(true);}),dp(48),dp(48));moon=white(MOON,"مؤقت النوم",this::nap);tools.addView(moon,dp(48),dp(48));
  ImageView lock=corner(LOCK,"قفل اللمس",()->{locked=true;show(true);});lock.setImageDrawable(symbol(LOCK,22,Color.WHITE));head.addView(lock,dp(48),dp(48));l.addView(head,-1,-2);if(slim){tools.setGravity(Gravity.CENTER);l.addView(tools,-1,-2);}
  if(sizes){LinearLayout s=seg(SHAPES,SAY,shape,i->{shape=i;prefs.edit().putInt("shape",i).apply();zoom=1;panX=panY=0;place();show(shown);});LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(Math.min(dp(430),stage.getWidth()>0?stage.getWidth()-dp(60):dp(430)),-2);q.gravity=Gravity.CENTER_HORIZONTAL;q.topMargin=dp(6);l.addView(s,q);}
  l.addView(new android.widget.Space(this),new LinearLayout.LayoutParams(-1,0,1));Panel p=new Panel();p.dark=true;l.addView(p.view(false),-1,-2);
  over.addView(l,-1,-1);over.setVisibility(shown?0:4);
 }
 ImageView white(int icon,String name,Runnable run){ImageView v=corner(icon,name,run);v.setImageDrawable(symbol(icon,22,Color.WHITE));return v;}
 void show(boolean on){shown=on;if(!on)sizes=false;controls();place();clock.removeCallbacks(hide);if(on&&full)clock.postDelayed(hide,locked?2500:sizes?7000:3800);sync();}
 final Runnable hide=()->{if(full&&!dragging&&(Play.playing()||locked))show(false);};

 /** The bar of the time and the five buttons under it. */
 class Panel{
  boolean dark;SeekBar bar;Ride ride;Again part;Marks marks;LinearLayout many;TextView from,to,rate,loop;ImageView play,text;
  int color(){return dark?Color.WHITE:ink;}
  View view(boolean sound){
   LinearLayout l=box(false);if(dark)l.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0,0x80000000,0x80000000}));bar=new SeekBar(Watch.this);bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);bar.setMax(1000);bar.setContentDescription("مكان التشغيل");
   GradientDrawable rail=round(dark?0x55ffffff:night?0x55b6cbe4:0x30234263,8),fill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff57a6ff,0xffc6b6bb,0xffff7526});fill.setCornerRadius(dp(8));
   LayerDrawable d=new LayerDrawable(new Drawable[]{rail,new ClipDrawable(fill,Gravity.LEFT,ClipDrawable.HORIZONTAL)});d.setId(0,android.R.id.background);d.setId(1,android.R.id.progress);for(int i=0;i<2;i++){d.setLayerHeight(i,dp(8));d.setLayerGravity(i,Gravity.CENTER_VERTICAL|Gravity.FILL_HORIZONTAL);}
   bar.setProgressDrawable(d);bar.setSplitTrack(false);
   GradientDrawable dot=round(Color.WHITE,11);dot.setSize(dp(22),dp(22));dot.setStroke(dp(4),accent);bar.setThumb(dot);bar.setPadding(dp(14),dp(12),dp(14),dp(12));
   bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onStartTrackingTouch(SeekBar b){dragging=true;clock.removeCallbacks(hide);if(peeks()&&Play.ready){if(peek!=null&&!peek.uri.equals(track.uri)){peek.end();peek=null;}if(peek==null)peek=new Peek();peek.at(b,Play.at());}}
    public void onStopTrackingTouch(SeekBar b){dragging=false;if(peek!=null)peek.hide();Play.go((int)(b.getProgress()*(long)Play.length()/1000));if(full)show(true);Watch.this.sync();}
    public void onProgressChanged(SeekBar b,int v,boolean user){if(user){int at=(int)(v*(long)Play.length()/1000);from.setText(time(at/1000));if(dragging&&peek!=null)peek.at(b,at);else if(!dragging)Play.go(at);}}
   });
   FrameLayout both=new FrameLayout(Watch.this);both.addView(bar,-1,-1);marks=new Marks(dark);both.addView(marks,-1,-1);part=new Again(dark);part.setVisibility(8);both.addView(part,-1,-1);if(!dark){ride=new Ride(this);both.addView(ride,-1,-1);}l.addView(both,-1,dp(46));
   LinearLayout t=box(true);t.setPadding(dp(10),0,dp(10),0);from=label("0:00",13,dark?Color.WHITE:secondary());to=label("",13,dark?Color.WHITE:secondary());to.setGravity(Gravity.LEFT);loop=label("",15,dark?Color.WHITE:ink);loop.setTypeface(bold);loop.setGravity(Gravity.CENTER);loop.setPadding(dp(14),0,dp(14),0);loop.setCompoundDrawablePadding(dp(7));loop.setMinHeight(dp(40));GradientDrawable g=round(dark?0x73000000:night?0x1cffffff:0x66ffffff,20);g.setStroke(dp(1),dark||night?0x38ffffff:0x99ffffff);InsetDrawable in=new InsetDrawable(g,0,dp(4),0,dp(4));loop.setBackground(new LayerDrawable(new Drawable[]{in,touch()}));loop.setPadding(dp(14),0,dp(14),0);loop.setMaxLines(1);named(loop);loop.setOnClickListener(v->{part();if(full)show(true);});
   for(TextView x:new TextView[]{from,loop,to}){if(x!=loop)x.setPadding(0,0,0,0);t.addView(x,x==loop?new LinearLayout.LayoutParams(-2,dp(48)):new LinearLayout.LayoutParams(0,-2,1));}l.addView(t,-1,-2);
   // large letters, but all of it stays in one line
   float f=Math.min(1.3f,getResources().getConfiguration().fontScale);for(TextView x:new TextView[]{from,to,loop}){x.setMaxLines(1);x.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,(x==loop?15:13)*f);}
   many=box(true);many.setVisibility(8);many.setPadding(dp(6),dp(2),dp(2),dp(4));l.addView(many,-1,-2);
   LinearLayout row=box(true);
   rate=word("","سرعة التشغيل",()->{float[] s={1,1.25f,1.5f,2,.75f};int k=0;for(int i=0;i<s.length;i++)if(Math.abs(s[i]-Play.speed)<.01f)k=i+1;Play.speed(s[k%s.length],true);});
   cell(row,rate,1);cell(row,word("-10","رجوع 10 ثوانٍ",()->Play.step(-10000)),1);
   play=new ImageView(Watch.this);play.setScaleType(ImageView.ScaleType.CENTER);play.setBackground(metal(true));play.setElevation(dp(5));play.setOutlineSpotShadowColor(accent);play.setOnClickListener(v->{Play.toggle();if(full)show(true);});named(play);row.addView(play,dp(68),dp(62));
   cell(row,word("+10","تقديم 10 ثوانٍ",()->Play.step(10000)),1);
   text=corner(CC,"الترجمة",()->{cc=!cc;prefs.edit().putInt("cc",cc?1:0).apply();Watch.this.sync();});if(sound||words==null){text.setVisibility(4);}cell(row,text,1);
   l.addView(row,-1,-2);panels.add(this);return l;
  }
  void cell(LinearLayout row,View v,int w){row.addView(v,new LinearLayout.LayoutParams(0,dp(54),w));}
  TextView word(String s,String name,Runnable run){TextView t=label(s,17,color());t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setPadding(0,0,0,0);t.setTextDirection(View.TEXT_DIRECTION_LTR);t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(10,18,1,2);t.setContentDescription(name);t.setBackground(touch());t.setOnClickListener(v->{run.run();if(full)show(true);});named(t);return t;}
  void sync(int at,int all){
   if(!dragging){bar.setProgress(all>0?(int)(at*1000L/all):0);from.setText(time(at/1000));}
   to.setText(all>0?time(all/1000):"");marks.at(at,all,Play.a>=0&&Play.b>0);
   // while a part is repeated the bar shows it alone, with a little at each side
   boolean on_=Play.a>=0&&Play.b>0;if(on_){if(part.getVisibility()!=0||!part.held()&&(part.a!=Play.a||part.b!=Play.b))part.take();from.setText(time(part.w0/1000));to.setText(time(part.w1/1000));part.invalidate();}
   if((part.getVisibility()==0)!=on_){part.setVisibility(on_?0:8);bar.setVisibility(on_?4:0);many.setVisibility(on_?0:8);}
   int n=Play.times(Watch.this);if(on_&&!Integer.valueOf(n).equals(many.getTag())){
    many.setTag(n);many.removeAllViews();TextView t=label("كم مرة",14,dark?Color.WHITE:secondary());t.setPadding(dp(4),0,dp(10),0);many.addView(t,-2,-2);int k=0;while(k<3&&TIMES[k]!=n)k++;
    t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,14*Math.min(1.2f,getResources().getConfiguration().fontScale));
    ViewGroup s=seg(new String[]{"3","5","10","بلا توقف"},new String[]{"ثلاث مرات","خمس مرات","عشر مرات","يتكرر حتى توقفه"},k,i->{Play.times(Watch.this,TIMES[i]);if(full)show(true);});for(int i=0;i<s.getChildCount();i++)if(s.getChildAt(i) instanceof TextView){TextView x=(TextView)s.getChildAt(i);x.setMaxLines(1);x.setPadding(dp(3),0,dp(3),0);x.setAutoSizeTextTypeUniformWithConfiguration(11,18,1,1);}many.addView(s,new LinearLayout.LayoutParams(0,-2,1));}
   boolean lit=Play.a>=0;String say=!lit?"":Play.b<=0?"من "+time(Play.a/1000)+"، المس عند النهاية":"يتكرر "+time(Play.a/1000)+" – "+time(Play.b/1000);
   if(!say.equals(loop.getTag())){loop.setTag(say);loop.setText(!lit?"كرّر جزءًا":Play.b<=0?say:"\u2066"+time(Play.a/1000)+" – "+time(Play.b/1000)+"\u2069   ×");int col=lit?dark?0xffff9a55:orange:dark?Color.WHITE:ink;loop.setTextColor(col);loop.setCompoundDrawables(null,null,symbol(LOOP,20,col),null);loop.setContentDescription(!lit?"تكرار جزء: المس عند بدايته":Play.b<=0?say:say+"، المس لإيقافه");}String r=(Play.speed+"").replaceAll("\\.0$","")+"×";if(!r.contentEquals(rate.getText())){rate.setText(r);rate.setContentDescription("سرعة التشغيل "+r);}
   boolean on=Play.playing();if(!Boolean.valueOf(on).equals(play.getTag())){play.setTag(on);play.setImageDrawable(symbol(on?PAUSE:PLAY,28,Color.WHITE));play.setContentDescription(on?"إيقاف":"تشغيل");}
   text.setImageDrawable(symbol(CC,24,cc?accent:dark?Color.WHITE:secondary()));text.setSelected(cc);if(words!=null&&!track.sound())text.setVisibility(0);
  }
 }
 /** Where the chapters begin, as thin gaps in the bar. */
 class Marks extends View{
  final boolean dark;final Paint p=new Paint(1);int at,all;Marks(boolean dark){super(Watch.this);this.dark=dark;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  void at(int at,int all,boolean off){setVisibility(parts==null||off?8:0);this.at=at;this.all=all;if(parts!=null)invalidate();}
  protected void onDraw(Canvas c){
   if(parts==null||all<=0)return;float in=dp(14),w=getWidth()-2*in,y=getHeight()/2f,now=getWidth()-in-w*at/all;p.setColor(dark?0xe6000000:night?0xff0c1a33:0xffffffff);
   for(int i=1;i<parts.length();i++){float x=getWidth()-in-w*from(i)/all;if(from(i)<all&&Math.abs(x-now)>dp(13))c.drawRect(x-dp(1),y-dp(4),x+dp(1),y+dp(4),p);}
  }
 }
 // ---- while the finger moves the time: a pill on the line itself says how fast, or how far
 Ride ride;
 /** say = what the pill says, way = 1 forward, -1 back, 0 without arrows, was = where it began, or -1. */
 void ride(String say,int way,int at,int was){
  Ride r=full?ride:panels.isEmpty()?null:panels.get(0).ride;if(r==null||Play.length()<=0)return;
  r.say=say;r.way=way;r.at=at;r.was=was;r.setVisibility(0);r.invalidate();clock.removeCallbacks(off);
  if(full){over.setAlpha(0);int low=((FrameLayout.LayoutParams)said.getLayoutParams()).bottomMargin;lift(Math.max(0,dp(112)-low));}
 }
 void lift(int y){if(said==null||said.getTag()!=null&&(Integer)said.getTag()==y)return;said.setTag(y);if(fx)said.animate().translationY(-y).setDuration(130).start();else said.setTranslationY(-y);}
 final Runnable off=()->{if(ride!=null)ride.setVisibility(8);for(Panel p:panels)if(p.ride!=null)p.ride.setVisibility(8);if(over!=null&&(tip==null||tip.getVisibility()!=0))over.setAlpha(1);lift(0);};
 /** The pill itself, its middle at x, kept between two sides. way: its arrows, 0 = none. */
 final Paint pill=new Paint(1),inPill=new Paint(1);
 void pill(Canvas c,String say,int way,float x,float y,float left,float right){
  Paint p=pill,t=inPill;t.setTypeface(bold);t.setColor(Color.WHITE);t.setTextAlign(Paint.Align.CENTER);t.setTextSize(dp(17));float s=dp(18),w=pill(say,way),h=dp(36),m=Math.max(left+w/2+dp(2),Math.min(right-w/2-dp(2),x));
  RectF r=new RectF(m-w/2,y-h/2,m+w/2,y+h/2);p.setStyle(Paint.Style.FILL);p.setColor(0xff000000);p.setShadowLayer(dp(5),0,dp(2),0x70000000);p.setShader(new LinearGradient(r.right,0,r.left,0,0xffff9434,0xffff4a00,Shader.TileMode.CLAMP));c.drawRoundRect(r,h/2,h/2,p);p.setShader(null);p.clearShadowLayer();
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(Color.WHITE);c.drawRoundRect(r,h/2,h/2,p);
  float mid=m;if(way!=0){ // the arrows go first, the way the time goes
   Drawable d=symbol(way>0?FAST:REW,18,Color.WHITE);float e=way>0?r.left+dp(13):r.right-dp(13)-s;c.save();c.translate(e,y-s/2);d.setBounds(0,0,(int)s,(int)s);d.draw(c);c.restore();mid+=way*(s+dp(6))/2;
  }
  Rect n=new Rect();t.getTextBounds("0",0,1,n);c.drawText(say,mid,y-n.exactCenterY(),t); // by its digits, which the font sets high
 }
 float pill(String say,int way){inPill.setTypeface(bold);inPill.setTextSize(dp(17));return inPill.measureText(say)+dp(28)+(way==0?0:dp(24));}
 /** How long a part is, while one of its ends is pulled: inside it, or beside it, away from the finger, when it is too short. */
 void length(Canvas c,int ms,boolean first,float xa,float xb,float y,float width){
  String s=time(ms/1000)+(ms%1000>=100?"."+ms%1000/100:"");float w=pill(s,0);boolean in=xa-xb>w+dp(24);pill(c,s,0,in?(xa+xb)/2:first?xb-dp(16)-w/2:xa+dp(16)+w/2,y,0,width);
 }
 /** The lines of the words: its bar can be pulled, and says to which time. */
 class Lines extends ListView{
  boolean held;float gap;long moved;Lines(){super(Watch.this);}
  float size(){return Math.max(dp(28),getHeight()*(float)computeVerticalScrollExtent()/Math.max(1,computeVerticalScrollRange()));}
  float top(){return (getHeight()-size())*computeVerticalScrollOffset()/Math.max(1f,computeVerticalScrollRange()-computeVerticalScrollExtent());}
  protected void onScrollChanged(int a,int b,int c,int d){super.onScrollChanged(a,b,c,d);moved=SystemClock.uptimeMillis();}
  boolean grip(MotionEvent e){return e.getX()<dp(32)&&SystemClock.uptimeMillis()-moved<1800&&computeVerticalScrollRange()>computeVerticalScrollExtent()*2&&e.getY()>top()-dp(14)&&e.getY()<top()+size()+dp(14);}
  public boolean onInterceptTouchEvent(MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN&&grip(e)){take(e);return true;}return super.onInterceptTouchEvent(e);}
  void take(MotionEvent e){held=true;gap=e.getY()-top();getParent().requestDisallowInterceptTouchEvent(true);setScrollbarFadingEnabled(false);smoothScrollBy(0,0);invalidate();}
  public boolean onTouchEvent(MotionEvent e){
   int k=e.getActionMasked();if(!held&&k==MotionEvent.ACTION_DOWN&&grip(e))take(e);if(!held)return super.onTouchEvent(e);
   touched=SystemClock.uptimeMillis();
   if(k==MotionEvent.ACTION_MOVE){float f=Math.max(0,Math.min(1,(e.getY()-gap)/Math.max(1,getHeight()-size())));setSelection(Math.round(f*Math.max(0,getCount()-getChildCount()+1)));invalidate();}
   else if(k==MotionEvent.ACTION_UP||k==MotionEvent.ACTION_CANCEL){held=false;setScrollbarFadingEnabled(true);moved=touched;invalidate();}
   return true;
  }
  protected void dispatchDraw(Canvas c){
   super.dispatchDraw(c);int i=getFirstVisiblePosition();if(!held||words==null||i<0||i>=rows.size())return;
   pill(c,time(words.from[rows.get(i)]/1000),0,dp(26)+pill("00:00",0)/2,Math.max(dp(28),Math.min(getHeight()-dp(28),top()+size()/2)),dp(22),getWidth());
  }
 }
 class Ride extends View{
  final Panel of;String say="";int way,at,was=-1;final Paint p=new Paint(1),t=new Paint(1);
  Ride(Panel of){super(Watch.this);this.of=of;setVisibility(8);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);t.setTypeface(bold);t.setColor(Color.WHITE);}
  float x(int ms){if(of!=null&&of.part.getVisibility()==0)return of.part.x(Math.max(of.part.w0,Math.min(of.part.w1,ms)));float in=dp(of!=null?14:42);return getWidth()-in-(getWidth()-2*in)*Math.min(1,ms/(float)Math.max(1,Play.length()));}
  protected void onDraw(Canvas c){
   float y=of!=null?getHeight()/2f:getHeight()-dp(38),now=x(at);RectF r=new RectF();
   if(of==null){ // on the whole screen the line comes with it, and both its ends
    p.setColor(0xff000000);p.setShader(new LinearGradient(0,0,0,getHeight(),0,0xb8000000,Shader.TileMode.CLAMP));c.drawRect(0,0,getWidth(),getHeight(),p);p.setShader(null);
    p.setColor(0x55ffffff);c.drawRoundRect(x(Play.length()),y-dp(4),x(0),y+dp(4),dp(4),dp(4),p);
    p.setColor(0xff000000);p.setShader(new LinearGradient(now,0,Math.max(now+1,x(0)),0,new int[]{0xffff7526,0xffc6b6bb,0xff57a6ff},null,Shader.TileMode.CLAMP));c.drawRoundRect(now,y-dp(4),x(0),y+dp(4),dp(4),dp(4),p);p.setShader(null);
    t.setShadowLayer(dp(3),0,dp(1),0xc0000000);t.setTextSize(dp(13));t.setTextAlign(Paint.Align.RIGHT);c.drawText(time(0),x(0),y+dp(25),t);t.setTextAlign(Paint.Align.LEFT);c.drawText(time(Play.length()/1000),x(Play.length()),y+dp(25),t);
   }
   if(was>=0){p.setColor(of!=null&&!night?0xff132a46:0xe6ffffff);float a=x(was);c.drawRect(Math.min(a,now),y-dp(4),Math.max(a,now),y+dp(4),p);}
   pill(c,say,way,now,y,0,getWidth());t.setTextAlign(Paint.Align.CENTER);t.setTextSize(dp(17));float h=dp(36);
   if(of==null){t.setShadowLayer(dp(3),0,dp(1),0xc0000000);String now_=time(at/1000);c.drawText(now_,Math.max(t.measureText(now_)/2,Math.min(getWidth()-t.measureText(now_)/2,now)),y-h/2-dp(9),t);}
  }
 }
 static final int[] TIMES={3,5,10,0};
 /** The part that is repeated, large enough for a finger: its two ends are pulled, a touch between them goes there. */
 class Again extends View{
  final boolean dark;final Paint p=new Paint(1);int a=-1,b,w0,w1,hold;float gap;
  Again(boolean dark){super(Watch.this);this.dark=dark;}
  boolean held(){return hold==1||hold==2;}
  void take(){a=Play.a;b=Play.b;int side=Math.max(2000,b-a);w0=Math.max(0,a-side);w1=Math.min(Math.max(b,Play.length()),b+side);setContentDescription("يتكرر من "+time(a/1000)+" إلى "+time(b/1000));}
  float x(int ms){float in=dp(16);return getWidth()-in-(getWidth()-2*in)*(ms-w0)/Math.max(1f,w1-w0);}
  int ms(float x){float in=dp(16);return Math.round(w0+(getWidth()-in-x)/(getWidth()-2*in)*(w1-w0));}
  protected void onDraw(Canvas c){
   float y=getHeight()/2f,xa=x(a),xb=x(b);p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(dark?0x55ffffff:night?0x55b6cbe4:0x30234263);c.drawRoundRect(x(w1),y-dp(4),x(w0),y+dp(4),dp(4),dp(4),p);
   p.setColor(accent);p.setShader(new LinearGradient(xb,0,Math.max(xb+1,xa),0,0xffff5a1f,0xffff9a3c,Shader.TileMode.CLAMP));c.drawRect(xb,y-dp(7),xa,y+dp(7),p);p.setShader(null);
   int at=Play.at();if(at>=w0&&at<=w1){p.setColor(at<a||at>b?dark?Color.WHITE:ink:Color.WHITE);c.drawRoundRect(x(at)-dp(3)/2f,y-dp(12),x(at)+dp(3)/2f,y+dp(12),dp(2),dp(2),p);}
   for(float x:new float[]{xa,xb}){p.setColor(accent);c.drawRoundRect(x-dp(7),y-dp(16),x+dp(7),y+dp(16),dp(7),dp(7),p);p.setColor(Color.WHITE);c.drawRoundRect(x-dp(4),y-dp(13),x+dp(4),y+dp(13),dp(4),dp(4),p);}
   if(held())length(c,b-a,hold==1,xa,xb,y,getWidth());
  }
  public boolean onTouchEvent(MotionEvent e){
   float x=e.getX();int k=e.getActionMasked();
   if(k==MotionEvent.ACTION_DOWN){
    float da=Math.abs(x-x(a)),db=Math.abs(x-x(b));hold=Math.min(da,db)>dp(26)?3:da==db?x>x(a)?1:2:da<db?1:2;gap=hold==3?0:x-x(hold==1?a:b);getParent().requestDisallowInterceptTouchEvent(true);dragging=true;clock.removeCallbacks(hide);
   }else if(k==MotionEvent.ACTION_MOVE&&held()){
    int t=Math.max(w0,Math.min(w1,ms(x-gap)));if(hold==1)a=Math.max(0,Math.min(b-700,t));else b=Math.max(a+700,t);
    if(peeks()){if(peek==null||!peek.uri.equals(track.uri)){if(peek!=null)peek.end();peek=new Peek();}peek.over(this,x(hold==1?a:b),hold==1?a:b);}
    invalidate();
   }else if(k==MotionEvent.ACTION_UP||k==MotionEvent.ACTION_CANCEL){
    int h=hold;hold=0;dragging=false;if(peek!=null)peek.hide();
    if(h==3){if(k==MotionEvent.ACTION_UP)Play.go(Math.max(a,Math.min(b-200,ms(x))));}
    else if(a!=Play.a||b!=Play.b){Play.part(a,b);take();Play.go(h==1?a:Math.max(a,b-1500));if(!Play.playing())Play.play();} // the end is heard from a little before it
    if(full)show(true);Watch.this.sync();
   }
   return true;
  }
 }
 /** First touch: here it begins. Second: here it ends, and it is repeated. Third: no more. */
 void part(){
  if(!Play.ready)return;
  if(Play.a<0)Play.part(Play.at(),0);
  else if(Play.b<=0){int at=Play.at();if(at<Play.a+700)Play.part(-1,0);else{Play.part(Play.a,at);if(!Play.playing())Play.play();}}
  else Play.part(-1,0);
 }
 // ---- a part of it, kept as a file of its own
 Cutter cutter;Work.Job making;
 void cut(){if(early()){snack("تقصّه حين يكتمل التحميل.",null,null,null);return;}if(cutter!=null){uncut();return;}if(!Play.ready||Play.length()<2000){snack("انتظر حتى يبدأ التشغيل.",null,null,null);return;}cutter=new Cutter();if(!Play.playing())Play.play();words();sync();}
 void uncut(){cutter=null;line=-2;words();sync();}
 class Cutter{
  final int all=Play.length();int a,b,w0,w1;boolean over;Bar bar;TextView from,to,go,plus,hint;LinearLayout sizes,taken;int size;
  /** 0 a part, 1 the whole without some parts (`gone`), 2 a series of pieces of `each` seconds. */
  int mode,each=prefs.getInt("each",90);List<int[]> gone=new ArrayList<>();int[] was;
  Cutter(){
   if(Play.a>=0&&Play.b>0){a=Play.a;b=Play.b;}else{a=Math.min(Play.at(),Math.max(0,all-30000));b=Math.min(all,a+30000);}
   if(Play.a>=0)Play.part(-1,0);window();over=true;Play.go(a);
  }
  /** The bar shows the part and as much again at each side, so that a finger is always exact enough. */
  void window(){int side=Math.max(15000,(b-a)*3/4);w0=Math.max(0,a-side);w1=Math.min(all,b+side);}
  View view(){
   ScrollView roll=slim(new ScrollView(Watch.this));LinearLayout l=box(false);panel(l);l.setPadding(dp(10),dp(4),dp(10),dp(8));roll.addView(l);
   String[] w=track.sound()?new String[]{"مقطع","حذف جزء"}:new String[]{"مقطع","حذف جزء","سلسلة"},n=track.sound()?new String[]{"احفظ مقطعًا وحده","احذف أجزاء واحفظ الباقي"}:new String[]{"احفظ مقطعًا وحده","احذف أجزاء واحفظ الباقي","قسّمه إلى مقاطع لحالة واتساب"};
   LinearLayout head=box(true);head.addView(seg(w,n,mode,this::turn),new LinearLayout.LayoutParams(0,-2,1));head.addView(corner(CROSS,"إغلاق القص",Watch.this::uncut),dp(48),dp(48));l.addView(head,-1,-2);
   bar=new Bar();l.addView(bar,-1,dp(56));
   LinearLayout row=box(true);from=end(row,true);to=end(row,false);l.addView(row,-1,-2);
   HorizontalScrollView side=new HorizontalScrollView(Watch.this);side.setHorizontalScrollBarEnabled(false);taken=box(true);side.addView(taken);l.addView(side,-1,-2);
   sizes=box(false);l.addView(sizes,-1,-2);hint=label("",13,secondary());hint.setPadding(dp(6),dp(4),dp(6),0);l.addView(hint,-1,-2);
   LinearLayout foot=box(true);go=button(CUT,"احفظ المقطع",true,this::keep);if(mode==1){plus=button(BIN,"احذف هذا الجزء",gone.isEmpty(),this::take);add(foot,plus,1);}if(mode!=1||!gone.isEmpty())add(foot,go,1);l.addView(foot,-1,-2);chips();say();return roll;
  }
  void turn(int m){
   if(m==2&&mode!=2){was=new int[]{a,b};a=0;b=all;over=false;}else if(mode==2&&m!=2){a=was[0];b=was[1];over=false;}
   mode=m;window();card.post(()->{if(cutter==this)words();});
  }
  /** Takes the marked part away; the film goes on from a little before the seam, so that it is heard. */
  void take(){
   List<int[]> l=new ArrayList<>(gone);l.add(new int[]{a,b});l=Edit.join(l);int rest=0;for(int[] k:Edit.rest(l,all))rest+=k[1]-k[0];
   if(rest<1000){snack("لن يبقى شيء من الملف.",null,null,null);return;}if(l.size()>8){snack("ثمانية أجزاء في المرة الواحدة. احفظ ثم أكمل من الملف الجديد.",null,null,null);return;}
   gone=l;int at=a;next();over=false;Play.go(Math.max(0,at-2500));if(!Play.playing())Play.play();words();
  }
  /** The marks go on to a place that is still there. */
  void next(){
   int long_=Math.min(10000,Math.max(1000,b-a)),end=b;int[] best=null;for(int[] k:Edit.rest(gone,all))if(k[1]-k[0]>=1500&&(best==null||k[0]>=end-300&&best[0]<end-300))best=k;
   if(best==null)return;a=Math.min(best[0]+2000,Math.max(best[0],best[1]-long_));b=Math.min(best[1],a+long_);window();
  }
  void chips(){
   if(mode!=1)return;
   for(int[] g:gone){TextView t=label("‎"+time(g[0]/1000)+" – "+time(g[1]/1000),14,red());t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(12),0,dp(10),0);t.setBackground(metal(false));t.setCompoundDrawablePadding(dp(6));t.setCompoundDrawables(symbol(CROSS,14,red()),null,null,null);t.setContentDescription("محذوف من "+time(g[0]/1000)+" إلى "+time(g[1]/1000)+"، المس لإعادته");
    t.setOnClickListener(v->{gone.remove(g);words();});LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(dp(3),dp(3),dp(3),dp(3));taken.addView(t,p);}
  }
  /** One end: a touch on its time puts it where the film is now, the signs move it by half a second. */
  TextView end(LinearLayout row,boolean first){
   LinearLayout c=box(true);c.setBackground(metal(false));String n=first?"البداية":"النهاية";
   TextView t=label("",15,ink);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(52));t.setPadding(0,0,0,0);t.setBackground(touch());t.setOnClickListener(v->{int x=Play.at();if(first){a=Math.min(x,all-1000);if(b<a+1000)b=Math.min(all,a+30000);}else{b=Math.max(1000,x);if(a>b-1000)a=Math.max(0,b-30000);}window();hear(first);});
   c.addView(sign("−",n+" أبكر نصف ثانية",()->move(first,-500)),dp(40),dp(52));c.addView(t,new LinearLayout.LayoutParams(0,-2,1));c.addView(sign("+",n+" أبعد نصف ثانية",()->move(first,500)),dp(40),dp(52));add(row,c,1);return t;
  }
  void move(boolean first,int by){if(first)a=Math.max(0,Math.min(b-1000,a+by));else b=Math.min(all,Math.max(a+1000,b+by));if(a<w0||b>w1)window();hear(first);}
  /** The beginning is heard from itself, the end from a little before it. */
  void hear(boolean first){over=true;Play.go(first?a:Math.max(a,b-2500));if(!Play.playing())Play.play();say();}
  String exact(int ms){return time(ms/1000)+(ms%1000>=100?"."+ms%1000/100:"");}
  void say(){
   if(bar==null)return;from.setText("من\n"+exact(a));to.setText("إلى\n"+exact(b));from.setContentDescription("البداية "+exact(a)+"، المس لتصير عند مكان التشغيل");to.setContentDescription("النهاية "+exact(b)+"، المس لتصير عند مكان التشغيل");
   int s=Math.round((b-a)/1000f);bar.invalidate();
   if(mode==1){int rest=0;for(int[] k:Edit.rest(gone,all))rest+=k[1]-k[0];sign(go,CUT,"احفظ  ·  "+span(rest/1000));sign(plus,BIN,gone.isEmpty()?"احذف هذا الجزء  ·  "+span(s):"احذف  ·  "+span(s));hint.setText(rest>1200000?"الملف طويل، فقد يأخذ حفظه وقتًا. يكمل وأنت خارج سحاب.":"");hint.setVisibility(rest>1200000?0:8);sizes.setVisibility(8);return;}
   if(mode==2){
    int n=Edit.split(a,b,each*1000,Collections.emptyList()).size();sign(go,GRID,n==1?"اصنع مقطعًا واحدًا":n==2?"اصنع مقطعين":"اصنع نحو "+Archive.clips(Math.min(Edit.MOST,n)));
    hint.setText(n>Edit.MOST?"واتساب يأخذ 30 مقطعًا في المرة. ستُصنع أول 30، وقرّب النهاية لتختار غيرها.":"مقاطع متتابعة لا يضيع بينها شيء، تُقص عند نهاية الجملة أو السكوت.");
    if(sizes.getChildCount()==0){String[] w={"30 ث","60 ث","90 ث"};add(sizes,seg(w,new String[]{"كل مقطع 30 ثانية","كل مقطع 60 ثانية","كل مقطع 90 ثانية"},each/30-1,i->{each=(i+1)*30;prefs.edit().putInt("each",each).apply();say();}),0);}return;
   }
   hint.setVisibility(8);sign(go,CUT,"احفظ المقطع  ·  "+span(s));
   // how large it will be is only asked when it would not pass everywhere
   long full=file()*(b-a)/Math.max(1,all);int n=full<=Archive.LIMITS[0]?0:full<=Archive.LIMITS[1]?2:3;
   if(sizes.getChildCount()>0&&(Integer)sizes.getTag()==n)return;sizes.setTag(n);sizes.removeAllViews();size=0;if(n==0)return;
   String[] w=n==2?new String[]{"كما هو","16 م.ب"}:new String[]{"كما هو","50 م.ب","16 م.ب"};add(sizes,seg(w,w,0,i->size=i==0?0:n==2||i==2?1:2),0);
  }
  String span(int s){return s<60?s+" ث":time(s);}
  long bytes=-1;long file(){if(bytes<0){bytes=0;try(ParcelFileDescriptor f=getContentResolver().openFileDescriptor(track.uri,"r")){if(f!=null)bytes=f.getStatSize();}catch(Exception e){}}return bytes;}
  void keep(){
   if(mode>0){
    String name=track.name.trim();
    making=mode==1?Work.edit(Watch.this,track.uri,name+" (معدّل)",track.type,key(),track.item,0,0,0,false,Edit.parts(gone),0):Work.edit(Watch.this,track.uri,name,track.type,key(),track.item,a,b,0,false,"",each*1000);
    uncut();snack(making==null?"هذا العمل في القائمة.":mode==1?"يُجهَّز الملف الجديد، والأصل باقٍ كما هو.":"تُجهَّز السلسلة، وتكمل المشاهدة.",null,null,null);return;
   }
   long limit=size==0?0:Archive.LIMITS[size-1];
   if(limit>0&&Edit.plan(limit,(b-a)/1000.0,!track.sound(),true,0).grade==0){snack("المقطع أطول من أن يكفيه هذا الحجم.",null,null,null);return;}
   making=Work.edit(Watch.this,track.uri,Work.file(track.name).trim()+" "+time(a/1000).replace(':','.')+"-"+time(b/1000).replace(':','.'),track.type,key(),track.item,a,b,limit,false);
   uncut();snack(making==null?"هذا المقطع في القائمة.":"يُجهَّز المقطع، وتكمل المشاهدة.",null,null,null);
  }
  /** While the part is tried it goes round; as soon as the film is moved elsewhere it plays on freely. */
  void sync(){if(!mine())return;int at=Play.at();if(mode==1&&!over&&!dragging&&Play.playing())for(int[] g:gone)if(at>=g[0]&&at<g[1]-80){if(g[1]<all-300)Play.go(g[1]);else Play.toggle();at=g[1];break;}if(mode==2)over=false;if(over&&Play.playing()){if(at>=b)Play.go(a);else if(at<a-1500||at>b+1500)over=false;}if(bar!=null)bar.invalidate();}
  class Bar extends View{
   final Paint p=new Paint(1);int hold;float gap;Bar(){super(Watch.this);setContentDescription("بداية المقطع ونهايته");}
   float x(int ms){float in=dp(20);return getWidth()-in-(getWidth()-2*in)*(ms-w0)/Math.max(1f,w1-w0);}
   int ms(float x){float in=dp(20);return Math.round(w0+(getWidth()-in-x)/(getWidth()-2*in)*(w1-w0));}
   protected void onDraw(Canvas c){
    float y=getHeight()/2f,r=dp(5),xa=x(a),xb=x(b);p.setStyle(Paint.Style.FILL);p.setColor(night?0x55b6cbe4:0x30234263);c.drawRoundRect(x(w1),y-r,x(w0),y+r,r,r,p);
    p.setColor(0x44ff7a1c);c.drawRoundRect(xb,y-dp(16),xa,y+dp(16),dp(8),dp(8),p);p.setColor(accent);c.drawRect(xb,y-r,xa,y+r,p);
    if(mode==1)for(int[] g:gone)if(g[1]>w0&&g[0]<w1){float u=x(Math.min(w1,g[1])),v=x(Math.max(w0,g[0]));p.setColor(red());c.drawRoundRect(u,y-dp(9),v,y+dp(9),dp(4),dp(4),p);p.setColor(Color.WHITE);p.setStrokeWidth(dp(2));float m=(u+v)/2;if(v-u>dp(14)){c.drawLine(m-dp(3),y-dp(3),m+dp(3),y+dp(3),p);c.drawLine(m-dp(3),y+dp(3),m+dp(3),y-dp(3),p);}}
    if(mode==2){p.setColor(Color.WHITE);for(int k=1,n=Math.min(Edit.MOST,Edit.split(a,b,each*1000,Collections.emptyList()).size());k<n;k++){float m=x(a+k*(each*1000-Edit.SPARE));if(m>xb+dp(9))c.drawRect(m-dp(1),y-r,m+dp(1),y+r,p);}}
    int at=Play.at();if(at>=w0&&at<=w1){p.setColor(ink);c.drawRoundRect(x(at)-dp(1),y-dp(14),x(at)+dp(1),y+dp(14),dp(1),dp(1),p);}
    for(float x:new float[]{xa,xb}){p.setColor(accent);c.drawRoundRect(x-dp(8),y-dp(20),x+dp(8),y+dp(20),dp(8),dp(8),p);p.setColor(Color.WHITE);c.drawRoundRect(x-dp(1),y-dp(7),x+dp(1),y+dp(7),dp(1),dp(1),p);}
    if(hold>0)length(c,b-a,hold==1,xa,xb,y,getWidth());
   }
   public boolean onTouchEvent(MotionEvent e){
    float x=e.getX();
    if(e.getAction()==MotionEvent.ACTION_DOWN){float da=Math.abs(x-x(a)),db=Math.abs(x-x(b));if(Math.min(da,db)>dp(44)){return false;}hold=da==db?(x>x(a)?1:2):da<db?1:2;gap=x-x(hold==1?a:b);getParent().requestDisallowInterceptTouchEvent(true);dragging=true;}
    else if(e.getAction()==MotionEvent.ACTION_MOVE&&hold>0){
     int t=Math.max(w0,Math.min(w1,ms(x-gap)));if(hold==1)a=Math.max(0,Math.min(b-1000,t));else b=Math.min(all,Math.max(a+1000,t));say();
     if(peeks()){if(peek==null||!peek.uri.equals(track.uri)){if(peek!=null)peek.end();peek=new Peek();}peek.over(this,x(hold==1?a:b),hold==1?a:b);}
    }else if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL){boolean f=hold==1;hold=0;dragging=false;if(peek!=null)peek.hide();window();hear(f);}
    return true;
   }
  }
 }
 // ---- the one that follows
 LinearLayout after;TextView soon;Play.Track shows;long due;
 void after(){
  Play.Track n=Play.next;
  if(n==null||small()||track.sound()){if(after!=null){stage.removeView(after);after=null;shows=null;}return;}
  if(shows!=n||after==null||after.getParent()!=stage){
   if(after!=null)stage.removeView(after);if(shows!=n)due=SystemClock.uptimeMillis()+5000;shows=n;after=box(false);GradientDrawable g=round(0xf2203250,22);g.setStroke(dp(1),0x66d9ebff);after.setBackground(g);after.setElevation(dp(12));after.setPadding(dp(14),dp(10),dp(14),dp(12));after.setClickable(true);
   soon=label("",14,0xffcfe0f4);after.addView(soon,-1,-2);TextView t=label(n.name,17,Color.WHITE);t.setTypeface(bold);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);after.addView(t,-1,-2);
   LinearLayout l=box(true);add(l,button(PLAY,"الآن",true,()->{Play.main.removeCallbacks(Play.on);Play.on.run();}),1);add(l,button("ابقَ هنا",false,Play::stay),1);after.addView(l,-1,-2);
   FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(Math.min(dp(380),Math.max(dp(260),stage.getWidth()-dp(28))),-2,Gravity.CENTER);if(!full&&room!=null){p.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;p.topMargin=area.getPaddingTop()+room.getTop()+dp(16);}stage.addView(after,p);
  }
  soon.setText("التالي بعد "+Math.max(1,(due-SystemClock.uptimeMillis()+999)/1000)+" ث");
 }
 // ---- the words under it
 EditText find;List<Integer> rows=new ArrayList<>();
 TextView coming;
 // ---- under the film: what is said, its chapters, and the row it belongs to
 int tab=-1;org.json.JSONArray parts;int chap=-1;List<Play.Track> line_=new ArrayList<>();int asks;
 /** What the archive knows of it: at once its chapters, and a moment later those of its row that are still in the phone. */
 void about(){
  org.json.JSONObject o=early()?null:track.secret?Secret.entry(this,track.uri):Play.entry(this,track.uri);parts=o==null?null:o.optJSONArray("chapters");if(parts!=null&&parts.length()<2)parts=null;chap=-1;
  int me=++asks;boolean sound=track.sound();android.net.Uri u=track.uri;boolean same=false;for(Play.Track t:line_)same|=t.uri.equals(u);if(!same)line_=new ArrayList<>();
  if(!early())new Thread(()->{
   List<Play.Track> l=new ArrayList<>();for(org.json.JSONObject x:Play.row(this,u)){Play.Track t=Play.track(this,x,sound);if(t!=null)l.add(t);}
   runOnUiThread(()->{if(me!=asks||isDestroyed())return;boolean new_=l.size()>1!=line_.size()>1||l.size()!=line_.size();line_=l;if(new_&&cutter==null&&card!=null&&!small())words();});
  }).start();
 }
 /** Which chapter it is at now. */
 int chapter(int at){int k=-1;if(parts!=null)for(int i=0;i<parts.length();i++)if(parts.optJSONArray(i).optInt(0)*1000L<=at+300)k=i;return k;}
 int from(int i){return parts.optJSONArray(i).optInt(0)*1000;}
 int until(int i){return i+1<parts.length()?from(i+1):Play.length();}
 ListView rows(int n,java.util.function.IntFunction<View> each){
  ListView l=slim(new ListView(this));l.setDivider(null);l.setSelector(new ColorDrawable(0));l.setVerticalFadingEdgeEnabled(true);l.setFadingEdgeLength(dp(22));l.setCacheColorHint(0);
  l.setAdapter(new BaseAdapter(){public int getCount(){return n;}public Object getItem(int i){return i;}public long getItemId(int i){return i;}public View getView(int i,View v,ViewGroup g){return each.apply(i);}});return l;
 }
 ListView others;
 View chapters(){
  LinearLayout all=box(false);panel(all);all.setPadding(dp(6),dp(6),dp(6),dp(6));
  others=rows(parts.length(),i->{
   String name=parts.optJSONArray(i).optString(1);boolean on=i==chap;LinearLayout l=box(true);l.setMinimumHeight(dp(52));
   TextView a=label(time(from(i)/1000),13,secondary()),b=label(name,16,ink);a.setTextSize(1,13);a.setPadding(dp(6),0,dp(2),0);b.setTypeface(on?bold:medium);b.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);b.setPadding(dp(6),dp(8),dp(8),dp(8));
   l.addView(a,dp(56),-2);l.addView(b,new LinearLayout.LayoutParams(0,-2,1));if(!track.secret){ImageView s=corner(DOWN,"حفظ فصل "+name+" وحده",()->keep(i));s.setFocusable(false);l.addView(s,dp(48),dp(48));}l.setBackground(on?round(0x33ff720d,14):touch());
   l.setOnClickListener(v->{if(Play.a>=0)Play.part(-1,0);Play.go(from(i));if(!Play.playing())Play.play();sync();});return l;});
  all.addView(others,new LinearLayout.LayoutParams(-1,0,1));others.setSelection(Math.max(0,chap-1));return all;
 }
 /** A chapter as a file of its own. */
 void keep(int i){
  if(!Play.ready)return;int a=from(i),b=Math.min(until(i),Play.length());if(b-a<1000)return;
  making=Work.edit(this,track.uri,Work.file(parts.optJSONArray(i).optString(1)).trim()+" - "+track.name,track.type,key(),track.item,a,b,0,false);
  snack(making==null?"هذا الفصل في القائمة.":"يُجهَّز الفصل، وتكمل المشاهدة.",null,null,null);
 }
 View others(){
  LinearLayout all=box(false);panel(all);all.setPadding(dp(6),dp(6),dp(6),dp(6));Map<String,long[]> seen=Play.seen(this);int[] now={0};
  for(int i=0;i<line_.size();i++)if(line_.get(i).uri.equals(track.uri))now[0]=i;
  others=rows(line_.size(),i->{
   Play.Track t=line_.get(i);boolean on=i==now[0];long[] s=seen.get(t.uri.toString());LinearLayout l=box(true);l.setMinimumHeight(dp(60));
   TextView n=label((i+1)+"",13,secondary()),b=label(t.name,16,ink),c=label(on?t.sound()?"يُسمع الآن":"يُعرض الآن":i==now[0]+1&&prefs.getInt("next",1)==1?"التالي":s!=null&&s[3]==1?t.sound()?"سمعته":"شاهدته":s!=null&&s[0]>0?"وقفت عند "+time(s[0]/1000):"",13,on?orange:secondary());
   n.setGravity(Gravity.CENTER);b.setTypeface(on?bold:medium);b.setMaxLines(2);b.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout w=box(false);for(TextView x:new TextView[]{b,c}){x.setPadding(dp(4),dp(2),dp(6),dp(2));if(x==b||x.length()>0)w.addView(x,-1,-2);}
   l.addView(n,dp(40),-2);l.addView(w,new LinearLayout.LayoutParams(0,-2,1));TextView z=label(t.length>0?time(t.length):"",13,secondary());z.setTextSize(1,13);l.addView(z,-2,-2);
   l.setBackground(on?round(0x33ff720d,14):touch());l.setOnClickListener(v->{if(!on)Play.onto(t);});return l;});
  all.addView(others,new LinearLayout.LayoutParams(-1,0,1));others.setSelection(Math.max(0,now[0]-1));return all;
 }
 /** Which of the three are there: 0 the words, 1 the chapters, 2 the row. */
 List<Integer> tabs(){List<Integer> l=new ArrayList<>();l.add(0);if(parts!=null)l.add(1);if(line_.size()>1)l.add(2);return l;}
 /** What is being watched, while it is not saved yet. */
 void coming(){
  Work.Job j=Early.job;if(coming==null||j==null||!mine())return;boolean stopped=j.ends()||j.state==Work.FAIL||j.state==Work.HOLD;int at=Play.at();
  coming.setText(stopped?"توقف التحميل.":(Early.more(j)?"نسخة أخف من الموقع، تستهلك إنترنت إضافيًا":Play.playing()&&Early.now!=null&&at>=Early.limit(Play.length())+1500?"ينتظر التحميل…":"يُعرض ما نزل منه")+"  ·  "+j.percent+"%");
 }
 // ---- the words written from the sound
 /** Not for what is still coming, not for the private folder, and not for a recitation. */
 boolean writes(){return !early()&&!track.secret&&!Voice.recited(track.name);}
 ProgressBar wbar;TextView wline;String wshape="";
 String shape(Work.Job j){return j==null?"":j.state==Work.FAIL?"x"+j.why:"on";}
 void write(){
  Work.Job j=Work.writing(key(),track.item);Runnable go=()->{if(checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&Build.VERSION.SDK_INT>=33&&!prefs.getBoolean("asked",false)){prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);}Work.write(this,track.uri,track.name,track.type,key(),track.item,Math.max(track.length,Play.length()/1000));sync();};
  if(Voice.has(this)||j!=null){go.run();return;}
  Sheet s=new Sheet("اكتب النص من الصوت");TextView t=label("يسمع سحاب الكلام العربي ويكتبه على جوالك.\nفي أول مرة ينزّل ملف العربية: "+Engine.mb(Voice.SIZE)+".\n\nهذا المقطع يحتاج "+Voice.about(Voice.needs(this,Math.max(track.length,Play.length()/1000)))+".",16,ink);
  t.setLineSpacing(0,1.25f);t.setPadding(dp(6),dp(6),dp(6),dp(12));s.view(t).buttons("نزّله واكتب",go,"إلغاء").show();
 }
 /** Another text for one line: heard again as often as needed, then kept. */
 void correct(int k){
  int from=words.from[k],to=Math.max(words.to[k],from+800);Sheet s=new Sheet("صحّح السطر");EditText e=field("اتركه فارغًا ليُحذف السطر");e.setInputType(0x20001);e.setSingleLine(false);e.setMaxLines(4);e.setCompoundDrawables(null,null,null,null);e.setText(words.said[k]);e.setSelection(e.length());
  GradientDrawable g=bg(night?0x1cffffff:0xb0ffffff);g.setCornerRadius(dp(16));g.setStroke(dp(1),orange);e.setBackground(g);e.setPadding(dp(12),dp(10),dp(12),dp(10));e.setMinHeight(dp(54));s.view(e);
  LinearLayout r=box(true);r.setPadding(0,dp(8),0,0);boolean was=Play.playing();
  add(r,button("احفظ",true,()->{try{Words.fix(this,key(),track.item,k,e.getText().toString().replaceAll("\\s+"," ").trim());}catch(Exception x){snack("تعذّر حفظ التصحيح.",null,null,null);}s.dismiss();words=Words.get(this,key(),track.item);line=-2;touched=0;words();sync();}),1);
  add(r,button(PLAY,"اسمعه",false,()->{Play.part(from,to);if(!Play.playing())Play.play();sync();}),1);s.view(r);
  Play.pause();s.setOnDismissListener(d->{if(Play.a==from)Play.part(-1,0);if(was)Play.play();sync();});s.show();
 }
 void words(){
  Work.Job wj=Work.writing(key(),track.item);boolean writing=wj!=null&&wj.state!=Work.FAIL;wshape=shape(wj);wbar=null;wline=null;if(writing)words=wj.live;
  coming=null;  card.removeAllViews();list=null;wait=null;
  if(cutter!=null){card.addView(cutter.view(),-1,-1);return;}
  if(early()){coming=label("",15,secondary());coming.setGravity(Gravity.CENTER);coming.setPadding(dp(14),dp(12),dp(14),dp(12));card.addView(coming,-1,-2);}
  List<Integer> tabs=tabs();others=null;
  if(tabs.size()>1){
   // without words what is there comes first
   if(!tabs.contains(tab))tab=words!=null?0:tabs.get(1);
   String[] all={"النص","الفصول","القائمة"},n=new String[tabs.size()];for(int i=0;i<n.length;i++)n[i]=all[tabs.get(i)];
   add(card,seg(n,n,tabs.indexOf(tab),i->{tab=tabs.get(i);card.post(this::words);}),0);
   if(tab>0){card.addView(tab==1?chapters():others(),new LinearLayout.LayoutParams(-1,0,1));return;}
  }
  if(words==null&&!writing){
   if(track.sound()){TextView t=label("يكمل التشغيل ولو أُغلقت الشاشة أو خرجت من سحاب",15,secondary());t.setGravity(Gravity.CENTER);card.addView(t,-1,-2);if(writes())add(card,button(WAVE,wj!=null?wj.why+"  أعد المحاولة":"اكتب النص من الصوت",true,this::write),0);if(track.url.isEmpty()||Work.fetching(track.url,track.item)==null)return;}
   if(writes()&&!track.sound())add(card,button(WAVE,wj!=null?wj.why+"  أعد المحاولة":"اكتب النص من الصوت",true,this::write),0);
   if(!track.url.isEmpty()&&!track.secret){wait=button(TEXT,"أحضر النص والترجمة",false,this::fetch);add(card,wait,0);}
   add(card,button(CC,"أضف ملف ترجمة من الجوال",false,this::pick),0);return;
  }
  LinearLayout all=box(false);panel(all);all.setPadding(dp(6),dp(2),dp(6),dp(6));card.addView(all,-1,-1);
  LinearLayout head=box(true);TextView t=label(tabs.size()>1?"":"النص",17,orange);t.setTypeface(bold);head.addView(t,new LinearLayout.LayoutParams(0,-2,1));
  if(writing){head.addView(corner(CROSS,"إلغاء الكتابة",()->{Work.Job j=Work.writing(key(),track.item);if(j!=null)Work.cancel(this,j);}),dp(48),dp(46));all.addView(head,-1,-2);wait=null;}
  find=field("ابحث عن كلمة");find.setInputType(1);find.setCompoundDrawables(null,null,null,null);find.setVisibility(8);
  head.addView(corner(FIND,"بحث في النص",()->{boolean on=find.getVisibility()!=0;find.setVisibility(on?0:8);if(on){find.requestFocus();getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(find,0);}else{find.setText("");getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(find.getWindowToken(),0);}}),dp(48),dp(46));
  LinearLayout tune=box(false);tune.setVisibility(8);
  head.addView(corner(CC,"إضافة ترجمة وضبطها",()->tune.setVisibility(tune.getVisibility()==0?8:0)),dp(48),dp(46));
  LinearLayout row=box(true);add(row,button(CC,"ملف من الجوال",false,this::pick),1);if(!track.url.isEmpty()&&!track.secret){wait=button(TEXT,"من الموقع",false,this::fetch);add(row,wait,1);}tune.addView(row,-1,-2);if(writes()&&(words==null||!words.made))add(tune,button(WAVE,"اكتبه من الصوت",false,this::write),0);
  LinearLayout when=box(true);TextView now=label("",15,ink);now.setTypeface(bold);now.setGravity(Gravity.CENTER);
  Runnable say=()->now.setText(words.shift==0?"في وقتها":(words.shift>0?"تتأخر ":"تسبق ")+(Math.abs(words.shift)%1000==0?Math.abs(words.shift)/1000+"":Math.abs(words.shift)/1000f+"")+" ث");if(words!=null)say.run();
  java.util.function.IntConsumer by=d->{try{int k=words.shift+d;Words.shift(this,key(),track.item,k);words=Words.get(this,key(),track.item);line=-2;touched=0;say.run();sync();}catch(Exception e){}};
  when.addView(sign("−","الترجمة أبكر نصف ثانية",()->by.accept(-500)),dp(56),dp(48));when.addView(now,new LinearLayout.LayoutParams(0,-2,1));when.addView(sign("+","الترجمة أبعد نصف ثانية",()->by.accept(500)),dp(56),dp(48));tune.addView(when,-1,-2);
  if(!track.secret)head.addView(corner(PAGE,"قراءة النص كاملًا",()->startActivity(Read.of(this,track.uri,track.name,key(),track.item))),dp(48),dp(46));
  if(!track.secret)head.addView(corner(DOWN,"حفظ النص",()->Read.keep(this,words,track.name,key(),track.item)),dp(48),dp(46));
  if(!writing){all.addView(head,-1,-2);all.addView(tune,-1,-2);all.addView(find,-1,dp(48));}
  if(writing)while(head.getChildCount()>2)head.removeViewAt(2); // nothing to search or keep yet
  if(!writing&&words.made){TextView n=label("كتبه سحاب من الصوت، وقد يخطئ. لا تعتمد عليه في القرآن والحديث.",13,secondary());n.setGravity(Gravity.CENTER);n.setPadding(dp(8),dp(5),dp(8),dp(5));GradientDrawable g=bg(night?0x14ffffff:0x18234263);g.setCornerRadius(dp(12));n.setBackground(g);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(dp(4),0,dp(4),dp(4));all.addView(n,p);}
  rows=new ArrayList<>();for(int i=0;words!=null&&i<words.said.length;i++)rows.add(i);
  list=slim(new Lines());list.setDivider(null);list.setSelector(new ColorDrawable(0));list.setVerticalFadingEdgeEnabled(true);list.setFadingEdgeLength(dp(22));list.setCacheColorHint(0);
  list.setAdapter(new BaseAdapter(){
   public int getCount(){return rows.size();}public Object getItem(int i){return i;}public long getItemId(int i){return rows.get(i);}
   public View getView(int i,View v,ViewGroup g){
    LinearLayout l=(LinearLayout)v;int k=rows.get(i);
    if(l==null){l=box(true);TextView a=label("",12,secondary()),b=label("",16,ink);a.setPadding(dp(4),0,dp(2),0);a.setTextSize(1,12);b.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);b.setPadding(dp(6),dp(8),dp(8),dp(8));l.addView(a,dp(48),-2);l.addView(b,new LinearLayout.LayoutParams(0,-2,1));ImageView pen=corner(PEN,"صحّح السطر",()->{});pen.setFocusable(false);l.addView(pen,dp(42),dp(42));l.setMinimumHeight(dp(46));}
    TextView a=(TextView)l.getChildAt(0),b=(TextView)l.getChildAt(1);a.setText(time(words.from[k]/1000));b.setText(words.said[k]);
    boolean on=k==line;View pen=l.getChildAt(2);pen.setVisibility(on&&!writing?0:8);pen.setOnClickListener(x->correct(k));b.setTypeface(on?bold:medium);b.setTextColor(on?ink:secondary());l.setBackground(on?round(0x33ff720d,14):touch());return l;
   }
  });
  list.setOnItemClickListener((p,v,i,id)->{touched=0;if(Play.a>=0)Play.part(-1,0);Play.go(words.from[(int)id]);if(!Play.playing())Play.play();sync();});
  list.setOnItemLongClickListener((p,v,i,id)->{int k=(int)id;touched=0;Play.part(words.from[k],Math.max(words.to[k],words.from[k]+800));if(!Play.playing())Play.play();sync();return true;}); // held: this line again and again
  list.setOnTouchListener((v,e)->{touched=SystemClock.uptimeMillis();return false;});
  all.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  if(writing){
   wline=label("",14,secondary());wline.setGravity(Gravity.CENTER);wbar=bar();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(8));p.setMargins(dp(12),dp(8),dp(12),dp(2));all.addView(wbar,p);all.addView(wline,-1,-2);written(wj);return;
  }
  find.addTextChangedListener(new android.text.TextWatcher(){
   public void afterTextChanged(android.text.Editable e){String w=e.toString().trim().toLowerCase(Locale.ROOT);rows=new ArrayList<>();for(int i=0;i<words.said.length;i++)if(w.isEmpty()||words.said[i].toLowerCase(Locale.ROOT).contains(w))rows.add(i);((BaseAdapter)list.getAdapter()).notifyDataSetChanged();}
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}
  });
 }
 TextView sign(String s,String name,Runnable run){TextView t=label(s,24,ink);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setPadding(0,0,0,0);t.setContentDescription(name);t.setBackground(touch());t.setOnClickListener(v->run.run());return t;}
 void fetch(){if(!track.url.isEmpty())Work.fetch(this,track.url,track.item,track.name);}
 /** What is written so far, as it comes: the lines that are there stay where they are. */
 void written(Work.Job j){
  if(wline==null||j==null)return;String s=j.state==Work.WAIT?j.percent>0?"توقف عند "+j.percent+"%، ويكمل بعد التحميل":Work.running?"يبدأ بعد التحميل":"يبدأ الآن…":(Voice.has(this)?"":"ملف العربية: ")+j.line;if(!s.contentEquals(wline.getText()))wline.setText(s);wbar.setProgress(j.percent,fx);
  if(j.live!=null&&j.live!=words){words=j.live;for(int i=rows.size();i<words.said.length;i++)rows.add(i);while(rows.size()>words.said.length)rows.remove(rows.size()-1);((BaseAdapter)list.getAdapter()).notifyDataSetChanged();}
 }
 int lastW;
 void sync(){
  if(track==null||stage==null)return;
  if(card!=null&&cutter==null){
   Work.Job j=Work.writing(key(),track.item);String s=shape(j);
   if(!s.equals(wshape)){boolean was=wshape.equals("on");wshape=s;if(was){words=Words.get(this,key(),track.item);if(j==null&&words!=null&&words.made){Work.wrote=null;cc=true;prefs.edit().putInt("cc",1).apply();}}line=-2;touched=0;words();}
   else written(j);
  }
  if(wait!=null&&!track.url.isEmpty()){
   Work.Job j=Work.fetching(track.url,track.item);
   if(j==null&&"on".equals(wait.getTag())){wait.setTag(null);Words w=Words.get(this,key(),track.item);if(w!=null)fresh();else wait.setText("أحضر النص والترجمة");}
   else if(j!=null&&wait!=null){wait.setTag(j.state==Work.FAIL?null:"on");wait.setText(j.state==Work.FAIL?j.why+"  أعد المحاولة":"يحضر النص…");}
  }
  if(!mine()&&Play.now!=null&&Play.follows==Play.now){ // the next of the list began by itself
   Play.Track t=Play.now;boolean h=t.heard;setIntent(Main.show(this,t.uri,t.name,t.type,t.url,t.item,t.length));take(getIntent());Play.now.heard=h;lastW=0;asked="";
   cutter=null;if(peek!=null){peek.end();peek=null;}if(small()){stage.post(this::place);}else render();return;
  }
  if(getIntent().getBooleanExtra("cut",false)&&mine()&&Play.ready&&Play.length()>=2000){getIntent().removeExtra("cut");if(cutter==null)cut();}
  after();if(cutter!=null)cutter.sync();
  if(parts!=null&&mine()){int k=chapter(Play.at());if(k!=chap){chap=k;if(tab==1&&others!=null){((BaseAdapter)others.getAdapter()).notifyDataSetChanged();}}}
  if(moon!=null){boolean on=Play.sleep!=0;if(!Boolean.valueOf(on).equals(moon.getTag())){moon.setTag(on);moon.setImageDrawable(symbol(MOON,20,on?0xffff8a3c:Color.WHITE));}moon.setContentDescription(on?"مؤقت النوم، يتوقف "+Play.nap():"مؤقت النوم");}
  if(making!=null&&(making.state==Work.DONE||making.state==Work.FAIL)){Work.Job j=making;making=null;if(j.state==Work.FAIL)snack(j.why,null,null,null);else snack((j.series()?"السلسلة جاهزة: "+Archive.clips(j.pieces.size())+"  ·  ":j.parts.isEmpty()?"حُفظ المقطع في الأرشيف  ·  ":"حُفظ الملف الجديد في الأرشيف  ·  ")+Engine.mb(j.size),"مشاركة",()->startActivity(j.series()?Work.send(j.pieces,j.type):Work.send(j.uri,j.type)),null);}
  if(!mine()){if(small()){finishing=true;finish();return;}if(Play.now==null&&!isFinishing()&&track.sound())finish();return;}
  if(!Play.why.isEmpty()&&stage.getTag()==null){
   stage.setTag("x");String w=Play.why;if(early())snack(w,null,null,null);else snack(w,"تطبيق آخر",()->{try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(track.uri,track.type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){}},null);
  }
  if(floats()&&started){String k=Play.playing()+" "+Play.width+"x"+Play.height+full;if(!k.equals(asked)){asked=k;try{setPictureInPictureParams(params());}catch(RuntimeException ignored){}}}
  coming();int at=Play.at(),all=Play.length();for(Panel p:panels)p.sync(at,all);
  if(Play.playing())getWindow().addFlags(track.sound()?0:WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  if(screen!=null&&Play.width!=lastW){lastW=Play.width;place();if(tv!=null)tv.fit();}
  if(words==null)return;
  int k=words.at(at);
  if(said!=null){boolean on=cc&&!small()&&k>=0&&at<=words.to[k]+120&&(hint==null||full||hint.getParent()==null);if(on)said.setText(words.said[k]);said.setVisibility(on&&tv==null?0:8);if(tv!=null){if(on)tv.said.setText(words.said[k]);tv.said.setVisibility(on?0:8);}}
  if(k!=line){
   line=k;
   if(list!=null){((BaseAdapter)list.getAdapter()).notifyDataSetChanged();int i=rows.indexOf(k);if(i>=0&&SystemClock.uptimeMillis()-touched>4000){if(fx&&Math.abs(i-list.getFirstVisiblePosition())<25)list.smoothScrollToPositionFromTop(i,list.getHeight()/3,300);else list.setSelectionFromTop(i,list.getHeight()/3);}}
  }
 }
 // ---- the finger
 void tip(int icon,String s,int part){
  // what lies over the film gives way for as long as it is seen
  if(over!=null&&icon!=LOCK)over.setAlpha(0);
  int y=dp(8);WindowInsets in=tip.getRootWindowInsets();if(full&&in!=null&&in.getDisplayCutout()!=null)y+=in.getDisplayCutout().getSafeInsetTop();
  FrameLayout.LayoutParams at=(FrameLayout.LayoutParams)tip.getLayoutParams();if(at.topMargin!=y){at.topMargin=y;tip.setLayoutParams(at);}
  tip.setText(s);Drawable d=symbol(icon,20,Color.WHITE);
  if(part>=0){ // how much, as a small bar beside the sign
   int w=dp(140),h=dp(24);Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(1);d.draw(c);
   p.setColor(0x55ffffff);RectF r=new RectF(dp(36),dp(9),w,dp(15));c.drawRoundRect(r,dp(3),dp(3),p);float all=r.width(),one=all/(part>100?Play.LOUDEST/100f:1);p.setColor(accent);r.right=r.left+one*part/100;c.drawRoundRect(r,dp(3),dp(3),p);
   if(part>100){p.setColor(0xffff3b30);c.drawRect(r.left+one,r.top,r.right-dp(2),r.bottom,p);p.setColor(Color.WHITE);c.drawRect(r.left+one-dp(1),r.top-dp(3),r.left+one+dp(1),r.bottom+dp(3),p);} // past the mark: more than the phone gives
   d=new BitmapDrawable(getResources(),b);d.setBounds(0,0,w,h);
  }
  tip.setCompoundDrawables(d,null,null,null);tip.setVisibility(0);clock.removeCallbacks(quiet);clock.postDelayed(quiet,700);
 }
 final Runnable quiet=()->{if(tip!=null)tip.setVisibility(8);if(over!=null&&(ride==null||ride.getVisibility()!=0))over.setAlpha(1);};
 class Finger implements View.OnTouchListener{
  float x,y,vol,light;int what,from,aim,loud;boolean top;long down,tap;boolean fast;final int slop=ViewConfiguration.get(Watch.this).getScaledTouchSlop();
  final AudioManager am=getSystemService(AudioManager.class);final int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
  final Runnable one=()->{if(full)show(!shown);else Play.toggle();},held=()->hold();
  // held down at the left half it runs forward, at the right half backwards; the finger then moved along goes faster, and against it slower
  final float[] gears={.5f,1,2,3,4,8,16};int gear,dir;boolean back,hint;
  /** Up to what the phone has; from there only a new pull goes on, up to three times as loud: nobody gets there without meaning it. */
  void louder(float by){
   boolean more=loud>100||vol>=1;float l=more?loud/100f+by*2:vol+by;int b=!more?100:Math.max(100,Math.min(Play.LOUDEST,Math.round(l*10)*10));
   float v=Math.max(0,Math.min(1,!more?l:l<1?vol-(1-l)/2:vol));int step=Math.round(v*max);if(step!=am.getStreamVolume(AudioManager.STREAM_MUSIC))try{am.setStreamVolume(AudioManager.STREAM_MUSIC,step,0);}catch(SecurityException ignored){}
   if(b!=Play.boost&&!Play.boost(b)){tip(VOL,"100%\nلا يرفعه جوالك أكثر من ذلك",100);return;}
   if(b>100){tip(VOL,b+"%"+(b>200?"\nاحذر مع السماعات":""),b);return;}
   boolean end=!more&&l>=1.04f;if(end&&!top){top=true;stage.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);}
   tip(VOL,Math.round(v*100)+"%"+(end?"\n\u2067اسحب ثانية حتى \u2066300%\u2069\u2069":""),Math.round(v*100));
  }
  void hold(){
   if(what!=0||!Play.ready)return;fast=true;back=x>stage.getWidth()/2f;gear=2;dir=0;speedWas=Play.speed;String k=track.sound()?"rushed":"rush";int n=prefs.getInt(k,0);hint=n<4;if(hint)prefs.edit().putInt(k,n+1).apply();
   stage.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);rush();clock.postDelayed(running,100);
  }
  void rush(){float g=gears[gear];if(!back&&g<=4&&Play.playing())Play.speed(g,false);Play.rush(back?-g:g);said();}
  void said(){
   float g=gears[gear];ride((g<1?"0.5":""+(int)g)+"×",back?-1:1,Play.at(),-1);
   if(hint&&dir==0){tip(back?REW:FAST,back?"اسحب يمينًا للأسرع":"اسحب يسارًا للأسرع",-1);clock.removeCallbacks(quiet);}else if(tip.getVisibility()==0)tip.setVisibility(8);
  }
  final Runnable running=new Runnable(){public void run(){if(!fast)return;said();sync();clock.postDelayed(this,100);}};
  float speedWas,gap,z0,fx0,fy0;
  float gap(MotionEvent e){return Math.max(1,(float)Math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1)));}
  public boolean onTouch(View v,MotionEvent e){
   int w=v.getWidth(),h=v.getHeight();
   if(locked){if(e.getAction()==MotionEvent.ACTION_UP)show(!shown);return true;}
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     x=e.getX();y=e.getY();what=0;fast=false;from=aim=Play.at();down=e.getEventTime();v.getParent().requestDisallowInterceptTouchEvent(true);
     clock.postDelayed(held,480);return true;
    case MotionEvent.ACTION_POINTER_DOWN:
     if(e.getPointerCount()!=2||fast||track.sound())return true;clock.removeCallbacks(held);if(what==1){dragging=false;Play.go(from);off.run();}
     what=4;gap=gap(e);z0=zoom;fx0=(e.getX(0)+e.getX(1))/2;fy0=(e.getY(0)+e.getY(1))/2;return true;
    case MotionEvent.ACTION_MOVE:
     if(what==4){
      if(e.getPointerCount()<2)return true;float mx=(e.getX(0)+e.getX(1))/2,my=(e.getY(0)+e.getY(1))/2;panX+=mx-fx0;panY+=my-fy0;fx0=mx;fy0=my;
      zoom(Math.max(.7f,Math.min(5,z0*gap(e)/gap)));tip(SIZE,Math.round(zoom*100)+"%",-1);return true;
     }
     float dx=e.getX()-x,dy=e.getY()-y;
     if(fast){int far=(int)((back?dx:-dx)/dp(36)),g=Math.max(0,Math.min(gears.length-1,2+far));if(g!=gear){gear=g;dir=1;v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);rush();}return true;}
     if(what==0){
      if(Math.max(Math.abs(dx),Math.abs(dy))<slop*1.3f)return true;clock.removeCallbacks(held);
      what=Math.abs(dx)>Math.abs(dy)?1:x>w/2f?2:track.sound()?5:3;x=e.getX();y=e.getY();dx=dy=0;
      vol=am.getStreamVolume(AudioManager.STREAM_MUSIC)/(float)max;loud=Play.boost;top=false;light=getWindow().getAttributes().screenBrightness;
      if(light<0)try{light=(float)Math.sqrt(android.provider.Settings.System.getInt(getContentResolver(),android.provider.Settings.System.SCREEN_BRIGHTNESS)/255f);}catch(Exception z){light=.6f;}else light=(float)Math.sqrt(light);
     }
     if(what==1&&Play.ready){
      // a small move is for seconds, a wide one for minutes; to the left is forward, as the bar runs
      int all=Play.length();float part=-dx/w,span=Math.max(60000,Math.min(all*.35f,900000));
      aim=(int)Math.max(0,Math.min(all,from+Math.signum(part)*Math.pow(Math.abs(part),1.35)*span));int by=(aim-from)/1000;
      dragging=true;for(Panel p:panels){p.bar.setProgress(all>0?(int)(aim*1000L/all):0);p.from.setText(time(aim/1000));}
      ride((by<0?"−":"+")+time(Math.abs(by)),0,aim,from);Play.go(aim);
     }else if(what==2){
      louder(-dy/Math.max(h,dp(220))*1.15f);
     }else if(what==3){
      // the eye feels the dark steps more, so the finger moves along a square
      float now=Math.max(.08f,Math.min(1,light-dy/h*1.15f));WindowManager.LayoutParams a=getWindow().getAttributes();a.screenBrightness=now*now;getWindow().setAttributes(a);tip(SUN,Math.round(now*100)+"%",Math.round(now*100));
     }
     return true;
    case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
     clock.removeCallbacks(held);
     if(fast){fast=false;clock.removeCallbacks(running);Play.rush(0);Play.speed(speedWas,false);quiet.run();off.run();sync();return true;}
     if(what==1){dragging=false;Play.go(aim);off.run();if(full&&shown)show(true);sync();return true;}
     if(what==4){ // out of the page = the whole screen, and back
      if(!full&&zoom>1.12f)full(true);else if(full&&zoom<.86f)full(false);else if(!full||zoom<1.06f){panX=panY=0;zoom(1);}
      return true;
     }
     if(what!=0||e.getActionMasked()==MotionEvent.ACTION_CANCEL)return true;
     long now=e.getEventTime();float side=x/w;
     if(now-tap<300&&(side<.36f||side>.64f)){clock.removeCallbacks(one);tap=now-1;{int by=side<.36f?10000:-10000,was=Play.at();Play.step(by);ride(by>0?"+10":"−10",0,Math.max(0,Math.min(Play.length(),was+by)),was);clock.postDelayed(off,700);}}
     else{tap=now;clock.removeCallbacks(one);clock.postDelayed(one,side<.36f||side>.64f?300:0);}
     v.playSoundEffect(SoundEffectConstants.CLICK);return true;
   }
   return true;
  }
 }
}
