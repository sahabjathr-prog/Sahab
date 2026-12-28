package app.sahab.video;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;

/** The site's own page, to sign in there. Nothing is put into the page and nothing is read from it; only its address is shown, so that
 the person sees whose page it is. When the site has let them in, the page closes and the download that waited goes on. */
public class Sign extends Look{
 WebView web;String site="",at="";TextView where;boolean over,told;
 static Intent of(Context c,String site,Work.Job j){return new Intent(c,Sign.class).putExtra("site",site).putExtra("job",j==null?"":j.id).putExtra("url",j==null?"":j.url);}
 public void onCreate(Bundle b){
  super.onCreate(b);look();site=String.valueOf(getIntent().getStringExtra("site"));
  render();if(isFinishing())return;
  if(Boolean.TRUE.equals(Sites.done(site)))Sites.out(this,site); // an old one that no longer opens anything
  String[] k=Sites.known(site);String url=getIntent().getStringExtra("url");
  web.loadUrl(k!=null?k[1]:url!=null&&url.startsWith("https://")?url:"https://"+site+"/");clock.postDelayed(watch,1500);
 }
 final Runnable watch=new Runnable(){public void run(){if(over)return;if(Boolean.TRUE.equals(Sites.done(site))){over=true;clock.postDelayed(Sign.this::in,1500);return;}clock.postDelayed(this,1000);}};
 void in(){
  if(isDestroyed())return;over=true;Sites.add(this,site);Work.Job j=Work.find(String.valueOf(getIntent().getStringExtra("job")));
  Toast.makeText(this,j!=null?"سُجّل الدخول، يعيد سحاب التحميل.":"سُجّل الدخول.",Toast.LENGTH_SHORT).show();
  if(j!=null&&j.state==Work.FAIL)Work.retry(this,j);finish();
 }
 void address(String u){
  Uri a=Uri.parse(String.valueOf(u));if(a.getHost()==null)return;at=a.getHost();boolean safe="https".equals(a.getScheme());
  where.setText(at);where.setTextColor(safe?ink:red());where.setCompoundDrawables(null,null,symbol(safe?LOCK:FLAG,18,safe?green():red()),null);
  where.setContentDescription((safe?"صفحة آمنة من ":"صفحة غير آمنة من ")+at);
  if(!told&&Sites.google(Tally.site(u))&&(told=true))snack("تمنع جوجل غالبًا الدخول من داخل التطبيقات. استعمل بريدك وكلمة السر في الموقع نفسه.",null,null,null);
 }
 void render(){
  FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);stage.addView(new Sky());foot=84;
  area=new FrameLayout(this);area.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  LinearLayout all=box(false);all.setPadding(dp(12),dp(6),dp(12),dp(8));area.addView(all,-1,-1);
  LinearLayout head=top("تسجيل الدخول");head.addView(corner(CROSS,"إغلاق",this::finish),dp(48),dp(48));((ImageView)head.getChildAt(2)).setImageDrawable(symbol(CROSS,22,android.graphics.Color.WHITE));all.addView(head,-1,-2);
  LinearLayout card=box(false);panel(card);card.setPadding(dp(6),dp(4),dp(6),dp(6));
  where=label(site,15,ink);where.setTypeface(bold);where.setTextDirection(View.TEXT_DIRECTION_LTR);where.setCompoundDrawablePadding(dp(8));where.setMinHeight(dp(40));card.addView(where,-1,-2);
  try{web=new WebView(this);}catch(Throwable e){Toast.makeText(this,"لا يوجد متصفح في هذا الجوال.",Toast.LENGTH_LONG).show();finish();return;}
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setGeolocationEnabled(false);
  CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !String.valueOf(r.getUrl()).startsWith("http");} // never into another app
   public void onPageStarted(WebView v,String u,android.graphics.Bitmap i){address(u);}
   public void doUpdateVisitedHistory(WebView v,String u,boolean again){address(u);}
   public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){finish();return true;}
  });
  FrameLayout frame=new FrameLayout(this);frame.setBackground(bg(0xffffffff));frame.setClipToOutline(true);frame.addView(web,-1,-1);card.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  add(all,card,0);((LinearLayout.LayoutParams)card.getLayoutParams()).height=0;((LinearLayout.LayoutParams)card.getLayoutParams()).weight=1;
  add(all,button(OK,"سجّلت الدخول، أكمل",true,()->{
   if(Boolean.FALSE.equals(Sites.done(site)))snack("لا يبدو أن الدخول اكتمل.","أكمل",this::in,null);else in();}),0);
  setContentView(stage);
 }
 public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
 protected void onDestroy(){over=true;clock.removeCallbacks(watch);if(web!=null){web.stopLoading();((ViewGroup)web.getParent()).removeView(web);web.destroy();}super.onDestroy();}
}
