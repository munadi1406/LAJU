package id.munadi.laju;
import android.content.*;
public class Boot extends BroadcastReceiver{
 public void onReceive(Context c,Intent intent){
  if(!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())||!c.getSharedPreferences("prefs",0).getBoolean("auto",true))return;
  Worker.load(c);
  long time=System.currentTimeMillis()+30000;
  int n=0;
  for(Worker.Job job:Worker.jobs)if(job.recover&&job.due==0&&Worker.PAUSE.equals(job.state)&&n<30){
   job.due=time;job.state=Timed.scheduled(time);n++;
  }
  Worker.persist(c);Timed.scheduleQueue(c);
 }
}
