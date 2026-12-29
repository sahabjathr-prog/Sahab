package app.sahab.video;
import android.app.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.net.nsd.*;
import android.net.wifi.WifiManager;
import android.net.wifi.p2p.*;
import android.os.*;
import android.provider.MediaStore;
import java.io.*;
import java.net.*;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** From one Sahab to another without the internet. The phone that receives opens its own Wi-Fi with a name and a key made of six
 digits; the one that sends finds the digits by Bluetooth, by the home network, or by typing them, and goes straight in. The files
 themselves always go over Wi-Fi (`Carry`): Bluetooth is a hundred times slower and would only disturb it. */
public class Near extends Service{
 static final int PORT=47111,OFF=0,FIND=1,WAIT=2,LINK=3,ASKED=4,RUN=5,DONE=6,FAIL=7;
 static class Peer{String code="",name="";InetAddress lan;int port;long seen;}
 /** One that goes, of the archive or from elsewhere in the phone, or one that came. */
 static class Thing extends Carry.Item{Uri uri;ParcelFileDescriptor hold;/** Of an app: its files and its name for Android. */final List<File> parts=new ArrayList<>();String pack="";}
 static int state;static boolean sends;static String why="",code="",other="";static List<Carry.Item> items=new ArrayList<>();
 static final Map<String,Peer> peers=new ConcurrentHashMap<>();static long began,took,speed;
 static final Set<Runnable> ears=new CopyOnWriteArraySet<>();static final Handler main=new Handler(Looper.getMainLooper());
 private static Context app;private static Carry.In in;private static Carry.Out out;private static CompletableFuture<String> answer;
 static void tell(){if(Looper.myLooper()==Looper.getMainLooper())for(Runnable r:ears)r.run();else main.post(Near::tell);}
 private static void to(int s,String w){state=s;why=w;if(s!=RUN&&s!=LINK&&s!=ASKED)loose();tell();}

 /** The last ones that went or came: with whom, how many, how much and when. No file is kept by it. */
 static JSONArray past(Context c){try{return new JSONArray(c.getSharedPreferences("local",0).getString("moved","[]"));}catch(JSONException e){return new JSONArray();}}
 static void note(Context c,boolean out,String who,List<Carry.Item> l,long at){
  if(l.isEmpty())return;boolean pics=true;for(Carry.Item i:l)pics&=i.type.startsWith("image");
  try{JSONArray a=past(c);a.put(new JSONObject().put("out",out).put("who",who.equals("الجوال الآخر")?"":who).put("n",l.size()).put("size",Carry.total(l)).put("name",l.get(0).name).put("pics",pics).put("time",at));while(a.length()>10)a.remove(0);c.getSharedPreferences("local",0).edit().putString("moved",a.toString()).apply();}catch(JSONException e){}
 }

 static String name(Context c){
  String n=android.provider.Settings.Global.getString(c.getContentResolver(),"device_name");return n==null||n.trim().isEmpty()?Build.MODEL:n.trim();
 }
 static String[] rights(){
  if(Build.VERSION.SDK_INT>=33)return new String[]{"android.permission.NEARBY_WIFI_DEVICES","android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_ADVERTISE","android.permission.BLUETOOTH_CONNECT"};
  if(Build.VERSION.SDK_INT>=31)return new String[]{"android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_COARSE_LOCATION","android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_ADVERTISE","android.permission.BLUETOOTH_CONNECT"};
  return new String[]{"android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_COARSE_LOCATION"};
 }
 static boolean may(Context c,String r){return c.checkSelfPermission(r)==PackageManager.PERMISSION_GRANTED;}
 static boolean direct(Context c){return may(c,Build.VERSION.SDK_INT>=33?"android.permission.NEARBY_WIFI_DEVICES":"android.permission.ACCESS_FINE_LOCATION");}
 static boolean wifi(Context c){WifiManager w=c.getSystemService(WifiManager.class);return w!=null&&w.isWifiEnabled();}
 static boolean tooth(Context c){try{BluetoothManager b=c.getSystemService(BluetoothManager.class);return b!=null&&b.getAdapter()!=null&&b.getAdapter().isEnabled();}catch(RuntimeException e){return false;}}
 /** Before Android 13 the search needs the phone's location switch to be on, though Sahab never asks where it is. */
 static boolean place(Context c){if(Build.VERSION.SDK_INT>=33)return true;android.location.LocationManager l=c.getSystemService(android.location.LocationManager.class);return l==null||l.isLocationEnabled();}

