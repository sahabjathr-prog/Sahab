package app.sahab.video;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** What was saved: the cards, their options, groups, search (also inside what is said) and choosing several. `Main` shows it as a page, `Space` as a list to delete from. */
abstract class Archive extends Look{
 LinearLayout history;
 // ---- the archive
 static class Film{boolean sound(){return type!=null&&type.startsWith("audio");}boolean video(){return type.startsWith("video");}boolean page(){return !video()&&!sound()&&!type.startsWith("image");}Uri uri;String name,url,type;long time,size,length;int item,place;boolean file;String form="",list="",group="";int at;/** Seen to its end, and when it was opened last. */boolean done;long opened;String key(){return url.isEmpty()?uri.toString():url;}boolean words(){return !form.isEmpty();}}
 /** Deleted a moment ago, maybe on another page. */
 static final Set<String> hidden=ConcurrentHashMap.newKeySet();
 String films="";int turn;List<Film> all=new ArrayList<>();
 JSONArray archive(){try{return new JSONArray(prefs.getString("archive","[]"));}catch(Exception e){return new JSONArray();}}
 void refresh(){
  int me=++turn;
  new Thread(()->{
   List<Film> found=new ArrayList<>();JSONArray a=archive();Map<String,long[]> seen=Play.seen(this);
   for(int i=a.length()-1;i>=0;i--){
    JSONObject o=a.optJSONObject(i);if(o==null)continue;
    Film f=new Film();f.uri=Uri.parse(o.optString("uri"));f.name=o.optString("name");f.url=o.optString("url");f.form=o.optString("form");f.list=o.optString("list");f.place=o.optInt("place");f.group=o.has("group")?o.optString("group"):f.list.isEmpty()?"":"\n"+o.optString("listed");f.item=o.optInt("item");f.file=o.optBoolean("file");f.time=o.optLong("time");f.size=o.optLong("size");f.length=o.optLong("length");
    try{f.type=getContentResolver().getType(f.uri);if(f.type==null)continue;}catch(Exception e){continue;}
    try(android.database.Cursor c=getContentResolver().query(f.uri,new String[]{"_size","duration","date_added"},null,null,null)){
     if(c!=null&&c.moveToFirst()){if(c.getLong(0)>0)f.size=c.getLong(0);if(c.getLong(1)>0)f.length=c.getLong(1)/1000;if(f.time==0)f.time=c.getLong(2)*1000;}
    }catch(Exception ignored){}
    long[] s=seen.get(f.uri.toString());if(s!=null){f.at=(int)s[0];if(f.length==0)f.length=s[1]/1000;f.opened=s[2];f.done=s[3]==1;}
    found.add(f);
   }
   groups(found);runOnUiThread(()->{if(me==turn&&!isDestroyed()){all=found;films();}});
  }).start();
 }
 static String count(int n){return n==1?"فيديو واحد":n==2?"فيديوهان":n<=10?n+" فيديوهات":n+" فيديو";}
 static String clips(int n){return n==1?"مقطع واحد":n==2?"مقطعان":n<=10?n+" مقاطع":n+" مقطعًا";}

