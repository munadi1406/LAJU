package id.munadi.laju;
import android.media.*;
import android.app.*;
import android.content.*;
import android.os.*;
public class Audio extends Service {
 MediaPlayer player;
 AudioFocusRequest focus;
 AudioManager manager;
 String title;
 boolean ready,testing;
 void result(String msg){
  if(testing)getSharedPreferences("diagnostics",0).edit().putString("audio",msg).apply();
 }
 PendingIntent action(String s){
  return PendingIntent.getService(this,1,new Intent(this,Audio.class).setAction(s),PendingIntent.FLAG_IMMUTABLE);
 }
 void note(){
  Notification.Builder b=new Notification.Builder(this,"audio").setContentTitle(title).setSmallIcon(android.R.drawable.ic_media_play)
   .setContentText(ready?(player.isPlaying()?"Sedang diputar":"Dijeda"):"Menyiapkan audio").setOngoing(true);
  if(ready)b.addAction(android.R.drawable.ic_media_pause,player.isPlaying()?"Jeda":"Lanjut",action("toggle"));
  b.addAction(android.R.drawable.ic_delete,"Stop",action("stop"));
  startForeground(55,b.build());
 }
 void release(){
  if(ready&&testing&&player!=null&&player.isPlaying())result("Dihentikan");
  ready=false;
  if(player!=null){player.release();player=null;}
  if(focus!=null){manager.abandonAudioFocusRequest(focus);focus=null;}
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(i==null||"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  try{
   if("toggle".equals(i.getAction())){
    if(ready){if(player.isPlaying())player.pause();else if(manager.requestAudioFocus(focus)==1)player.start();note();}
    return START_NOT_STICKY;
   }
   release();testing="test".equals(i.getAction());
   title=testing?"Uji nada Laju":i.getStringExtra("title");
   result("Menyiapkan");
   getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("audio","Pemutar Laju",2));
   note();manager=getSystemService(AudioManager.class);
   AudioAttributes a=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build();
   focus=new AudioFocusRequest.Builder(1).setAudioAttributes(a).setOnAudioFocusChangeListener(change->{if(change<0&&ready){player.pause();note();}}).build();
   player=new MediaPlayer();player.setAudioAttributes(a);player.setDataSource(this,testing?android.net.Uri.parse("android.resource://"+getPackageName()+"/raw/nada"):i.getData());
   player.setOnErrorListener((p,x,y)->{ready=false;result("Gagal memutar");stopSelf();return true;});player.setOnCompletionListener(p->{ready=false;result("Pemutaran selesai");stopSelf();});
   player.setOnPreparedListener(p->{if(player==p){ready=true;if(manager.requestAudioFocus(focus)==1){p.start();result("Dimulai");}else result("Fokus audio ditolak");note();}});player.prepareAsync();
  }catch(Exception e){result("Audio gagal dimulai");stopSelf();}
  return START_NOT_STICKY;
 }
 public void onDestroy(){release();super.onDestroy();}
 public IBinder onBind(Intent i){return null;}
}