 // ---- receiving
 static void receive(Context c){
  if(state==RUN||state==ASKED||state==LINK||state==WAIT&&in!=null)return;
  end();app=c.getApplicationContext();sends=false;items=new ArrayList<>();other="";
  code=String.format(Locale.ROOT,"%06d",new java.security.SecureRandom().nextInt(1000000));
  ServerSocket door;
  try{door=new ServerSocket();door.setReuseAddress(true);door.bind(new InetSocketAddress(PORT),32);}catch(IOException e){to(FAIL,"تعذّر الاستلام الآن. أعد المحاولة بعد لحظات.");return;}
  in=new Carry.In(door,code,shelf);group(true);shine();offer(door.getLocalPort());to(WAIT,"");
 }
 private static final Carry.Shelf shelf=new Carry.Shelf(){
  public String ask(String from,List<Carry.Item> l){
   StatFs s=new StatFs(Environment.getExternalStorageDirectory().getPath());if(s.getAvailableBytes()<Carry.total(l)+(200L<<20))return "space";
   CompletableFuture<String> a=new CompletableFuture<>();answer=a;items=l;other=from;main.post(()->to(ASKED,""));
   String r;try{r=a.get(4,TimeUnit.MINUTES);}catch(Exception e){r="no";}
   if(r.isEmpty()){main.post(Near::run);return null;}
   main.post(()->{items=new ArrayList<>();to(WAIT,"");});return r;
  }
  public FileChannel open(int i,Carry.Item it)throws IOException{
   Uri u=room(app,it.name,it.type);Thing t=new Thing();t.uri=u;made.put(i,t);t.hold=app.getContentResolver().openFileDescriptor(u,"rw");if(t.hold==null)throw new IOException();
   return new FileOutputStream(t.hold.getFileDescriptor()).getChannel();
  }
  public void done(List<Carry.Item> l){
   long at=System.currentTimeMillis();
   for(int i=l.size()-1;i>=0;i--){ // the first of them comes to the top of the archive
    Thing t=made.get(i);if(t==null)continue;Carry.Item it=l.get(i);quiet(t);
    try{
     ContentValues v=new ContentValues();v.put("is_pending",0);app.getContentResolver().update(t.uri,v,null,null);
     String key=it.url.isEmpty()?t.uri.toString():it.url;
     if(!it.words.isEmpty()&&Words.get(app,key,it.item)==null){File f=File.createTempFile("words","",app.getCacheDir());java.nio.file.Files.write(f.toPath(),it.words.getBytes("UTF-8"));Words.put(app,key,it.item,f);}
     JSONObject o=new JSONObject().put("uri",t.uri.toString()).put("name",it.name).put("url",it.url).put("item",it.item).put("sound",it.type.startsWith("audio")).put("time",at).put("size",it.size).put("length",it.length);
     if(!it.words.isEmpty()&&(it.type.equals("text/plain")||it.type.equals("application/x-subrip")))o.put("form",it.type.equals("text/plain")?"txt":"srt");
     if(l.size()>3)o.put("group","من "+Work.file(other)); // many at once stay together
     Work.record(app,o);
    }catch(Exception ignored){}
   }
   note(app,false,other,l,at);came=new TreeMap<>(made);made.clear();main.post(()->{took=SystemClock.elapsedRealtime()-began;to(DONE,"");});
  }
  public void lost(){for(Thing t:made.values()){quiet(t);try{app.getContentResolver().delete(t.uri,null,null);}catch(RuntimeException ignored){}}made.clear();main.post(()->{if(state==RUN)to(FAIL,"توقف النقل ولم يكتمل.");});}
 };
 private static final Map<Integer,Thing> made=new ConcurrentHashMap<>();static Map<Integer,Thing> came=new TreeMap<>();
 private static void quiet(Thing t){Carry.quiet(t.hold);}
 static void answer(boolean yes){CompletableFuture<String> a=answer;if(a!=null)a.complete(yes?"":"no");}
 static Uri room(Context c,String name,String type)throws IOException{
  int kind=type.startsWith("video")?0:type.startsWith("audio")?1:type.startsWith("image")?2:3;
  String ext=type.equals("application/x-subrip")?"srt":type.equals("audio/mp4")?"m4a":type.equals("video/x-matroska")?"mkv":android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(type);
  // what Android does not know keeps the ending it came with
  if(type.isEmpty()||type.equals("application/octet-stream")){ext=null;int d=name.lastIndexOf('.');if(d>0&&name.substring(d+1).matches("[A-Za-z0-9]{1,8}")){ext=name.substring(d+1);name=name.substring(0,d);}}
  ContentValues v=new ContentValues();v.put("_display_name",Work.file(name)+(ext==null?"":"."+ext));v.put("mime_type",type.isEmpty()?"application/octet-stream":type);v.put("relative_path",(kind==0?"Movies":kind==1?"Music":kind==2?"Pictures":"Download")+"/Sahab");v.put("is_pending",1);
  Uri u=c.getContentResolver().insert(new Uri[]{MediaStore.Video.Media.EXTERNAL_CONTENT_URI,MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,MediaStore.Images.Media.EXTERNAL_CONTENT_URI,MediaStore.Downloads.EXTERNAL_CONTENT_URI}[kind],v);
  if(u==null)throw new IOException();return u;
 }

