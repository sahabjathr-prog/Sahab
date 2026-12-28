package app.sahab.video;
import android.content.Context;
import android.os.*;
import android.webkit.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Some sites speak only to a real browser. Then the phone's own one opens the page, unseen and silent, and what it was given
 (the page, its cookies, the addresses of its film) is handed to the engine. Nothing is typed, no sign-in, nothing is broken open. */
final class Browse{
 static final class Page{String url="",html="",cookies="",agent="";final Set<String> media=Collections.synchronizedSet(new LinkedHashSet<>());
  JSONObject json()throws JSONException{synchronized(media){return new JSONObject().put("url",url).put("cookies",cookies).put("agent",agent).put("media",new JSONArray(media));}}}
 /** Something is there to work with: a known store of data, or a film that has begun to come. */
 static final String LOOK="(function(){try{var v=[].slice.call(document.querySelectorAll('video,audio'));v.forEach(function(x){x.muted=true;try{x.play()}catch(e){}});"
  +"return JSON.stringify({url:location.href,done:document.readyState=='complete',data:!!document.getElementById('__UNIVERSAL_DATA_FOR_REHYDRATION__')||!!document.getElementById('SIGI_STATE')||!!document.querySelector('[data-tralbum]')||/bandcamp\\.com$/.test(location.hostname)&&/mp3-128/.test(document.documentElement.innerHTML),"
  +"media:v.map(function(x){return x.currentSrc||x.src||''}).filter(function(x){return x.indexOf('http')==0})})}catch(e){return '{}'}})()";
 static String word(String js){try{Object o=new JSONTokener(js).nextValue();return o instanceof String?(String)o:"";}catch(Exception e){return "";}}
 static boolean film(String url){return url.startsWith("http")&&url.split("[?#]")[0].toLowerCase(Locale.ROOT).matches(".*\\.(m3u8|mpd|mp4|webm|m4v|mov|m4a|mp3|vtt|srt|ttml|dfxp|ass|lrc)")&&!url.matches("(?i).*(doubleclick|googlesyndication|/ads?/|adserver).*");}
 /** Null when there is no browser, or the page did not open. */
 static Page look(Context c,Work.Job j){return look(c,j.url,()->j.cancelled);}
 /** Pages opened a moment ago, so that the songs of an album, or the download after the window's look, do not open them again. */
 private static final Map<String,Object[]> kept=new HashMap<>();
 static synchronized Page kept(String url){long now=SystemClock.elapsedRealtime();kept.values().removeIf(x->now-(Long)x[0]>600000);Object[] x=kept.get(url);return x==null?null:(Page)x[1];}
 static synchronized void keep(String url,Page p){if(p==null)kept.remove(url);else{if(kept.size()>4)kept.clear();kept.put(url,new Object[]{SystemClock.elapsedRealtime(),p});}}
 static Page look(Context c,String url,java.util.function.BooleanSupplier stop){
  Page p=new Page();CountDownLatch end=new CountDownLatch(1);WebView[] w={null};Handler main=new Handler(Looper.getMainLooper());long start=SystemClock.elapsedRealtime();
  main.post(()->{
   try{
    WebView v=w[0]=new WebView(c.getApplicationContext());WebSettings s=v.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setMediaPlaybackRequiresUserGesture(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);
    java.util.regex.Matcher m=java.util.regex.Pattern.compile("Chrome/[\\d.]+").matcher(String.valueOf(s.getUserAgentString()));
    p.agent="Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) "+(m.find()?m.group():"Chrome/140.0.0.0")+" Safari/537.36";s.setUserAgentString(p.agent);s.setUseWideViewPort(true);
    CookieManager.getInstance().setAcceptThirdPartyCookies(v,true);v.layout(0,0,1280,800);
    v.setWebViewClient(new WebViewClient(){
     public boolean shouldOverrideUrlLoading(WebView x,WebResourceRequest r){return !String.valueOf(r.getUrl()).startsWith("http");} // never into another app
     public WebResourceResponse shouldInterceptRequest(WebView x,WebResourceRequest r){String u=String.valueOf(r.getUrl());if(film(u)&&p.media.size()<20)p.media.add(u);return null;}
     public boolean onRenderProcessGone(WebView x,RenderProcessGoneDetail d){end.countDown();return true;}
    });
    v.setDownloadListener((a,b,d,e,f)->{if(p.media.size()<20)p.media.add(a);});
    v.loadUrl(url);
    main.postDelayed(new Runnable(){long done;public void run(){
     if(end.getCount()==0)return;long now=SystemClock.elapsedRealtime();boolean late=now-start>28000||stop.getAsBoolean();
     v.evaluateJavascript(LOOK,said->{
      if(end.getCount()==0)return;
      try{
       JSONObject o=new JSONObject(word(said));p.url=o.optString("url");JSONArray a=o.optJSONArray("media");for(int i=0;a!=null&&i<a.length();i++)p.media.add(a.getString(i));
       if(o.optBoolean("done")&&done==0)done=now;
       if(o.optBoolean("data")||done>0&&now-done>(p.media.isEmpty()?9000:2500)||late){
        v.evaluateJavascript("document.documentElement.outerHTML",h->{p.html=word(h);String k=CookieManager.getInstance().getCookie(p.url);p.cookies=k==null?"":k;end.countDown();});return;}
      }catch(JSONException e){if(late){end.countDown();return;}}
      main.postDelayed(this,700);
     });
    }},1200);
   }catch(Throwable e){end.countDown();} // a phone without a browser
  });
  try{end.await(40,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}
  main.post(()->{end.countDown();if(w[0]!=null){w[0].stopLoading();w[0].destroy();}});
  return p.html.isEmpty()&&p.media.isEmpty()||!p.url.startsWith("http")?null:p;
 }
}
