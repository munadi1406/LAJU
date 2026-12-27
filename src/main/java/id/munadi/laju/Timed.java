package id.munadi.laju;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.*;
import java.util.*;
/** One system job for due queue entries, rather than one job per file. */
public class Timed extends Worker {
 private static final int QUEUE_ID=0x4c414a55;
 private static final int NOTICE_ID=27;
 private static Timed running;
 JobParameters params;
 static void cancel(Context c,Job j){
  if(j.due==0)return;
  j.due=0;
  scheduleQueue(c);
 }
 static void plan(Context c,Job j,long time){
  j.due=time;j.state=scheduled(time);persist(c);
  scheduleQueue(c);
 }
 static void scheduleQueue(Context c){
  if(running!=null&&running.params!=null)return;
  JobScheduler scheduler=c.getSystemService(JobScheduler.class);
  if(scheduler==null)return;
  long earliest=Long.MAX_VALUE;
  for(Job j:jobs)if(j.due>0&&!DONE.equals(j.state))earliest=Math.min(earliest,j.due);
  // Remove pending per-file jobs from older versions of LAJU.
  for(JobInfo old:scheduler.getAllPendingJobs())if(old.getService().getClassName().equals(Timed.class.getName())&&old.getId()!=QUEUE_ID)scheduler.cancel(old.getId());
  if(earliest==Long.MAX_VALUE){scheduler.cancel(QUEUE_ID);return;}
  JobInfo info=new JobInfo.Builder(QUEUE_ID,new ComponentName(c,Timed.class))
   .setPersisted(true).setRequiredNetworkType(c.getSharedPreferences("prefs",0).getBoolean("wifi",false)?JobInfo.NETWORK_TYPE_UNMETERED:JobInfo.NETWORK_TYPE_ANY)
   .setMinimumLatency(Math.max(1000,earliest-System.currentTimeMillis())).build();
  try{
   if(scheduler.schedule(info)!=JobScheduler.RESULT_SUCCESS)throw new IllegalStateException();
  }catch(RuntimeException e){
   android.util.Log.w("LajuQueue","Android rejected queue schedule");
   for(Job j:jobs)if(j.due>0&&!j.busy){j.due=0;j.state=PAUSE;j.recover=true;}
   persist(c);
  }
 }
 static String scheduled(long time){return "Terjadwal • "+new java.text.SimpleDateFormat("dd MMM HH:mm",java.util.Locale.getDefault()).format(new java.util.Date(time));}
 @Override public boolean onStartJob(JobParameters p){
  load(this);
  if(p.getJobId()!=QUEUE_ID){handler.post(()->scheduleQueue(this));return false;}
  if(params!=null)return false;
  params=p;running=this;closed=false;
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("laju","Unduhan",2));
  notifyProgress("Memeriksa antrean terjadwal");
  handler.post(this::next);return true;
 }
 @Override void notifyProgress(String msg){
  if(params==null||closed)return;
  if(Build.VERSION.SDK_INT>=34)setNotification(params,NOTICE_ID,note(msg),JOB_END_NOTIFICATION_POLICY_REMOVE);
  else getSystemService(NotificationManager.class).notify(NOTICE_ID,note(msg));
 }
 @Override void next(){
  if(closed||params==null)return;
  long now=System.currentTimeMillis();
  int max=Math.max(1,Math.min(3,getSharedPreferences("prefs",0).getInt("files",1)));
  int busy=0;for(Job j:jobs)if(j.busy)busy++;
  boolean blocked=false;
  for(Job j:jobs){
   if(j.due==0||j.due>now||DONE.equals(j.state)||active.contains(j))continue;
   if(j.busy||busy>=max||!allowed(this)){blocked=true;continue;}
   active.add(j);j.busy=true;j.recover=true;j.state=RUN;j.speed=0;j.retry=0;busy++;
   int v=j.version;notifyProgress(j.name);new Thread(()->download(j,v)).start();
  }
  if(!active.isEmpty())return;
  // A currently occupied slot or unmet Wi-Fi constraint should not make Android
  // exponentially back off every other queued file.
  if(blocked)for(Job j:jobs)if(j.due>0&&j.due<=now){j.due=now+30000;j.state=scheduled(j.due);}
  persist(this);
  JobParameters old=params;params=null;running=null;
  getSystemService(NotificationManager.class).cancel(NOTICE_ID);
  jobFinished(old,false);handler.post(()->scheduleQueue(this));
 }
 @Override public boolean onStopJob(JobParameters p){
  if(params==null||p.getJobId()!=params.getJobId())return false;
  params=null;running=null;
  for(Job j:active)if(j.due>0){j.version++;j.state=scheduled(j.due);}
  persist(this);
  getSystemService(NotificationManager.class).cancel(NOTICE_ID);
  return true;
 }
 @Override public void onDestroy(){
  if(running==this)running=null;
  getSystemService(NotificationManager.class).cancel(NOTICE_ID);
  super.onDestroy();
 }
}