 // ---- sending
 static void seek(Context c){
  if(state==RUN||state==LINK)return;
  end();app=c.getApplicationContext();sends=true;peers.clear();other="";scan();browse();to(FIND,"");
 }
 static void send(Peer p,List<Carry.Item> list){
  if(state==LINK||state==RUN)return;
  hush();items=list;for(Carry.Item i:list)i.done.set(0);other=p.name.isEmpty()?"الجوال الآخر":p.name;code=p.code;to(LINK,"");
  Peer peer=p;String me=name(app);
  Carry.Out o=new Carry.Out(()->way(peer),i->{ParcelFileDescriptor f=app.getContentResolver().openFileDescriptor(((Thing)list.get(i)).uri,"r");if(f==null)throw new IOException();return new ParcelFileDescriptor.AutoCloseInputStream(f).getChannel();},p.code,me,list);
  o.patience=60_000_000_000L;out=o;
  new Thread(()->{
   String r=o.run();
   main.post(()->{
    if(out!=o)return;out=null;took=SystemClock.elapsedRealtime()-began;
    if(r.equals("kept")){Apps.wipe(app);note(app,true,other,items,System.currentTimeMillis());to(DONE,"");}
    else to(FAIL,r.equals("no")?"لم يقبل الجوال الآخر.":r.equals("busy")?"الجوال الآخر يستلم من غيرك الآن.":r.equals("space")?"لا تكفي الذاكرة في الجوال الآخر.":r.equals("file")?"تعذّر فتح أحد الملفات.":r.equals("stop")?"أوقفت الإرسال.":o.accepted?"انقطع الاتصال ولم يعد. قرّب الجوالين وأعد المحاولة.":"لم أصل إلى الجوال الآخر. تأكد أنه في صفحة «استلام» وأن الواي فاي مفتوح فيهما.");
   });
  },"sahab-send").start();
  main.postDelayed(watch,200);
 }
 /** While linking: has the other phone said yes? */
 private static final Runnable watch=new Runnable(){public void run(){Carry.Out o=out;if(o==null||state!=LINK)return;if(o.accepted)Near.run();else main.postDelayed(this,100);}};
 private static void run(){began=SystemClock.elapsedRealtime();speed=0;slow=false;freq=-1;home=0;hush();to(RUN,"");lock();main.removeCallbacks(meter);main.post(meter);try{app.startForegroundService(new Intent(app,Near.class));}catch(RuntimeException ignored){}}
 private static long[] past=new long[6];private static int turn;
 private static final Runnable meter=new Runnable(){public void run(){
  if(state!=RUN){turn=0;return;}
  long m=Carry.moved(items);if(turn==0)Arrays.fill(past,m);int k=turn%past.length;speed=Math.max(0,(m-past[k])*1000/(Math.min(Math.max(turn,1),past.length)*500L));past[k]=m;turn++;
  Carry.In i=in;if(!sends&&i!=null&&System.nanoTime()-i.last>(m==0?30_000_000_000L:240_000_000_000L)){i.drop(true);}
  if(self!=null&&turn%2==0)self.getSystemService(NotificationManager.class).notify(3,self.card());
  if(turn%3==1)road();
  tell();main.postDelayed(this,500);
 }};
 // ---- which way it goes, and why it may be slow
 /** Megahertz of the phones' own Wi-Fi (0 = not that way, -1 = unknown) and of another Wi-Fi this phone is in as well (0 = none). */
 static volatile int freq,home;static boolean slow;
 private static void road(){
  WifiManager w=app.getSystemService(WifiManager.class);try{home=w==null?0:Math.max(0,w.getConnectionInfo().getFrequency());}catch(RuntimeException e){home=0;}
  if(sends&&owner==null||air==null||channel==null)freq=0;
  else try{air.requestGroupInfo(channel,g->freq=g==null||!sends&&g.getClientList().isEmpty()?0:g.getFrequency()>0?g.getFrequency():-1);}catch(RuntimeException e){freq=-1;}
  long s=SystemClock.elapsedRealtime()-began;if(s>5000&&speed>0)slow|=speed<25L<<20;
 }
 /** The way in a few words; and when it is slow, what stands in it, or "". */
 static String[] way(int freq,int home,boolean slow){
  String s=freq==0?"عبر الشبكة التي تجمع الجوالين":"اتصال مباشر"+(freq>=5925?"  ·  6 جيجا":freq>=4900?"  ·  5 جيجا":freq>0?"  ·  2.4 جيجا":"");
  boolean two=freq>0&&home>0&&home!=freq;
  return new String[]{s,!slow?"":two?"جوالك في شبكة واي فاي أخرى أيضًا، وهذا يبطئ النقل. افصل تلك الشبكة وأبقِ الواي فاي نفسه يعمل.":freq==0?"لم يتصل الجوالان مباشرة، فكل ملف يمر بجهاز الشبكة أولًا.":freq>0&&freq<4900?"شبكة 2.4 جيجا أبطأ، ولم يفتح جوال الاستلام شبكة 5 جيجا.":"قرّب الجوالين أكثر، وأبعدهما عن الأجسام المعدنية."};
 }
 /** The way to the other phone: its own Wi-Fi first, else the network both are on. Called from the sending threads. */
 private static final Object road=new Object();private static volatile InetAddress owner;
 private static Socket way(Peer p)throws IOException{
  InetAddress a=owner;if(a!=null)try{return line(a,PORT,2500);}catch(IOException e){}
  synchronized(road){
   if(owner!=a&&owner!=null)return line(owner,PORT,4000);
   owner=null;
   if(p.lan!=null&&!(direct(app)&&wifi(app)))return line(p.lan,p.port,4000);
   a=join(p.code,p.lan!=null?14:24);if(a!=null){owner=a;IOException last=null;for(int i=0;i<4;i++)try{return line(a,PORT,3000);}catch(IOException e){last=e;SystemClock.sleep(300);}throw last;}
   if(p.lan!=null)return line(p.lan,p.port,4000);
   throw new ConnectException();
  }
 }
 private static Socket line(InetAddress a,int port,int ms)throws IOException{Socket s=new Socket();try{s.connect(new InetSocketAddress(a,port),ms);return s;}catch(IOException e){Carry.quiet(s);throw e;}}

