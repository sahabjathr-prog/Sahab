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

/** What every page of the app is made of: colours, glass, buttons, signs, the sky, the logo, the word at the foot. */
abstract class Look extends Activity {
 int ink,orange,accent=0xffff622c;
 boolean night,fx,moving;
 /** Where the word at the foot of the page appears, and how high it stands. */
 FrameLayout area;int foot=84;
 LinearLayout settings;
 /** The one corner of the app: cards, fields, windows and buttons. */
 static final int R=22;
 SharedPreferences prefs;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(R-4));return g;
 }
 Drawable touch(){return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x27ff7822),null,bg(Color.WHITE));}
 /** The one scroll bar of the app: thin, round, in its own colour. Every page that rolls passes here. */
 static final class Grip extends Drawable{
  final Paint p=new Paint(1);final int color;final float d;
  Grip(int color,float d){this.color=color;this.d=d;p.setColor(color);}
  public void draw(Canvas c){Rect r=getBounds();float x=r.left+5*d,w=4*d,e=r.height()<40*d?0:3*d;c.drawRoundRect(x,r.top+e,x+w,r.bottom-e,w/2,w/2,p);}
  public void setAlpha(int a){p.setAlpha(a*Color.alpha(color)/255);}public void setColorFilter(ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
 /** It stands at the end of the lines, in the empty edge beside the cards: the page is made as much wider as its parent keeps empty. */
 <T extends View> T slim(T v){
  v.setVerticalScrollbarThumbDrawable(new Grip((orange&0xffffff)|0xd0000000,getResources().getDisplayMetrics().density));v.setVerticalScrollbarTrackDrawable(null);
  v.setScrollBarSize(dp(10));v.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);v.setVerticalScrollbarPosition(View.SCROLLBAR_POSITION_LEFT);
  v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View x){
    x.removeOnAttachStateChangeListener(this);int side=((View)x.getParent()).getPaddingLeft();
    if(side==0||!(x.getLayoutParams() instanceof ViewGroup.MarginLayoutParams))return;
    ViewGroup.MarginLayoutParams m=(ViewGroup.MarginLayoutParams)x.getLayoutParams();m.leftMargin-=side;x.setLayoutParams(m);((ViewGroup)x.getParent()).setClipToPadding(false);x.setPadding(x.getPaddingLeft()+side,x.getPaddingTop(),x.getPaddingRight(),x.getPaddingBottom());
   }
   public void onViewDetachedFromWindow(View x){}
  });return v;
 }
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
   super(Look.this);requestWindowFeature(Window.FEATURE_NO_TITLE);
   LinearLayout card=box(false);card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
   GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,night?new int[]{0xf0344a69,0xf0203250}:new int[]{0xf4ffffff,0xf0e6f2fc});
   glass.setCornerRadius(dp(24));glass.setStroke(dp(1),night?0x66d9ebff:0xffffffff);card.setBackground(glass);
   card.setPadding(dp(14),dp(14),dp(14),dp(12));
   TextView head=label(name,19,orange);head.setTypeface(bold);card.addView(head,-1,-2);
   ScrollView roll=slim(new ScrollView(Look.this));roll.addView(body);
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
  Sheet buttons(String yes,Runnable run,String no){return buttons(yes,run,no,null);}
  Sheet buttons(String yes,Runnable run,String no,Runnable other){
   LinearLayout line=box(true);
   if(yes!=null)Look.this.add(line,button(yes,true,()->{dismiss();run.run();}),1);
   Look.this.add(line,button(no,false,()->{dismiss();if(other!=null)other.run();}),1);
   ((LinearLayout)((View)body.getParent()).getParent()).addView(line,-1,-2);return this;
  }
 }
 TextView label(String s,int size,int color){
  TextView t=new TextView(this);t.setTypeface(medium);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);t.setPadding(dp(6),dp(5),dp(6),dp(5));return t;
 }
 static final int HOME=0,DOWN=1,BOX=2,TUNE=3,SUN=4,MOON=5,AUTO=6,BOLT=7,PLAY=8,SHARE=9,BIN=10,PEN=11,LINK=12,DOTS=13,CROSS=14,AGAIN=15,FLAG=16,OK=17,NOTE=18,PAGE=19,VOL=20,PAUSE=21,BACK=22,CC=23,TEXT=24,FULL=25,LOCK=26,FIND=27,COPY=28,FLOAT=29,EAR=30,SIZE=31,CAST=32,LOOP=33,SHOT=34,NEAR=35,PHONE=36,GET=37,NEXT=38,ADD=39,SMALL=40,CUT=41,FAST=42,REW=43,GRID=44,BELL=45,PUT=46,CLOCK=47,WAVE=48;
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
   case CLOCK:
    c.drawCircle(12,12,8.7f,p);path.moveTo(12,7);path.lineTo(12,12.2f);path.lineTo(15.6f,14.2f);c.drawPath(path,p);break;
   case BELL:
    path.moveTo(6,16.5f);path.lineTo(6,10.5f);path.cubicTo(6,2.8f,18,2.8f,18,10.5f);path.lineTo(18,16.5f);path.lineTo(19.5f,18.5f);path.lineTo(4.5f,18.5f);path.close();path.moveTo(10,21.4f);path.quadTo(12,22.6f,14,21.4f);path.moveTo(12,4.6f);path.lineTo(12,2.8f);c.drawPath(path,p);break;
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
   case FLOAT:
    c.drawRoundRect(2.5f,4.5f,21.5f,19.5f,3,3,p);p.setStyle(Paint.Style.FILL);c.drawRoundRect(4.8f,11.2f,12.5f,17.2f,1.5f,1.5f,p);p.setStyle(Paint.Style.STROKE);break;
   case CAST:
    path.moveTo(3,8.5f);path.lineTo(3,7);path.quadTo(3,5,5,5);path.lineTo(19,5);path.quadTo(21,5,21,7);path.lineTo(21,17);path.quadTo(21,19,19,19);path.lineTo(14,19);c.drawArc(-6,10,12,28,-90,90,false,p);c.drawArc(-2,14,8,24,-90,90,false,p);c.drawCircle(3.4f,18.6f,.5f,p);break;
   case LOOP:
    path.moveTo(4,11);path.lineTo(4,9.5f);path.quadTo(4,6.5f,7,6.5f);path.lineTo(20,6.5f);path.moveTo(17,3.5f);path.lineTo(20,6.5f);path.lineTo(17,9.5f);path.moveTo(20,13);path.lineTo(20,14.5f);path.quadTo(20,17.5f,17,17.5f);path.lineTo(4,17.5f);path.moveTo(7,14.5f);path.lineTo(4,17.5f);path.lineTo(7,20.5f);break;
   case SMALL:path.moveTo(20,4);path.lineTo(14,10);path.moveTo(14,5.5f);path.lineTo(14,10);path.lineTo(18.5f,10);path.moveTo(4,20);path.lineTo(10,14);path.moveTo(10,18.5f);path.lineTo(10,14);path.lineTo(5.5f,14);break;
   // forward is to the left, as the bar of the time runs
   case FAST:case REW:p.setStyle(Paint.Style.FILL_AND_STROKE);for(int i=0;i<2;i++){float a=id==FAST?11+i*9:13-i*9,d=id==FAST?-7:7;path.moveTo(a,6.5f);path.lineTo(a+d,12);path.lineTo(a,17.5f);path.close();}break;
   case GRID:for(int i=0;i<4;i++){float a=4+i%2*9.5f,d=4+i/2*9.5f;c.drawRoundRect(a,d,a+6.5f,d+6.5f,2,2,p);}break;
   case CUT:c.drawCircle(6,6.5f,2.8f,p);c.drawCircle(6,17.5f,2.8f,p);path.moveTo(8.4f,8);path.lineTo(20,16.5f);path.moveTo(8.4f,16);path.lineTo(20,7.5f);break;
   case NEXT:path.moveTo(15,5);path.lineTo(8,12);path.lineTo(15,19);break;
   case ADD:path.moveTo(12,5);path.lineTo(12,19);path.moveTo(5,12);path.lineTo(19,12);break;
   case SHOT:
    path.moveTo(5,7);path.lineTo(8,7);path.lineTo(9.5f,4.8f);path.lineTo(14.5f,4.8f);path.lineTo(16,7);path.lineTo(19,7);path.quadTo(21.5f,7,21.5f,9.5f);path.lineTo(21.5f,17);path.quadTo(21.5f,19.5f,19,19.5f);path.lineTo(5,19.5f);path.quadTo(2.5f,19.5f,2.5f,17);path.lineTo(2.5f,9.5f);path.quadTo(2.5f,7,5,7);c.drawCircle(12,13,3.8f,p);break;
   case NEAR:
    for(int k=0;k<3;k++){float r=4.6f+k*4.6f;c.drawArc(12-r,19.5f-r,12+r,19.5f+r,-135,90,false,p);}c.drawCircle(12,19.2f,.7f,p);break;
   case PHONE:
    c.drawRoundRect(6.5f,2.5f,17.5f,21.5f,2.8f,2.8f,p);c.drawLine(11,18.5f,13,18.5f,p);break;
   case GET:
    path.moveTo(12,3.5f);path.lineTo(12,15);path.moveTo(7,10.5f);path.lineTo(12,15.5f);path.lineTo(17,10.5f);path.moveTo(4,20.5f);path.lineTo(20,20.5f);break;
   case PUT: // the other way round of GET
    path.moveTo(12,15.5f);path.lineTo(12,4);path.moveTo(7,8.5f);path.lineTo(12,3.5f);path.lineTo(17,8.5f);path.moveTo(4,20.5f);path.lineTo(20,20.5f);break;
   case EAR:
    path.moveTo(4,15);path.lineTo(4,12);c.drawArc(4,4,20,20,180,180,false,p);path.moveTo(20,12);path.lineTo(20,15);c.drawRoundRect(3.5f,14,8,20.5f,2,2,p);c.drawRoundRect(16,14,20.5f,20.5f,2,2,p);break;
   case SIZE:
    c.drawRoundRect(2.5f,5,21.5f,19,3,3,p);path.moveTo(9,9.5f);path.lineTo(6.3f,12);path.lineTo(9,14.5f);path.moveTo(15,9.5f);path.lineTo(17.7f,12);path.lineTo(15,14.5f);break;
   case VOL:
    path.moveTo(4,9.5f);path.lineTo(7.5f,9.5f);path.lineTo(12,5.5f);path.lineTo(12,18.5f);path.lineTo(7.5f,14.5f);path.lineTo(4,14.5f);path.close();c.drawArc(11.5f,8,17.5f,16,-55,110,false,p);c.drawArc(11,4.5f,21,19.5f,-50,100,false,p);break;
   case PAUSE:
    p.setStrokeWidth(3.6f);c.drawLine(8,6,8,18,p);c.drawLine(16,6,16,18,p);break;
   case BACK:
    path.moveTo(9,5);path.lineTo(16,12);path.lineTo(9,19);break;
   case CC:
    c.drawRoundRect(2.5f,5,21.5f,19,3.5f,3.5f,p);c.drawLine(13,12,18,12,p);c.drawLine(6,12,10,12,p);c.drawLine(15.5f,15.5f,18,15.5f,p);c.drawLine(6,15.5f,12.5f,15.5f,p);break;
   case WAVE:
    c.drawLine(4,10,4,14,p);c.drawLine(8,7,8,17,p);c.drawLine(12,4,12,20,p);c.drawLine(16,8,16,16,p);c.drawLine(20,10.5f,20,13.5f,p);break;
   case TEXT:
    c.drawLine(20,5,8,5,p);c.drawLine(20,9.7f,4,9.7f,p);c.drawLine(20,14.4f,8,14.4f,p);c.drawLine(20,19,13,19,p);break;
   case FULL:
    path.moveTo(4,9);path.lineTo(4,4);path.lineTo(9,4);path.moveTo(20,9);path.lineTo(20,4);path.lineTo(15,4);path.moveTo(4,15);path.lineTo(4,20);path.lineTo(9,20);path.moveTo(20,15);path.lineTo(20,20);path.lineTo(15,20);break;
   case LOCK:
    c.drawRoundRect(5,11,19,21,2.5f,2.5f,p);path.moveTo(8,11);path.lineTo(8,8);path.quadTo(8,3.8f,12,3.8f);path.quadTo(16,3.8f,16,8);path.lineTo(16,11);break;
   case FIND:
    c.drawCircle(10.5f,10.5f,6.3f,p);c.drawLine(15.3f,15.3f,20.5f,20.5f,p);break;
   case COPY:
    c.drawRoundRect(8,8,20,21,2.5f,2.5f,p);path.moveTo(16,8);path.lineTo(16,5);path.quadTo(16,3,14,3);path.lineTo(6,3);path.quadTo(4,3,4,5);path.lineTo(4,14);path.quadTo(4,16,6,16);path.lineTo(8,16);break;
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
  Sky(){super(Look.this);p.setFilterBitmap(true);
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
  Slide(int at){super(Look.this);position=at;setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);}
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
 Mark mark;
 class Mark extends ImageView {
  // The lightning (tools/lightning.py) comes out of the folds of this very cloud, in one of three places.
  // It says something: a flash = a download was accepted, now and then = one is running, all the folds softly = it is saved.
  android.animation.ValueAnimator pulse;
  float power;int place;boolean all;
  final Paint light=new Paint(Paint.FILTER_BITMAP_FLAG);
  final Rect from=new Rect();final RectF to=new RectF();
  Mark(){
   super(Look.this);setContentDescription("سحاب");setScaleType(ScaleType.FIT_CENTER);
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
   if(!coils.isEmpty()&&getHeight()*getScaleY()>dp(60)){
    c.scale(to.width()/1086f,to.height()/724f);wire.setStyle(Paint.Style.STROKE);wire.setStrokeJoin(Paint.Join.ROUND);wire.setStrokeCap(Paint.Cap.ROUND);
    for(Coil k:coils)k.draw(c,life);
   }
   c.restore();
  }
  protected void onDetachedFromWindow(){removeCallbacks(storm);if(pulse!=null)pulse.cancel();super.onDetachedFromWindow();}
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
  t.setOnCheckedChangeListener((v,on)->{prefs.edit().putInt(key,on?1:0).apply();tint(t);motion();sky.invalidate();if(key.equals("tell"))Fresh.plan(this);});
  row.setOnClickListener(v->t.toggle());row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(t);group.addView(row);
 }
 /** The name and what is chosen now, and the signs beside them. */
 void pick(LinearLayout group,String key,String name,Object[] signs,String[] names,int def,Runnable after){
  rule(group);
  LinearLayout row=box(true);row.setMinimumHeight(dp(66));LinearLayout words=box(false);
  TextView head=label(name,16,ink),value=label(names[prefs.getInt(key,def)],14,secondary());
  head.setPadding(dp(6),0,dp(6),0);value.setPadding(dp(6),0,dp(6),0);words.addView(head);words.addView(value);
  row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  row.addView(seg(signs,names,prefs.getInt(key,def),i->{prefs.edit().putInt(key,i).apply();value.setText(names[i]);after.run();}),new LinearLayout.LayoutParams(dp(174),-2));
  group.addView(row);
 }
 TextView button(String s,boolean primary,Runnable r){
  TextView t=label(s,16,primary?Color.WHITE:ink);t.setGravity(Gravity.CENTER);t.setTypeface(bold);t.setMaxLines(2);
  t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x40000000),metal(primary),null));
  if(primary){t.setShadowLayer(dp(2),0,dp(1),0x99542701);t.setOutlineSpotShadowColor(accent);t.setOutlineAmbientShadowColor(accent);}
  t.setElevation(dp(4));t.setMinHeight(dp(50));t.setPadding(dp(12),0,dp(12),0);
  t.setOnClickListener(v->{if(fx){v.setScaleX(.964f);v.setScaleY(.95f);v.animate().scaleX(1).scaleY(1).setDuration(180).start();}r.run();});return t;
 }
 /** A button with its sign before the word. */
 TextView button(int icon,String s,boolean primary,Runnable r){
  TextView t=button("",primary,r);sign(t,icon,s);return t;
 }
 /** Another word on such a button. */
 void sign(TextView t,int icon,String s){
  Drawable d=symbol(icon,20,t.getCurrentTextColor());
  android.text.SpannableString text=new android.text.SpannableString("i  "+s);
  text.setSpan(new android.text.style.ImageSpan(d,android.text.style.ImageSpan.ALIGN_BOTTOM){
   public void draw(Canvas c,CharSequence q,int a,int b,float x,int top,int y,int bottom,Paint p){c.save();c.translate(x,(top+bottom-d.getBounds().height())/2f);d.draw(c);c.restore();}
  },0,1,0);
  t.setText(text);t.setContentDescription(s);
 }
 ImageView corner(int icon,String name,Runnable r){
  ImageView v=new ImageView(this);v.setImageDrawable(symbol(icon,21,secondary()));v.setScaleType(ImageView.ScaleType.CENTER);v.setContentDescription(name);
  v.setBackground(touch());v.setOnClickListener(x->r.run());named(v);return v;
 }
 /** A button whose sign is clear by itself: no word on it, the name for a long press and for who listens to the screen. */
 ImageView tap(int icon,String name,boolean primary,Runnable r){
  ImageView v=corner(icon,name,r);v.setImageDrawable(symbol(icon,22,primary?Color.WHITE:ink));v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x40000000),metal(primary),null));v.setElevation(dp(4));
  if(primary){v.setOutlineSpotShadowColor(accent);v.setOutlineAmbientShadowColor(accent);}return v;
 }
 /** Held, a sign says its name for as long as the finger stays; it does not do its work then. */
 void named(View v){
  PopupWindow[] w={null};Runnable off=()->{if(w[0]!=null){w[0].dismiss();w[0]=null;}};
  v.setOnLongClickListener(x->{
   CharSequence n=v.getContentDescription();if(n==null||n.length()==0||!v.isAttachedToWindow())return false;off.run();v.removeCallbacks(off);
   TextView t=label(n.toString(),15,night?Color.WHITE:0xff132a46);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setPadding(dp(15),dp(9),dp(15),dp(9));GradientDrawable g=bg(night?0xf72a3f63:0xf7ffffff);g.setCornerRadius(dp(16));g.setStroke(dp(1),night?0x66d9ebff:0x33234263);t.setBackground(g);t.setElevation(dp(6));
   FrameLayout f=new FrameLayout(this);f.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);f.setPadding(dp(8),dp(6),dp(8),dp(8));f.setClipToPadding(false);f.addView(t,-2,-2);View all=v.getRootView();
   f.measure(View.MeasureSpec.makeMeasureSpec(Math.min(dp(300),all.getWidth()),View.MeasureSpec.AT_MOST),0);int[] at=new int[2];v.getLocationInWindow(at);int wide=f.getMeasuredWidth(),high=f.getMeasuredHeight();
   int left=Math.max(0,Math.min(all.getWidth()-wide,at[0]+(v.getWidth()-wide)/2)),y=at[1]-high;if(y<dp(24))y=at[1]+v.getHeight(); // over it, where the finger does not hide it
   w[0]=new PopupWindow(f,wide,high);w[0].setTouchable(false);w[0].setAnimationStyle(android.R.style.Animation_Toast);w[0].setClippingEnabled(false);
   try{w[0].showAtLocation(v,Gravity.NO_GRAVITY,left,y);}catch(WindowManager.BadTokenException e){w[0]=null;return false;}
   prefs.edit().putBoolean("named",true).apply();v.postDelayed(off,5000);return true;
  });
  v.setOnTouchListener((x,e)->{int a=e.getActionMasked();if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL)off.run();return false;});
  v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View x){}public void onViewDetachedFromWindow(View x){off.run();}});
 }
 EditText field(String hint){
  EditText e=new EditText(this);e.setHint(hint);e.setSingleLine();e.setInputType(17);e.setTypeface(medium);e.setTextSize(16);e.setHintTextColor(secondary());e.setTextColor(ink);e.setBackground(null);e.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);e.setPadding(dp(4),0,dp(11),0);
  e.setCompoundDrawables(null,null,symbol(LINK,21,secondary()),null);e.setCompoundDrawablePadding(dp(7));
  return e;
 }
 // ---- a picture of a video, with its length
 static final ExecutorService loader=Executors.newSingleThreadExecutor(),nets=Executors.newFixedThreadPool(3);
 static final Map<String,Bitmap> pictures=new ConcurrentHashMap<>();
 class Thumb extends FrameLayout{
  final ImageView pic=new ImageView(Look.this);final TextView time=label("",12,Color.WHITE);
  Thumb(boolean play){
   super(Look.this);GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,night?new int[]{0xff4d678c,0xff243754}:new int[]{0xff8fbfe4,0xff4b86b8});g.setCornerRadius(dp(14));
   setBackground(g);setClipToOutline(true);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);addView(pic,-1,-1);
   if(play){ImageView k=new ImageView(Look.this);k.setImageDrawable(symbol(PLAY,17,Color.WHITE));k.setScaleType(ImageView.ScaleType.CENTER);GradientDrawable o=new GradientDrawable();o.setShape(GradientDrawable.OVAL);o.setColor(0x77000000);k.setBackground(o);addView(k,new LayoutParams(dp(32),dp(32),Gravity.CENTER));}
   time.setTextSize(1,12);time.setPadding(dp(5),0,dp(5),0);GradientDrawable d=bg(0xa8000000);d.setCornerRadius(dp(6));time.setBackground(d);time.setVisibility(8);
   LayoutParams p=new LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.LEFT);p.setMargins(dp(4),0,0,dp(4));addView(time,p);
  }
  /** How much of it was watched, as a line at its foot. */
  void seen(float part){
   addView(new View(Look.this){protected void onDraw(Canvas c){Paint p=new Paint();p.setColor(0x66000000);c.drawRect(0,0,getWidth(),getHeight(),p);p.setColor(accent);c.drawRect(getWidth()*(1-part),0,getWidth(),getHeight(),p);}},new LayoutParams(-1,dp(4),Gravity.BOTTOM));
   ((LayoutParams)time.getLayoutParams()).bottomMargin=dp(8);
  }
  void length(long sec){time.setVisibility(sec>0?0:8);time.setText(Main.time(sec));}
  /** A small picture from the net, for one of a list. */
  void web(String url){
   if(!url.startsWith("https://"))return;Bitmap b=pictures.get(url);if(b!=null){pic.setScaleType(ImageView.ScaleType.CENTER_CROP);pic.setImageBitmap(b);return;}
   nets.execute(()->{if(isDestroyed())return;Bitmap x=Engine.small(url);if(x==null)return;if(pictures.size()>250)pictures.clear();pictures.put(url,x);post(()->{pic.setScaleType(ImageView.ScaleType.CENTER_CROP);pic.setImageBitmap(x);});});
  }
  void load(Uri uri){
   String key=uri.toString();Bitmap b=pictures.get(key);if(b!=null){pic.setImageBitmap(b);return;}
   loader.execute(()->{
    try{Bitmap x=getContentResolver().loadThumbnail(uri,new android.util.Size(dp(120),dp(120)),null);if(pictures.size()>250)pictures.clear();pictures.put(key,x);post(()->pic.setImageBitmap(x));}catch(Exception|OutOfMemoryError ignored){}
   });
  }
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
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);p.setMargins(dp(18),0,dp(18),dp(foot));area.addView(l,p);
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
 boolean busy(){for(Work.Job j:Work.jobs)if(!j.app()&&(j.state==Work.RUN||Work.ready(j)))return true;return false;}
 /** Two large buttons side by side: a sign, a word, and what it means; the first is the lit one. */
 LinearLayout pair(int[] icon,String[] word,String[] more,int high,java.util.function.IntConsumer run){
  LinearLayout l=box(true);
  for(int k=0;k<2;k++){int n=k;boolean hot=k==0;LinearLayout b=box(false);b.setGravity(Gravity.CENTER);b.setBackground(metal(hot));b.setPadding(dp(4),dp(14),dp(4),dp(14));b.setMinimumHeight(dp(high));int col=hot?Color.WHITE:ink;
   ImageView i=new ImageView(this);i.setImageDrawable(symbol(icon[k],34,col));b.addView(i,dp(40),dp(40));TextView t=label(word[k],17,col);t.setTypeface(bold);t.setGravity(Gravity.CENTER);b.addView(t,-2,-2);TextView d=label(more[k],13,hot?0xffffffff:secondary());d.setGravity(Gravity.CENTER);d.setPadding(0,0,0,0);b.addView(d,-1,-2);
   b.setContentDescription(word[k]+"، "+more[k]);b.setOnClickListener(v->run.accept(n));add(l,b,1);b.getLayoutParams().height=-1;}
  return l;
 }
 /** Not now: which moment is it to begin at? */
 Sheet later(java.util.function.Consumer<String> take){
  Sheet s=new Sheet("متى يُحمّل؟");s.view(pair(new int[]{NEAR,MOON},new String[]{"عند الواي فاي","الليلة"},new String[]{"حين يتصل جوالك","الساعة 2:00 ليلًا"},128,k->{s.dismiss();take.accept(k==0?"wifi":"night");}));
  TextView t=label("يبدأ وحده ولو أغلقت سحاب، وقد يؤخره الجوال قليلًا.",14,secondary());t.setGravity(Gravity.CENTER);return s.view(t);
 }
 static String later(String when){return when.equals("wifi")?"يبدأ عند الواي فاي":"يبدأ الساعة 2:00 ليلًا";}
 /** A link of Telegram that no one outside it can open: said at once, with what to do. Null for every other link. */
 Sheet gram(String link){
  String k=Engine.gram(link);if(k==null||k.equals("tg"))return null;
  Sheet s=new Sheet(k.equals("tgc")?"قناة خاصة في تليجرام":"رابط قناة في تليجرام");TextView t=label(Engine.why(k).replaceFirst("^قناة خاصة أو رابط دعوة، لا يراه","لا يراها"),16,ink);t.setLineSpacing(0,1.25f);t.setPadding(dp(6),dp(6),dp(6),dp(14));
  return s.view(t).buttons("افتح تليجرام",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(RuntimeException e){}},"حسنًا");
 }
 /** This link was saved before, and the file is still here. */
 Sheet here(org.json.JSONObject o,Runnable again){
  String name=o.optString("name"),type=o.optString("type");Uri uri=Uri.parse(o.optString("uri"));
  Sheet s=new Sheet("هذا في أرشيفك");LinearLayout top=box(true),w=box(false);boolean plays=type.startsWith("video")||type.startsWith("audio");Thumb pic=new Thumb(plays);if(plays){pic.load(uri);pic.length(o.optLong("length"));}else{pic.pic.setImageDrawable(symbol(TEXT,26,Color.WHITE));pic.pic.setScaleType(ImageView.ScaleType.CENTER);}top.addView(pic,dp(88),dp(58));
  TextView a=label(name,16,ink),b=label(when(o.optLong("time"))+"  ·  "+Engine.mb(o.optLong("size")),14,secondary());a.setTypeface(bold);a.setMaxLines(2);a.setEllipsize(android.text.TextUtils.TruncateAt.END);
  for(TextView t:new TextView[]{a,b}){t.setPadding(dp(11),dp(2),dp(11),dp(2));w.addView(t,-1,-2);}w.setGravity(Gravity.CENTER_VERTICAL);w.setMinimumHeight(dp(72));top.addView(w,new LinearLayout.LayoutParams(0,-2,1));
  return s.view(top).buttons("افتحه",()->{try{startActivity(Archive.show(this,uri,name,type,o.optString("url"),0,o.optLong("length")));}catch(RuntimeException e){}},"حمّله من جديد",again);
 }
 /** The head of a page that is opened over another one. */
 LinearLayout top(String name){
  LinearLayout l=box(true);ImageView back=corner(BACK,"رجوع",this::onBackPressed);back.setImageDrawable(symbol(BACK,24,Color.WHITE));l.addView(back,dp(48),dp(48));
  TextView t=label(name,18,Color.WHITE);t.setTypeface(bold);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setShadowLayer(dp(3),0,dp(1),0x55102a48);l.addView(t,new LinearLayout.LayoutParams(0,-2,1));return l;
 }
 void mail(String about,String text){
  String own="";try{own=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException e){}
  text+="\nسحاب "+own+" · المحرك "+Engine.versionName(this)+" · أندرويد "+Build.VERSION.RELEASE+"\n";
  try{startActivity(new Intent(Intent.ACTION_SENDTO,android.net.Uri.parse("mailto:support@jathr.studio?subject="+android.net.Uri.encode(about)+"&body="+android.net.Uri.encode(text))));}
  catch(Exception e){snack("لا يوجد تطبيق بريد في الجوال.",null,null,null);}
 }
 abstract void render();
 /** Reads what the user chose for the look; called before a page is built. */
 void look(){
  if(medium==null){medium=Typeface.createFromAsset(getAssets(),"Tajawal-Medium.ttf");bold=Typeface.createFromAsset(getAssets(),"Tajawal-Bold.ttf");prefs=getSharedPreferences("local",0);}
  int mode=prefs.getInt("mode",0);
  night=mode==2||(mode==0&&(getResources().getConfiguration().uiMode&48)==32);
  ink=night?0xfff5faff:0xff102038;orange=night?0xffff9056:0xffa4320e;motion();
 }
}
