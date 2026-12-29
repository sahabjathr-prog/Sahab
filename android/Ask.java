package app.sahab.video;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;

/** What is wanted of a shared link: one touch, over the app it came from. */
public class Ask extends Look{
 public void onCreate(Bundle b){
  super.onCreate(b);look();
  if("paste".equals(getIntent().getAction()))return; // the clipboard is shown to a window only when it is in front
  String q=getIntent().getStringExtra("have"),link=String.valueOf(getIntent().getStringExtra("link"));org.json.JSONObject o=q==null?null:Work.have(this,link,q);
  if(o==null)render();else had(o,()->Share.go(this,link,q));
 }
 boolean read;
 public void onWindowFocusChanged(boolean f){
  super.onWindowFocusChanged(f);if(!f||read||!"paste".equals(getIntent().getAction()))return;read=true;CharSequence text=null;
  try{ClipData c=getSystemService(ClipboardManager.class).getPrimaryClip();if(c!=null&&c.getItemCount()>0)text=c.getItemAt(0).getText();}catch(Exception ignored){}
  String link=String.join(" ",Engine.links(text));
  if(link.isEmpty()){Toast.makeText(this,"انسخ الرابط أولًا، ثم المس زر سحاب.",Toast.LENGTH_LONG).show();finish();return;}
  getIntent().putExtra("link",link);render();
 }
 void had(org.json.JSONObject o,Runnable again){Sheet h=here(o,again);h.setOnDismissListener(d->finish());h.show();
 }
 /** Notifications are asked for once, after the first choice. */
 boolean first;
 public void onRequestPermissionsResult(int q,String[] p,int[] r){super.onRequestPermissionsResult(q,p,r);finish();}
 /** Telegram's private links end here: nothing is asked of them. */
 boolean gone(){java.util.List<String> l=Engine.links(String.valueOf(getIntent().getStringExtra("link")));Sheet no=l.size()==1?gram(l.get(0)):null;if(no==null)return false;no.setOnDismissListener(d->finish());no.show();return true;}
 String when="";boolean turned;Peek peek;boolean closed;TextView[] tile=new TextView[4];int lit=-1;TextView name,line;Thumb pic;View wait;
 static final int[] icon={PLAY,NOTE,TEXT,PAGE};static final String[] what={"فيديو","صوت","نص","ملفات"};
 void render(){
  if(gone())return;
  String link=String.valueOf(getIntent().getStringExtra("link"));java.util.List<String> all=Engine.links(link);Sheet s=new Sheet(all.size()>1?"ماذا تريد من الروابط؟":"ماذا تريد من الرابط؟");LinearLayout l=box(true);
  if(all.size()==1){
   LinearLayout top=box(true),w=box(false);pic=new Thumb(false);top.addView(pic,dp(88),dp(58));
   name=label(String.valueOf(android.net.Uri.parse(link).getHost()).replaceFirst("^(www|m)\\.",""),16,ink);name.setTypeface(bold);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);line=label("يفحص الرابط…",14,secondary());line.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
   for(TextView t:new TextView[]{name,line}){t.setPadding(dp(11),dp(2),dp(11),dp(2));w.addView(t,-1,-2);}w.setGravity(Gravity.CENTER_VERTICAL);w.setMinimumHeight(dp(72));
   top.addView(w,new LinearLayout.LayoutParams(0,-2,1));s.view(top);
   wait=new View(this){
    final Paint p=new Paint(1);
    protected void onDraw(Canvas c){
     float W=getWidth(),h=getHeight(),part=W*.34f,at=fx?(System.currentTimeMillis()%1500)/1500f:.5f,x=W-(W+part)*at;
     p.setShader(null);p.setColor(night?0x40b6cbe4:0x26234263);c.drawRoundRect(0,0,W,h,h/2,h/2,p);p.setShader(new LinearGradient(x+part,0,x,0,0xff57a6ff,0xffff7526,Shader.TileMode.CLAMP));c.save();c.clipRect(0,0,W,h);c.drawRoundRect(x,0,x+part,h,h/2,h/2,p);c.restore();
     if(fx&&isShown())postInvalidateDelayed(33);
    }
   };
   LinearLayout hold=box(false);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,dp(4));q.setMargins(dp(4),dp(8),dp(4),dp(8));hold.addView(wait,q);s.view(hold);
  }
  for(int i=0;i<4;i++){
   int k=i;TextView t=tile[i]=label(what[i],16,ink);t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setElevation(dp(3));t.setCompoundDrawablePadding(dp(8));t.setPadding(dp(2),dp(18),dp(2),dp(12));t.setMinHeight(dp(96));t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(11,16,1,2);
   t.setOnClickListener(v->{String q=k==0?Main.video(prefs):Main.kinds[k];org.json.JSONObject o=all.size()==1?Work.have(this,link,q):null;if(o!=null){turned=true;s.dismiss();had(o,()->Share.go(this,link,q,when));return;}Share.go(this,link,q,when);if(peek!=null){peek.give(this);peek=null;}first=Build.VERSION.SDK_INT>=33&&!prefs.getBoolean("asked",false)&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0;s.dismiss();});add(l,t,1);
  }
  light(all.size()==1?Peek.guess(link):0);
  s.view(l);TextView not=label("حمّله لاحقًا",16,ink);not.setGravity(Gravity.CENTER);not.setMinHeight(dp(50));not.setBackground(touch());not.setCompoundDrawables(null,null,symbol(CLOCK,20,ink),null);not.setCompoundDrawablePadding(dp(9));LinearLayout row=box(true);row.setGravity(Gravity.CENTER);row.addView(not,-2,-2);s.view(row);
  not.setOnClickListener(v->{if(!when.isEmpty()){when="";not.setText("حمّله لاحقًا");not.setTextColor(ink);return;}later(w->{when=w;not.setText(later(w)+"، اختر ما تريد");not.setTextColor(orange);}).show();});
  s.setOnDismissListener(d->{closed=true;if(peek!=null){peek.close();peek=null;}if(turned)return;if(!first){finish();return;}prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);});s.show();
  if(all.size()==1){if(Peek.heard(link)){out(0);out(2);}org.json.JSONObject o=Peek.known(link);if(o!=null)told(o);else if(Engine.online(this))peek=Peek.start(this,link,this::told);else told(null);}
 }
 void light(int k){
  if(k==lit)return;lit=k;for(int i=0;i<4;i++){int c=i==k?0xffffffff:ink;tile[i].setTextColor(c);tile[i].setBackground(metal(i==k));tile[i].setCompoundDrawables(null,symbol(icon[i],28,c),null,null);}
 }
 /** Puts what was found into the window. Nothing in it moves; what the link does not have is put out. */
 void told(org.json.JSONObject o){
  if(closed||wait==null)return;
  if(o!=null&&o.optString("type").equals("name")){if(!o.optString("title").isEmpty())name.setText(o.optString("title"));if(o.optString("pic").startsWith("https://"))pic.web(o.optString("pic"));return;} // the rest is still on its way
  wait.setVisibility(View.INVISIBLE);if(o==null){line.setText("اختر ما تريد");return;}
  if(o.has("fail")){String f=o.optString("fail");line.setText(f.matches("login|gone|geo|drm|live|tg.?")?Engine.why(f):"اختر ما تريد");return;}
  String type=o.optString("type"),t=o.optString("title");int n=o.optInt("count");boolean heard=o.optBoolean("heard");long sec=(long)o.optDouble("length",0);int high=o.optInt("high");
  if(!t.isEmpty())name.setText(t);
  line.setText(type.equals("file")?"ملف"+(o.optLong("size")>0?"  ·  "+Engine.mb(o.optLong("size")):""):type.equals("page")?n>0?"صفحة  ·  "+Archive.files(n):"اختر ما تريد":type.equals("list")?(heard?"صوت":"قائمة")+"  ·  "+(o.optBoolean("more")?"أكثر من 100 مقطع":Archive.clips(n)):
   o.optBoolean("live")?"بث مباشر، حمّله بعد انتهائه":(type.equals("audio")?"صوت":"فيديو")+(sec>0?"  ·  "+time(sec):"")+(high>0?"  ·  حتى "+high:""));
  if(sec>0)pic.length(sec);if(!o.optString("pic").isEmpty())pic.web(o.optString("pic"));
  else if(!type.equals("video")){pic.pic.setImageDrawable(symbol(type.equals("audio")||heard?NOTE:type.equals("list")?BOX:PAGE,26,0xffffffff));pic.pic.setScaleType(ImageView.ScaleType.CENTER);}
  org.json.JSONArray no=o.optJSONArray("no");
  for(int i=0;no!=null&&i<no.length();i++)for(int k=0;k<4;k++)if(Main.kinds[k].equals(no.optString(i)))out(k);
  light(type.equals("file")||type.equals("page")&&n>0?3:type.equals("audio")||heard?1:tile[0].isEnabled()?0:1);
 }
 /** This one is not in the link. */
 void out(int i){
  if(tile[i].isEnabled()){tile[i].setEnabled(false);tile[i].setElevation(0);if(fx)tile[i].animate().alpha(.32f).setDuration(220).start();else tile[i].setAlpha(.32f);tile[i].setContentDescription(what[i]+"، ليس في هذا الرابط");}
 }
 protected void onDestroy(){closed=true;if(peek!=null){peek.close();peek=null;}super.onDestroy();}
}