 // ---- Wi-Fi from phone to phone
 private static WifiP2pManager air;private static WifiP2pManager.Channel channel;
 private static boolean radio(){
  if(!direct(app)||!wifi(app))return false;
  if(air==null)air=(WifiP2pManager)app.getSystemService(Context.WIFI_P2P_SERVICE);if(air==null)return false;
  if(channel==null)channel=air.initialize(app,Looper.getMainLooper(),()->channel=null);return channel!=null;
 }
 private static WifiP2pConfig.Builder key(String code){return new WifiP2pConfig.Builder().setNetworkName("DIRECT-SH-"+code).setPassphrase("sahab-"+code+"-jathr");}
 static boolean own; // the phone's own Wi-Fi is up
 private static final class Then implements WifiP2pManager.ActionListener{final Runnable ok,no;Then(Runnable ok,Runnable no){this.ok=ok;this.no=no;}public void onSuccess(){ok.run();}public void onFailure(int r){no.run();}}
 private static void group(boolean fast){
  own=false;if(!radio())return;String mine=code;Carry.In me=in;
  Runnable make=()->{if(in!=me)return;try{
   air.createGroup(channel,key(mine).setGroupOperatingBand(fast?WifiP2pConfig.GROUP_OWNER_BAND_5GHZ:WifiP2pConfig.GROUP_OWNER_BAND_AUTO).build(),new Then(()->{own=true;tell();},()->{if(fast&&in==me)main.postDelayed(()->{if(in==me)group(false);},500);}));
  }catch(RuntimeException e){}};
  try{air.removeGroup(channel,new Then(()->main.postDelayed(make,300),make));}catch(RuntimeException e){}
 }
 /** Goes into the other phone's Wi-Fi and waits until it stands. Not on the main thread. */
 private static InetAddress join(String code,int seconds){
  if(!radio())return null;long end=SystemClock.elapsedRealtime()+seconds*1000L;
  boolean[] asked={false};int turn=0;
  while(SystemClock.elapsedRealtime()<end&&out!=null&&!out.stop){
   CompletableFuture<InetAddress> f=new CompletableFuture<>();
   try{air.requestConnectionInfo(channel,i->f.complete(i!=null&&i.groupFormed&&!i.isGroupOwner?i.groupOwnerAddress:null));}catch(RuntimeException e){return null;}
   try{InetAddress a=f.get(3,TimeUnit.SECONDS);if(a!=null&&asked[0])return a;if(a!=null){air.removeGroup(channel,null);SystemClock.sleep(400);}}catch(Exception ignored){}
   if(turn++%16==0)try{air.connect(channel,key(code).build(),new Then(()->asked[0]=true,()->{}));}catch(RuntimeException e){return null;}
   SystemClock.sleep(400);
  }
  return null;
 }

