package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import android.hardware.biometrics.BiometricManager;
class Diagnostics{
 final Main a;
 TextView filters,lock,sound;
 Diagnostics(Main context){a=context;}
 TextView row(LinearLayout p,String s){
  TextView t=a.label(p,s,15,0xff19332c,false);
  t.setPadding(0,a.dp(8),0,a.dp(8));return t;
 }
 void action(LinearLayout p,String label,Runnable task){
  Button button=new Button(a);button.setText(label);button.setAllCaps(false);
  button.setOnClickListener(v->task.run());p.addView(button,-1,-2);
 }
 static String localCheck(Context c)throws Exception{
  java.util.Set<String> rules=AdList.parse(c.getAssets().open("adaway.txt"));
  boolean valid=rules.size()>500&&Shield.navigation("example.org","ads.doubleclick.net",true)==2&&
   Shield.navigation("example.org","other.example",true)==1&&Shield.navigation("example.org","example.org",true)==0&&
   !Shield.block("notdoubleclick.net",false,true);
  return (valid?"Lulus simulasi • ":"Periksa filter • ")+rules.size()+" domain bawaan";
 }
 static String authStatus(Context c){
  try{
   BiometricManager manager=c.getSystemService(BiometricManager.class);
   int code=Build.VERSION.SDK_INT>=30?manager.canAuthenticate(15):manager.canAuthenticate();
   if(code==0)return "Biometrik tersedia";
   if(code==11)return "Biometrik belum didaftarkan";
   if(code==12)return "Sensor tidak tersedia";
   return "Biometrik belum siap ("+code+")";
  }catch(Exception e){return "Status biometrik tidak diketahui";}
 }
 void show(){
  ScrollView scroll=new ScrollView(a);
  LinearLayout p=a.box(null,false,18);p.setBackgroundColor(0xfff5f8f6);scroll.addView(p);
  a.label(p,"AdBlock",17,0xff10372a,true);
  filters=row(p,"Membaca daftar lokal…");
  a.label(p,"Kunci perangkat",17,0xff10372a,true);
  lock=row(p,authStatus(a)+" • "+(a.getSystemService(KeyguardManager.class).isDeviceSecure()?"Kunci layar aktif":"Belum ada kunci layar"));
  action(p,"Uji autentikasi",()->a.locker.unlock(()->lock.setText("Autentikasi perangkat berhasil")));
  a.label(p,"Audio latar belakang",17,0xff10372a,true);
  sound=row(p,"Putar nada lalu tekan Home. Nada akan berhenti sendiri setelah 15 detik. Audio Laju yang sedang diputar akan diganti.");
  action(p,"Putar nada 15 detik",()->{
   if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
   a.startForegroundService(new Intent(a,Audio.class).setAction("test"));
   sound.setText("Tekan Home dan dengarkan nada selama 15 detik. Buka kembali Diagnostik untuk melihat hasil pemutar.");
  });
  action(p,"Hentikan nada",()->a.stopService(new Intent(a,Audio.class)));
  row(p,"Status pemutar • "+a.getSharedPreferences("diagnostics",0).getString("audio","Belum diuji"));
  row(p,"Android "+Build.VERSION.RELEASE+" • "+a.size(a.getFilesDir().getUsableSpace())+" tersedia");
  AlertDialog box=new AlertDialog.Builder(a).setTitle("Diagnostik Laju").setView(scroll).setPositiveButton("Tutup",null).show();
  new Thread(()->{
   String info;
   try{info=localCheck(a);}catch(Exception ex){info="Daftar tidak dapat dibaca";}
   String result=info;
   a.runOnUiThread(()->{if(box.isShowing())filters.setText(result);});
  }).start();
 }
}
