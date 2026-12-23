package id.munadi.laju;
import android.app.job.*;
import android.content.*;
import android.os.*;
public class Timed extends Worker {
 JobParameters params;
 static void cancel(Context c,Job j){
  if(j.due==0)return;
  j.due=0;
  c.getSystemService(JobScheduler.class).cancel(j.id.hashCode()&Integer.MAX_VALUE);
 }
 static void plan(Context c,Job j,long time){
  try{schedule(c,j,time);}catch(RuntimeException ex){
   j.due=0;j.state=PAUSE;persist(c);
   android.widget.Toast.makeText(c,"Jadwal ditolak Android. Tugas dijeda.",1).show();
  }
 }
 static void schedule(Context c,Job j,long time){
  PersistableBundle data=new PersistableBundle();data.putString("key",j.id);
  JobInfo info=new JobInfo.Builder(j.id.hashCode()&Integer.MAX_VALUE,new ComponentName(c,Timed.class))
   .setPersisted(true).setExtras(data).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
   .setMinimumLatency(Math.max(0,time-System.currentTimeMillis())).build();
  if(c.getSystemService(JobScheduler.class).schedule(info)==JobScheduler.RESULT_SUCCESS){
   j.due=time;j.state=scheduled(time);persist(c);
  }else throw new IllegalStateException();
 }
 static String scheduled(long time){return "Terjadwal • "+new java.text.SimpleDateFormat("dd MMM HH:mm",java.util.Locale.getDefault()).format(new java.util.Date(time));}
 public boolean onStartJob(JobParameters p){
  load(this);
  for(Job j:jobs)if(j.id.equals(p.getExtras().getString("key"))&&j.due>0&&!DONE.equals(j.state)){
   if(params!=null||!active.isEmpty()||j.busy||!allowed(this)){
    handler.post(()->jobFinished(p,true));return true;
   }
   params=p;active.add(j);j.busy=true;j.state=RUN;j.speed=0;
   int v=j.version;new Thread(()->download(j,v)).start();return true;
  }
  return false;
 }
 public boolean onStopJob(JobParameters p){
  if(params!=null&&p.getJobId()==params.getJobId()){
   params=null;for(Job j:active)if(j.due>0){j.version++;j.state=scheduled(j.due);}
  }
  return true;
 }
 void next(){
  if(params!=null){
   JobParameters p=params;params=null;jobFinished(p,false);
  }
 }
}
