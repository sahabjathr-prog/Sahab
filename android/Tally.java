package app.sahab.video;
import android.content.*;
import android.net.Uri;
import java.util.*;
import org.json.*;

/** How many links were saved at the first try, for each site. Kept on this phone only; nothing of it goes anywhere by itself. */
final class Tally{
 static final class Site{String name;int ok,no;String why="",detail="";int all(){return ok+no;}}
 /** Not the app's doing, so not counted: the network, the phone's room, and what the site itself no longer has or never had. */
 static final Set<String> OUT=new HashSet<>(Arrays.asList("net","space","wifi","lost","gone","geo","live","drm","words","mute","files","wait","small","edit","app","bad","tg","tgc","tgn"));
 static String site(String url){
  String h=Uri.parse(url).getHost();if(h==null)return "";h=h.toLowerCase(Locale.ROOT);if(h.equals("youtu.be"))return "youtube.com";if(h.equals("fb.watch"))return "facebook.com";if(h.equals("x.com")||h.equals("t.co"))return "twitter.com";if(h.equals("pin.it"))return "pinterest.com";
  if(h.matches("[0-9.:\\[\\]a-f]+"))return h;
  String[] p=h.split("\\.");int n=p.length>2&&p[p.length-1].length()==2&&p[p.length-2].matches("com?|org|net|gov|edu|ac")?3:2;
  return p.length<=n?h:String.join(".",Arrays.copyOfRange(p,p.length-n,p.length));
 }
 /** One link, once: its first end counts, what comes of trying again does not. kind = null when it was saved. */
 static synchronized void count(Context c,String url,String kind,String detail){
  String s=site(url);if(s.isEmpty()||kind!=null&&OUT.contains(kind))return;
  SharedPreferences p=c.getSharedPreferences("local",0);
  try{
   JSONObject all=new JSONObject(p.getString("tally","{}")),o=all.optJSONObject(s);if(o==null){if(all.length()>=80)return;all.put(s,o=new JSONObject());}
   String k=kind==null?"ok":"no";o.put(k,o.optInt(k)+1);
   if(kind!=null)o.put("why",kind).put("detail",detail==null?"":detail.substring(0,Math.min(200,detail.length())));
   p.edit().putString("tally",all.toString()).commit();
  }catch(JSONException ignored){}
 }
 /** The sites, the one that fails most first. */
 static List<Site> read(Context c){
  List<Site> l=new ArrayList<>();
  try{JSONObject all=new JSONObject(c.getSharedPreferences("local",0).getString("tally","{}"));for(Iterator<String> i=all.keys();i.hasNext();){Site s=new Site();s.name=i.next();JSONObject o=all.getJSONObject(s.name);s.ok=o.optInt("ok");s.no=o.optInt("no");s.why=o.optString("why");s.detail=o.optString("detail");l.add(s);}}catch(JSONException ignored){}
  l.sort((a,b)->a.no!=b.no?b.no-a.no:b.ok-a.ok);return l;
 }
 static int[] sum(List<Site> l){int ok=0,all=0;for(Site s:l){ok+=s.ok;all+=s.all();}return new int[]{ok,all};}
}
