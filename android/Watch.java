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
 public void onCreate(Bundle b){super.onCreate(b);look();take(getIntent());render();Play.ears.add(ear);Work.second=ear;}
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);kept=null;take(i);render();}
 void take(Intent i){
  Play.Track t=new Play.Track();t.uri=i.getData();t.name=String.valueOf(i.getStringExtra("name"));t.type=String.valueOf(i.getStringExtra("type"));t.url=String.valueOf(i.getStringExtra("url"));t.item=i.getIntExtra("item",0);t.length=i.getLongExtra("length",0);
  track=t;words=Words.get(this,t.url,t.item);cc=prefs.getInt("cc",1)==1;Play.open(this,t);line=-2;
 }
 boolean mine(){return Play.now!=null&&Play.now.uri.equals(track.uri);}
 protected void onStart(){super.onStart();Work.visible=true;tick.run();}
 protected void onStop(){
  super.onStop();Work.visible=false;clock.removeCallbacks(tick);
  // a picture nobody sees stops; a sound goes on
  if(mine()&&!track.sound()&&!isChangingConfigurations())Play.pause();
 }
 protected void onDestroy(){
  Play.ears.remove(ear);if(Work.second==ear)Work.second=null;
  if(isFinishing()&&mine()&&!track.sound()){Play.show(null);Play.close();}
  super.onDestroy();
 }
 public void onBackPressed(){if(locked)return;if(full)full(false);else super.onBackPressed();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(!track.sound()&&c.orientation==2&&c.screenHeightDp<600)full=true;render();} // turned on its side: the whole screen
 final Runnable tick=new Runnable(){public void run(){sync();clock.removeCallbacks(this);clock.postDelayed(this,Play.playing()?250:1000);}};

 // ---- building
 void render(){
  look();panels.clear();list=null;wait=null;card=null;
  stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  stage.addView(new Sky());area=new FrameLayout(this);foot=16;
  area.setOnApplyWindowInsetsListener((v,w)->{if(full)v.setPadding(0,0,0,0);else v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  LinearLayout all=box(false);page=all;all.setPadding(dp(14),dp(8),dp(14),dp(12));all.addView(top(track.name),-1,-2);area.addView(all,-1,-1);
  if(track.sound())sound(all);else picture(all);
  Panel p=new Panel();add(all,p.view(track.sound()),0);
  if(track.sound())night(all);
  LinearLayout.LayoutParams w=new LinearLayout.LayoutParams(-1,0,1);w.setMargins(dp(3),dp(6),dp(3),dp(4));
  card=box(false);all.addView(card,w);words();
  setContentView(stage);if(!track.sound())full(full);
  View focus=getCurrentFocus();if(focus!=null)focus.clearFocus();
  sync();
 }
 void sound(LinearLayout all){
  // the cloud is still here: it may be a recitation
  mark=new Mark();mark.setClickable(false);mark.setOnClickListener(null);mark.setClickable(false);
  boolean small=words!=null||getResources().getConfiguration().screenHeightDp<640;all.addView(mark,-1,dp(small?110:190));
  TextView n=label(track.name,20,ink);n.setTypeface(bold);n.setGravity(Gravity.CENTER);n.setMaxLines(2);n.setEllipsize(android.text.TextUtils.TruncateAt.END);add(all,n,0);
 }
 /** When it should stop by itself. */
 void night(LinearLayout all){
  LinearLayout row=box(true);TextView t=label("يتوقف بعد",15,ink);t.setCompoundDrawables(null,null,symbol(MOON,20,secondary()),null);t.setCompoundDrawablePadding(dp(8));row.addView(t);
  int now=Play.sleep==0?0:Play.sleep==-1?3:Play.sleep>30?2:1;
  row.addView(seg(new Object[]{"لا","30 د","ساعة","آخره"},new String[]{"لا يتوقف","بعد 30 دقيقة","بعد ساعة","بعد نهاية المقطع"},now,i->Play.sleep(new int[]{0,30,60,-1}[i])),new LinearLayout.LayoutParams(0,-2,1));add(all,row,0);
 }
 /** The room of the video in the page; the video itself lies over it, so that it can grow to the whole screen without a break. */
 View room;
 void picture(LinearLayout all){
  room=new Space(this);all.addView(room,-1,dp(200));
  room.addOnLayoutChangeListener((v,a,b,c,d,e,f,g,h)->{if(!full)place();});
  screen=new FrameLayout(this);screen.setBackground(round(0xff000000,R));screen.setClipToOutline(true);
  video=new TextureView(this);
  video.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
   public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){
    if(kept!=null&&kept!=s){video.setSurfaceTexture(kept);return;}
    kept=s;Play.show(new Surface(s));
   }
   public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
   public boolean onSurfaceTextureDestroyed(SurfaceTexture s){return s!=kept||isFinishing();}
   public void onSurfaceTextureUpdated(SurfaceTexture s){}
  });
  screen.addView(video,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
  said=label("",17,Color.WHITE);said.setTypeface(bold);said.setGravity(Gravity.CENTER);said.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);said.setBackground(round(0xa8000000,10));said.setPadding(dp(12),dp(3),dp(12),dp(4));said.setVisibility(8);
  over=new FrameLayout(this);screen.addView(over,-1,-1);
  screen.addView(said,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
  tip=label("",17,Color.WHITE);tip.setTypeface(bold);tip.setGravity(Gravity.CENTER);tip.setBackground(round(0xc0101b2e,18));tip.setPadding(dp(18),dp(8),dp(18),dp(8));tip.setCompoundDrawablePadding(dp(10));tip.setVisibility(8);tip.setTextDirection(View.TEXT_DIRECTION_LTR);
  screen.addView(tip,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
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
  if(full){p.width=p.height=-1;p.setMargins(0,0,0,0);w=stage.getWidth();h=stage.getHeight();}
  else{
   w=page.getWidth()-page.getPaddingLeft()-page.getPaddingRight();if(w<=0)return;
   h=Math.min(Math.round(w*vh/vw),Math.round(area.getHeight()*.42f));h=Math.max(h,dp(120));
   if(room.getLayoutParams().height!=h){room.getLayoutParams().height=h;room.post(room::requestLayout);}
   p.gravity=Gravity.TOP|Gravity.LEFT;p.width=w;p.height=h;p.leftMargin=page.getPaddingLeft();p.topMargin=room.getTop();
  }
  screen.setLayoutParams(p);
  if(w>0&&h>0){float k=Math.min(w/vw,h/vh);FrameLayout.LayoutParams v=(FrameLayout.LayoutParams)video.getLayoutParams();v.width=Math.round(vw*k);v.height=Math.round(vh*k);video.setLayoutParams(v);}
  FrameLayout.LayoutParams s=(FrameLayout.LayoutParams)said.getLayoutParams();s.setMargins(dp(16),0,dp(16),dp(full?shown&&!locked?156:26:10));said.setLayoutParams(s);
 }
 void full(boolean on){
  boolean turn=on!=full;full=on;if(!on)locked=false;
  page.setVisibility(on?4:0);stage.setBackgroundColor(on?0xff000000:0);stage.getChildAt(0).setVisibility(on?4:0);
  screen.setBackground(round(0xff000000,on?0:R));said.setTextSize(on?23:17);
  if(turn||on)setRequestedOrientation(!on?ActivityInfo.SCREEN_ORIENTATION_PORTRAIT:Play.height>Play.width?ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
  View d=getWindow().getDecorView();
  d.setSystemUiVisibility(on?View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE:0);
  if(Build.VERSION.SDK_INT>=28){WindowManager.LayoutParams a=getWindow().getAttributes();a.layoutInDisplayCutoutMode=on?WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES:WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;getWindow().setAttributes(a);}
  controls();area.requestApplyInsets();stage.post(this::place);sync();
 }
 /** What lies over the video: one button in the page, the whole panel on the full screen. */
 void controls(){
  over.removeAllViews();while(panels.size()>1)panels.remove(1);
  if(!full){ImageView f=corner(FULL,"ملء الشاشة",()->full(true));f.setImageDrawable(symbol(FULL,20,Color.WHITE));f.setBackground(round(0x66000000,14));FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.LEFT);p.setMargins(dp(6),dp(6),0,0);over.addView(f,p);return;}
  if(locked){
   unlock=button(LOCK,"المس مطوّلًا لفتح القفل",false,()->tip(LOCK,"اضغط مطوّلًا",-1));unlock.setTextColor(ink);unlock.setOnLongClickListener(v->{locked=false;show(true);return true;});
   FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);p.setMargins(0,0,0,dp(28));over.addView(unlock,p);unlock.setVisibility(shown?0:8);return;
  }
  LinearLayout l=box(false);l.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xb0000000,0,0,0xc8000000}));l.setPadding(dp(30),dp(14),dp(30),dp(12));
  LinearLayout head=top(track.name);ImageView lock=corner(LOCK,"قفل اللمس",()->{locked=true;show(true);});lock.setImageDrawable(symbol(LOCK,22,Color.WHITE));head.addView(lock,dp(48),dp(48));l.addView(head,-1,-2);
  l.addView(new Space(this),new LinearLayout.LayoutParams(-1,0,1));Panel p=new Panel();p.dark=true;l.addView(p.view(false),-1,-2);
  over.addView(l,-1,-1);over.setVisibility(shown?0:4);
 }
 void show(boolean on){shown=on;controls();place();clock.removeCallbacks(hide);if(on&&full)clock.postDelayed(hide,locked?2500:3800);sync();}
 final Runnable hide=()->{if(full&&!dragging&&(Play.playing()||locked))show(false);};

 /** The bar of the time and the five buttons under it. */
 class Panel{
  boolean dark;SeekBar bar;TextView from,to,rate;ImageView play,text;
  int color(){return dark?Color.WHITE:ink;}
  View view(boolean sound){
   LinearLayout l=box(false);bar=new SeekBar(Watch.this);bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);bar.setMax(1000);bar.setContentDescription("مكان التشغيل");
   GradientDrawable rail=round(dark?0x55ffffff:night?0x55b6cbe4:0x30234263,8),fill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff57a6ff,0xffc6b6bb,0xffff7526});fill.setCornerRadius(dp(8));
   LayerDrawable d=new LayerDrawable(new Drawable[]{rail,new ClipDrawable(fill,Gravity.LEFT,ClipDrawable.HORIZONTAL)});d.setId(0,android.R.id.background);d.setId(1,android.R.id.progress);for(int i=0;i<2;i++){d.setLayerHeight(i,dp(8));d.setLayerGravity(i,Gravity.CENTER_VERTICAL|Gravity.FILL_HORIZONTAL);}
   bar.setProgressDrawable(d);bar.setSplitTrack(false);
   GradientDrawable dot=round(Color.WHITE,11);dot.setSize(dp(22),dp(22));dot.setStroke(dp(4),accent);bar.setThumb(dot);bar.setPadding(dp(14),dp(12),dp(14),dp(12));
   bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onStartTrackingTouch(SeekBar b){dragging=true;}
    public void onStopTrackingTouch(SeekBar b){dragging=false;Play.go((int)(b.getProgress()*(long)Play.length()/1000));if(full)show(true);Watch.this.sync();}
    public void onProgressChanged(SeekBar b,int v,boolean user){if(user){int at=(int)(v*(long)Play.length()/1000);from.setText(time(at/1000));if(dragging)Play.go(at);}}
   });
   l.addView(bar,-1,dp(46));
   LinearLayout t=box(true);t.setPadding(dp(10),0,dp(10),0);from=label("0:00",13,dark?Color.WHITE:secondary());to=label("",13,dark?Color.WHITE:secondary());to.setGravity(Gravity.LEFT);for(TextView x:new TextView[]{from,to}){x.setPadding(0,0,0,0);t.addView(x,new LinearLayout.LayoutParams(0,-2,1));}l.addView(t,-1,-2);
   LinearLayout row=box(true);
   rate=word("","سرعة التشغيل",()->{float[] s={1,1.25f,1.5f,2,.75f};int k=0;for(int i=0;i<s.length;i++)if(Math.abs(s[i]-Play.speed)<.01f)k=i+1;Play.speed(s[k%s.length],true);});
   cell(row,rate,1);cell(row,word("-10","رجوع 10 ثوانٍ",()->Play.step(-10000)),1);
   play=new ImageView(Watch.this);play.setScaleType(ImageView.ScaleType.CENTER);play.setBackground(metal(true));play.setElevation(dp(5));play.setOutlineSpotShadowColor(accent);play.setOnClickListener(v->{Play.toggle();if(full)show(true);});row.addView(play,dp(68),dp(62));
   cell(row,word("+10","تقديم 10 ثوانٍ",()->Play.step(10000)),1);
   text=corner(CC,"الترجمة",()->{cc=!cc;prefs.edit().putInt("cc",cc?1:0).apply();Watch.this.sync();});if(sound||words==null){text.setVisibility(4);}cell(row,text,1);
   l.addView(row,-1,-2);panels.add(this);return l;
  }
  void cell(LinearLayout row,View v,int w){row.addView(v,new LinearLayout.LayoutParams(0,dp(54),w));}
  TextView word(String s,String name,Runnable run){TextView t=label(s,17,color());t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setPadding(0,0,0,0);t.setTextDirection(View.TEXT_DIRECTION_LTR);t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(10,18,1,2);t.setContentDescription(name);t.setBackground(touch());t.setOnClickListener(v->{run.run();if(full)show(true);});return t;}
  void sync(int at,int all){
   if(!dragging){bar.setProgress(all>0?(int)(at*1000L/all):0);from.setText(time(at/1000));}
   to.setText(all>0?time(all/1000):"");String r=(Play.speed+"").replaceAll("\\.0$","")+"×";if(!r.contentEquals(rate.getText())){rate.setText(r);rate.setContentDescription("سرعة التشغيل "+r);}
   boolean on=Play.playing();if(!Boolean.valueOf(on).equals(play.getTag())){play.setTag(on);play.setImageDrawable(symbol(on?PAUSE:PLAY,28,Color.WHITE));play.setContentDescription(on?"إيقاف":"تشغيل");}
   text.setImageDrawable(symbol(CC,24,cc?accent:dark?Color.WHITE:secondary()));text.setSelected(cc);if(words!=null&&!track.sound())text.setVisibility(0);
  }
 }
 // ---- the words under it
 EditText find;List<Integer> rows=new ArrayList<>();
 void words(){
  card.removeAllViews();list=null;wait=null;
  if(words==null){
   if(track.url.isEmpty()||track.sound()&&Work.fetching(track.url,track.item)==null){
    if(track.sound()){TextView t=label("يكمل التشغيل ولو أُغلقت الشاشة أو خرجت من سحاب",15,secondary());t.setGravity(Gravity.CENTER);card.addView(t,-1,-2);}
    if(track.url.isEmpty())return;
   }
   wait=button(TEXT,"أحضر النص والترجمة",false,()->Work.fetch(this,track.url,track.item,track.name));add(card,wait,0);return;
  }
  LinearLayout all=box(false);panel(all);all.setPadding(dp(6),dp(2),dp(6),dp(6));card.addView(all,-1,-1);
  LinearLayout head=box(true);TextView t=label("النص",17,orange);t.setTypeface(bold);head.addView(t,new LinearLayout.LayoutParams(0,-2,1));
  find=field("ابحث عن كلمة");find.setInputType(1);find.setCompoundDrawables(null,null,null,null);find.setVisibility(8);
  head.addView(corner(FIND,"بحث في النص",()->{boolean on=find.getVisibility()!=0;find.setVisibility(on?0:8);if(on){find.requestFocus();getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(find,0);}else{find.setText("");getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(find.getWindowToken(),0);}}),dp(48),dp(46));
  head.addView(corner(PAGE,"قراءة النص كاملًا",()->startActivity(Read.of(this,track.uri,track.name,track.url,track.item))),dp(48),dp(46));
  head.addView(corner(DOWN,"حفظ النص",()->Read.keep(this,words,track.name,track.url,track.item)),dp(48),dp(46));
  all.addView(head,-1,-2);all.addView(find,-1,dp(48));
  rows=new ArrayList<>();for(int i=0;i<words.said.length;i++)rows.add(i);
  list=new ListView(this);list.setDivider(null);list.setSelector(new ColorDrawable(0));list.setVerticalFadingEdgeEnabled(true);list.setFadingEdgeLength(dp(22));list.setCacheColorHint(0);
  list.setAdapter(new BaseAdapter(){
   public int getCount(){return rows.size();}public Object getItem(int i){return i;}public long getItemId(int i){return rows.get(i);}
   public View getView(int i,View v,ViewGroup g){
    LinearLayout l=(LinearLayout)v;int k=rows.get(i);
    if(l==null){l=box(true);TextView a=label("",12,secondary()),b=label("",16,ink);a.setPadding(dp(4),0,dp(2),0);a.setTextSize(1,12);b.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);b.setPadding(dp(6),dp(8),dp(8),dp(8));l.addView(a,dp(48),-2);l.addView(b,new LinearLayout.LayoutParams(0,-2,1));l.setMinimumHeight(dp(46));}
    TextView a=(TextView)l.getChildAt(0),b=(TextView)l.getChildAt(1);a.setText(time(words.from[k]/1000));b.setText(words.said[k]);
    boolean on=k==line;b.setTypeface(on?bold:medium);b.setTextColor(on?ink:secondary());l.setBackground(on?round(0x33ff720d,14):touch());return l;
   }
  });
  list.setOnItemClickListener((p,v,i,id)->{touched=0;Play.go(words.from[(int)id]);if(!Play.playing())Play.play();sync();});
  list.setOnTouchListener((v,e)->{touched=SystemClock.uptimeMillis();return false;});
  all.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  find.addTextChangedListener(new android.text.TextWatcher(){
   public void afterTextChanged(android.text.Editable e){String w=e.toString().trim().toLowerCase(Locale.ROOT);rows=new ArrayList<>();for(int i=0;i<words.said.length;i++)if(w.isEmpty()||words.said[i].toLowerCase(Locale.ROOT).contains(w))rows.add(i);((BaseAdapter)list.getAdapter()).notifyDataSetChanged();}
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}
  });
 }
 int lastW;
 void sync(){
  if(track==null||stage==null)return;
  if(words==null&&!track.url.isEmpty()){
   Work.Job j=Work.fetching(track.url,track.item);
   if(j==null&&wait!=null&&"on".equals(wait.getTag())){words=Words.get(this,track.url,track.item);if(words!=null){cc=true;words();}else{wait.setTag(null);wait.setText("أحضر النص والترجمة");}}
   else if(j!=null&&wait!=null){wait.setTag(j.state==Work.FAIL?null:"on");wait.setText(j.state==Work.FAIL?j.why+"  أعد المحاولة":"يحضر النص…");}
  }
  if(!mine()){if(Play.now==null&&!isFinishing()&&track.sound())finish();return;}
  if(!Play.why.isEmpty()&&stage.getTag()==null){
   stage.setTag("x");String w=Play.why;snack(w,"تطبيق آخر",()->{try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(track.uri,track.type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){}},null);
  }
  int at=Play.at(),all=Play.length();for(Panel p:panels)p.sync(at,all);
  if(Play.playing())getWindow().addFlags(track.sound()?0:WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  if(screen!=null&&Play.width!=lastW){lastW=Play.width;place();}
  if(words==null)return;
  int k=words.at(at);
  if(said!=null){boolean on=cc&&k>=0&&at<=words.to[k]+120;if(on)said.setText(words.said[k]);said.setVisibility(on?0:8);}
  if(k!=line){
   line=k;
   if(list!=null){((BaseAdapter)list.getAdapter()).notifyDataSetChanged();int i=rows.indexOf(k);if(i>=0&&SystemClock.uptimeMillis()-touched>4000){if(fx&&Math.abs(i-list.getFirstVisiblePosition())<25)list.smoothScrollToPositionFromTop(i,list.getHeight()/3,300);else list.setSelectionFromTop(i,list.getHeight()/3);}}
  }
 }
 // ---- the finger
 void tip(int icon,String s,int part){
  tip.setText(s);Drawable d=symbol(icon,24,Color.WHITE);
  if(part>=0){ // how much, as a small bar beside the sign
   int w=dp(140),h=dp(24);Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(1);d.draw(c);
   p.setColor(0x55ffffff);RectF r=new RectF(dp(36),dp(9),w,dp(15));c.drawRoundRect(r,dp(3),dp(3),p);p.setColor(accent);r.right=r.left+r.width()*part/100;c.drawRoundRect(r,dp(3),dp(3),p);d=new BitmapDrawable(getResources(),b);d.setBounds(0,0,w,h);
  }
  tip.setCompoundDrawables(d,null,null,null);tip.setVisibility(0);clock.removeCallbacks(quiet);clock.postDelayed(quiet,700);
 }
 final Runnable quiet=()->{if(tip!=null)tip.setVisibility(8);};
 class Finger implements View.OnTouchListener{
  float x,y,vol,light;int what,from,aim;long down,tap;boolean fast;final int slop=ViewConfiguration.get(Watch.this).getScaledTouchSlop();
  final AudioManager am=getSystemService(AudioManager.class);final int max=am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
  final Runnable one=()->{if(full)show(!shown);else Play.toggle();},held=()->{if(what==0&&Play.playing()){fast=true;speedWas=Play.speed;Play.speed(2,false);tip(PLAY,"2×",-1);clock.removeCallbacks(quiet);}};
  float speedWas;
  public boolean onTouch(View v,MotionEvent e){
   int w=v.getWidth(),h=v.getHeight();
   if(locked){if(e.getAction()==MotionEvent.ACTION_UP)show(!shown);return true;}
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     x=e.getX();y=e.getY();what=0;fast=false;from=aim=Play.at();down=e.getEventTime();v.getParent().requestDisallowInterceptTouchEvent(true);
     clock.postDelayed(held,480);return true;
    case MotionEvent.ACTION_MOVE:
     float dx=e.getX()-x,dy=e.getY()-y;if(fast)return true;
     if(what==0){
      if(Math.max(Math.abs(dx),Math.abs(dy))<slop*1.3f)return true;clock.removeCallbacks(held);
      what=Math.abs(dx)>Math.abs(dy)?1:x>w/2f?2:3;x=e.getX();y=e.getY();dx=dy=0;
      vol=am.getStreamVolume(AudioManager.STREAM_MUSIC)/(float)max;light=getWindow().getAttributes().screenBrightness;
      if(light<0)try{light=(float)Math.sqrt(android.provider.Settings.System.getInt(getContentResolver(),android.provider.Settings.System.SCREEN_BRIGHTNESS)/255f);}catch(Exception z){light=.6f;}else light=(float)Math.sqrt(light);
     }
     if(what==1&&Play.ready){
      // a small move is for seconds, a wide one for minutes; to the left is forward, as the bar runs
      int all=Play.length();float part=-dx/w,span=Math.max(60000,Math.min(all*.35f,900000));
      aim=(int)Math.max(0,Math.min(all,from+Math.signum(part)*Math.pow(Math.abs(part),1.35)*span));int by=(aim-from)/1000;
      dragging=true;for(Panel p:panels){p.bar.setProgress(all>0?(int)(aim*1000L/all):0);p.from.setText(time(aim/1000));}
      tip(by<0?AGAIN:PLAY,time(aim/1000)+"   "+(by<0?"−":"+")+time(Math.abs(by)),-1);Play.go(aim);
     }else if(what==2){
      float now=Math.max(0,Math.min(1,vol-dy/h*1.15f));int step=Math.round(now*max);if(step!=am.getStreamVolume(AudioManager.STREAM_MUSIC))try{am.setStreamVolume(AudioManager.STREAM_MUSIC,step,0);}catch(SecurityException ignored){}
      tip(VOL,Math.round(now*100)+"%",Math.round(now*100));
     }else if(what==3){
      // the eye feels the dark steps more, so the finger moves along a square
      float now=Math.max(.08f,Math.min(1,light-dy/h*1.15f));WindowManager.LayoutParams a=getWindow().getAttributes();a.screenBrightness=now*now;getWindow().setAttributes(a);tip(SUN,Math.round(now*100)+"%",Math.round(now*100));
     }
     return true;
    case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
     clock.removeCallbacks(held);
     if(fast){Play.speed(speedWas,false);tip.setVisibility(8);fast=false;return true;}
     if(what==1){dragging=false;Play.go(aim);if(full&&shown)show(true);sync();return true;}
     if(what!=0||e.getActionMasked()==MotionEvent.ACTION_CANCEL)return true;
     long now=e.getEventTime();float side=x/w;
     if(now-tap<300&&(side<.36f||side>.64f)){clock.removeCallbacks(one);tap=now-1;Play.step(side<.36f?10000:-10000);tip(side<.36f?PLAY:AGAIN,(side<.36f?"+10":"−10"),-1);}
     else{tap=now;clock.removeCallbacks(one);clock.postDelayed(one,side<.36f||side>.64f?300:0);}
     v.playSoundEffect(SoundEffectConstants.CLICK);return true;
   }
   return true;
  }
 }
}
