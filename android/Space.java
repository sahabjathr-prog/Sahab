package app.sahab.video;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** What the saved files take of the phone, and which of them may go. Sahab proposes; only the owner deletes. */
public class Space extends Archive{
 LinearLayout page;TextView go;
 public void onCreate(Bundle b){super.onCreate(b);look();foot=88;chosen=new LinkedHashSet<>();render();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 protected void onResume(){super.onResume();Work.visible=true;refresh();}
 protected void onPause(){super.onPause();Work.visible=false;hideSnack();}
 void render(){
  hideSnack();look();FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);stage.addView(new Sky());
  area=new FrameLayout(this);area.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  LinearLayout all=box(false);all.setPadding(dp(14),dp(8),dp(14),0);area.addView(all,-1,-1);all.addView(top("المساحة"),-1,-2);
  ScrollView roll=slim(new ScrollView(this));roll.setClipToPadding(false);roll.setPadding(0,0,0,dp(90));page=box(false);roll.addView(page);all.addView(roll,new LinearLayout.LayoutParams(-1,0,1));
  go=button("",true,()->{List<Film> l=picked();chosen.clear();remove(l);});go.setTextSize(18);go.setMinHeight(dp(60));FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);p.setMargins(dp(17),0,dp(17),dp(14));area.addView(go,p);
  films="";setContentView(stage);films();
 }
 /** Seen to its end, and not opened for a week. */
 static boolean old(Film f){return f.done&&System.currentTimeMillis()-f.opened>7*86400000L;}
 String about(Film f,boolean c){return (f.done?(f.sound()?"سمعته":"شاهدته")+(f.opened>0?" "+ago(f.opened):"")+"  ·  ":"")+Engine.mb(f.size);}
 void films(){
  if(page==null)return;List<Film> l=new ArrayList<>();for(Film f:all)if(!hidden.contains(f.uri.toString()))l.add(f);
  Set<String> there=new HashSet<>();for(Film f:l)there.add(f.uri.toString());chosen.retainAll(there);
  l.sort((x,y)->Long.compare(y.size,x.size));page.removeAllViews();cards.clear();
  long[] part=new long[3];List<Film> seen=new ArrayList<>(),big=new ArrayList<>();
  for(Film f:l){part[f.sound()?1:f.done?0:2]+=f.size;if(old(f))seen.add(f);}
  for(Film f:l)if(!old(f)&&big.size()<8)big.add(f);
  long sum=part[0]+part[1]+part[2],free=room();
  LinearLayout card=box(false);panel(card);card.setPadding(dp(14),dp(12),dp(14),dp(14));
  LinearLayout line=box(true);line.setBaselineAligned(true);TextView n=label(sum==0?"لا شيء":Engine.mb(sum),28,ink);n.setTypeface(bold);line.addView(n);line.addView(label("لسحاب من جوالك",15,secondary()));card.addView(line);
  if(free>=0)card.addView(label("بقي في الجوال "+Engine.mb(free),15,free<1L<<30?red():secondary()));
  int[] col={0xffff720d,0xffffb27a,0xff57a6ff};String[] name={"شاهدته","صوت","الباقي"};
  if(sum>0){
   View bar=new View(this){protected void onDraw(Canvas c){Paint p=new Paint(1);float x=getWidth(),w=x;Path r=new Path();r.addRoundRect(0,0,w,getHeight(),dp(6),dp(6),Path.Direction.CW);c.clipPath(r);for(int i=0;i<3;i++){float z=w*part[i]/sum;if(z<=0)continue;p.setColor(col[i]);c.drawRect(x-Math.max(dp(3),z)+dp(2),0,x,getHeight(),p);x-=z;}}};
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(12));p.setMargins(dp(6),dp(8),dp(6),dp(6));card.addView(bar,p);
   Main.Flow legend=new Main.Flow(this,dp(6));legend.setPadding(0,dp(2),0,0);for(int i=0;i<3;i++)if(part[i]>0){TextView t=label(name[i]+"  "+Engine.mb(part[i]),13,secondary());GradientDrawable d=new GradientDrawable();d.setColor(col[i]);d.setCornerRadius(dp(4));d.setSize(dp(10),dp(10));d.setBounds(0,0,dp(10),dp(10));t.setCompoundDrawables(null,null,d,null);t.setCompoundDrawablePadding(dp(6));legend.addView(t);}card.addView(legend);
  }
  add(page,card,0);
  int white=night?0xffe4eefa:Color.WHITE;
  if(!seen.isEmpty()){page.addView(label("أنهيته ولم تفتحه منذ أسبوع",15,white));for(Film f:seen)add(page,film(f,false),0);}
  if(!big.isEmpty()){page.addView(label(seen.isEmpty()?"أكبر الملفات":"أكبر ما بقي",15,white));for(Film f:big)add(page,film(f,false),0);}
  paint();
 }
 void flip(Film f){String k=f.uri.toString();if(!chosen.remove(k))chosen.add(k);paint();}
 void paint(){
  for(Runnable r:cards.values())r.run();if(go==null)return;List<Film> l=picked();long n=0;for(Film f:l)n+=f.size;
  go.setVisibility(l.isEmpty()?8:0);if(!l.isEmpty())sign(go,BIN,"احذف "+(l.size()==1?"ملفًا":l.size()==2?"ملفين":files(l.size()))+"  ·  "+Engine.mb(n));
 }
 void stop(){}
}
