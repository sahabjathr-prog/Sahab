package app.sahab.video;
import android.content.*;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.*;
import java.util.*;
import org.json.*;

/** What is said in a video or a sound: kept beside it inside the app, found by its link. */
final class Words{
 final String title,lang;final boolean auto;final int[] from,to;final String[] said;
 private Words(JSONObject o)throws JSONException{
  title=o.optString("title");lang=o.optString("lang");auto=o.optBoolean("auto");JSONArray a=o.getJSONArray("lines");int n=a.length();
  from=new int[n];to=new int[n];said=new String[n];
  for(int i=0;i<n;i++){JSONArray l=a.getJSONArray(i);from[i]=l.getInt(0);to[i]=l.getInt(1);said[i]=l.getString(2);}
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
