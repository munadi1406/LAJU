package id.munadi.laju;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.*;
import android.widget.*;
import android.hardware.biometrics.BiometricPrompt;
import java.io.*;
import java.util.*;
class Locker {
 final Activity a;
 final File dir;
 File pending;
 Locker(Activity owner){a=owner;dir=new File(a.getNoBackupFilesDir(),"private");}
 void message(String text){a.runOnUiThread(()->Toast.makeText(a,text,1).show());}
 void unlock(Runnable task){
  try{
   BiometricPrompt.Builder builder=new BiometricPrompt.Builder(a).setTitle("Konfirmasi identitas di Laju");
   if(Build.VERSION.SDK_INT>=30)builder.setAllowedAuthenticators(15|32768);
   else builder.setDeviceCredentialAllowed(true);
   builder.build().authenticate(new CancellationSignal(),a.getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){if(!a.isFinishing()&&!a.isDestroyed())task.run();}
    public void onAuthenticationError(int code,CharSequence msg){message(msg.toString());}
   });
  }catch(Exception e){message("Siapkan kunci layar perangkat");}
 }
 void copy(InputStream src,OutputStream dest)throws IOException{
  try(InputStream in=src;OutputStream out=dest){
   byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
  }
 }
 void save(Worker.Job job){
  new AlertDialog.Builder(a).setTitle("Buat salinan privat?").setMessage("File asli tetap ada di Download. Salinan berada di penyimpanan internal aplikasi dan hilang jika data aplikasi dihapus.").setNegativeButton("Batal",null)
   .setPositiveButton("Salin",(d,i)->unlock(()->new Thread(()->{
    dir.mkdirs();File tmp=new File(dir,UUID.randomUUID()+".part");
    try{
     copy(a.getContentResolver().openInputStream(Uri.parse(job.result)),new FileOutputStream(tmp));
     if(!tmp.renameTo(new File(dir,System.currentTimeMillis()+"_"+job.name)))throw new IOException();
     message("Salinan privat tersimpan");
    }catch(Exception e){tmp.delete();message("Gagal menyalin file");}
   }).start())).show();
 }
 void show(){
  unlock(()->{
   File[] files=dir.listFiles((d,s)->!s.endsWith(".part")||s.matches("[0-9]+_.*"));
   if(files==null||files.length==0){message("Belum ada salinan. Pilih ••• pada file selesai.");return;}
   String[] names=new String[files.length];for(int i=0;i<files.length;i++)names[i]=files[i].getName().replaceFirst("^[0-9]+_","");
   AlertDialog box=new AlertDialog.Builder(a).setTitle("Ruang privat").setItems(names,(d,i)->{
    new AlertDialog.Builder(a).setTitle(names[i]).setNegativeButton("Batal",null)
     .setPositiveButton("Ekspor",(dlg,k)->{pending=files[i];a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,names[i]),91);})
     .setNeutralButton("Hapus",(dlg,k)->new AlertDialog.Builder(a).setMessage("Hapus permanen salinan privat ini?").setPositiveButton("Hapus",(b,w)->unlock(()->message(files[i].delete()?"Dihapus":"Tidak dapat menghapus"))).setNegativeButton("Batal",null).show()).show();
   }).create();
   box.getWindow().addFlags(8192);box.show();
  });
 }
 void export(Uri dest){
  File f=pending;pending=null;
  if(f==null||dest==null)return;
  unlock(()->new Thread(()->{
   try{copy(new FileInputStream(f),a.getContentResolver().openOutputStream(dest));message("Ekspor selesai");}
   catch(Exception e){message("Ekspor gagal");}
  }).start());
 }
}
