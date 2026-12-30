package app.sahab.video;
import android.content.*;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.*;
import java.util.*;
import org.json.*;

/** What is said in a video or a sound: kept beside it inside the app, found by its link. */
final class Words{
 int shift;
 final String title,lang;/** Written by Sahab from the sound. */final boolean auto,made;final int[] from,to;final String[] said;
 private Words(JSONObject o)throws JSONException{
  title=o.optString("title");lang=o.optString("lang");auto=o.optBoolean("auto");made=o.optBoolean("made");shift=o.optInt("shift");JSONArray a=o.getJSONArray("lines");int n=a.length();
  from=new int[n];to=new int[n];said=new String[n];
  for(int i=0;i<n;i++){JSONArray l=a.getJSONArray(i);from[i]=Math.max(0,l.getInt(0)+shift);to[i]=Math.max(0,l.getInt(1)+shift);said[i]=l.getString(2);}
 }
 static Words of(JSONObject o)throws JSONException{return new Words(o);}
 /** Another text for one line; none = the line goes. */
 static void fix(Context c,String url,int item,int k,String text)throws Exception{
  File f=file(c,url,item);JSONObject o=new JSONObject(new String(java.nio.file.Files.readAllBytes(f.toPath()),"UTF-8"));JSONArray l=o.getJSONArray("lines");
  if(text.isEmpty())l.remove(k);else l.getJSONArray(k).put(2,text);File n=new File(f.getPath()+".new");java.nio.file.Files.write(n.toPath(),o.toString().getBytes("UTF-8"));
  java.nio.file.Files.move(n.toPath(),f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
 }
 /** Letters made alike for a search: no marks, one alif, one yeh. map[i] = where the i-th letter stood. */
 static String fold(String s,int[] map){
  StringBuilder b=new StringBuilder();
  for(int i=0;i<s.length();i++){
   char c=Character.toLowerCase(s.charAt(i));if(c==0x640||Character.getType(c)==Character.NON_SPACING_MARK||c>=0x200b&&c<=0x200f)continue;
   c=c=='أ'||c=='إ'||c=='آ'||c=='ٱ'?'ا':c=='ى'||c=='ئ'?'ي':c=='ؤ'?'و':c=='ة'?'ه':c>=0x660&&c<=0x669?(char)(c-0x660+'0'):Character.isWhitespace(c)?' ':c;
   if(map!=null&&b.length()<map.length)map[b.length()]=i;b.append(c);
  }
  return b.toString();
 }
 static File file(Context c,String url,int item){
  try{
   byte[] d=java.security.MessageDigest.getInstance("SHA-256").digest((Engine.same(url)+" "+item).getBytes("UTF-8"));
   StringBuilder b=new StringBuilder();for(int i=0;i<10;i++)b.append(String.format(Locale.ROOT,"%02x",d[i]&255));
   return new File(c.getFilesDir(),"words/"+b+".json");
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 static void put(Context c,String url,int item,File f)throws IOException{
  File to=file(c,url,item);to.getParentFile().mkdirs();
  java.nio.file.Files.move(f.toPath(),to.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
 }
 static Words get(Context c,String url,int item){
  if(url==null||url.isEmpty())return null;File f=file(c,url,item);if(!f.exists())return null;
  try{Words w=new Words(new JSONObject(new String(java.nio.file.Files.readAllBytes(f.toPath()),"UTF-8")));return w.said.length==0?null:w;}catch(Exception e){return null;}
 }
 /** Earlier or later than it was written, for a file made for another copy of the film. */
 static void shift(Context c,String url,int item,int ms)throws Exception{
  File f=file(c,url,item);JSONObject o=new JSONObject(new String(java.nio.file.Files.readAllBytes(f.toPath()),"UTF-8"));o.put("shift",ms);
  java.nio.file.Files.write(f.toPath(),o.toString().getBytes("UTF-8"));
 }
 private static int ms(String t){int r=0;String[] p=t.trim().replace(',','.').split("[:.]");int n=p.length-1;for(int i=0;i<n;i++)r=r*60+Integer.parseInt(p[i]);return r*1000+Integer.parseInt((p[n]+"00").substring(0,3));}
 /** A subtitle file from the phone: srt, vtt or ass, in UTF or in the old Arabic letters of Windows. How many lines were read. */
 static int add(Context c,String url,int item,String title,byte[] b)throws Exception{
  String s;
  if(b.length>1&&(b[0]==-1&&b[1]==-2||b[0]==-2&&b[1]==-1))s=new String(b,"UTF-16");
  else try{s=java.nio.charset.StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(b)).toString();}catch(java.nio.charset.CharacterCodingException e){s=new String(b,"windows-1256");}
  s=s.replace("\ufeff","").replace("\r\n","\n").replace('\r','\n');List<JSONArray> all=new ArrayList<>();
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?m)^\\s*((?:\\d+:)?\\d+:\\d+[.,]\\d+)\\s*-->\\s*((?:\\d+:)?\\d+:\\d+[.,]\\d+)[^\\n]*\\n((?:[^\\n]*\\S[^\\n]*(?:\\n|\\z))*)").matcher(s);
  while(m.find())one(all,m.group(1),m.group(2),m.group(3));
  if(all.isEmpty()){m=java.util.regex.Pattern.compile("(?m)^Dialogue:[^,]*,([^,]+),([^,]+),(?:[^,]*,){6}(.*)$").matcher(s);while(m.find())one(all,m.group(1),m.group(2),m.group(3).replaceAll("\\\\[Nnh]"," "));}
  if(all.isEmpty())return 0;
  all.sort((x,y)->x.optInt(0)-y.optInt(0));File f=File.createTempFile("words","",c.getCacheDir());
  java.nio.file.Files.write(f.toPath(),new JSONObject().put("title",title).put("lang","").put("lines",new JSONArray(all)).toString().getBytes("UTF-8"));put(c,url,item,f);return all.size();
 }
 private static void one(List<JSONArray> all,String a,String z,String t){
  t=t.replaceAll("<[^>]*>|\\{[^}]*\\}","").replace("&amp;","&").replace("&lt;","<").replace("&gt;",">").replace("&nbsp;"," ").replaceAll("\\s+"," ").trim();if(t.isEmpty())return;
  try{int x=ms(a);all.add(new JSONArray().put(x).put(Math.max(x+300,ms(z))).put(t));}catch(NumberFormatException ignored){}
 }
 /** The line said at that moment, or the last one before it. */
 int at(long ms){int k=Arrays.binarySearch(from,(int)ms);return k>=0?k:-k-2;}
 /** As paragraphs: a new one after a silence, or at the end of a sentence once it is long. */
 String text(){
  StringBuilder b=new StringBuilder();int start=0;
  for(int i=0;i<said.length;i++){
   if(i>0){
    int size=b.length()-start;char end=b.charAt(b.length()-1);
    boolean stop=".؟?!…".indexOf(end)>=0;
    if(from[i]-to[i-1]>2500&&size>60||stop&&size>260||size>520){b.append("\n\n");start=b.length();}else b.append(' ');
   }
   b.append(said[i]);
  }
  return b.append('\n').toString();
 }
 static String clock(int ms,char dot){return String.format(Locale.ROOT,"%02d:%02d:%02d%c%03d",ms/3600000,ms/60000%60,ms/1000%60,dot,ms%1000);}
 String srt(){
  StringBuilder b=new StringBuilder();
  for(int i=0;i<said.length;i++)b.append(i+1).append('\n').append(clock(from[i],',')).append(" --> ").append(clock(to[i],',')).append('\n').append(said[i]).append("\n\n");
  return b.toString();
 }
 /** The words of a part go with it, counted from its beginning. */
 static void part(Context c,String url,int item,String to,int a,int b){
  Words w=get(c,url,item);if(w==null)return;
  try{
   JSONArray l=new JSONArray();for(int i=0;i<w.said.length;i++)if(b<=0||w.to[i]>a+200&&w.from[i]<b-200)l.put(new JSONArray().put(Math.max(0,w.from[i]-a)).put((b>0?Math.min(b,w.to[i]):w.to[i])-a).put(w.said[i]));
   if(l.length()==0)return;File f=File.createTempFile("words","",c.getCacheDir());
   java.nio.file.Files.write(f.toPath(),new JSONObject().put("title",w.title).put("lang",w.lang).put("auto",w.auto).put("made",w.made).put("lines",l).toString().getBytes("UTF-8"));put(c,to,0,f);
  }catch(Exception ignored){}
 }
 /** The words of a film that lost some of its parts: those that are left, each moved back by what went before it. */
 static void without(Context c,String url,int item,String to,List<int[]> keep){
  Words w=get(c,url,item);if(w==null)return;
  try{
   JSONArray l=new JSONArray();int at=0;
   for(int[] k:keep){for(int i=0;i<w.said.length;i++){int x=Math.max(w.from[i],k[0]),z=Math.min(w.to[i],k[1]);if(z-x>=Math.min(400,(w.to[i]-w.from[i])/2)&&z>x)l.put(new JSONArray().put(x-k[0]+at).put(z-k[0]+at).put(w.said[i]));}if(k[1]==Integer.MAX_VALUE)break;at+=k[1]-k[0];}
   if(l.length()==0)return;File f=File.createTempFile("words","",c.getCacheDir());
   java.nio.file.Files.write(f.toPath(),new JSONObject().put("title",w.title).put("lang",w.lang).put("auto",w.auto).put("made",w.made).put("lines",l).toString().getBytes("UTF-8"));put(c,to,0,f);
  }catch(Exception ignored){}
 }
 /** Into Download/Sahab and the archive. */
 static Uri save(Context c,String title,String form,byte[] bytes,String url,int item)throws Exception{
  ContentResolver cr=c.getContentResolver();ContentValues v=new ContentValues();String type=form.equals("srt")?"application/x-subrip":"text/plain";
  v.put("_display_name",Work.file(title)+"."+form);v.put("mime_type",type);v.put("relative_path","Download/Sahab");
  Uri u=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);if(u==null)throw new IOException();
  try(OutputStream o=cr.openOutputStream(u)){o.write(bytes);}catch(Exception e){cr.delete(u,null,null);throw e;}
  Work.record(c,new JSONObject().put("uri",u.toString()).put("name",title).put("url",url).put("item",item).put("form",form).put("time",System.currentTimeMillis()).put("size",bytes.length));
  return u;
 }
}
