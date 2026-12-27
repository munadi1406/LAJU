package id.munadi.laju;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.*;
import android.widget.*;
import android.hardware.biometrics.BiometricPrompt;
import java.io.*;
import java.util.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.*;
import android.view.WindowManager;
class Locker {
 final Activity a;
 final File dir;
 File pending;
 static final String SUFFIX=".lajuenc",KEY="laju-vault-v1";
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
 void saveState(Bundle b){if(pending!=null)b.putString("vault.pending",pending.getName());}
 void restore(Bundle b){String name=b.getString("vault.pending","");if(!name.isEmpty()&&name.equals(new File(name).getName())&&!name.startsWith("."))pending=new File(dir,name);}
 AlertDialog secure(AlertDialog.Builder b){AlertDialog d=b.create();d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();return d;}
 String title(File f){String n=f.getName().replaceFirst("^[0-9]+_","");return n.endsWith(SUFFIX)?n.substring(0,n.length()-SUFFIX.length()):n;}
 static synchronized javax.crypto.SecretKey key(boolean create)throws Exception{
  KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
  if(store.containsAlias(KEY))return (javax.crypto.SecretKey)store.getKey(KEY,null);
  if(!create)throw new IOException("Kunci privat hilang");
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  KeyGenParameterSpec.Builder b=new KeyGenParameterSpec.Builder(KEY,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
   .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).setUserAuthenticationRequired(true);
  if(Build.VERSION.SDK_INT>=30)b.setUserAuthenticationParameters(60,KeyProperties.AUTH_BIOMETRIC_STRONG|KeyProperties.AUTH_DEVICE_CREDENTIAL);
  else b.setUserAuthenticationValidityDurationSeconds(60);
  gen.init(b.build());return gen.generateKey();
 }
 void encrypt(InputStream input,File tmp)throws Exception{
  try(InputStream in=input;OutputStream os=new FileOutputStream(tmp)){
   Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));
   VaultFormat.encrypt(in,os,(bytes,iv)->c.doFinal(bytes),c.getIV());
  }
 }
 void decrypt(File file,OutputStream dst)throws Exception{
  try(InputStream in=new FileInputStream(file);OutputStream out=dst){
   VaultFormat.decrypt(in,out,(bytes,iv)->{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,iv));return c.doFinal(bytes);});
  }
 }
 void migrate(File file){unlock(()->new Thread(()->{
  File tmp=new File(dir,UUID.randomUUID()+".part"),out=new File(dir,file.getName()+SUFFIX);
  try{if(out.exists())throw new IOException("Salinan terenkripsi sudah ada");encrypt(new FileInputStream(file),tmp);decrypt(tmp,new OutputStream(){public void write(int b){}public void write(byte[] b,int o,int n){}});if(!tmp.renameTo(out))throw new IOException();if(!file.delete())message("Salinan terenkripsi dibuat; file lama masih ada");else message("File lama berhasil dienkripsi");}
  catch(Exception e){tmp.delete();message("Migrasi gagal. File asli tetap aman.");}
 }).start());}
 void save(Worker.Job job){
  secure(new AlertDialog.Builder(a).setTitle("Buat salinan privat?").setMessage("File asli tetap ada di Download. Salinan dienkripsi di penyimpanan internal aplikasi dan hilang jika data aplikasi dihapus.").setNegativeButton("Batal",null)
   .setPositiveButton("Salin",(d,i)->unlock(()->new Thread(()->{
    dir.mkdirs();File tmp=new File(dir,UUID.randomUUID()+".part");
    try{
     encrypt(a.getContentResolver().openInputStream(Uri.parse(job.result)),tmp);
     if(!tmp.renameTo(new File(dir,System.currentTimeMillis()+"_"+job.name+SUFFIX)))throw new IOException();
     message("Salinan privat tersimpan");
    }catch(Exception e){tmp.delete();message("Gagal menyalin file");}
   }).start())));
 }
 void show(){
  unlock(()->{
   File[] files=dir.listFiles((d,s)->!s.endsWith(".part")||s.matches("[0-9]+_.*"));
   if(files==null||files.length==0){message("Belum ada salinan. Pilih ••• pada file selesai.");return;}
   String[] names=new String[files.length];for(int i=0;i<files.length;i++)names[i]=title(files[i])+(files[i].getName().endsWith(SUFFIX)?"":" • belum terenkripsi");
   AlertDialog box=new AlertDialog.Builder(a).setTitle("Ruang privat").setItems(names,(d,i)->{
    AlertDialog.Builder detail=new AlertDialog.Builder(a).setTitle(names[i]).setNegativeButton("Batal",null)
     .setPositiveButton("Ekspor",(dlg,k)->{pending=files[i];a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,title(files[i])),91);})
     .setNeutralButton("Hapus",(dlg,k)->secure(new AlertDialog.Builder(a).setMessage("Hapus permanen salinan privat ini?").setPositiveButton("Hapus",(b,w)->unlock(()->message(files[i].delete()?"Dihapus":"Tidak dapat menghapus"))).setNegativeButton("Batal",null)));
    if(!files[i].getName().endsWith(SUFFIX))detail.setItems(new String[]{"Enkripsi file lama"},(dlg,k)->migrate(files[i]));
    secure(detail);
   }).create();
   box.getWindow().addFlags(8192);box.show();
  });
 }
 void export(Uri dest){
  File f=pending;pending=null;
  if(f==null||dest==null){message("Pilih ulang file privat");return;}
  unlock(()->new Thread(()->{
   try{
    if(f.getName().endsWith(SUFFIX)){
     // Authenticate the whole file before writing externally.
     decrypt(f,new OutputStream(){public void write(int b){}public void write(byte[] b,int off,int len){}});
     decrypt(f,a.getContentResolver().openOutputStream(dest,"wt"));
    }else copy(new FileInputStream(f),a.getContentResolver().openOutputStream(dest,"wt"));
    message("Ekspor selesai");
   }catch(Exception e){try{android.provider.DocumentsContract.deleteDocument(a.getContentResolver(),dest);}catch(Exception ignored){}message("Ekspor gagal");}
  }).start());
 }
}
