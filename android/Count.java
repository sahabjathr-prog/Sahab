package app.sahab.video;
import android.content.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** How many phones use the app. On a day it is used, a phone fetches a file of a few bytes from GitHub, once; GitHub counts how often
 the file was fetched, and nothing else is known. No name, no number of the phone, no link goes with it. tools/users.py reads the counts. */
final class Count{
 static String home=Engine.HOMES[0]+"download/count/";private static boolean busy;
 static void me(Context c){
  Context app=c.getApplicationContext();SharedPreferences p=app.getSharedPreferences("local",0);
  if(p.getInt("count",1)==0||!Engine.online(app))return;
  SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);f.setTimeZone(TimeZone.getTimeZone("UTC"));String day=f.format(new Date());
  String[][] all={{"day",day},{"month",day.substring(0,7)},{"new","1"}};boolean left=false;for(String[] x:all)left|=!x[1].equals(p.getString("count-"+x[0],""));
  synchronized(Count.class){if(!left||busy)return;busy=true;}
  new Thread(()->{
   try{for(String[] x:all)if(!x[1].equals(p.getString("count-"+x[0],""))){Engine.get(home+x[0]+".txt",1024);p.edit().putString("count-"+x[0],x[1]).commit();}}
   catch(Exception e){} // the next time the app is used
   finally{synchronized(Count.class){busy=false;}}
  }).start();
 }
}