 // ---- finding each other: Bluetooth calls out the digits and the name
 private static final ParcelUuid DIGITS=ParcelUuid.fromString("00005ab5-0000-1000-8000-00805f9b34fb"),NAME=ParcelUuid.fromString("00005ab6-0000-1000-8000-00805f9b34fb");
 private static BluetoothLeAdvertiser caller;private static BluetoothLeScanner ear;
 private static final AdvertiseCallback called=new AdvertiseCallback(){};
 static byte[] brief(String s,int most){byte[] b=s.getBytes(java.nio.charset.StandardCharsets.UTF_8);int n=Math.min(most,b.length);while(n<b.length&&n>0&&(b[n]&0xc0)==0x80)n--;return Arrays.copyOf(b,n);}
 private static BluetoothAdapter blue(String right){
  if(!tooth(app)||Build.VERSION.SDK_INT>=31&&!may(app,right))return null;return app.getSystemService(BluetoothManager.class).getAdapter();
 }
 private static void shine(){
  try{
   BluetoothAdapter b=blue("android.permission.BLUETOOTH_ADVERTISE");if(b==null)return;caller=b.getBluetoothLeAdvertiser();if(caller==null)return;
   caller.startAdvertising(new AdvertiseSettings.Builder().setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY).setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH).setConnectable(false).build(),
    new AdvertiseData.Builder().addServiceData(DIGITS,java.nio.ByteBuffer.allocate(4).putInt(Integer.parseInt(code)).array()).build(),
    new AdvertiseData.Builder().addServiceData(NAME,brief(name(app),26)).build(),called);
  }catch(RuntimeException e){}
 }
 private static final ScanCallback heard=new ScanCallback(){
  public void onScanResult(int t,ScanResult r){
   ScanRecord d=r.getScanRecord();byte[] c=d==null?null:d.getServiceData(DIGITS);if(c==null||c.length!=4)return;int n=java.nio.ByteBuffer.wrap(c).getInt();if(n<0||n>999999)return;
   byte[] name=d.getServiceData(NAME);meet(String.format(Locale.ROOT,"%06d",n),name==null?"":new String(name,java.nio.charset.StandardCharsets.UTF_8),null,0);
  }
  public void onBatchScanResults(List<ScanResult> l){for(ScanResult r:l)onScanResult(0,r);}
 };
 private static void scan(){
  try{
   BluetoothAdapter b=blue("android.permission.BLUETOOTH_SCAN");if(b==null)return;ear=b.getBluetoothLeScanner();if(ear==null)return;
   ear.startScan(null,new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),heard);
  }catch(RuntimeException e){}
 }
 private static void meet(String code,String name,InetAddress lan,int port){
  main.post(()->{
   if(state!=FIND)return;Peer p=peers.get(code);boolean fresh=p==null;if(fresh){if(peers.size()>30)return;p=new Peer();p.code=code;peers.put(code,p);}
   p.seen=SystemClock.elapsedRealtime();boolean say=fresh||p.name.isEmpty()&&!name.isEmpty();if(p.name.length()<name.length())p.name=name;if(lan!=null){p.lan=lan;p.port=port;}if(say)tell();
  });
 }
 /** Those that no longer call. */
 static void forget(){long n=SystemClock.elapsedRealtime();boolean gone=false;for(Peer p:peers.values())if(p.lan==null&&n-p.seen>12000){peers.remove(p.code);gone=true;}if(gone)tell();}

 // ---- and the network of the house
 private static NsdManager house;private static NsdManager.RegistrationListener sign;private static NsdManager.DiscoveryListener look;private static WifiManager.MulticastLock hear;
 private static void offer(int port){
  try{
   house=app.getSystemService(NsdManager.class);NsdServiceInfo i=new NsdServiceInfo();i.setServiceName("sahab-"+code+"-"+new String(brief(name(app),45),"UTF-8"));i.setServiceType("_sahab._tcp");i.setPort(port);
   sign=new NsdManager.RegistrationListener(){public void onRegistrationFailed(NsdServiceInfo s,int e){}public void onUnregistrationFailed(NsdServiceInfo s,int e){}public void onServiceRegistered(NsdServiceInfo s){}public void onServiceUnregistered(NsdServiceInfo s){}};
   house.registerService(i,NsdManager.PROTOCOL_DNS_SD,sign);
  }catch(Exception e){sign=null;}
 }
 private static void browse(){
  try{
   WifiManager w=app.getSystemService(WifiManager.class);if(w!=null){hear=w.createMulticastLock("sahab");hear.acquire();}
   house=app.getSystemService(NsdManager.class);Deque<NsdServiceInfo> line=new ArrayDeque<>();boolean[] busy={false};
   look=new NsdManager.DiscoveryListener(){
    public void onStartDiscoveryFailed(String t,int e){}public void onStopDiscoveryFailed(String t,int e){}public void onDiscoveryStarted(String t){}public void onDiscoveryStopped(String t){}
    public void onServiceLost(NsdServiceInfo i){String[] p=part(i);if(p!=null)main.post(()->{if(state==FIND){Peer x=peers.get(p[0]);if(x!=null)x.lan=null;}});}
    public void onServiceFound(NsdServiceInfo i){if(part(i)!=null)main.post(()->{line.add(i);next();});}
    // Android can ask for one address at a time
    void next(){
     if(busy[0]||line.isEmpty()||look!=this)return;busy[0]=true;
     try{house.resolveService(line.poll(),new NsdManager.ResolveListener(){
      public void onResolveFailed(NsdServiceInfo i,int e){main.post(()->{busy[0]=false;next();});}
      public void onServiceResolved(NsdServiceInfo i){String[] p=part(i);if(p!=null&&i.getHost()!=null)meet(p[0],p[1],i.getHost(),i.getPort());main.post(()->{busy[0]=false;next();});}
     });}catch(RuntimeException e){busy[0]=false;}
    }
   };
   house.discoverServices("_sahab._tcp",NsdManager.PROTOCOL_DNS_SD,look);
  }catch(RuntimeException e){look=null;}
 }
 private static String[] part(NsdServiceInfo i){String n=i.getServiceName();return n!=null&&n.matches("(?s)sahab-\\d{6}-.*")?new String[]{n.substring(6,12),n.substring(13)}:null;}

 // ---- closing
 /** The searching and calling stop as soon as the files move: they share the antenna. */
 private static void hush(){
  try{if(caller!=null)caller.stopAdvertising(called);}catch(RuntimeException ignored){}caller=null;
  try{if(ear!=null)ear.stopScan(heard);}catch(RuntimeException ignored){}ear=null;
  try{if(house!=null&&sign!=null)house.unregisterService(sign);}catch(RuntimeException ignored){}sign=null;
  try{if(house!=null&&look!=null){NsdManager.DiscoveryListener l=look;look=null;house.stopServiceDiscovery(l);}}catch(RuntimeException ignored){}look=null;
  if(hear!=null&&hear.isHeld())hear.release();hear=null;
 }
 private static PowerManager.WakeLock wake;private static WifiManager.WifiLock high;
 private static void lock(){
  if(wake==null){wake=app.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"sahab:send");wake.setReferenceCounted(false);}wake.acquire(3*3600000L);
  WifiManager w=app.getSystemService(WifiManager.class);if(w!=null){if(high==null){high=w.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF,"sahab");high.setReferenceCounted(false);}high.acquire();}
 }
 private static void loose(){if(wake!=null&&wake.isHeld())wake.release();if(high!=null&&high.isHeld())high.release();if(self!=null){self.stopForeground(true);self.stopSelf();}}
 static boolean busy(){return state==LINK||state==RUN||state==ASKED;}
 /** Stops everything and gives the phone's Wi-Fi back. */
 static void end(){
  if(app==null)return;answer(false);hush();Carry.Out o=out;out=null;if(o!=null)o.stop();Carry.In i=in;in=null;state=OFF;if(i!=null)new Thread(i::close).start();
  owner=null;own=false;loose();
  if(air!=null&&channel!=null){WifiP2pManager.Channel c=channel;try{air.cancelConnect(c,null);}catch(RuntimeException ignored){}
   main.postDelayed(()->{if(state==OFF||state==FIND)try{air.removeGroup(c,null);}catch(RuntimeException ignored){}},o!=null?600:0);}
  tell();
 }

 // ---- so that Android leaves it alone while the screen is off
 private static Near self;
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){super.onCreate();self=this;NotificationChannel c=new NotificationChannel("near","النقل بين الجوالين",NotificationManager.IMPORTANCE_LOW);c.setShowBadge(false);getSystemService(NotificationManager.class).createNotificationChannel(c);}
 public void onDestroy(){self=null;super.onDestroy();}
 Notification card(){
  long all=Carry.total(items),m=Carry.moved(items);int p=(int)(m*100/Math.max(1,all));
  return new Notification.Builder(this,"near").setSmallIcon(sends?android.R.drawable.stat_sys_upload:android.R.drawable.stat_sys_download).setColor(0xffff622c).setShowWhen(false).setOngoing(true).setOnlyAlertOnce(true)
   .setContentTitle(sends?"يرسل إلى "+other:"يستلم من "+other).setContentText(p+"%  ·  "+Engine.mb(m)+" من "+Engine.mb(all)).setProgress(100,p,false)
   .setContentIntent(PendingIntent.getActivity(this,30,new Intent(this,Send.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build();
 }
 public int onStartCommand(Intent i,int f,int id){
  startForeground(3,card(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);if(state!=RUN){stopForeground(true);stopSelf();}return START_NOT_STICKY;
 }
 public void onTimeout(int id,int type){end();}
}
