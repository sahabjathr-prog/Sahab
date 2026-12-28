package app.sahab.video;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

/** «متابعاتي»: what is followed, and what is new there. */
public class Mine extends Look{
 LinearLayout body;ScrollView roll;TextView go;Follow.One one;final Set<String> on=new HashSet<>();String drawn="";
 public void onCreate(Bundle b){super.onCreate(b);look();foot=88;Work.load(this);Follow.ear=this::sync;if(b!=null&&b.getString("one")!=null){one=Follow.of(this,b.getString("one"));ArrayList<String> l=b.getStringArrayList("on");if(l!=null)on.addAll(l);}render();}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(one!=null){b.putString("one",one.url);b.putStringArrayList("on",new ArrayList<>(on));}}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 final Runnable mine=this::sync;
 protected void onResume(){super.onResume();Follow.ear=mine;Work.visible=true;sync();}
 protected void onPause(){super.onPause();Work.visible=false;hideSnack();}
 protected void onDestroy(){if(Follow.ear==mine)Follow.ear=null;super.onDestroy();}
 public void onBackPressed(){if(one==null){super.onBackPressed();return;}Follow.seen(this,one);one=null;render();}
 void render(){
  hideSnack();look();drawn="";FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);stage.addView(new Sky());
  area=new FrameLayout(this);area.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  LinearLayout all=box(false);all.setPadding(dp(14),dp(8),dp(14),0);area.addView(all,-1,-1);all.addView(top(one==null?"متابعاتي":one.title),-1,-2);
  roll=slim(new ScrollView(this));roll.setClipToPadding(false);roll.setPadding(0,0,0,dp(90));body=box(false);roll.addView(body);all.addView(roll,new LinearLayout.LayoutParams(-1,0,1));
  go=button("",one!=null,this::act);go.setTextSize(18);go.setMinHeight(dp(60));FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);p.setMargins(dp(17),0,dp(17),dp(14));area.addView(go,p);
  setContentView(stage);sync();
 }
 void act(){
  if(one==null){if(!Engine.online(this)){snack("لا يوجد اتصال بالإنترنت.",null,null,null);return;}Follow.look(this,true);return;}
  List<JSONObject> l=new ArrayList<>();for(JSONObject o:one.items)if(on.contains(Follow.key(o)))l.add(o);if(l.isEmpty())return;
  Work.take(this,Follow.list(this,one),l);Follow.seen(this,one);
  startActivity(new Intent(this,Main.class).setAction("page0").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));finish();
 }
 void sync(){
  if(body==null||isDestroyed())return;StringBuilder b=new StringBuilder().append(Follow.busy);
  if(one==null)for(Follow.One f:Follow.all(this))b.append(f.url).append(f.news()).append(f.looked).append(f.auto);else b.append(one.good).append(one.news());
  if(b.toString().equals(drawn)){return;}drawn=b.toString();int y=roll.getScrollY();body.removeAllViews();if(one==null)every();else inside();roll.post(()->roll.scrollTo(0,y));
 }
 static final int[] COLORS={0xff8a5a2f,0xff2f6b57,0xff3b5b9a,0xff8c3b52,0xff5b4a8f,0xff2f6f86};
 /** The first letter of its name on a colour of its own. */
 TextView face(Follow.One f){
  String s=f.title.replaceFirst("^[^\\p{L}\\p{N}]+","");TextView t=label(s.isEmpty()?"•":s.substring(0,Character.charCount(s.codePointAt(0))),24,Color.WHITE);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setPadding(0,0,0,0);t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  GradientDrawable g=bg(COLORS[Math.floorMod(f.url.hashCode(),COLORS.length)]);g.setCornerRadius(dp(18));t.setBackground(g);return t;
 }
 static String state(Follow.One f){
  if(f.news()>0)return Follow.fresh(f.news());if(f.good==0)return Follow.busy?"يفحصها الآن…":"لم تُفحص بعد";
  if(f.looked-f.good>3*86400000L)return "لم ينجح الفحص منذ "+Archive.ago(f.good);return f.found==0?"لا جديد بعد":"آخر جديد "+Archive.ago(f.found);
 }
 void every(){
  List<Follow.One> l=Follow.all(this);
  for(Follow.One f:l){
   LinearLayout card=box(true);panel(card);card.setPadding(dp(10),dp(10),dp(12),dp(10));card.setMinimumHeight(dp(76));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(52),dp(52));card.addView(face(f),p);
   LinearLayout w=box(false);TextView n=label(f.title,16,ink),s=label(state(f)+(f.auto?"  ·  يُحفظ وحده":""),14,secondary());n.setTypeface(bold);n.setMaxLines(2);n.setEllipsize(android.text.TextUtils.TruncateAt.END);for(TextView t:new TextView[]{n,s}){t.setPadding(dp(4),dp(1),dp(11),dp(1));w.addView(t,-1,-2);}card.addView(w,new LinearLayout.LayoutParams(0,-2,1));
   if(f.news()>0)card.addView(badge(f.news()),dp(32),dp(32));card.addView(corner(DOTS,"خيارات "+f.title,()->options(f)),dp(48),dp(48));
   card.setOnClickListener(v->{if(f.items.isEmpty()){snack(Follow.busy?"يفحصها سحاب الآن…":"لا مقاطع هنا بعد.",null,null,null);return;}one=f;on.clear();on.addAll(f.fresh);render();});add(body,card,0);
  }
  long last=0;for(Follow.One f:l)last=Math.max(last,f.looked);
  TextView t=label(l.isEmpty()?"ضع رابط قناة أو قائمة، ثم المس «تابِع».":Follow.busy?"يفحص متابعاتك الآن…":"يفحصها سحاب مرة في اليوم"+(last>0?"  ·  آخر فحص "+when(last):""),14,night?secondary():0xff24415f);t.setGravity(Gravity.CENTER);t.setPadding(dp(10),dp(10),dp(10),dp(10));body.addView(t,-1,-2);
  go.setVisibility(l.isEmpty()?8:0);sign(go,FIND,Follow.busy?"يفحص…":"افحص الآن");go.setEnabled(!Follow.busy);go.setAlpha(Follow.busy?.6f:1);
 }
 TextView badge(int n){TextView t=label(String.valueOf(n),15,Color.WHITE);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setPadding(0,0,0,0);t.setBackground(metal(true));t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return t;}
 void inside(){
  LinearLayout card=box(false);panel(card);card.setPadding(dp(8),dp(6),dp(8),dp(6));
  Runnable count=()->{int n=0;for(JSONObject o:one.items)if(on.contains(Follow.key(o)))n++;sign(go,DOWN,n==0?"اختر ما تحمّله":"تحميل المختار  ·  "+n);go.setEnabled(n>0);go.setAlpha(n>0?1:.6f);};
  List<JSONObject> left=Work.news(this,Follow.list(this,one));
  for(JSONObject o:one.items){
   String k=Follow.key(o),title=o.optString("title");boolean fresh=one.fresh.contains(k),have=!left.contains(o);
   LinearLayout r=box(true);r.setMinimumHeight(dp(64));r.setPadding(dp(4),dp(5),dp(4),dp(5));r.setBackground(touch());Thumb pic=new Thumb(false);pic.length(o.optLong("length"));pic.pic.setImageDrawable(symbol(one.kind.equals("audio")?NOTE:PLAY,20,0xccffffff));pic.pic.setScaleType(ImageView.ScaleType.CENTER);r.addView(pic,dp(84),dp(52));pic.web(o.optString("pic"));
   LinearLayout w=box(false);TextView t=label(title.isEmpty()?"مقطع":title,15,ink);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setPadding(dp(4),0,dp(10),0);w.addView(t,-1,-2);
   if(fresh||have){TextView h=label(have?"في الأرشيف":"جديد",13,have?green():orange);h.setPadding(dp(4),0,dp(10),0);w.addView(h,-1,-2);}r.addView(w,new LinearLayout.LayoutParams(0,-2,1));
   ImageView m=new ImageView(this);m.setScaleType(ImageView.ScaleType.CENTER);m.setImageDrawable(tick(on.contains(k)));r.addView(m,dp(40),dp(40));r.setSelected(on.contains(k));r.setContentDescription(t.getText()+(have?"، في الأرشيف":fresh?"، جديد":""));
   r.setOnClickListener(v->{if(!on.remove(k))on.add(k);m.setImageDrawable(tick(on.contains(k)));r.setSelected(on.contains(k));count.run();});card.addView(r,-1,-2);
  }
  add(body,card,0);count.run();
 }
 void options(Follow.One f){
  Sheet s=new Sheet(f.title);TextView h=label("عند نزول جديد",15,secondary());s.view(h);LinearLayout l=box(true);
  for(int i=0;i<2;i++){
   boolean auto=i==1,hot=f.auto==auto;LinearLayout t=box(false);t.setGravity(Gravity.CENTER);t.setBackground(metal(hot));t.setElevation(dp(3));t.setPadding(dp(4),dp(16),dp(4),dp(14));t.setMinimumHeight(dp(118));t.setSelected(hot);int c=hot?Color.WHITE:ink;
   ImageView k=new ImageView(this);k.setImageDrawable(symbol(auto?DOWN:BELL,28,c));k.setScaleType(ImageView.ScaleType.CENTER);t.addView(k,-1,dp(34));String[] x=auto?new String[]{"احفظه وحده","عبر Wi-Fi فقط"}:new String[]{"أخبرني","وأنا أختار"};
   for(int n=0;n<2;n++){TextView w=label(x[n],n==0?17:14,n==0||hot?c:secondary());if(n==0)w.setTypeface(bold);w.setGravity(Gravity.CENTER);w.setPadding(0,dp(2),0,0);t.addView(w,-1,-2);}
   t.setOnClickListener(v->{f.auto=auto;Follow.keep(this);if(auto&&f.news()>0)new Thread(()->Follow.save(getApplicationContext())).start();s.dismiss();});add(l,t,1);
  }
  s.view(l);s.line(CROSS,"إلغاء المتابعة",red(),()->{int at=Follow.all(this).indexOf(f);Follow.drop(this,f);snack("أُلغيت متابعة "+f.title,"تراجع",()->Follow.back(this,f,at),null);});s.show();
 }
}
