package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.os.*;
import java.util.*;
import java.io.*;
import org.json.*;

public class Worker extends android.app.job.JobService {
 static final String WAIT="Antrean",RUN="Mengunduh",PAUSE="Dijeda",DONE="Selesai",SAVE="Menyimpan";
 static class Job {
  String url,name,id,state,result="";
  boolean busy,recover,sessionOnly;volatile boolean ready;volatile InputStream sessionStream;long due,finished;
  long created=System.currentTimeMillis();
  long original; String folder="Laju";
  volatile String tag="";
  volatile long n,total=-1,speed;
  volatile long until; volatile int version,connections=1,retry;
  File file;
  void closeSession(){InputStream in=sessionStream;sessionStream=null;if(in!=null)new Thread(()->{try{in.close();}catch(IOException ignored){}}).start();}
  void erase(){closeSession();file.delete();Streams.mark(file).delete();new File(file.getPath()+".next").delete();}
  Job(Context c,String u,String s,String key){
   url=u;name=Streams.playlist(u)&&!s.toLowerCase(Locale.ROOT).endsWith(".ts")?s+".ts":s;id=key;state=WAIT;file=new File(c.getFilesDir(),key);n=file.length();
  }
 }
 static ArrayList<Job> jobs=new ArrayList<>();
 static boolean loaded;
 static void load(Context c){
  if(loaded)return;
  loaded=true;
  SharedPreferences data=c.getSharedPreferences("data",0);String raw=data.getString("jobs","[]");
  boolean damaged=false,redacted=false;
  try{
   JSONArray all=new JSONArray(raw);
   for(int i=0;i<all.length();i++)try{
    JSONArray a=all.getJSONArray(i);
    if(!a.getString(2).matches("[A-Za-z0-9_-]{1,128}"))throw new JSONException("Invalid task ID");
    Job j=new Job(c,a.getString(0),a.getString(1),a.getString(2));
    j.original=a.optLong(13,0);j.total=a.optLong(7,-1);j.folder=a.optString(8,"Laju");j.created=a.optLong(6,i);j.result=a.getString(3);j.tag=a.getString(4);
    j.recover=a.optBoolean(11,false);j.ready=a.optBoolean(12,false)&&j.file.isFile()&&j.file.length()==a.optLong(5,-1);j.finished=a.optLong(10,0);j.due=a.optLong(9,0);j.sessionOnly=a.optBoolean(14,false);
    if(j.result.isEmpty()){if(j.sessionOnly&&!j.ready){j.due=0;j.recover=false;j.erase();j.n=0;j.state="Gagal • Buka tautan di browser lagi";}else j.state=j.due>0?Timed.scheduled(j.due):PAUSE;}
    else{j.state=DONE;j.n=a.getLong(5);if(!j.url.startsWith("local://")){String safe=BrowserPolicy.persistedUrl(j.url);redacted|=!safe.equals(j.url)||!j.tag.isEmpty();j.url=safe;j.tag="";}}
    jobs.add(j);
   }catch(Exception e){damaged=true;android.util.Log.w("LajuQueue","Invalid entry "+i);}
  }catch(Exception e){damaged=true;android.util.Log.w("LajuQueue","Invalid queue data");}
  if(damaged&&!data.contains("jobs_recovery_backup"))data.edit().putString("jobs_recovery_backup",raw).commit();
  if(redacted&&!damaged)persist(c);
 }
 static void persist(Context c){
  JSONArray a=new JSONArray();
  for(Job j:jobs)a.put(new JSONArray().put(j.url).put(j.name).put(j.id).put(j.result).put(j.tag).put(j.n).put(j.created).put(j.total).put(j.folder).put(j.due).put(j.finished).put(j.recover||WAIT.equals(j.state)||RUN.equals(j.state)||SAVE.equals(j.state)).put(j.ready).put(j.original).put(j.sessionOnly));
  c.getSharedPreferences("data",0).edit().putString("jobs",a.toString()).apply();
 }
 Handler handler=new Handler(Looper.getMainLooper());
 final Set<Job> active=new LinkedHashSet<>();
 boolean closed;
 Notification note(String msg){
  return new Notification.Builder(this,"laju").setContentTitle("Laju").setContentText(msg)
   .setSmallIcon(android.R.drawable.stat_sys_download).setOngoing(true)
   .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).build();
 }
 public int onStartCommand(Intent i,int f,int start){
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("laju","Unduhan",2));
  startForeground(1,note("Menyiapkan unduhan"));
  next();return START_NOT_STICKY;
 }
 void next(){
  if(closed)return;
  int limit=getSharedPreferences("prefs",0).getInt("files",1);
  for(Job j:jobs)if(WAIT.equals(j.state)&&j.due==0&&!active.contains(j)&&QueueRules.slots(limit,(int)jobs.stream().filter(x->x.busy).count())>0){
   if(j.busy){handler.postDelayed(()->{if(!closed)next();},500);continue;}
   active.add(j);j.busy=true;j.recover=!j.sessionOnly;j.state=RUN;j.speed=0;j.retry=0;
   int v=j.version;
   startForeground(1,note(j.name));
   new Thread(()->download(j,v)).start();
  }
  if(active.isEmpty()){for(Job waiting:jobs)if(WAIT.equals(waiting.state)&&waiting.due==0){handler.postDelayed(this::next,1000);return;}stopForeground(true);stopSelf();}else startForeground(1,note(active.size()+" unduhan aktif"));
 }
 void notifyProgress(String msg){getSystemService(NotificationManager.class).notify(1,note(msg));}
 void download(Job j,int v){
  try{
   SharedPreferences prefs=getSharedPreferences("prefs",0);
   if(prefs.getBoolean("wifi",false)){
    android.net.ConnectivityManager manager=getSystemService(android.net.ConnectivityManager.class);
    android.net.Network network=manager.getActiveNetwork();
    android.net.NetworkCapabilities caps=manager.getNetworkCapabilities(network);
    if(network==null||caps==null||!caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI))throw new IOException("Wi-Fi diperlukan");
    Fast.route.set(url->(java.net.HttpURLConnection)network.openConnection(url));
   }
   if(!allowed(this))throw new IOException("Wi-Fi diperlukan");
   final boolean[] lost={false};
   if(!j.ready&&j.sessionOnly){
    InputStream stream=j.sessionStream;if(stream==null)throw new IOException("Buka tautan di browser lagi");
    try(InputStream in=stream;OutputStream out=new FileOutputStream(j.file)){
     Fast.Gate gate=new Fast.Gate(prefs.getInt("limit",0));
     long[] tick={0,0};SessionTransfer.copy(in,out,j.total,()->v==j.version&&allowed(this),n->{j.n=n;long now=SystemClock.elapsedRealtime();if(now-tick[0]>700){if(tick[0]>0)j.speed=(n-tick[1])*1000/(now-tick[0]);tick[0]=now;tick[1]=n;handler.post(()->{if(!closed&&active.contains(j)&&v==j.version)notifyProgress(j.name+" • "+(n/1024)+" KB");});}},gate);
    }finally{j.sessionStream=null;}
   }else if(!j.ready)Fast.fetch(j.url,j.file,j.tag,new Fast.Watch(){
    public void waitUntil(long t){j.until=t;} public void mode(int n,int r){j.connections=n;j.retry=r;j.speed=0;time=0;}
    long time,last;
    volatile long lastCheck;
    public boolean running(){
     long now=SystemClock.elapsedRealtime();
     if(now-lastCheck>250){lastCheck=now;if(!allowed(Worker.this))lost[0]=true;}
     return v==j.version&&!lost[0];
    }
    public void progress(long n,long t,String tag){
     j.n=n;j.total=t;
     long now=SystemClock.elapsedRealtime();
     if(time==0||!tag.equals(j.tag)){j.tag=tag;handler.post(()->persist(Worker.this));time=now;last=n;}
     if(now-time>=700){j.speed=(n-last)*1000/(now-time);time=now;last=n;
      String msg=j.name+"  "+(t>0?(100*n/t)+"%":(n/1024)+" KB");
      handler.post(()->{if(!closed&&active.contains(j)&&v==j.version)notifyProgress(active.size()>1?active.size()+" unduhan aktif • "+msg:msg);});
     }
    }
   },prefs.getBoolean("single24",false)?1:Math.min(4,prefs.getInt("connections",4)),prefs.getInt("limit",0));
   if(lost[0])throw new IOException("Wi-Fi terputus");
   if(j.version!=v){finish(j,v,null,null);return;}
   j.ready=true;
   handler.post(()->{if(v==j.version){j.state=SAVE;persist(Worker.this);}});
   if(j.file.getUsableSpace()<j.file.length())throw new IOException("Ruang tidak cukup. Kosongkan penyimpanan lalu Lanjut.");
   ContentValues values=new ContentValues();
   values.put("_display_name",j.name);
   j.folder=prefs.getString("folder","Laju");values.put("relative_path","Download/"+j.folder);
   values.put("is_pending",1);
   String mime=URLConnectionHelper.type(j.name);
   values.put("mime_type",mime);
   ContentResolver cr=getContentResolver();
   Uri dest=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
   if(dest==null)throw new IOException("Penyimpanan gagal");
   try{
    try(InputStream in=new FileInputStream(j.file);OutputStream out=cr.openOutputStream(dest)){
     byte[] b=new byte[65536];int k;
     while((k=in.read(b))!=-1){if(v!=j.version)throw new IOException();out.write(b,0,k);}
    }
    values.clear();values.put("is_pending",0);
    if(cr.update(dest,values,null,null)==0)throw new IOException("Gagal menyimpan");
   }catch(Exception e){cr.delete(dest,null,null);throw e;}
   finish(j,v,dest,null);
  }catch(Exception e){
   android.net.ConnectivityManager cm=getSystemService(android.net.ConnectivityManager.class);
   android.net.NetworkCapabilities net=cm.getNetworkCapabilities(cm.getActiveNetwork());
   if(e instanceof IOException&&(!allowed(this)||net==null||!net.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)))finish(j,v,null,"OFFLINE");
   else finish(j,v,null,e.getMessage());
  }finally{Fast.route.remove();}
 }
 void finish(Job j,int v,Uri uri,String error){
  handler.post(()->{
   if(uri!=null){j.recover=false;j.finished=System.currentTimeMillis();j.result=uri.toString();j.state=DONE;j.ready=false;j.tag="";if(!j.url.startsWith("local://"))j.url=BrowserPolicy.persistedUrl(j.url);j.erase();}
   else if(j.version==v)j.state="Gagal • "+(error==null?"Coba lagi":error);
   if(!jobs.contains(j))j.erase();
   if(j.version==v||uri!=null)j.due=0;
   if(!j.sessionOnly&&j.version==v&&"OFFLINE".equals(error)&&jobs.contains(j)&&getSharedPreferences("prefs",0).getBoolean("auto",true)){
    Timed.plan(this,j,System.currentTimeMillis()+30000);
   }
   if(j.sessionOnly&&uri==null&&!j.ready){j.erase();j.n=0;j.recover=false;j.due=0;j.state="Gagal • Buka tautan di browser lagi";}
   j.busy=false;active.remove(j);persist(this);next();
  });
 }
 public void onTimeout(int startId,int type){stopSelf();}
 public void onDestroy(){closed=true;for(Job j:active){j.version++;j.closeSession();j.state=j.due>0?Timed.scheduled(j.due):PAUSE;j.recover=!j.sessionOnly;}persist(this);super.onDestroy();}
 public boolean onStartJob(android.app.job.JobParameters p){return false;}
 public boolean onStopJob(android.app.job.JobParameters p){return false;}
 static boolean allowed(Context c){
  if(!c.getSharedPreferences("prefs",0).getBoolean("wifi",false))return true;
  android.net.ConnectivityManager manager=c.getSystemService(android.net.ConnectivityManager.class);
  android.net.NetworkCapabilities caps=manager.getNetworkCapabilities(manager.getActiveNetwork());
  return caps!=null&&caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI);
 }
 static class URLConnectionHelper{
  static String type(String name){
   if(name.toLowerCase(Locale.ROOT).endsWith(".ts"))return "video/mp2t";
   String s=java.net.URLConnection.guessContentTypeFromName(name);
   return s==null?"application/octet-stream":s;
  }
 }
}
