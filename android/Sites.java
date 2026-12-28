package app.sahab.video;
import android.content.*;
import android.net.Uri;
import android.webkit.CookieManager;
import java.util.*;
import org.json.*;

/** The sites the person signed in to, each in its own page (`Sign`). Sahab never sees a password: it keeps only what the site itself
 gave the phone (its cookies, in the browser's own store), and hands it to the engine for that site alone. */
final class Sites{
 /** Name, the page to sign in at, the cookie that is there only after signing in. Any other site works too, without the third. */
 static final String[][] KNOWN={
  {"instagram.com","https://www.instagram.com/accounts/login/","sessionid"},{"facebook.com","https://m.facebook.com/login/","c_user"},
  {"x.com","https://x.com/i/flow/login","auth_token"},{"vimeo.com","https://vimeo.com/log_in","vimeo"},
  {"tiktok.com","https://www.tiktok.com/login","sid_tt"},{"reddit.com","https://www.reddit.com/login/","reddit_session"},
  {"linkedin.com","https://www.linkedin.com/login","li_at"},{"patreon.com","https://www.patreon.com/login","session_id"}};
 static String site(String url){String s=Tally.site(url);return s.equals("twitter.com")?"x.com":s;}
 static String[] known(String site){for(String[] k:KNOWN)if(k[0].equals(site))return k;return null;}
 /** Google does not let anyone sign in from inside an app. */
 static boolean google(String site){return site.matches("youtube\\.com|(accounts\\.)?google\\.[a-z.]+");}
 static boolean can(String url){String s=site(url);return !s.isEmpty()&&!google(s);}
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("local",0);}
 static Set<String> all(Context c){return new TreeSet<>(prefs(c).getStringSet("signed",new HashSet<>()));}
 static boolean in(Context c,String site){return all(c).contains(site);}
 /** Every cookie of a site, by name. */
 static Map<String,String> cookies(String site){
  Map<String,String> l=new LinkedHashMap<>();
  for(String h:new String[]{"","www.","m."}){String all=CookieManager.getInstance().getCookie("https://"+h+site+"/");
   if(all!=null)for(String part:all.split(";")){int i=part.indexOf('=');if(i>0)l.putIfAbsent(part.substring(0,i).trim(),part.substring(i+1).trim());}}
  return l;
 }
 /** Whether the site has let the person in: true, false, or null when it can not be known. */
 static Boolean done(String site){String[] k=known(site);return k==null?null:(Boolean)cookies(site).containsKey(k[2]);}
 static void add(Context c,String site){Set<String> s=all(c);s.add(site);prefs(c).edit().putStringSet("signed",s).commit();CookieManager.getInstance().flush();}
 /** Out of one site: its cookies are taken away; with the last one everything goes. */
 static void out(Context c,String site){
  Set<String> s=all(c);s.remove(site);prefs(c).edit().putStringSet("signed",s).commit();CookieManager m=CookieManager.getInstance();
  if(s.isEmpty()){m.removeAllCookies(null);try{android.webkit.WebStorage.getInstance().deleteAllData();}catch(RuntimeException ignored){}}
  else for(String h:new String[]{"","www.","m."})for(String n:cookies(site).keySet()){
   String u="https://"+h+site+"/",gone=n+"=; Max-Age=0; Path=/; Secure";m.setCookie(u,gone);m.setCookie(u,gone+"; Domain="+site);}
  m.flush();
 }
 /** For the engine: [{site, cookies: {name: value}}], or null. */
 static JSONArray json(Context c)throws JSONException{
  JSONArray a=new JSONArray();for(String s:all(c)){Map<String,String> m=cookies(s);if(!m.isEmpty())a.put(new JSONObject().put("site",s).put("cookies",new JSONObject(m)));}
  return a.length()==0?null:a;
 }
}