 // ---- groups: a downloaded list is one by itself (from two files on), the others are made by hand
 static void groups(List<Film> l){
  Map<String,Integer> n=new HashMap<>();Map<String,Film> first=new HashMap<>();
  for(Film f:l)if(f.group.startsWith("\n")){n.merge(f.list,1,Integer::sum);Film x=first.get(f.list);if(x==null||f.place<x.place)first.put(f.list,f);}
  for(Film f:l)if(f.group.startsWith("\n")){String g=f.group.trim();f.group=n.get(f.list)<2?"":g.isEmpty()?"قائمة "+first.get(f.list).name:g;}
 }
 /** The open group, "" for all. */
 String group="";
 /** Those that are shown, in their order: a list goes by its own order, the rest by time. */
 List<Film> shown(){
  List<Film> l=new ArrayList<>();for(Film f:all)if(!hidden.contains(f.uri.toString())&&(group.isEmpty()||f.group.equals(group)))l.add(f);
  if(course(l))l.sort((x,y)->x.place-y.place);return l;
 }
 boolean course(List<Film> l){if(group.isEmpty()||l.isEmpty()||l.get(0).list.isEmpty())return false;for(Film f:l)if(!f.list.equals(l.get(0).list))return false;return true;}
 List<String> names(){Set<String> g=new LinkedHashSet<>();for(Film f:all)if(!f.group.isEmpty()&&!hidden.contains(f.uri.toString()))g.add(f.group);return new ArrayList<>(g);}
 static String files(int n){return n==1?"ملف واحد":n==2?"ملفان":n<=10?n+" ملفات":n+" ملفًا";}
 HorizontalScrollView strip;LinearLayout finder,body;EditText find;String chips="",query;
 /** Draws what is known: the row of groups (or the field of the search) stays, only what is under it changes. */
 void films(){
  if(history==null)return;
  List<String> g=names();if(!group.isEmpty()&&!g.contains(group)){group="";stop();}
  if(chosen!=null){Set<String> there=new HashSet<>();for(Film f:all)if(!hidden.contains(f.uri.toString()))there.add(f.uri.toString());if(chosen.retainAll(there))paint();}
  if(body==null||body.getParent()!=history){history.removeAllViews();chips="";strip=null;finder=null;body=box(false);history.addView(body,-1,-2);films="";}
  bar(g);
  if(query!=null){search();return;}
  List<Film> l=shown();StringBuilder b=new StringBuilder(group).append(g.isEmpty()).append(Secret.any(this)).append(low()).append(Calendar.getInstance().get(Calendar.DAY_OF_YEAR));long size=0;boolean mixed=false,one=course(l),media=true;
  for(Film f:l){size+=f.size;mixed|=!f.video();media&=f.video()||f.sound();b.append(f.uri).append(f.name).append(f.at/1000).append(f.done);}
  if(b.toString().equals(films)&&body.getChildCount()>0)return;
  films=b.toString();body.removeAllViews();cards.clear();int n=l.size();
  if(n==0){
   TextView t=label("ستظهر هنا ما تحمّله من فيديو وصوت وصور وملفات",15,ink);t.setGravity(Gravity.CENTER);t.setBackground(metal(false));t.setMinHeight(dp(92));add(body,t,0);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(48));p.gravity=Gravity.CENTER_HORIZONTAL;p.topMargin=dp(8);body.addView(getButton(),p);if(Secret.any(this)){ImageView k=lock();k.setImageDrawable(symbol(LOCK,22,ink));p=new LinearLayout.LayoutParams(dp(56),dp(52));p.gravity=Gravity.CENTER_HORIZONTAL;body.addView(k,p);}return;
  }
  int col=night?0xffe4eefa:Color.WHITE;
  LinearLayout line=box(true);TextView sum=label((one&&media?clips(n):mixed?files(n):count(n))+(size>0?"  ·  "+Engine.mb(size):""),14,col);
  if(group.isEmpty()){
   sum.setCompoundDrawables(symbol(NEXT,15,col),null,null,null);sum.setCompoundDrawablePadding(dp(5));sum.setMinHeight(dp(48));sum.setBackground(touch());sum.setContentDescription("المساحة، "+sum.getText());sum.setOnClickListener(v->startActivity(new Intent(this,Space.class)));
   LinearLayout in=box(true);in.addView(sum,-2,-2);line.addView(in,new LinearLayout.LayoutParams(0,-2,1));
   if(g.isEmpty()){ImageView x=corner(FIND,"بحث في الأرشيف",this::seek);x.setImageDrawable(symbol(FIND,22,col));line.addView(x,dp(48),dp(48));if(Secret.any(this)){ImageView k=lock();k.setImageDrawable(symbol(LOCK,21,col));line.addView(k,dp(48),dp(48));}}
   line.addView(getButton(),-2,dp(48));
  }else{
   line.addView(sum,new LinearLayout.LayoutParams(0,-2,1));
   ImageView x=corner(DOTS,"خيارات مجموعة "+group,this::groupMenu);x.setImageDrawable(symbol(DOTS,21,col));line.addView(x,dp(48),dp(48));
  }
  line.setMinimumHeight(dp(52));body.addView(line,-1,-2);
  if(group.isEmpty()&&low()){
   LinearLayout w=box(true);panel(w);w.setPadding(dp(6),dp(6),dp(12),dp(6));w.setMinimumHeight(dp(60));TextView t=label("بقي في جوالك "+Engine.mb(room()),15,ink);t.setTypeface(bold);w.addView(t,new LinearLayout.LayoutParams(0,-2,1));
   TextView y=label("أفرغ مساحة",15,orange);y.setTypeface(bold);y.setGravity(Gravity.CENTER);y.setMinHeight(dp(48));y.setPadding(dp(10),0,dp(10),0);w.addView(y);w.setOnClickListener(v->startActivity(new Intent(this,Space.class)));w.setContentDescription(t.getText()+"، أفرغ مساحة");w.setClickable(true);add(body,w,0);
  }
  if(one){
   Film go=null;boolean begun=false;for(Film f:l)begun|=f.at>0||f.done;for(Film f:l)if(!f.done&&(f.video()||f.sound())){go=f;break;}
   if(go!=null){Film f=go;add(body,button(PLAY,(begun?"أكمل المقطع ":"ابدأ من المقطع ")+(f.place+1),true,()->view(f)),0);}
  }else if(!group.isEmpty()){
   // a group made by hand: from the one that was begun, else from the first that was not played to its end
   Film go=null,first=null;int plays=0;for(Film f:l)if(f.video()||f.sound()){plays++;if(first==null)first=f;if(!f.done&&f.at>0&&(go==null||go.at==0||f.opened>go.opened))go=f;else if(!f.done&&go==null)go=f;}
   if(go==null)go=first;if(plays>1){Film f=go;add(body,button(PLAY,f.at>0&&!f.done?"أكمل: "+f.name:"شغّل الكل",true,()->view(f)),0);}
  }
  for(Film f:l)add(body,film(f,one),0);
 }
 /** The row over the cards. */
 void bar(List<String> g){
  String now=query!=null?"find":g.isEmpty()?"":g+" "+group+Secret.any(this);if(now.equals(chips))return;
  boolean same=strip!=null&&query==null&&chips.startsWith(g+" ");chips=now;
  if(same){for(int i=1;i<((ViewGroup)strip.getChildAt(0)).getChildCount();i++)if(((ViewGroup)strip.getChildAt(0)).getChildAt(i) instanceof TextView)lit((TextView)((ViewGroup)strip.getChildAt(0)).getChildAt(i));return;}
  if(strip!=null)history.removeView(strip);if(finder!=null)history.removeView(finder);strip=null;finder=null;
  if(query!=null){
   finder=box(true);panel(finder);finder.setPadding(dp(5),dp(2),dp(4),dp(2));find=field("كلمة من الاسم أو من الكلام");find.setCompoundDrawables(null,null,symbol(FIND,20,secondary()),null);find.setInputType(1);find.setImeOptions(3);find.setText(query);find.setSelection(find.length());
   finder.addView(find,new LinearLayout.LayoutParams(0,dp(50),1));finder.addView(corner(CROSS,"إغلاق البحث",this::stop),dp(48),dp(48));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(dp(3),dp(5),dp(3),dp(5));history.addView(finder,0,p);
   find.addTextChangedListener(new TextWatcher(){public void afterTextChanged(Editable e){if(query==null)return;query=e.toString();clock.removeCallbacks(looking);clock.postDelayed(looking,180);}public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}});
  }else if(!g.isEmpty()){
   strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);strip.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);strip.setClipToPadding(false);LinearLayout row=box(true);row.setPadding(0,dp(4),0,dp(6));strip.addView(row);
   ImageView x=corner(FIND,"بحث في الأرشيف",this::seek);x.setImageDrawable(symbol(FIND,21,ink));x.setBackground(metal(false));x.setElevation(dp(3));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(52),dp(48));p.setMargins(dp(4),0,dp(3),0);row.addView(x,p);
   List<String> every=new ArrayList<>(g);every.add(0,"");
   for(String k:every){
    TextView t=label(k.isEmpty()?"الكل":k,15,ink);t.setTag(k);t.setGravity(Gravity.CENTER);t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.END);t.setMaxWidth(dp(190));t.setPadding(dp(16),0,dp(16),0);t.setElevation(dp(3));
    t.setOnClickListener(v->{v.requestRectangleOnScreen(new Rect(-dp(24),0,v.getWidth()+dp(24),v.getHeight()));if(k.equals(group))return;stop();group=k;films();});
    t.setOnLongClickListener(v->{if(k.isEmpty())return false;if(!k.equals(group)){stop();group=k;films();}groupMenu();return true;});
    p=new LinearLayout.LayoutParams(-2,dp(48));p.setMargins(dp(4),0,dp(4),0);row.addView(t,p);lit(t);
   }
   if(Secret.any(this)){ImageView k=lock();k.setImageDrawable(symbol(LOCK,20,ink));k.setBackground(metal(false));k.setElevation(dp(3));p=new LinearLayout.LayoutParams(dp(52),dp(48));p.setMargins(dp(4),0,dp(4),0);row.addView(k,p);}
   history.addView(strip,0,new LinearLayout.LayoutParams(-1,-2));
  }
 }
 void lit(TextView t){boolean on=group.equals(t.getTag());t.setBackground(metal(on));t.setTextColor(on?Color.WHITE:ink);t.setTypeface(bold);t.setSelected(on);}
 /** Its lock, once something is in it. */
 ImageView lock(){ImageView x=corner(LOCK,"المجلد الخاص",()->startActivity(new Intent(this,Secret.class)));return x;}
 private JSONObject leaving;
 /** Into the private folder: first it is there, then it leaves the gallery. */
 void hide(Film f){
  if(!Secret.locks(this)){new Sheet("ضع قفلًا لجوالك أولًا").view(label("المجلد الخاص يُفتح ببصمتك أو بقفل جوالك، وليس فيه قفل الآن.",15,ink)).buttons("إعدادات القفل",()->Secret.guard(this),"إلغاء").show();return;}
  if(room()>=0&&room()<f.size+(50L<<20)){snack("لا تكفي مساحة جوالك لنقله الآن.",null,null,null);return;}
  Runnable go=()->{
   if(Play.now!=null&&Play.now.uri.equals(f.uri))Play.close();JSONObject[] x={null};boolean[] ask={false};
   Secret.busy(this,"يدخل المجلد الخاص…",s->{
    JSONObject o=Play.entry(this,f.uri);if(o==null)throw new IOException();x[0]=Secret.in(this,o,f.uri,f.type,s);
    try{getContentResolver().delete(f.uri,null,null);}catch(SecurityException e){ask[0]=true;return;}
    pictures.remove(f.uri.toString());edit(k->!k.optString("uri").equals(f.uri.toString()));
   },e->{
    if(e!=null){if(x[0]!=null)Secret.wipe(this,x[0]);snack("تعذّر نقله، وبقي مكانه.",null,null,null);return;}
    // saved by a Sahab that was since removed: Android itself asks
    if(ask[0])try{leaving=x[0];startIntentSenderForResult(MediaStore.createDeleteRequest(getContentResolver(),Collections.singletonList(f.uri)).getIntentSender(),8,null,0,0,0);return;}catch(Exception|NoSuchMethodError z){Secret.wipe(this,x[0]);leaving=null;snack("تعذّر إخفاؤه، وبقي مكانه.",null,null,null);return;}
    hid();
   });};
  if(prefs.getBoolean("hid",false)){go.run();return;}
  TextView t=label("يخرج من معرض الجوال ومن الأرشيف، ولا يُفتح إلا ببصمتك أو قفل جوالك.\nإن حذفت سحاب حُذف معه.",15,ink);t.setLineSpacing(dp(3),1);
  new Sheet("إلى المجلد الخاص").view(t).buttons("انقله",()->{prefs.edit().putBoolean("hid",true).apply();go.run();},"إلغاء").show();
 }
 private void hid(){chips="";films="";refresh();snack("في المجلد الخاص الآن.","افتحه",()->startActivity(new Intent(this,Secret.class)),null);}
 void groupMenu(){
  String g=group;List<Film> l=shown();
  new Sheet(g).line(PEN,"تغيير الاسم",ink,()->ask("اسم المجموعة",g,n->{if(n.equals(g))return;put(l,n);group=n;refresh();}))
   .line(CROSS,"فك المجموعة وإبقاء ملفاتها",ink,()->{put(l,"");group="";refresh();snack("فُكت «"+g+"»","تراجع",()->{put(l,g);refresh();},null);})
   .line(BIN,"حذف ملفاتها من الجوال",red(),()->remove(l)).show();
 }
 void put(List<Film> l,String g){
  Set<String> k=new HashSet<>();for(Film f:l){k.add(f.uri.toString());f.group=g;}
  edit(o->{if(k.contains(o.optString("uri")))o.put("group",g);return true;});
 }
 interface Change{boolean keep(JSONObject o)throws JSONException;}
 void edit(Change e){
  synchronized(Work.class){
   JSONArray a=archive(),b=new JSONArray();
   for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;try{if(!e.keep(o))continue;}catch(JSONException ignored){}b.put(o);}
   prefs.edit().putString("archive",b.toString()).commit();
  }
 }
 void ask(String title,String now,java.util.function.Consumer<String> then){
  EditText e=field(title);e.setCompoundDrawables(null,null,null,null);e.setText(now);e.setSelection(e.length());e.setInputType(1);
  LinearLayout frame=box(false);frame.setBackground(metal(false));frame.setPadding(dp(8),0,dp(8),0);frame.addView(e,-1,dp(52));
  new Sheet(title).view(frame).buttons("حفظ",()->{String n=e.getText().toString().trim();if(!n.isEmpty())then.accept(n);},"إلغاء").show();
 }
 /** Into which group: the ones there are, or a new one. */
 void into(List<Film> l){
  Sheet s=new Sheet("إلى أي مجموعة؟");boolean in=false;for(Film f:l)in|=!f.group.isEmpty();
  java.util.function.Consumer<String> go=n->{
   Map<String,List<Film>> was=new HashMap<>();for(Film f:l)was.computeIfAbsent(f.group,k->new ArrayList<>()).add(f);
   stop();put(l,n);refresh();snack(n.isEmpty()?"خرجت من المجموعة.":"أُضيفت إلى «"+n+"»","تراجع",()->{for(Map.Entry<String,List<Film>> e:was.entrySet())put(e.getValue(),e.getKey());refresh();},null);};
  for(String g:names())s.line(BOX,g,ink,()->go.accept(g));
  s.line(ADD,"مجموعة جديدة",orange,()->ask("اسم المجموعة","",go));
  if(in)s.line(CROSS,"بلا مجموعة",ink,()->go.accept(""));
  s.show();
 }
 // ---- search: in the names, and in what is said
 static final class Hit{Film f;Words w;int line=-1,more;}
 private final ExecutorService seeker=Executors.newSingleThreadExecutor();private final Map<String,Object[]> said=new HashMap<>();private volatile int asked;
 final Runnable looking=this::search;
 void seek(){stop();query="";films="";films();body.removeAllViews();search();find.requestFocus();clock.postDelayed(()->{if(query!=null)getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(find,0);},120);}
 void search(){
  int me=++asked;String q=query.trim();String k=Words.fold(q,null);
  if(k.isEmpty()){films="";body.removeAllViews();TextView t=label("يبحث في الأسماء، وفي كلام الفيديو الذي حُفظ نصه",15,secondary());t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(18),dp(12),0);body.addView(t,-1,-2);return;}
  List<Film> l=new ArrayList<>();for(Film f:all)if(!hidden.contains(f.uri.toString()))l.add(f);
  seeker.execute(()->{
   if(me!=asked)return;List<Hit> names=new ArrayList<>(),lines=new ArrayList<>();Set<String> had=new HashSet<>();
   for(Film f:l){boolean yes=true;String n=Words.fold(f.name,null);for(String w:k.split(" "))yes&=n.contains(w);if(yes){Hit h=new Hit();h.f=f;names.add(h);}}
   // a video first, so that its text file is not found a second time
   List<Film> order=new ArrayList<>(l);order.sort((x,y)->Boolean.compare(x.words(),y.words()));
   for(Film f:order){
    if(me!=asked)return;String key=Engine.same(f.key())+" "+f.item;if(f.file||had.contains(key))continue;
    Object[] o=said.get(key);if(o==null){Words w=Words.get(this,f.key(),f.item);String[] x=new String[w==null?0:w.said.length];for(int i=0;i<x.length;i++)x[i]=Words.fold(w.said[i],null);said.put(key,o=new Object[]{w,x});}
    String[] x=(String[])o[1];if(x.length==0)continue;had.add(key);Hit h=null;
    for(int i=0;i<x.length;i++)if(x[i].contains(k)||k.indexOf(' ')>0&&i+1<x.length&&!x[i+1].contains(k)&&(x[i]+" "+x[i+1]).contains(k)){if(h==null){h=new Hit();h.f=f;h.w=(Words)o[0];h.line=i;}else h.more++;}
    if(h!=null)lines.add(h);
   }
   runOnUiThread(()->{if(me==asked&&query!=null&&!isDestroyed())found(names,lines,q,k);});
  });
 }
 void found(List<Hit> names,List<Hit> lines,String q,String k){
  films="";body.removeAllViews();cards.clear();int col=night?0xffe4eefa:Color.WHITE;
  if(names.isEmpty()&&lines.isEmpty()){TextView t=label("لا شيء فيه «"+q+"»",16,ink);t.setGravity(Gravity.CENTER);t.setBackground(metal(false));t.setMinHeight(dp(80));add(body,t,0);return;}
  if(!names.isEmpty())body.addView(label("في الأسماء",14,col));
  for(int i=0;i<Math.min(60,names.size());i++)add(body,film(names.get(i).f,false),0);
  if(!lines.isEmpty())body.addView(label("داخل الكلام",14,col));
  for(int i=0;i<Math.min(60,lines.size());i++){
   Hit h=lines.get(i);Film f=h.f;LinearLayout card=box(true);panel(card);card.setPadding(dp(8),dp(10),dp(10),dp(10));card.setMinimumHeight(dp(88));card.addView(thumb(f),dp(104),dp(66));
   LinearLayout w=box(false);TextView name=label(f.name,16,ink);name.setTypeface(bold);name.setMaxLines(1);name.setEllipsize(TextUtils.TruncateAt.END);
   String s=h.w.said[h.line];if(!Words.fold(s,null).contains(k))s+=" "+h.w.said[h.line+1];
   TextView line=label("",15,secondary());line.setMaxLines(2);line.setText(light(s,k));
   String at=f.words()?"":time(h.w.from[h.line]/1000);TextView go=label(at+(h.more>0?(at.isEmpty()?"":"  ·  ")+(h.more==1?"وفي موضع آخر":h.more==2?"وفي موضعين آخرين":"وفي "+h.more+(h.more<=10?" مواضع أخرى":" موضعًا آخر")):""),14,orange);
   if(!at.isEmpty()){go.setCompoundDrawables(null,null,symbol(PLAY,13,orange),null);go.setCompoundDrawablePadding(dp(5));}
   for(TextView t:new TextView[]{name,line,go}){t.setPadding(dp(2),dp(2),dp(11),dp(2));if(t!=go||t.length()>0)w.addView(t,-1,-2);}
   card.addView(w,new LinearLayout.LayoutParams(0,-2,1));card.setContentDescription(f.name+"، "+s+(at.isEmpty()?"":"، عند "+at));
   int ms=Math.max(1,h.w.from[h.line]);
   card.setOnClickListener(v->{try{startActivity(show(this,f.uri,f.name,f.type,f.url,f.item,f.length).putExtra("at",ms).putExtra("find",q));}catch(Exception e){snack("لا يوجد تطبيق يفتح هذا الملف.",null,null,null);}});
   add(body,card,0);
  }
 }
 /** The word lit, with a little of what is before it. */
 CharSequence light(String s,String k){
  int[] map=new int[s.length()+1];int i=Words.fold(s,map).indexOf(k);if(i<0)return s;
  int a=map[i],b=map[i+k.length()-1]+1;while(b<s.length()&&Character.getType(s.charAt(b))==Character.NON_SPACING_MARK)b++;
  int cut=0;if(a>34){cut=s.indexOf(' ',a-28);if(cut<0||cut>=a)cut=a;else cut++;}
  SpannableString t=new SpannableString((cut>0?"…":"")+s.substring(cut));int d=(cut>0?1:0)-cut;
  t.setSpan(new BackgroundColorSpan(night?0x66ff7a1c:0x44ff7a1c),a+d,b+d,0);t.setSpan(new ForegroundColorSpan(ink),a+d,b+d,0);return t;
 }
 // ---- choosing several
 Set<String> chosen;final Map<String,Runnable> cards=new HashMap<>();
 LinearLayout above,below;TextView count;
 void choose(Film f){hideSnack();chosen=new LinkedHashSet<>();chosen.add(f.uri.toString());tools();paint();}
 List<Film> picked(){List<Film> l=new ArrayList<>();if(chosen!=null)for(Film f:group.isEmpty()?all:shown())if(chosen.contains(f.uri.toString()))l.add(f);return l;}
 void flip(Film f){String k=f.uri.toString();if(!chosen.remove(k))chosen.add(k);if(chosen.isEmpty()&&above!=null){stop();return;}paint();}
 void paint(){
  for(Runnable r:cards.values())r.run();
  if(above==null||chosen==null)return;long n=0;List<Film> l=picked();for(Film f:l)n+=f.size;count.setText("اخترت "+l.size()+(n>0?"  ·  "+Engine.mb(n):""));
 }
 /** The head and the foot of the page while choosing. */
 void tools(){
  above=box(true);above.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);float r=dp(R);
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,night?new int[]{0xfa3b5273,0xfa22365a}:new int[]{0xfcffffff,0xfae3f0fb});g.setCornerRadius(r);g.setStroke(dp(1),night?0x66d9ebff:0xffffffff);
  above.setBackground(g);above.setElevation(dp(8));above.setPadding(dp(4),dp(4),dp(4),dp(4));above.setClickable(true);above.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  above.addView(corner(CROSS,"إنهاء الاختيار",this::stop),dp(48),dp(48));count=label("",17,ink);count.setTypeface(bold);count.setMaxLines(1);count.setAutoSizeTextTypeUniformWithConfiguration(11,17,1,2);above.addView(count,new LinearLayout.LayoutParams(0,dp(48),1));
  TextView every=label("الكل",16,orange);every.setTypeface(bold);every.setGravity(Gravity.CENTER);every.setMinHeight(dp(48));every.setMinWidth(dp(64));every.setBackground(touch());
  every.setOnClickListener(v->{Set<String> s=new LinkedHashSet<>();for(Film f:query!=null?picked():shown())s.add(f.uri.toString());if(chosen.containsAll(s)&&query==null){stop();return;}chosen.addAll(s);paint();});above.addView(every);
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);p.setMargins(dp(14),dp(10),dp(14),0);area.addView(above,p);
  below=box(true);below.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);GradientDrawable h=(GradientDrawable)g.getConstantState().newDrawable().mutate();h.setCornerRadius(dp(28));below.setBackground(h);below.setElevation(dp(9));below.setPadding(dp(6),dp(4),dp(6),dp(4));below.setClickable(true);below.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  tool(SHARE,"مشاركة",ink,()->share(picked()));tool(BOX,"مجموعة",ink,()->into(picked()));tool(SMALL,"تصغير",ink,()->{List<Film> l=new ArrayList<>();for(Film f:picked())if(shrinks(f))l.add(f);if(l.isEmpty())snack("التصغير للفيديو والصوت الأكبر من 3 م.ب.",null,null,null);else shrink(l);});tool(BIN,"حذف",red(),()->{List<Film> l=picked();stop();remove(l);});
  p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);p.setMargins(dp(14),0,dp(14),dp(12));area.addView(below,p);bars(false);
  if(fx)for(View v:new View[]{above,below}){v.setAlpha(0);v.setTranslationY(dp(v==above?-16:16));v.animate().alpha(1).translationY(0).setDuration(180).start();}
  above.announceForAccessibility("وضع الاختيار");
 }
 void tool(int icon,String name,int col,Runnable run){
  TextView t=label(name,13,col);t.setGravity(Gravity.CENTER);t.setTypeface(bold);t.setCompoundDrawables(null,symbol(icon,22,col),null,null);t.setCompoundDrawablePadding(dp(2));t.setMinHeight(dp(56));t.setPadding(0,dp(6),0,dp(4));t.setBackground(touch());t.setOnClickListener(v->run.run());below.addView(t,new LinearLayout.LayoutParams(0,-2,1));
 }
 /** What the page itself has at its head and foot, away while choosing. */
 void bars(boolean on){}
 /** Ends the choosing or the search. */
 void stop(){
  if(above!=null){area.removeView(above);area.removeView(below);above=below=null;bars(true);chosen=null;for(Runnable r:cards.values())r.run();return;}
  if(query!=null){query=null;asked++;said.clear();if(find!=null)getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(find.getWindowToken(),0);films="";films();}
 }
 /** What «back» closes first. */
 boolean back(){if(above!=null||query!=null){stop();return true;}if(!group.isEmpty()){group="";films();return true;}return false;}
 protected void onDestroy(){seeker.shutdownNow();super.onDestroy();}
 // ---- a card
 Thumb thumb(Film f){Thumb t=new Thumb(f.video());t.length(f.length);if(f.sound()||f.page()){t.pic.setImageDrawable(symbol(f.words()?TEXT:f.page()?PAGE:NOTE,30,Color.WHITE));t.pic.setScaleType(ImageView.ScaleType.CENTER);}else t.load(f.uri);return t;}
 /** How long ago, in whole days. */
 static String ago(long time){long d=(System.currentTimeMillis()-time)/86400000L;return d<1?"اليوم":d==1?"أمس":d==2?"قبل يومين":d<=10?"قبل "+d+" أيام":d<30?"قبل "+d+" يومًا":d<60?"قبل شهر":d<90?"قبل شهرين":"قبل "+d/30+(d/30<=10?" أشهر":" شهرًا");}
 String about(Film f,boolean course){String d=f.done&&course?f.sound()?"سمعته":"شاهدته":course?"":when(f.time);return d+(d.isEmpty()||f.size==0?"":"  ·  ")+(f.size>0?Engine.mb(f.size):"");}
 View film(Film f,boolean course){
  LinearLayout card=box(true);card.setPadding(dp(2),dp(10),dp(10),dp(10));card.setMinimumHeight(dp(88));card.setElevation(dp(4));card.setOutlineSpotShadowColor(0x99214168);
  Thumb t=thumb(f);card.addView(t,dp(104),dp(66));
  LinearLayout words=box(false);TextView name=label((course?(f.place+1)+"  ·  ":"")+f.name,16,ink);name.setTypeface(bold);name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);
  TextView info=label(about(f,course),14,secondary());
  boolean left=f.at>0&&f.length>0&&f.at<f.length*950;
  TextView stop=label(left?"وقفت عند "+time(f.at/1000):"",14,orange);if(left||f.done)t.seen(left?f.at/(f.length*1000f):1);
  for(TextView x:left?new TextView[]{name,stop,info}:new TextView[]{name,info}){x.setPadding(dp(2),dp(2),dp(11),dp(2));words.addView(x,-1,-2);}
  card.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  ImageView end=corner(DOTS,"خيارات "+f.name,()->menu(f));card.addView(end,dp(48),dp(48));
  String act=(f.words()?"قراءة ":f.video()||f.sound()?"تشغيل ":"فتح ")+f.name,k=f.uri.toString();
  Runnable paint=()->{
   boolean many=chosen!=null,on=many&&chosen.contains(k);GradientDrawable g=metal(false);
   if(on){g.setColors(night?new int[]{0xe0694a45,0xe04a3540}:new int[]{0xf7ffffff,0xf5ffe6d5});g.setStroke(dp(2),accent);}
   card.setBackground(g);card.setSelected(on);card.setContentDescription(many?f.name:act);
   end.setImageDrawable(many?tick(on):symbol(DOTS,21,secondary()));end.setClickable(!many);end.setImportantForAccessibility(many?View.IMPORTANT_FOR_ACCESSIBILITY_NO:View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
  };
  paint.run();cards.put(k,paint);
  card.setOnClickListener(v->{if(chosen!=null)flip(f);else view(f);});card.setOnLongClickListener(v->{if(chosen!=null)flip(f);else choose(f);return true;});
  return new Swipe(card,()->remove(f));
 }
 void menu(Film f){
  Sheet s=new Sheet(f.name).line(f.words()?TEXT:f.page()?PAGE:PLAY,f.words()?"قراءة":f.video()||f.sound()?"تشغيل":"فتح",ink,()->view(f)).line(SHARE,"مشاركة",ink,()->share(f.uri,f.name,f.type));
  if((f.video()||f.sound())&&!f.url.isEmpty()||Words.get(this,f.url.isEmpty()?f.uri.toString():f.url,f.item)!=null)s.line(TEXT,"الترجمة والنص",ink,()->{
   String key=f.url.isEmpty()?f.uri.toString():f.url;if(Words.get(this,key,f.item)!=null)startActivity(Read.of(this,f.uri,f.name,key,f.item));
   else{words(f);}
  });
  if(f.video())s.line(CUT,"قص وتقسيم",ink,()->{try{startActivity(show(this,f.uri,f.name,f.type,f.url,f.item,f.length).putExtra("cut",true));}catch(Exception e){}});
  if(shrinks(f))s.line(SMALL,"تصغير للإرسال",ink,()->shrink(Collections.singletonList(f)));
  if(f.video())s.line(NOTE,"حفظ الصوت وحده",ink,()->sound(f));
  if(!f.words())s.line(BOX,"فتح بتطبيق آخر",ink,()->open(f.uri,f.type,false));
  s.line(PEN,"تغيير الاسم",ink,()->rename(f)).line(BOX,f.group.isEmpty()?"إلى مجموعة":"نقل إلى مجموعة أخرى",ink,()->into(Collections.singletonList(f)));
  if(Secret.takes(f.type)&&!f.words())s.line(LOCK,"إلى المجلد الخاص",ink,()->hide(f));
  if(!f.url.isEmpty()&&f.item==0&&!f.file)s.line(AGAIN,"تحميله من جديد",ink,()->again(f));
  s.line(BIN,"حذف من الجوال",red(),()->remove(f)).show();
 }
 /** Again from its link, or only its words: both are shown on the home page. */
 void again(Film f){}
 void words(Film f){}
 void sound(Film f){}
 void change(Film f,String name){edit(o->{if(o.optString("uri").equals(f.uri.toString()))o.put("name",name);return true;});}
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
 void remove(Film f){remove(Collections.singletonList(f));}
 /** Out of sight at once; out of the phone when «تراجع» is gone. */
 void remove(List<Film> l){
  if(l.isEmpty())return;hideSnack();List<String> keys=new ArrayList<>();for(Film f:l)keys.add(f.uri.toString());hidden.addAll(keys);gone();
  snack(l.size()==1?"حُذف «"+l.get(0).name+"»":l.size()==2?"حُذف ملفان":"حُذفت "+files(l.size()),"تراجع",()->{hidden.removeAll(keys);gone();},()->{
   Context c=getApplicationContext();
   new Thread(()->{
    Set<String> out=new HashSet<>();ArrayList<Uri> mine=new ArrayList<>();
    for(String k:keys)try{c.getContentResolver().delete(Uri.parse(k),null,null);out.add(k);pictures.remove(k);}
     catch(SecurityException e){mine.add(Uri.parse(k));} // saved by a Sahab that was since removed: Android itself asks
     catch(RuntimeException ignored){}
    edit(o->!out.contains(o.optString("uri")));hidden.removeAll(keys);
    runOnUiThread(()->{
     if(isDestroyed())return;
     if(!mine.isEmpty()&&Build.VERSION.SDK_INT>=30)try{startIntentSenderForResult(MediaStore.createDeleteRequest(getContentResolver(),mine).getIntentSender(),7,null,0,0,0);}catch(Exception ignored){}
     refresh();
    });
   }).start();
  });
 }
 /** Something was hidden or came back. */
 void gone(){films();}
 protected void onActivityResult(int q,int result,Intent i){super.onActivityResult(q,result,i);
  if(q==8&&leaving!=null){JSONObject x=leaving;leaving=null;if(result==RESULT_OK){edit(k->!k.optString("uri").equals(x.optString("was")));hid();return;}Secret.wipe(this,x);snack("بقي مكانه في الأرشيف.",null,null,null);}
  refresh();}
 /** A card that a pull to the left deletes. */
 class Swipe extends FrameLayout{
  final View card;final Runnable out;float x,y;boolean pull;
  final int slop=ViewConfiguration.get(Archive.this).getScaledTouchSlop();
  Swipe(View card,Runnable out){
   super(Archive.this);this.card=card;this.out=out;
   LinearLayout under=box(true);under.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);GradientDrawable g=bg(0xffd63a2f);g.setCornerRadius(dp(R));under.setBackground(g);under.setPadding(dp(20),0,dp(20),0);
   ImageView i=new ImageView(Archive.this);i.setImageDrawable(symbol(BIN,24,Color.WHITE));under.addView(i);TextView t=label("حذف",16,Color.WHITE);t.setTypeface(bold);under.addView(t);under.setVisibility(4);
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
 /** To another phone, or from it. */
 void move(){
  Sheet s=new Sheet("نقل بين جوالين");LinearLayout l=box(true);int[] icon={PUT,GET};String[] word={"إرسال","استلام"},more={"أي شيء من جوالك","من جوال قريب"};
  for(int k=0;k<2;k++){boolean out=k==0;LinearLayout b=box(false);b.setGravity(Gravity.CENTER);b.setBackground(metal(out));b.setPadding(dp(4),dp(14),dp(4),dp(14));b.setMinimumHeight(dp(128));int col=out?Color.WHITE:ink;
   ImageView i=new ImageView(this);i.setImageDrawable(symbol(icon[k],34,col));b.addView(i,dp(40),dp(40));TextView t=label(word[k],17,col);t.setTypeface(bold);t.setGravity(Gravity.CENTER);b.addView(t,-2,-2);TextView d=label(more[k],13,out?0xffffffff:secondary());d.setGravity(Gravity.CENTER);d.setPadding(0,0,0,0);b.addView(d,-1,-2);
   b.setContentDescription(word[k]+"، "+more[k]);b.setOnClickListener(v->{s.dismiss();startActivity(out?Send.of(this,null):Send.get(this));});add(l,b,1);}
  s.view(l).show();
 }
 TextView getButton(){TextView t=button(NEAR,"نقل",false,this::move);t.setContentDescription("نقل بين جوالين فيهما سحاب");t.setPadding(dp(16),0,dp(16),0);return t;}
 /** To a phone near by, or by any other app. */
 void share(List<Film> l){
  if(l.isEmpty())return;if(l.size()==1){share(l.get(0).uri,l.get(0).name,l.get(0).type);return;}
  ArrayList<Uri> u=new ArrayList<>();String[] all=new String[l.size()];String type=l.get(0).type;
  for(Film f:l){all[u.size()]=f.uri.toString();u.add(f.uri);if(!type.equals(f.type))type=type.split("/")[0].equals(f.type.split("/")[0])?type.split("/")[0]+"/*":"*/*";}
  String t=type;
  share(null,files(l.size()),()->startActivity(Send.of(this,l.get(0).uri).putExtra("all",all)),()->{
   try{startActivity(Work.send(u,t));}catch(Exception e){snack("لا يوجد تطبيق يستقبل هذه الملفات.",null,null,null);}
  });
 }
 void share(Uri uri,String name,String type){Film f=null;for(Film x:all)if(x.uri.equals(uri)&&shrinks(x)&&x.size>LIMITS[0])f=x;share(f,name,()->startActivity(Send.of(this,uri)),()->open(uri,type,true));}
 /** big = one that many apps refuse: it is offered smaller. */
 void share(Film big,String name,Runnable close,Runnable far){
  Sheet s=new Sheet(name);LinearLayout l=box(true);
  int[] icon={NEAR,SHARE,SMALL};String[] word={"جوال قريب","تطبيق آخر","أصغر أولًا"},more={"فيه سحاب","واتساب وغيره",big==null?"":Engine.mb(big.size)+" الآن"},full={"إرسال إلى جوال قريب فيه سحاب","مشاركة بتطبيق آخر","تصغير للإرسال"};
  for(int k=0;k<(big==null?2:3);k++){int n=k;boolean hot=k==0;LinearLayout b=box(false);b.setGravity(Gravity.CENTER);b.setBackground(metal(hot));b.setPadding(dp(4),dp(14),dp(4),dp(14));b.setMinimumHeight(dp(128));int col=hot?Color.WHITE:ink;
   ImageView i=new ImageView(this);i.setImageDrawable(symbol(icon[k],34,col));b.addView(i,dp(40),dp(40));TextView t=label(word[k],17,col);t.setTypeface(bold);t.setGravity(Gravity.CENTER);b.addView(t,-2,-2);TextView d=label(more[k],13,hot?0xffffffff:secondary());d.setGravity(Gravity.CENTER);d.setPadding(0,0,0,0);b.addView(d,-2,-2);
   b.setContentDescription(full[k]);b.setOnClickListener(v->{s.dismiss();if(n==2)shrink(Collections.singletonList(big));else (n==0?close:far).run();});add(l,b,1);}
  s.view(l).show();
 }
 /** Where a saved thing opens: the player, the reader, or another app. */
 static Intent show(Context c,Uri uri,String name,String type,String url,int item,long length){
  if(type.startsWith("video")||type.startsWith("audio"))return new Intent(c,Watch.class).setData(uri).putExtra("name",name).putExtra("type",type).putExtra("url",url).putExtra("item",item).putExtra("length",length);
  if(Apps.is(name,type))return Apps.of(c,uri,name);
  if((type.equals("text/plain")||type.equals("application/x-subrip"))&&Words.get(c,url.isEmpty()?uri.toString():url,item)!=null)return Read.of(c,uri,name,url,item);
  return new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
 }
 void view(Film f){if(Play.now!=null&&Play.now.uri.equals(f.uri)&&!Play.playing())Play.play();view(f.uri,f.name,f.type,f.url,f.item,f.length);}
 void view(Uri uri,String name,String type,String url,int item,long length){
  try{startActivity(show(this,uri,name,type,url,item,length));}catch(Exception e){snack("لا يوجد تطبيق يفتح هذا الملف.",null,null,null);}
 }
 void open(Uri uri,String type,boolean share){
  try{startActivity(share?Work.send(uri,type):new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}
  catch(Exception e){snack("لا يوجد تطبيق يفتح هذا الملف.",null,null,null);}
 }
 // ---- smaller, for sending
 static boolean shrinks(Film f){return (f.video()||f.sound())&&f.size>3L<<20;}
 static final long[] LIMITS={16000000,50000000,0};
 /** Which size; the smallest that still looks good is lit. What it will look like is said before it begins. */
 void shrink(List<Film> l){
  long big=0;for(Film f:l)big=Math.max(big,f.size);List<Long> sizes=new ArrayList<>();List<String> names=new ArrayList<>();
  for(long x:LIMITS)if(x==0||x<big*.9){sizes.add(x);names.add(x==0?"نصف الحجم":x/1000000+" م.ب");}
  int[] grade=new int[sizes.size()],side=new int[sizes.size()];int at=-1;boolean sound=l.get(0).sound();
  for(int i=0;i<grade.length;i++){grade[i]=3;side[i]=9999;for(Film f:l){long x=sizes.get(i)==0?f.size/2:sizes.get(i);if(x>=f.size)continue;Edit.Plan p=Edit.plan(x,Math.max(1,f.length),f.video(),true,0);grade[i]=Math.min(grade[i],p.grade);if(f.video())side[i]=Math.min(side[i],p.side);}}
  for(int i=0;i<grade.length;i++)if(at<0&&grade[i]>=2)at=i;if(at<0){at=0;for(int i=0;i<grade.length;i++)if(grade[i]>grade[at])at=i;}
  Sheet s=new Sheet("تصغير للإرسال");s.view(label(l.size()==1?l.get(0).name+"  ·  "+Engine.mb(l.get(0).size):files(l.size()),15,secondary()));
  int[] now={at};TextView say=label("",15,ink);say.setGravity(Gravity.CENTER);say.setMinLines(2);TextView[] go={null};
  Runnable tell=()->{int k=now[0],g=grade[k];String what=sound?"الصوت":"الصورة";
   say.setText((g==0?"لا يكفي لهذا الطول. اختر حجمًا أكبر أو قص منه مقطعًا.":g==1?what+(sound?" أقل صفاءً.":" ضبابية قليلًا."):g==2?what+(sound?" جيد.":" جيدة، أقل وضوحًا من الأصل."):what+(sound?" كما هو تقريبًا.":" واضحة."))+(g==0?"":"\nقد يأخذ دقائق، والأصل يبقى كما هو."));go[0].setEnabled(g>0);go[0].setAlpha(g>0?1:.5f);};
  if(sizes.size()>1){LinearLayout row=box(true);row.addView(seg(names.toArray(),names.toArray(new String[0]),at,i->{now[0]=i;tell.run();}),new LinearLayout.LayoutParams(-1,-2));s.view(row);}
  s.view(say);LinearLayout line=box(true);
  go[0]=button(SMALL,sizes.size()==1?"صغّره إلى النصف":l.size()==1?"صغّره ثم شاركه":"صغّرها",true,()->{
   s.dismiss();stop();long x=sizes.get(now[0]);int n=0;
   for(Film f:l){long y=x==0?f.size/2:x;if(y<f.size&&Work.edit(this,f.uri,Work.file(f.name).trim()+" (مصغّر)",f.type,f.key(),f.item,0,0,y,l.size()==1)!=null)n++;}
   home();if(n==0)snack("هذا الملف في القائمة.",null,null,null);});
  add(line,go[0],2);add(line,button("إلغاء",false,s::dismiss),1);s.view(line);tell.run();s.show();
 }
 /** The page where the work is seen. */
 void home(){}
 // ---- the phone's own room
 static long room(){try{StatFs s=new StatFs(Environment.getExternalStorageDirectory().getPath());return s.getTotalBytes()>0?s.getAvailableBytes():-1;}catch(RuntimeException e){return -1;}}
 /** Said in the archive only when it is close to its end. */
 static boolean low(){long r=room();return r>=0&&r<1L<<30;}
}
