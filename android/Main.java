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

public class Main extends Activity {
 /** The one corner of the app: cards, fields, windows and buttons. */
 static final int R=22;
 SharedPreferences prefs;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(R-4));return g;
 }
 Drawable touch(){return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x27ff7822),null,bg(Color.WHITE));}
 LinearLayout box(boolean row){
  LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);l.setGravity(Gravity.CENTER_VERTICAL);return l;
 }
 void add(LinearLayout l,View v,int weight){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(l.getOrientation()==0?(weight>0?0:-2):-1,-2,weight);
  p.setMargins(dp(3),dp(5),dp(3),dp(5));l.addView(v,p);
 }
 Typeface medium,bold;
 /** Sahab's own glass window, from the foot of the screen. Every question and list uses it. */
 class Sheet extends Dialog{
  final LinearLayout body=box(false);
  Sheet(String name){
   super(Main.this);requestWindowFeature(Window.FEATURE_NO_TITLE);
   LinearLayout card=box(false);card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
   GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,night?new int[]{0xf0344a69,0xf0203250}:new int[]{0xf4ffffff,0xf0e6f2fc});
   glass.setCornerRadius(dp(24));glass.setStroke(dp(1),night?0x66d9ebff:0xffffffff);card.setBackground(glass);
   card.setPadding(dp(14),dp(14),dp(14),dp(12));
   TextView head=label(name,19,orange);head.setTypeface(bold);card.addView(head,-1,-2);
   ScrollView roll=new ScrollView(Main.this);roll.addView(body);
   card.addView(roll,new LinearLayout.LayoutParams(-1,-2,1));
   setContentView(card);
   Window w=getWindow();WindowManager.LayoutParams a=w.getAttributes();
   w.setBackgroundDrawable(new InsetDrawable(new ColorDrawable(0),dp(12)));
   w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
   w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(night?.5f:.28f);
   if(Build.VERSION.SDK_INT>=31){w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);a=w.getAttributes();a.setBlurBehindRadius(dp(18));w.setAttributes(a);}
   w.setWindowAnimations(fx?android.R.style.Animation_InputMethod:0);
  }
  Sheet view(View v){body.addView(v,-1,-2);return this;}
  /** A line with its icon. */
  Sheet line(int icon,String name,int color,Runnable run){
   TextView t=label(name,17,color);t.setCompoundDrawables(null,null,symbol(icon,22,color),null);t.setCompoundDrawablePadding(dp(14));
   t.setMinHeight(dp(54));t.setPadding(dp(10),0,dp(10),0);t.setBackground(touch());t.setOnClickListener(v->{dismiss();run.run();});body.addView(t,-1,-2);return this;
  }
  /** yes may be null for a window that only closes. */
  Sheet buttons(String yes,Runnable run,String no){
   LinearLayout line=box(true);
   if(yes!=null)Main.this.add(line,button(yes,true,()->{dismiss();run.run();}),1);
   Main.this.add(line,button(no,false,this::dismiss),1);
   ((LinearLayout)((View)body.getParent()).getParent()).addView(line,-1,-2);return this;
  }
 }
 TextView label(String s,int size,int color){
  TextView t=new TextView(this);t.setTypeface(medium);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);t.setPadding(dp(6),dp(5),dp(6),dp(5));return t;
 }
 int ink,orange,accent=0xffff622c,page;
 boolean night,fx,moving;
 LinearLayout root,home,list,history,settings;
 Bar nav;
 View bigHead,smallHead;
 TextView section,hint;
 EditText input;
 ScrollView scroll;
 FrameLayout area;
 static final String[] tabs={"الرئيسية","الأرشيف","الإعدادات"};
 static final int[] tabIcons={0,2,3};
 static final String[] qualities={"best","1080","720","480","audio"};
 static String quality(SharedPreferences p){return qualities[Math.max(0,Math.min(4,p.getInt("quality",0)))];}
 static final int HOME=0,DOWN=1,BOX=2,TUNE=3,SUN=4,MOON=5,AUTO=6,BOLT=7,PLAY=8,SHARE=9,BIN=10,PEN=11,LINK=12,DOTS=13,CROSS=14,AGAIN=15,FLAG=16,OK=17,NOTE=18,PAGE=19;
 Drawable symbol(int id){return symbol(id,id<4?24:21,Color.WHITE);}
 Drawable symbol(int id,int dps,int color){
  int size=dp(dps);
  Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(b);c.scale(size/24f,size/24f);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.85f);
  p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
  Path path=new Path();
  switch(id){
   case 0:
    path.moveTo(3,10);path.quadTo(3,8.5f,4.5f,7.5f);path.lineTo(10,3.5f);
    path.quadTo(12,2,14,3.5f);path.lineTo(19.5f,7.5f);path.quadTo(21,8.5f,21,10);
    path.lineTo(21,17);path.quadTo(21,21,17,21);path.lineTo(7,21);path.quadTo(3,21,3,17);path.close();
    c.drawLine(9.5f,16.7f,14.5f,16.7f,p);break;
   case DOWN: // the sign of the app's icon
    path.moveTo(6,5.5f);path.lineTo(12,11.5f);path.lineTo(18,5.5f);path.moveTo(6,12.5f);path.lineTo(12,18.5f);path.lineTo(18,12.5f);break;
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
   case AUTO:
    c.drawCircle(12,12,8,p);p.setStyle(Paint.Style.FILL);c.drawArc(4,4,20,20,-90,180,true,p);break;
   case BOLT:
    path.moveTo(13.5f,2.5f);path.lineTo(6,13.2f);path.lineTo(11.2f,13.2f);path.lineTo(10,21.5f);path.lineTo(18,10.4f);path.lineTo(12.6f,10.4f);path.close();
    p.setStyle(Paint.Style.FILL_AND_STROKE);p.setStrokeWidth(1);break;
   case PLAY:
    path.moveTo(8.5f,5.5f);path.lineTo(8.5f,18.5f);path.lineTo(18.5f,12);path.close();p.setStyle(Paint.Style.FILL_AND_STROKE);break;
   case SHARE:
    c.drawCircle(18,5,2.6f,p);c.drawCircle(6,12,2.6f,p);c.drawCircle(18,19,2.6f,p);c.drawLine(8.3f,10.7f,15.7f,6.4f,p);c.drawLine(8.3f,13.3f,15.7f,17.6f,p);break;
   case BIN:
    c.drawLine(4,7,20,7,p);path.moveTo(9,7);path.lineTo(9,4);path.lineTo(15,4);path.lineTo(15,7);path.moveTo(6,7);path.lineTo(7,20.5f);path.lineTo(17,20.5f);path.lineTo(18,7);
    c.drawLine(10,11,10,16.5f,p);c.drawLine(14,11,14,16.5f,p);break;
   case PEN:
    path.moveTo(4,20);path.lineTo(5,16);path.lineTo(16,5);path.lineTo(19,8);path.lineTo(8,19);path.close();break;
   case LINK:
    c.rotate(45,12,12);c.drawRoundRect(7.5f,1,16.5f,10.5f,4,4,p);c.drawRoundRect(7.5f,13.5f,16.5f,23,4,4,p);c.drawLine(12,8,12,16,p);break;
   case DOTS:
    p.setStyle(Paint.Style.FILL);for(int i=5;i<20;i+=7)c.drawCircle(i,12,1.9f,p);break;
   case CROSS:
    c.drawLine(6.5f,6.5f,17.5f,17.5f,p);c.drawLine(17.5f,6.5f,6.5f,17.5f,p);break;
   case AGAIN:
    c.drawArc(4,4,20,20,-50,290,false,p);path.moveTo(17.8f,2.2f);path.lineTo(17.4f,6.2f);path.lineTo(21.4f,6.4f);break;
   case FLAG:
    c.drawLine(5,3,5,21,p);path.moveTo(5,4);path.lineTo(18.5f,4);path.lineTo(15.5f,8.7f);path.lineTo(18.5f,13.5f);path.lineTo(5,13.5f);break;
   case PAGE:
    path.moveTo(14,3);path.lineTo(6,3);path.lineTo(6,21);path.lineTo(18,21);path.lineTo(18,7);path.close();path.moveTo(14,3);path.lineTo(14,7);path.lineTo(18,7);
    c.drawLine(9,12,15,12,p);c.drawLine(9,16,15,16,p);break;
   case NOTE:
    path.moveTo(9,17.5f);path.lineTo(9,5);path.lineTo(19,3);path.lineTo(19,15.5f);c.drawOval(4,15,9,20,p);c.drawOval(14,13,19,18,p);break;
   case OK:
    path.moveTo(4.5f,12.5f);path.lineTo(9.5f,17.5f);path.lineTo(19.5f,6.5f);break;
  }
  c.drawPath(path,p);
  BitmapDrawable d=new BitmapDrawable(getResources(),b);d.setBounds(0,0,size,size);return d;
 }
 /** One, two or three of a sign in a row. */
 Drawable signs(int id,int n,int color){
  Drawable one=symbol(id,20,color);int h=dp(20),step=dp(9);
  Bitmap b=Bitmap.createBitmap(dp(20)+step*(n-1),h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
  for(int i=0;i<n;i++){c.save();c.translate(i*step,0);one.draw(c);c.restore();}
  BitmapDrawable d=new BitmapDrawable(getResources(),b);d.setBounds(0,0,b.getWidth(),h);return d;
 }
 ImageButton themeButton(){
  ImageButton v=new ImageButton(this);v.setImageDrawable(symbol(night?4:5));
  v.setColorFilter(night?0xffffae70:Color.WHITE);
  GradientDrawable disk=new GradientDrawable();disk.setShape(GradientDrawable.OVAL);
  disk.setColor(night?0x22ff964c:0x22082b51);disk.setStroke(dp(1),0x62ffffff);
  v.setBackground(new InsetDrawable(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x55ffffff),disk,null),dp(6)));
  v.setPadding(0,0,0,0);v.setScaleType(ImageView.ScaleType.CENTER);
  v.setContentDescription(night?"تفعيل الوضع النهاري":"تفعيل الوضع الداكن");
  v.setOnClickListener(view->{
   // Back to what the phone itself shows = "automatic" again.
   boolean phone=(getResources().getConfiguration().uiMode&48)==32;
   prefs.edit().putInt("mode",!night==phone?0:night?1:2).apply();render();
  });
  return v;
 }
 Bitmap[] clouds=new Bitmap[3];
 float drift;Sky sky;
 class Sky extends View{
  RectF dst=new RectF();
  final long epoch=SystemClock.uptimeMillis();
  long frame;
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
   long now=SystemClock.uptimeMillis();
   if(moving&&frame>0)drift+=Math.min(200,now-frame)/1000f;
   frame=now;float t=drift;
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
  d.setCornerRadius(dp(hot?R-4:R));d.setStroke(dp(1),hot?0x7affcc98:night?0x52d9ebff:0xbfffffff);return d;
 }
 int secondary(){return night?0xffc5d5e9:0xff415977;}
 int red(){return night?0xffff9a90:0xffb3261e;}
 int green(){return night?0xff7fe0a4:0xff0b6b3c;}
 void panel(View v){
  v.setBackground(metal(false));v.setElevation(dp(4));v.setOutlineSpotShadowColor(0x99214168);
 }
 /** Cells side by side with a lit one that glides: every choice among a few. */
 class Slide extends LinearLayout {
  final GradientDrawable marker=metal(true);
  float position;
  android.animation.ValueAnimator slide;
  Slide(int at){super(Main.this);position=at;setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);}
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
   View from=getChildAt(i),to=getChildAt(Math.min(getChildCount()-1,i+1));
   float f=position-i;
   int x=Math.round(from.getLeft()*(1-f)+to.getLeft()*f);
   marker.setBounds(x,from.getTop(),x+from.getWidth(),from.getBottom());
   marker.draw(c);super.dispatchDraw(c);
  }
  protected void onDetachedFromWindow(){if(slide!=null)slide.cancel();super.onDetachedFromWindow();}
 }
 /** A choice among a few, by one touch and without a window. Each item is a word or a sign; names are read aloud. */
 Slide seg(Object[] items,String[] names,int chosen,IntConsumer pick){
  Slide s=new Slide(chosen);s.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);panel(s);s.setElevation(dp(2));s.setPadding(dp(3),dp(3),dp(3),dp(3));
  Runnable[] paint={null};int[] now={chosen};
  for(int i=0;i<items.length;i++){
   int index=i;View cell;
   if(items[i] instanceof String){TextView t=label((String)items[i],16,ink);t.setGravity(Gravity.CENTER);t.setMaxLines(1);t.setPadding(dp(2),0,dp(2),0);t.setAutoSizeTextTypeUniformWithConfiguration(10,16,1,2);cell=t;}
   else{ImageView v=new ImageView(this);v.setImageDrawable((Drawable)items[i]);v.setScaleType(ImageView.ScaleType.CENTER);cell=v;}
   cell.setContentDescription(names[i]);cell.setMinimumHeight(dp(48));
   cell.setOnClickListener(v->{if(now[0]==index)return;now[0]=index;s.move(index);paint[0].run();pick.accept(index);});
   s.addView(cell,new LinearLayout.LayoutParams(0,dp(48),1));
  }
  paint[0]=()->{for(int i=0;i<s.getChildCount();i++){
   View v=s.getChildAt(i);boolean on=i==now[0];v.setSelected(on);
   if(v instanceof TextView){((TextView)v).setTextColor(on?Color.WHITE:ink);((TextView)v).setTypeface(on?bold:medium);}
   else ((ImageView)v).setColorFilter(on?Color.WHITE:ink);
  }};
  paint[0].run();return s;
 }
 Bitmap sheet,bolts;float[][] letters;
 final Random random=new Random();
 Mark mark,small;
 class Mark extends ImageView {
  // The lightning (tools/lightning.py) comes out of the folds of this very cloud, in one of three places.
  // It says something: a flash = a download was accepted, now and then = one is running, all the folds softly = it is saved.
  android.animation.ValueAnimator pulse;
  float power;int place;boolean all;
  final Paint light=new Paint(Paint.FILTER_BITMAP_FLAG);
  final Rect from=new Rect();final RectF to=new RectF();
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
   if(bolts==null)try(InputStream data=getAssets().open("bolts.png");BufferedReader way=new BufferedReader(new InputStreamReader(getAssets().open("letters.txt")))){
    letters=new float[2][];
    for(int k=0;k<2;k++){String[] t=way.readLine().split("[ ,]");letters[k]=new float[t.length];for(int i=0;i<t.length;i++)letters[k][i]=Float.parseFloat(t[i]);}
    bolts=BitmapFactory.decodeStream(data);
   }catch(IOException ignored){}
  }
  void spark(){flash(false);}
  void flash(boolean twice){
   if(progress<0&&fx)rolled=SystemClock.uptimeMillis();
   if(twice)play(760+random.nextInt(160),0,1,.35f,.12f,.05f,.85f,.4f,.15f,0);else play(560+random.nextInt(140),0,1,.5f,.7f,.3f,.1f,0);
  }
  void play(int ms,float... steps){
   if(!fx||bolts==null||!isShown()||(pulse!=null&&pulse.isRunning()))return;
   all=false;place=(place+1+random.nextInt(2))%3;
   coils.clear();for(int n=random.nextInt(5)==0?0:random.nextInt(3)==0?2:1;n>0;n--)coils.add(new Coil());
   run(ms,steps);
  }
  /** Saved: light passes softly through the whole cloud, once. */
  void calm(){
   saved=SystemClock.uptimeMillis();invalidate();
   if(!fx||bolts==null||!isShown())return;
   if(pulse!=null)pulse.cancel();
   all=true;coils.clear();run(1300,0,.35f,.6f,.7f,.6f,.35f,.12f,0);
  }
  private void run(int ms,float... steps){
   pulse=android.animation.ValueAnimator.ofFloat(steps);pulse.setDuration(ms);pulse.setInterpolator(new android.view.animation.LinearInterpolator());
   pulse.addUpdateListener(a->{power=(float)a.getAnimatedValue();life=a.getAnimatedFraction();invalidate();});pulse.start();
  }
  // Stray sparks that coil round a part of the word: before the letter, then lost behind it, then before it again.
  // Where, how long, how tight and which way are by chance, and the crackle is new with every frame.
  final List<Coil> coils=new ArrayList<>();float life;
  final Paint wire=new Paint(Paint.ANTI_ALIAS_FLAG);
  class Coil{
   final float[] way=letters[random.nextInt(2)];
   final int size=way.length/3,span=22+random.nextInt(20),start=4+random.nextInt(Math.max(1,size-span-8)),step=random.nextBoolean()?1:-1;
   final float turn=(float)(Math.PI*2*(2+random.nextInt(3))/span),phase=random.nextFloat()*6.28f,loose=1.16f+random.nextFloat()*.22f;
   final Path path=new Path(),stray=new Path();
   /** life 0..1: it runs along the letter, then goes out from its tail. */
   void draw(Canvas c,float life){
    path.rewind();stray.rewind();
    float head=span*Math.min(1,life*2.6f),tail=span*Math.max(0,life*1.7f-.7f);boolean down=false;
    for(float t=tail;t<=head;t+=.5f){
     float at=start+(step>0?t:span-t);int i=(int)at;if(i<1||i>=size-2)continue;float f=at-i;
     float x=mix(way,i,0,f),y=mix(way,i,1,f),r=mix(way,i,2,f);
     float dx=way[i*3+3]-way[i*3-3],dy=way[i*3+4]-way[i*3-2],d=(float)Math.hypot(dx,dy);if(d==0)continue;dx/=d;dy/=d;
     double angle=phase+t*turn;float side=(float)Math.sin(angle)*r*loose,ahead=(float)Math.cos(angle)*r*.45f;
     // behind the letter only what stands out beyond its edge is seen
     if(Math.cos(angle)<0&&Math.abs(side)<r*.97f){down=false;continue;}
     float shake=(random.nextFloat()-.5f)*r*.34f;side+=shake;ahead+=(random.nextFloat()-.5f)*r*.2f;
     float px=x-dy*side+dx*ahead,py=y+dx*side+dy*ahead;
     if(down)path.lineTo(px,py);else path.moveTo(px,py);down=true;
     if(Math.abs(side)>r*1.08f&&random.nextInt(7)==0){
      float out=Math.signum(side)*r*(.35f+random.nextFloat()*.6f),lean=(random.nextFloat()-.5f)*r;
      stray.moveTo(px,py);stray.lineTo(px-dy*out*.5f+dx*lean,py+dx*out*.5f+dy*lean);stray.lineTo(px-dy*out+dx*lean*.4f,py+dx*out+dy*lean*.4f);
     }
    }
    float a=Math.min(1,life*9)*Math.min(1,(1-life)*3.2f)*(.72f+.28f*random.nextFloat());
    line(c,path,a,1);line(c,stray,a*.75f,.6f);
   }
   float mix(float[] w,int i,int k,float f){return w[i*3+k]*(1-f)+w[i*3+3+k]*f;}
   void line(Canvas c,Path p,float a,float thin){
    int[] color=night?new int[]{0x3a8bff,0x35b4ff,0xf2fdff}:new int[]{0x2f6dff,0x1f62ff,0xffffff};float[] wide={21,10,4.2f},strong={.26f,.8f,1};
    for(int i=0;i<3;i++){wire.setColor(color[i]);wire.setAlpha((int)(255*a*strong[i]));wire.setStrokeWidth(wide[i]*thin);c.drawPath(p,wire);}
   }
  }
  final Runnable storm=new Runnable(){public void run(){
   if(!Work.visible||!busy())return;
   flash(random.nextInt(5)<2);postDelayed(this,2600+random.nextInt(3800));
  }};
  boolean storming;
  /** Lightning now and then, alone or two in a row, as long as something is coming down. */
  void storm(boolean on){
   if(on==storming)return;storming=on;removeCallbacks(storm);if(on)postDelayed(storm,1200);
  }
  public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f&&storming){removeCallbacks(storm);postDelayed(storm,1200);}}
  // The dot of the last letter, as in the app's icon: still when idle, falling while something comes down with its
  // way round it, and a tick for a moment when it is saved.
  int progress=-1;float ring;long saved,began,rolled=-9999;
  final Paint disc=new Paint(Paint.ANTI_ALIAS_FLAG);final Path sign=new Path(),hole=new Path();
  void now(int p){storm(p>=0);if(p!=progress){if(p<0||progress<0){ring=Math.max(0,p);began=SystemClock.uptimeMillis();}progress=p;invalidate();}}
  void dot(Canvas c,long now){
   final float r=60;boolean busy=progress>=0;float fresh=(now-saved)/2600f;boolean ok=!busy&&saved>0&&fresh<1;
   c.save();c.translate(384,604);
   // it feels the lightning, and calms down with it
   if(power>0&&!all&&fx){c.translate((random.nextFloat()-.5f)*power*r*.17f,(random.nextFloat()-.5f)*power*r*.13f);c.rotate((random.nextFloat()-.5f)*power*11);}
   disc.setStyle(Paint.Style.FILL);
   disc.setShader(new RadialGradient(0,0,r*1.5f,new int[]{0x99ff6a10,0x00ff6a10},new float[]{.6f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,r*1.5f,disc);
   disc.setShader(new RadialGradient(-r*.25f,-r*.45f,r*1.6f,new int[]{0xffffa02a,0xffff6a08,0xfff04a00},new float[]{0,.55f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,r,disc);disc.setShader(null);
   disc.setStyle(Paint.Style.STROKE);disc.setStrokeCap(Paint.Cap.ROUND);disc.setStrokeJoin(Paint.Join.ROUND);disc.setColor(Color.WHITE);
   if(busy){
    ring+=(progress-ring)*(fx?.12f:1);
    disc.setStrokeWidth(8);disc.setAlpha(80);c.drawCircle(0,0,r+5,disc);disc.setAlpha(255);c.drawArc(-r-5,-r-5,r+5,r+5,-90,Math.max(10,ring*3.6f),false,disc);
   }
   disc.setStrokeWidth(r*.2f);
   if(ok){
    float grow=fx?Math.min(1,fresh*7):1;sign.rewind();sign.moveTo(-r*.4f,r*.02f);sign.lineTo(-r*.4f+r*.3f*Math.min(1,grow*2),r*.02f+r*.3f*Math.min(1,grow*2));
    if(grow>.5f)sign.lineTo(-r*.1f+r*.54f*(grow*2-1),r*.32f-r*.62f*(grow*2-1));
    c.drawPath(sign,disc);
   }else{
    hole.rewind();hole.addCircle(0,0,r*.86f,Path.Direction.CW);c.clipPath(hole);
    // three falls, then the two arrows go once round the ball: over its foot, behind it, and back from its top
    long beat=busy&&fx?(now-began)%5050:-1;
    float round=beat>=3900?(beat-3900)/1150f:!busy&&now-rolled<1150?(now-rolled)/1150f:-1;
    float gap=r*.46f,fall=beat>=0&&round<0?beat%1300/1300f:0;
    if(round>=0){
     float at=round*round*(3-2*round)*6.2832f;
     for(int i=0;i<2;i++){
      sign.rewind();boolean down=false;
      for(int k=-8;k<=8;k++){
       float x=r*.4f*k/8,y=-r*.42f+i*gap+r*.37f*(1-Math.abs(k)/8f),in=(float)Math.sqrt(r*r*.86f-x*x);
       double angle=Math.asin(Math.max(-1,Math.min(1,y/in)))+at;
       if(Math.cos(angle)<0){down=false;continue;}
       y=in*(float)Math.sin(angle);if(down)sign.lineTo(x,y);else sign.moveTo(x,y);down=true;
      }
      c.drawPath(sign,disc);
     }
    }else for(int i=beat>=0?-2:0;i<2;i++){
     float y=-r*.42f+(i+fall*2)*gap,far=Math.abs(y+r*.42f-gap*.5f)/gap;
     disc.setAlpha(beat>=0?(int)(255*Math.max(0,Math.min(1,1.5f-far))):255);
     sign.rewind();sign.moveTo(-r*.4f,y);sign.lineTo(0,y+r*.37f);sign.lineTo(r*.4f,y);c.drawPath(sign,disc);
    }
    disc.setAlpha(255);
   }
   c.restore();
   if((busy||ok||now-rolled<1500)&&fx&&Work.visible&&isShown())postInvalidateDelayed(33);else if(ok)postInvalidateDelayed(2700);
  }
  protected void onDraw(Canvas c){
   super.onDraw(c);
   if(sheet!=null){c.save();c.concat(getImageMatrix());c.scale(getDrawable().getIntrinsicWidth()/1086f,getDrawable().getIntrinsicHeight()/724f);dot(c,SystemClock.uptimeMillis());c.restore();}
   if((power<=0&&coils.isEmpty())||life>=1||bolts==null)return;
   c.save();c.concat(getImageMatrix());to.set(0,0,getDrawable().getIntrinsicWidth(),getDrawable().getIntrinsicHeight());
   int w=bolts.getWidth()/3,h=bolts.getHeight()/2,y=night?0:h;light.setAlpha((int)(255*power));
   for(int i=0;i<3;i++)if(all||i==place){from.set(i*w,y,(i+1)*w,y+h);c.drawBitmap(bolts,from,to,light);}
   // too small to be seen in the little logo
   if(!coils.isEmpty()&&getHeight()>dp(60)){
    c.scale(to.width()/1086f,to.height()/724f);wire.setStyle(Paint.Style.STROKE);wire.setStrokeJoin(Paint.Join.ROUND);wire.setStrokeCap(Paint.Cap.ROUND);
    for(Coil k:coils)k.draw(c,life);
   }
   c.restore();
  }
  protected void onDetachedFromWindow(){removeCallbacks(storm);if(pulse!=null)pulse.cancel();super.onDetachedFromWindow();}
 }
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
  bigHead.setVisibility(n==0?0:8);smallHead.setVisibility(n==0?8:0);section.setText(tabs[n]);
  if(!go)return;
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
 LinearLayout group(String name){
  LinearLayout card=box(false);panel(card);card.setPadding(dp(10),dp(8),dp(10),dp(9));
  TextView heading=label(name,17,orange);heading.setTypeface(bold);card.addView(heading);
  add(settings,card,0);return card;
 }
 void tint(Switch t){
  t.setThumbTintList(android.content.res.ColorStateList.valueOf(t.isChecked()?accent:0xffbac3cf));
  t.setTrackTintList(android.content.res.ColorStateList.valueOf(t.isChecked()?0x88ff833d:0x60748596));
 }
 void motion(){
  boolean on=android.animation.ValueAnimator.areAnimatorsEnabled();
  fx=on&&prefs.getInt("fx",1)==1;moving=on&&prefs.getInt("motion",1)==1;
 }
 void rule(LinearLayout group){
  if(group.getChildCount()<2)return;
  View rule=new View(this);rule.setBackgroundColor(night?0x33ffffff:0x220f3551);group.addView(rule,-1,dp(1));
 }
 void toggle(LinearLayout group,String key,String name){toggle(group,key,name,1);}
 void toggle(LinearLayout group,String key,String name,int def){
  rule(group);
  LinearLayout row=box(true);row.setMinimumHeight(dp(54));row.setBackground(touch());
  row.addView(label(name,16,ink),new LinearLayout.LayoutParams(0,-2,1));
  Switch t=new Switch(this);t.setChecked(prefs.getInt(key,def)==1);t.setContentDescription(name);t.setMinimumHeight(dp(48));tint(t);
  t.setOnCheckedChangeListener((v,on)->{prefs.edit().putInt(key,on?1:0).apply();tint(t);motion();sky.invalidate();});
  row.setOnClickListener(v->t.toggle());row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(t);group.addView(row);
 }
 /** The name and what is chosen now, and the signs beside them. */
 void pick(LinearLayout group,String key,String name,Drawable[] signs,String[] names,int def,Runnable after){
  rule(group);
  LinearLayout row=box(true);row.setMinimumHeight(dp(66));LinearLayout words=box(false);
  TextView head=label(name,16,ink),value=label(names[prefs.getInt(key,def)],14,secondary());
  head.setPadding(dp(6),0,dp(6),0);value.setPadding(dp(6),0,dp(6),0);words.addView(head);words.addView(value);
  row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  row.addView(seg(signs,names,prefs.getInt(key,def),i->{prefs.edit().putInt(key,i).apply();value.setText(names[i]);after.run();}),new LinearLayout.LayoutParams(dp(174),-2));
  group.addView(row);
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
  TextView news=label("5.0   قوائم التشغيل: الكل أو ما تختاره. صور وملفات. وترجمة داخل الفيديو، وبرق في السحابة ما دام التحميل يعمل.\n\n4.6   تحميل الصوت وحده. شريط تقدّم للتحديث ويكمل في الخلفية، وتقدّم لتجهيز المحرك والحفظ\n\n4.5   يبدأ التحميل فور المشاركة، وعدة روابط معًا، ويكمل ما انقطع. أرشيف بالصور مع حذف وتراجع. محرك يتحدّث وحده.\n\n4.3   يكمل التحميل بعد الخروج من سحاب، وزر للإلغاء\n\n4.2   محرك تحميل أحدث\n\n4.1   التحديث من داخل التطبيق",15,ink);
  news.setVisibility(8);news.setLineSpacing(dp(3),1);
  TextView more=button("ما الجديد   ▾",false,null);
  more.setOnClickListener(v->{boolean on=news.getVisibility()!=0;news.setVisibility(on?0:8);more.setText(on?"ما الجديد   ▴":"ما الجديد   ▾");});
  add(card,more,0);card.addView(news);
 }
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 public void onBackPressed(){if(page!=0)select(0);else super.onBackPressed();}
 TextView button(String s,boolean primary,Runnable r){
  TextView t=label(s,16,primary?Color.WHITE:ink);t.setGravity(Gravity.CENTER);t.setTypeface(bold);t.setMaxLines(2);
  t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x40000000),metal(primary),null));
  if(primary){t.setShadowLayer(dp(2),0,dp(1),0x99542701);t.setOutlineSpotShadowColor(accent);t.setOutlineAmbientShadowColor(accent);}
  t.setElevation(dp(4));t.setMinHeight(dp(50));t.setPadding(dp(12),0,dp(12),0);
  t.setOnClickListener(v->{if(fx){v.setScaleX(.964f);v.setScaleY(.95f);v.animate().scaleX(1).scaleY(1).setDuration(180).start();}r.run();});return t;
 }
 /** A button with its sign before the word. */
 TextView button(int icon,String s,boolean primary,Runnable r){
  TextView t=button("",primary,r);Drawable d=symbol(icon,20,primary?Color.WHITE:ink);
  android.text.SpannableString text=new android.text.SpannableString("i  "+s);
  text.setSpan(new android.text.style.ImageSpan(d,android.text.style.ImageSpan.ALIGN_BOTTOM){
   public void draw(Canvas c,CharSequence q,int a,int b,float x,int top,int y,int bottom,Paint p){c.save();c.translate(x,(top+bottom-d.getBounds().height())/2f);d.draw(c);c.restore();}
  },0,1,0);
  t.setText(text);t.setContentDescription(s);return t;
 }
 ImageView corner(int icon,String name,Runnable r){
  ImageView v=new ImageView(this);v.setImageDrawable(symbol(icon,21,secondary()));v.setScaleType(ImageView.ScaleType.CENTER);v.setContentDescription(name);
  v.setBackground(touch());v.setOnClickListener(x->r.run());return v;
 }
 EditText field(String hint){
  EditText e=new EditText(this);e.setHint(hint);e.setSingleLine();e.setInputType(17);e.setTypeface(medium);e.setTextSize(16);e.setHintTextColor(secondary());e.setTextColor(ink);e.setBackground(null);e.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);e.setPadding(dp(4),0,dp(11),0);
  e.setCompoundDrawables(null,null,symbol(LINK,21,secondary()),null);e.setCompoundDrawablePadding(dp(7));
  return e;
 }
 // ---- a picture of a video, with its length
 static final ExecutorService loader=Executors.newSingleThreadExecutor();
 static final Map<String,Bitmap> pictures=new ConcurrentHashMap<>();
 class Thumb extends FrameLayout{
  final ImageView pic=new ImageView(Main.this);final TextView time=label("",12,Color.WHITE);
  Thumb(boolean play){
   super(Main.this);GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,night?new int[]{0xff4d678c,0xff243754}:new int[]{0xff8fbfe4,0xff4b86b8});g.setCornerRadius(dp(14));
   setBackground(g);setClipToOutline(true);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);addView(pic,-1,-1);
   if(play){ImageView k=new ImageView(Main.this);k.setImageDrawable(symbol(PLAY,17,Color.WHITE));k.setScaleType(ImageView.ScaleType.CENTER);GradientDrawable o=new GradientDrawable();o.setShape(GradientDrawable.OVAL);o.setColor(0x77000000);k.setBackground(o);addView(k,new LayoutParams(dp(32),dp(32),Gravity.CENTER));}
   time.setTextSize(1,12);time.setPadding(dp(5),0,dp(5),0);GradientDrawable d=bg(0xa8000000);d.setCornerRadius(dp(6));time.setBackground(d);time.setVisibility(8);
   LayoutParams p=new LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.LEFT);p.setMargins(dp(4),0,0,dp(4));addView(time,p);
  }
  void length(long sec){time.setVisibility(sec>0?0:8);time.setText(Main.time(sec));}
  void load(Uri uri){
   String key=uri.toString();Bitmap b=pictures.get(key);if(b!=null){pic.setImageBitmap(b);return;}
   loader.execute(()->{
    try{Bitmap x=getContentResolver().loadThumbnail(uri,new android.util.Size(dp(120),dp(120)),null);if(pictures.size()>150)pictures.clear();pictures.put(key,x);post(()->pic.setImageBitmap(x));}catch(Exception|OutOfMemoryError ignored){}
   });
  }
 }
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
    if(all==1)add(foot,button(DOWN,"احفظ الصورة",true,()->Work.take(Main.this,j,every(j))),1);
    else{
     boolean some=!left.isEmpty()&&left.size()<all;
     add(foot,button(DOWN,some?"الجديد  ·  "+left.size():"حمّل الكل",true,()->{ask();Work.take(Main.this,j,some?left:every(j));}),1);
     add(foot,button(OK,"اختر",false,()->choose(j)),1);
    }
   }else if(j.state==Work.DONE){
    add(foot,button(PLAY,j.video()||j.type.startsWith("audio")?"تشغيل":"فتح",true,()->open(j.uri,j.type,false)),1);
    add(foot,button(SHARE,"مشاركة",false,()->open(j.uri,j.type,true)),1);
   }
   if(foot.getChildCount()>0)card.addView(foot);
   // shared out of a list: this one comes at once, the rest by a touch
   String from=j.state==Work.FAIL||j.state==Work.ASK||j.item>0?null:Engine.list(j.url);
   if(from!=null){boolean there=false;for(Work.Job x:Work.jobs)there|=x.url.equals(from);if(!there)add(card,button(BOX,"القائمة كلها",false,()->start(from,j.q)),0);}
   show();return card;
  }
  void show(){
   name.setText(job.name());
   line.setText(job.state==Work.FAIL?job.why:job.state==Work.ASK?(pictures(job)?job.choice.length()==1?"لا فيديو هنا، وفيه صورة":"لا فيديو هنا، وفيه "+job.choice.length()+" صور":"قائمة  ·  "+(job.choice.length()==200?"أول ":"")+clips(job.choice.length())):job.state==Work.WAIT?(job.line.isEmpty()?"في الانتظار":job.line):job.state==Work.DONE?(job.type.startsWith("audio")?"✓ حُفظ الصوت في الأرشيف  ·  ":!job.subs.isEmpty()?"✓ حُفظ مع الترجمة  ·  ":"✓ حُفظ في الأرشيف  ·  ")+Engine.mb(job.size):job.line);
   if(bar!=null){bar.setProgress(job.percent,fx);percent.setText(job.percent>0?job.percent+"%":"");}
   if(job.pic!=null)pic.pic.setImageBitmap(job.pic);else if(job.uri!=null)pic.load(job.uri);
   pic.length(job.length);
  }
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
 Drawable tick(boolean on){
  int z=dp(24);Bitmap b=Bitmap.createBitmap(z,z,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(1);
  if(on){p.setColor(accent);c.drawRoundRect(dp(1),dp(1),z-dp(1),z-dp(1),dp(8),dp(8),p);Drawable k=symbol(OK,16,Color.WHITE);c.translate(dp(4),dp(4));k.draw(c);}
  else{p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(secondary());c.drawRoundRect(dp(2),dp(2),z-dp(2),z-dp(2),dp(7),dp(7),p);}
  BitmapDrawable d=new BitmapDrawable(getResources(),b);d.setBounds(0,0,z,z);return d;
 }
 static String time(long sec){return sec>=3600?String.format(Locale.ROOT,"%d:%02d:%02d",sec/3600,sec/60%60,sec%60):String.format(Locale.ROOT,"%d:%02d",sec/60,sec%60);}
 ProgressBar bar(){
  ProgressBar b=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);b.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  GradientDrawable rail=bg(night?0x55b6cbe4:0x30234263),fill=new GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT,new int[]{0xff57a6ff,0xffc6b6bb,0xffff7526});rail.setCornerRadius(dp(8));fill.setCornerRadius(dp(8));
  LayerDrawable d=new LayerDrawable(new Drawable[]{rail,new ScaleDrawable(fill,Gravity.RIGHT,1f,-1f)});
  d.setId(0,android.R.id.background);d.setId(1,android.R.id.progress);b.setProgressDrawable(d);return b;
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
   if(done>0){refresh();for(Work.Job j:order)if(j.state==Work.DONE&&!j.id.equals(lit)){if(lit!=null)for(Mark m:new Mark[]{mark,small})m.calm();lit=j.id;}}
   if(lit==null)lit="";
   rest();
  }else for(Card c:cards.values())c.show();
  int p=-1;for(Work.Job j:Work.jobs)if(j.state==Work.RUN&&!j.app())p=j.percent;
  mark.now(p);small.now(p);
  nav.progress(p);updates();
  if(Work.arrived&&Work.visible){Work.arrived=false;installUpdate();}
 }
 void report(Work.Job j){
  String text="الرابط: "+j.url+"\nالسبب: "+j.why+" ("+j.kind+")\nسحاب "+version+" · المحرك "+Engine.versionName(this)+" · أندرويد "+Build.VERSION.RELEASE+"\n";
  try{startActivity(new Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:support@jathr.studio?subject="+Uri.encode("سحاب: رابط لا يعمل")+"&body="+Uri.encode(text))));}
  catch(Exception e){snack("لا يوجد تطبيق بريد في الجوال.",null,null,null);}
 }
 // ---- a word at the foot of the page, with «تراجع» when something can be undone
 View snack;Runnable late;
 final Handler clock=new Handler(Looper.getMainLooper());
 void snack(String text,String act,Runnable run,Runnable then){
  hideSnack();
  LinearLayout l=box(true);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,night?new int[]{0xfa3a5272,0xfa253a5a}:new int[]{0xfcffffff,0xfaeaf4fc});g.setCornerRadius(dp(R));g.setStroke(dp(1),night?0x66d9ebff:0xffffffff);
  l.setBackground(g);l.setElevation(dp(8));l.setPadding(dp(12),dp(4),dp(6),dp(4));l.setMinimumHeight(dp(54));
  TextView t=label(text,15,ink);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);l.addView(t,new LinearLayout.LayoutParams(0,-2,1));
  if(act!=null){TextView a=label(act,16,orange);a.setTypeface(bold);a.setGravity(Gravity.CENTER);a.setMinHeight(dp(48));a.setMinWidth(dp(72));a.setBackground(touch());a.setOnClickListener(v->{late=null;hideSnack();run.run();});l.addView(a);}
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);p.setMargins(dp(18),0,dp(18),dp(84));area.addView(l,p);
  snack=l;late=then;l.announceForAccessibility(text);
  if(fx){l.setTranslationY(dp(40));l.setAlpha(0);l.animate().translationY(0).alpha(1).setDuration(200).start();}
  clock.postDelayed(gone,act!=null?5000:3000);
 }
 final Runnable gone=this::hideSnack;
 /** Whatever waited behind it is done now. */
 void hideSnack(){
  clock.removeCallbacks(gone);
  if(snack!=null&&snack.getParent()!=null)((ViewGroup)snack.getParent()).removeView(snack);
  snack=null;Runnable r=late;late=null;if(r!=null)r.run();
 }
 // ---- the archive
 static class Film{boolean sound(){return type!=null&&type.startsWith("audio");}boolean video(){return type.startsWith("video");}boolean page(){return !video()&&!sound()&&!type.startsWith("image");}Uri uri;String name,url,type;long time,size,length;int item;boolean file;}
 final Set<String> hidden=new HashSet<>();
 String films="";int turn;
 JSONArray archive(){try{return new JSONArray(prefs.getString("archive","[]"));}catch(Exception e){return new JSONArray();}}
 void refresh(){
  int me=++turn;
  new Thread(()->{
   List<Film> all=new ArrayList<>();JSONArray a=archive();
   for(int i=a.length()-1;i>=0;i--){
    JSONObject o=a.optJSONObject(i);if(o==null)continue;
    Film f=new Film();f.uri=Uri.parse(o.optString("uri"));f.name=o.optString("name");f.url=o.optString("url");f.item=o.optInt("item");f.file=o.optBoolean("file");f.time=o.optLong("time");f.size=o.optLong("size");f.length=o.optLong("length");
    try{f.type=getContentResolver().getType(f.uri);if(f.type==null)continue;}catch(Exception e){continue;}
    try(android.database.Cursor c=getContentResolver().query(f.uri,new String[]{"_size","duration","date_added"},null,null,null)){
     if(c!=null&&c.moveToFirst()){if(c.getLong(0)>0)f.size=c.getLong(0);if(c.getLong(1)>0)f.length=c.getLong(1)/1000;if(f.time==0)f.time=c.getLong(2)*1000;}
    }catch(Exception ignored){}
    all.add(f);
   }
   runOnUiThread(()->{if(me==turn&&!isDestroyed())films(all);});
  }).start();
 }
 static String count(int n){return n==1?"فيديو واحد":n==2?"فيديوهان":n<=10?n+" فيديوهات":n+" فيديو";}
 static String clips(int n){return n==1?"مقطع واحد":n==2?"مقطعان":n<=10?n+" مقاطع":n+" مقطعًا";}
 static final String[] months={"يناير","فبراير","مارس","أبريل","مايو","يونيو","يوليو","أغسطس","سبتمبر","أكتوبر","نوفمبر","ديسمبر"};
 static String when(long time){
  if(time<=0)return "";
  Calendar c=Calendar.getInstance(),n=Calendar.getInstance();c.setTimeInMillis(time);
  int h=c.get(Calendar.HOUR);String at=(h==0?12:h)+String.format(Locale.ROOT,":%02d ",c.get(Calendar.MINUTE))+(c.get(Calendar.AM_PM)==0?"ص":"م");
  if(c.get(Calendar.YEAR)==n.get(Calendar.YEAR)&&c.get(Calendar.DAY_OF_YEAR)==n.get(Calendar.DAY_OF_YEAR))return "اليوم "+at;
  n.add(Calendar.DAY_OF_YEAR,-1);
  if(c.get(Calendar.YEAR)==n.get(Calendar.YEAR)&&c.get(Calendar.DAY_OF_YEAR)==n.get(Calendar.DAY_OF_YEAR))return "أمس "+at;
  return c.get(Calendar.DAY_OF_MONTH)+" "+months[c.get(Calendar.MONTH)]+(c.get(Calendar.YEAR)==Calendar.getInstance().get(Calendar.YEAR)?"":" "+c.get(Calendar.YEAR));
 }
 void films(List<Film> all){
  StringBuilder b=new StringBuilder().append(when(System.currentTimeMillis()).length()>0?Calendar.getInstance().get(Calendar.DAY_OF_YEAR):0);int n=0;long size=0;boolean mixed=false;
  for(Film f:all)if(!hidden.contains(f.uri.toString())){n++;size+=f.size;mixed|=!f.video();b.append(f.uri).append(f.name);}
  if(b.toString().equals(films)&&history.getChildCount()>0)return;
  films=b.toString();history.removeAllViews();
  if(n==0){
   TextView t=label("ستظهر هنا ما تحمّله من فيديو وصوت وصور وملفات",15,ink);t.setGravity(Gravity.CENTER);t.setBackground(metal(false));t.setMinHeight(dp(92));add(history,t,0);return;
  }
  TextView sum=label((mixed?n==1?"ملف واحد":n==2?"ملفان":n<=10?n+" ملفات":n+" ملف":count(n))+(size>0?"  ·  "+Engine.mb(size):""),14,night?0xffe4eefa:Color.WHITE);history.addView(sum);
  for(Film f:all)if(!hidden.contains(f.uri.toString()))add(history,film(f),0);
 }
 View film(Film f){
  LinearLayout card=box(true);panel(card);card.setPadding(dp(2),dp(10),dp(10),dp(10));card.setMinimumHeight(dp(88));
  Thumb t=new Thumb(f.video());t.length(f.length);if(f.sound()||f.page()){t.pic.setImageDrawable(symbol(f.page()?PAGE:NOTE,30,Color.WHITE));t.pic.setScaleType(ImageView.ScaleType.CENTER);}else t.load(f.uri);card.addView(t,dp(104),dp(66));
  LinearLayout words=box(false);TextView name=label(f.name,16,ink);name.setTypeface(bold);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
  String d=when(f.time);TextView info=label(d+(d.isEmpty()||f.size==0?"":"  ·  ")+(f.size>0?Engine.mb(f.size):""),14,secondary());
  for(TextView x:new TextView[]{name,info}){x.setPadding(dp(2),dp(2),dp(11),dp(2));words.addView(x,-1,-2);}
  card.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  card.addView(corner(DOTS,"خيارات "+f.name,()->menu(f)),dp(48),dp(48));
  String act=f.video()||f.sound()?"تشغيل":"فتح";card.setContentDescription(act+" "+f.name);
  card.setOnClickListener(v->open(f.uri,f.type,false));card.setOnLongClickListener(v->{menu(f);return true;});
  return new Swipe(card,()->remove(f));
 }
 void menu(Film f){
  Sheet s=new Sheet(f.name).line(f.page()?PAGE:PLAY,f.video()||f.sound()?"تشغيل":"فتح",ink,()->open(f.uri,f.type,false)).line(SHARE,"مشاركة",ink,()->open(f.uri,f.type,true)).line(PEN,"تغيير الاسم",ink,()->rename(f));
  if(!f.url.isEmpty()&&f.item==0&&!f.file)s.line(AGAIN,"تحميله من جديد",ink,()->{start(f.url,f.sound()?"audio":quality(prefs).equals("audio")?"best":quality(prefs));select(0);});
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
 void open(Uri uri,String type,boolean share){
  try{startActivity(share?Work.send(uri,type):new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}
  catch(Exception e){snack("لا يوجد تطبيق يفتح هذا الملف.",null,null,null);}
 }
 // ---- the page
 public void onCreate(Bundle b){
  super.onCreate(b);
  medium=Typeface.createFromAsset(getAssets(),"Tajawal-Medium.ttf");
  bold=Typeface.createFromAsset(getAssets(),"Tajawal-Bold.ttf");
  prefs=getSharedPreferences("local",0);
  if(!prefs.contains("speed")&&prefs.contains("parts"))prefs.edit().putInt("speed",new int[]{0,0,1,2}[Math.max(0,Math.min(3,prefs.getInt("parts",2)))]).apply();
  if(prefs.contains("feed"))prefs.edit().remove("feed").apply();
  try{android.content.pm.PackageInfo self=getPackageManager().getPackageInfo(getPackageName(),0);version=self.versionName;code=self.getLongVersionCode();}catch(Exception e){throw new IllegalStateException(e);}
  if(prefs.getLong("ready",0)>0&&prefs.getLong("ready",0)<=code){prefs.edit().remove("ready").apply();Engine.wipe(Engine.ready(this).getParentFile());}
  Work.load(this);own=this::sync;Work.screen=own;
  render();if(b==null)receive(getIntent());
 }
 protected void onDestroy(){if(Work.screen==own)Work.screen=null;super.onDestroy();}
 protected void onPause(){super.onPause();Work.visible=false;hideSnack();}
 void hint(String s,boolean bad){hint.setText(s);hint.setTextColor(bad?(night?0xffffb08a:0xff8f2a08):secondary());hint.setTypeface(bad?bold:medium);if(bad)hint.announceForAccessibility(s);}
 boolean busy(){for(Work.Job j:Work.jobs)if(!j.app()&&(j.state==Work.RUN||j.state==Work.WAIT))return true;return false;}
 void rest(){hint(quality(prefs).equals("audio")?"سيُحفظ الصوت وحده دون الصورة":busy()?"يكمل التحميل ولو خرجت من سحاب":"أسرع طريقة: شارك الفيديو من أي تطبيق إلى سحاب",false);}
 void render(){
  String old=input==null?"":input.getText().toString();int seen=scroll==null?0:scroll.getScrollY();
  hideSnack();shape="";films="";
  int mode=prefs.getInt("mode",0);
  night=mode==2||(mode==0&&(getResources().getConfiguration().uiMode&48)==32);
  ink=night?0xfff5faff:0xff102038;orange=night?0xffff9056:0xffa4320e;motion();
  FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
  sky=new Sky();stage.addView(sky);LinearLayout shell=box(false);stage.addView(shell);
  shell.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  area=new FrameLayout(this);shell.addView(area,new LinearLayout.LayoutParams(-1,0,1));
  scroll=new ScrollView(this);area.addView(scroll,-1,-1);
  root=box(false);root.setPadding(dp(14),dp(14),dp(14),dp(90));scroll.addView(root);
  LinearLayout top=box(true);top.setPadding(dp(6),0,dp(6),dp(8));top.addView(new Space(this),dp(48),dp(48));
  mark=new Mark();top.addView(mark,new LinearLayout.LayoutParams(0,dp(116),1));top.addView(themeButton(),dp(48),dp(48));bigHead=top;add(root,top,0);
  LinearLayout head=box(true);head.setPadding(dp(4),0,dp(6),0);
  section=label("",24,Color.WHITE);section.setTypeface(bold);section.setShadowLayer(dp(3),0,dp(1),0x55102a48);head.addView(section);
  small=new Mark();small.setClickable(false);head.addView(small,dp(84),dp(42));head.addView(new Space(this),new LinearLayout.LayoutParams(0,1,1));head.addView(themeButton(),dp(48),dp(48));smallHead=head;add(root,head,0);

  home=box(false);add(root,home,0);
  LinearLayout line=box(true);panel(line);line.setPadding(dp(5),dp(4),dp(4),dp(4));
  input=field("رابط الفيديو");input.setText(old);line.addView(input,new LinearLayout.LayoutParams(0,dp(50),1));
  TextView paste=button("لصق",true,()->clip(true));paste.setMinHeight(dp(48));paste.setElevation(dp(2));paste.setMinWidth(dp(68));line.addView(paste);add(home,line,0);
  add(home,seg(new Object[]{"أفضل","1080","720","480",symbol(NOTE,23,Color.WHITE)},new String[]{"أفضل جودة","جودة 1080","جودة 720","جودة 480","صوت فقط"},prefs.getInt("quality",0),i->{prefs.edit().putInt("quality",i).apply();rest();}),0);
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
  LinearLayout up=group("تحديثات سحاب");
  toggle(up,"auto","فحص يومي عند فتح التطبيق");toggle(up,"wifi","تنزيل التحديث عبر Wi-Fi فقط");
  updateBox=box(false);updateShape="";up.addView(updateBox);
  about();

  nav=new Bar(page);FrameLayout.LayoutParams foot=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);foot.setMargins(dp(14),0,dp(14),dp(12));area.addView(nav,foot);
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
 protected void onResume(){super.onResume();Work.visible=true;Work.seen(this);readClip=!given;given=false;refresh();sync();Work.go(this);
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
