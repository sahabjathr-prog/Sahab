package app.sahab.video;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.text.style.BackgroundColorSpan;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

/** What is said, to be read, searched, copied, kept or sent. */
public class Read extends Look{
 static Intent of(Context c,Uri uri,String name,String url,int item){return new Intent(c,Read.class).setData(uri).putExtra("name",name).putExtra("url",url).putExtra("item",item);}
 String name,url,text="";int item,size,found=-1;Words words;TextView page;ScrollView roll;EditText find;LinearLayout finder;
 public void onCreate(Bundle b){super.onCreate(b);look();render();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);render();}
 void render(){
  look();Intent i=getIntent();name=String.valueOf(i.getStringExtra("name"));url=i.getStringExtra("url");item=i.getIntExtra("item",0);
  words=Words.get(this,url,item);String type=getContentResolver().getType(i.getData());
  boolean own="text/plain".equals(type)||"application/x-subrip".equals(type);
  if(own||words==null)try(InputStream in=getContentResolver().openInputStream(i.getData())){text=new String(in.readAllBytes(),"UTF-8");}catch(Exception|OutOfMemoryError e){text="";}
  if(words!=null&&(text.isEmpty()||!"text/plain".equals(type)))text=words.text();
  if(text.trim().isEmpty())text="تعذّر فتح هذا النص.";
  size=prefs.getInt("letters",19);
  FrameLayout stage=new FrameLayout(this);stage.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);stage.addView(new Sky());
  area=new FrameLayout(this);area.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});stage.addView(area);
  LinearLayout all=box(false);all.setPadding(dp(14),dp(8),dp(14),dp(12));area.addView(all,-1,-1);
  all.addView(top(name),-1,-2);
  LinearLayout tools=box(true);panel(tools);tools.setPadding(dp(4),dp(2),dp(4),dp(2));
  tool(tools,FIND,"بحث في النص",()->{boolean on=finder.getVisibility()!=0;finder.setVisibility(on?0:8);if(on)find.requestFocus();else{find.setText("");}});
  letter(tools,"أ−","تصغير الخط",-2);letter(tools,"أ+","تكبير الخط",2);
  tool(tools,COPY,"نسخ النص",()->{getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(name,text));snack("نُسخ النص.",null,null,null);});
  tool(tools,SHARE,"مشاركة النص",()->startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT,name).putExtra(Intent.EXTRA_TEXT,text.length()>90000?text.substring(0,90000):text),"مشاركة")));
  if(words!=null)tool(tools,DOWN,"حفظ النص",()->keep(this,words,name,url,item));
  add(all,tools,0);
  finder=box(true);panel(finder);finder.setPadding(dp(5),dp(2),dp(4),dp(2));find=field("ابحث عن كلمة");find.setCompoundDrawables(null,null,symbol(FIND,20,secondary()),null);find.setInputType(1);finder.addView(find,new LinearLayout.LayoutParams(0,dp(48),1));
  finder.addView(corner(AGAIN,"التالية",()->look(true)),dp(48),dp(48));finder.setVisibility(8);add(all,finder,0);
  find.addTextChangedListener(new TextWatcher(){public void afterTextChanged(Editable e){found=-1;look(false);}public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}});
  find.setOnEditorActionListener((v,a,e)->{look(true);return true;});
  roll=slim(new ScrollView(this));page=label("",size,ink);page.setGravity(Gravity.RIGHT|Gravity.TOP);page.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);page.setLineSpacing(0,1.45f);page.setTextIsSelectable(true);page.setPadding(dp(16),dp(14),dp(16),dp(18));
  page.setText(text,TextView.BufferType.SPANNABLE);LinearLayout card=box(false);panel(card);roll.addView(page);card.addView(roll,-1,-1);
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,0,1);p.setMargins(dp(3),dp(5),dp(3),dp(5));all.addView(card,p);
  Intent play=film();if(play!=null)add(all,button(PLAY,play.getStringExtra("type").startsWith("audio")?"شغّل الصوت مع النص":"شغّل الفيديو مع النص",true,()->startActivity(play)),0);
  setContentView(stage);
  String w=i.getStringExtra("find");if(w!=null){i.removeExtra("find");finder.setVisibility(0);find.setText(w);page.post(()->look(false));}
 }
 /** The saved video or sound these words belong to. */
 Intent film(){
  if(url==null||url.isEmpty()||words==null)return null;
  try{
   JSONArray a=new JSONArray(prefs.getString("archive","[]"));
   for(int i=a.length()-1;i>=0;i--){
    JSONObject o=a.getJSONObject(i);if(o.has("form")||o.optInt("item")!=item||!Engine.same(o.optString("url")).equals(Engine.same(url)))continue;
    Uri u=Uri.parse(o.optString("uri"));String t;try{t=getContentResolver().getType(u);}catch(RuntimeException e){continue;}
    if(t!=null&&(t.startsWith("video")||t.startsWith("audio")))return Main.show(this,u,o.optString("name"),t,o.optString("url"),item,o.optLong("length"));
   }
  }catch(JSONException ignored){}
  return null;
 }
 void tool(LinearLayout l,int icon,String name,Runnable run){l.addView(corner(icon,name,run),new LinearLayout.LayoutParams(0,dp(48),1));}
 void letter(LinearLayout l,String s,String name,int by){
  TextView t=label(s,18,secondary());t.setTypeface(bold);t.setGravity(Gravity.CENTER);t.setContentDescription(name);t.setBackground(touch());t.setPadding(0,0,0,0);
  t.setOnClickListener(v->{size=Math.max(13,Math.min(35,size+by));prefs.edit().putInt("letters",size).apply();page.setTextSize(size);});l.addView(t,new LinearLayout.LayoutParams(0,dp(48),1));
 }
 /** Lights every place of the word and goes to the next one. */
 void look(boolean next){
  Spannable s=(Spannable)page.getText();for(BackgroundColorSpan x:s.getSpans(0,s.length(),BackgroundColorSpan.class))s.removeSpan(x);
  String w=find.getText().toString().trim();if(w.isEmpty())return;
  List<Integer> at=new ArrayList<>();int[] map=new int[text.length()+1];String low=Words.fold(text,map),k=Words.fold(w,null);if(k.isEmpty())return;List<Integer> end=new ArrayList<>();
  for(int i=low.indexOf(k);i>=0&&at.size()<500;i=low.indexOf(k,i+k.length())){at.add(map[i]);end.add(map[i+k.length()-1]+1);}
  if(at.isEmpty()){if(next)snack("لم أجد هذه الكلمة.",null,null,null);return;}
  if(next||found<0)found=(found+1)%at.size();
  for(int i=0;i<at.size();i++)s.setSpan(new BackgroundColorSpan(i==found?0xaaff7a1c:0x44ff7a1c),at.get(i),end.get(i),0);
  Layout l=page.getLayout();if(l!=null)roll.smoothScrollTo(0,Math.max(0,l.getLineTop(l.getLineForOffset(at.get(found)))-dp(80)));
 }
 /** Two ways to keep the words as a file of their own. */
 static void keep(Look a,Words w,String name,String url,int item){
  java.util.function.Consumer<String> to=form->{
   try{Words.save(a,name,form,(form.equals("srt")?w.srt():w.text()).getBytes("UTF-8"),url,item);a.snack("حُفظ في الأرشيف وفي مجلد Download/Sahab.",null,null,null);}
   catch(Exception e){a.snack("تعذّر الحفظ.",null,null,null);}
  };
  a.new Sheet("حفظ النص").line(TEXT,"نص للقراءة",a.ink,()->to.accept("txt")).line(CC,"ملف ترجمة لمشغّلات أخرى",a.ink,()->to.accept("srt")).show();
 }
}
