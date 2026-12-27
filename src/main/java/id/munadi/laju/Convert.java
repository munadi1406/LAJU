package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.database.Cursor;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.util.concurrent.*;
import org.json.*;
import static id.munadi.laju.Worker.*;
public class Convert extends Service {
 static volatile String status="";
 static volatile int pending,pages,complete;
 static volatile long revision;
 volatile boolean closed;
 ExecutorService pool=Executors.newSingleThreadExecutor();
 Handler ui=new Handler(Looper.getMainLooper());
 static String clean(String s){
  if(s==null)return "file";
  s=s.replaceAll("[^\\p{L}\\p{N}_ .()-]","_").trim();
  if(s.startsWith("."))s="file"+s;
  if(s.isEmpty())s="file";
  return SafeNames.limit(s,65);
 }
 static String name(Context a,Uri u){
  try(Cursor c=a.getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(c!=null&&c.moveToFirst())return c.getString(0);
  }catch(Exception ignored){}
  return "file";
 }
 Notification notice(String msg){
  return new Notification.Builder(this,"convert").setSmallIcon(android.R.drawable.stat_sys_download)
   .setContentTitle("Laju • Konversi offline").setContentText(msg)
   .setContentIntent(PendingIntent.getActivity(this,21,new Intent(this,Main.class).putExtra("convert",true),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build();
 }
 public int onStartCommand(Intent i,int f,int id){
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("convert","Konversi",2));
  startForeground(21,notice("Menyiapkan file"));
  load(this);pending++;
  pool.execute(()->{
   String message;
   try{
    Uri uri=i.getData();String n=name(this,uri);
    if(closed||Thread.currentThread().isInterrupted())return;pages=complete=0;status="Memproses "+n;revision++;
    getSystemService(NotificationManager.class).notify(21,notice(status));
    long[] sizes=new long[2];int count=run(uri,n,i.getStringExtra("fmt"),i.getIntExtra("q",78),sizes,i.getBooleanExtra("compress",false));
    message=sizes[0]>0?Savings.report(sizes[0],sizes[1])+" • "+android.text.format.Formatter.formatFileSize(this,sizes[0])+" → "+android.text.format.Formatter.formatFileSize(this,sizes[1]):count+" file disimpan di Download/Laju/Convert";
   }catch(Throwable e){
    message="Gagal • "+(e instanceof IOException&&e.getMessage()!=null?e.getMessage():"Periksa format dan ruang penyimpanan");
    android.util.Log.e("LajuConvert","Conversion error: "+e.getClass().getSimpleName());
   }
   String text=message;
   ui.post(()->{
    if(closed)return;pending--;if(pending==0){pages=complete=0;status=text;stopForeground(true);stopSelfResult(id);if(getSharedPreferences("prefs",0).getBoolean("notify24",true))getSystemService(NotificationManager.class).notify(22,notice(text));}
    revision++;android.widget.Toast.makeText(this,text,1).show();
   });
  });
  return START_NOT_STICKY;
 }
 int run(Uri uri,String name,String fmt,int q,long[] sizes,boolean compress)throws Exception{
  if(uri==null||!"content".equals(uri.getScheme()))throw new IOException("Pilih file lokal");
  File src=File.createTempFile("input-",".bin",getCacheDir());
  String extension=fmt.substring(fmt.lastIndexOf('_')+1);
  File dst=File.createTempFile("result-","."+extension,getCacheDir());
  try{
   try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(src)){
    MediaTools.copy(in,out,Math.max(0,src.getUsableSpace()-16777216));
   }
   if(src.length()==0)throw new IOException("File kosong");
   if(fmt.equals("unzip")){
    int count=0;long max=Math.min(1073741824L,src.getUsableSpace()/2);
    try(ZipInputStream zin=new ZipInputStream(new FileInputStream(src))){
     ZipEntry e;
     while((e=zin.getNextEntry())!=null){
      if(e.isDirectory())continue;
      if(count>=200)throw new IOException("Batas 200 file tercapai");
      String n=clean(new File(e.getName()).getName());
      try(OutputStream out=new FileOutputStream(dst)){MediaTools.copy(zin,out,max);}
      max-=dst.length();zin.closeEntry();publish(dst,n,0);count++;
     }
    }
    if(count==0)throw new IOException("ZIP kosong atau tidak didukung");
    return count;
   }
   if(fmt.equals("zip")){
    try(ZipOutputStream os=new ZipOutputStream(new FileOutputStream(dst));InputStream in=new FileInputStream(src)){
     os.putNextEntry(new ZipEntry(clean(name)));MediaTools.copy(in,os,Long.MAX_VALUE);os.closeEntry();
    }
   }else if(fmt.startsWith("img_"))MediaTools.image(src,dst,extension,q);
   else if(fmt.startsWith("pdf_"))MediaTools.pdf(src,dst,q,extension.equals("pdf"));
   else if(fmt.startsWith("doc_"))MediaTools.document(src,name,dst,extension);
   else MediaTools.media(src,dst,extension,q);
   if(closed||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
   if(dst.length()==0)throw new IOException("Tidak ada hasil");
   if(compress||fmt.equals("zip")||fmt.equals("pdf_pdf")){sizes[0]=src.length();sizes[1]=dst.length();}
   publish(dst,clean(name.replaceFirst("\\.[^.]+$",""))+"_Laju."+extension,sizes[0]);return 1;
  }finally{src.delete();dst.delete();}
 }
 void publish(File file,String name,long original)throws Exception{
  if(closed||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
  ContentResolver cr=getContentResolver();ContentValues val=new ContentValues();
  val.put("_display_name",name);val.put("relative_path","Download/Laju/Convert");val.put("is_pending",1);
  val.put("mime_type",URLConnectionHelper.type(name));
  Uri u=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,val);
  if(u==null)throw new IOException("Gagal membuat file");
  try{
   try(InputStream in=new FileInputStream(file);OutputStream out=cr.openOutputStream(u)){MediaTools.copy(in,out,Long.MAX_VALUE);}
   val.clear();val.put("is_pending",0);
   if(cr.update(u,val,null,null)==0)throw new IOException("Gagal menyimpan");
  }catch(Exception e){cr.delete(u,null,null);throw e;}
  long length=file.length();String real=name(this,u);String title=real.equals("file")?name:real;
  ui.post(()->{
   Job j=new Job(this,"local://converter",title,UUID.randomUUID().toString());
   j.original=original;j.result=u.toString();j.n=j.total=length;j.finished=j.created;j.folder="Laju/Convert";j.state=DONE;
   jobs.add(j);persist(this);revision++;
  });
 }
 public void onTimeout(int id,int type){stopSelf();}
 public void onDestroy(){closed=true;pool.shutdownNow();com.arthenica.ffmpegkit.FFmpegKit.cancel();pending=pages=complete=0;if(status.startsWith("Memproses")||status.startsWith("Menyiapkan"))status="Konversi dihentikan";revision++;super.onDestroy();}
 public IBinder onBind(Intent intent){return null;}
}
