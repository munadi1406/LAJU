package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.net.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import static id.munadi.laju.Worker.*;
class Tools {
 static android.widget.ImageView wordmark(android.content.Context a){android.widget.ImageView v=new android.widget.ImageView(a);v.setImageResource(a.getResources().getIdentifier("axelia_full","drawable",a.getPackageName()));v.setAdjustViewBounds(true);v.setBackgroundColor(0xfff7f8fa);int pad=(int)(20*a.getResources().getDisplayMetrics().density);v.setPadding(pad,pad,pad,pad);v.setContentDescription("AXELIA");return v;}
 final Main a;
 Tools(Main owner){a=owner;}
 void menu(){
  String[] labels={"Statistik unduhan","Ruang privat","Ekspor daftar dan pengaturan","Impor cadangan","Hentikan audio","Pengaturan","Diagnostik","Tentang Laju by Axelia"};
  new AlertDialog.Builder(a).setTitle("Alat Laju").setItems(labels,(d,i)->{
   if(i==0)stats();
   if(i==1)a.locker.show();
   if(i==2)new AlertDialog.Builder(a).setTitle("Ekspor JSON").setMessage("Parameter dan fragmen URL tidak disertakan. Tautan bertoken mungkin perlu diperbarui saat impor. Jalur URL tetap dapat berisi data privat; simpan cadangan secara pribadi.").setPositiveButton("Ekspor",(b,k)->a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,"Laju.json"),92)).setNegativeButton("Batal",null).show();
   if(i==3)a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),93);
   if(i==4)a.stopService(new Intent(a,Audio.class));
   if(i==5)a.settings();
   if(i==6)new Diagnostics(a).show();
   if(i==7)about();
  }).show();
 }
 String version(){try{return a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}catch(Exception e){return "25.0";}}
 void about(){
  new AlertDialog.Builder(a).setTitle("Laju by Axelia").setView(wordmark(a)).setMessage("Versi "+version()+"\n\nPencetus & pengelola proyek\nFathullah Munadi\n\nPengembangan berbantuan AI\nAxelia (ChatGPT)\n\nOpen source • GNU GPL v3\n© 2026 Fathullah Munadi\n\nUnduh, konversi dan kelola file.\nKomponen pihak ketiga memiliki lisensi masing-masing.").setPositiveButton("Tutup",null).setNeutralButton("Lisensi",(d,k)->licenses()).setNegativeButton("GitHub",(d,k)->{
   try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/munadi1406/LAJU")));}catch(Exception e){toast("Tidak ada aplikasi untuk membuka GitHub");}
  }).show();
 }
 void licenses(){
  String[] titles={"GNU GPL v3 — Laju","GNU LGPL v3","Inter — SIL OFL 1.1","Smart Exception — BSD-3-Clause","Guava / Apache-2.0","Atribusi komponen","Lisensi codec dan pustaka native","GeckoView — lisensi dan atribusi","Pustaka Android dan Maven"};
  String[] files={"GPL-3","LGPL-3","Inter-LICENSE.txt","SmartException-LICENSE.txt","Guava-LICENSE.txt","NOTICE.txt"};
  new AlertDialog.Builder(a).setTitle("Lisensi open source").setItems(titles,(d,i)->{
   if(i==6){nativeLicenses();return;}
   if(i==7){geckoLicenses();return;}
   if(i==8){mavenLicenses();return;}
   showLicense(titles[i],files[i]);
  }).setNegativeButton("Tutup",null).show();
 }
 void showLicense(String title,String file){
  try(java.util.Scanner in=new java.util.Scanner(a.getAssets().open(file),"UTF-8").useDelimiter("\\A")){
   new AlertDialog.Builder(a).setTitle(title).setMessage(in.hasNext()?in.next():"").setPositiveButton("Tutup",null).show();
  }catch(Exception e){toast("Lisensi tidak dapat dibuka");}
 }
 void nativeLicenses(){
  String[] names={"cpu-features","dav1d","ffmpeg","ffmpegkit","lame","libiconv","libogg","libvorbis","libvpx","openh264","opus"};
  new AlertDialog.Builder(a).setTitle("Lisensi codec dan pustaka native").setItems(names,(d,i)->showLicense(names[i],"open-source/native/"+names[i]+".txt")).setNegativeButton("Tutup",null).show();
 }
 void mavenLicenses(){
  try{
   String[] files=Arrays.stream(a.getAssets().list("open-source/maven")).filter(x->x.endsWith(".txt")).sorted().toArray(String[]::new);
   String[] titles=Arrays.stream(files).map(x->x.substring(0,x.length()-4)).toArray(String[]::new);
   new AlertDialog.Builder(a).setTitle("Pustaka Android dan Maven").setItems(titles,(d,i)->showLicense(titles[i],"open-source/maven/"+files[i])).setNegativeButton("Tutup",null).show();
  }catch(Exception e){toast("Daftar lisensi tidak dapat dibuka");}
 }
 void geckoLicenses(){
  // Read the license shipped by the actual Gecko engine, without loading an external page.
  new Thread(()->{
   try(java.util.zip.ZipInputStream in=new java.util.zip.ZipInputStream(a.getAssets().open("omni.ja"))){
    java.util.zip.ZipEntry entry;ByteArrayOutputStream buf=new ByteArrayOutputStream();
    boolean found=false;
    while((entry=in.getNextEntry())!=null){
     if(!"chrome/toolkit/content/global/license.html".equals(entry.getName()))continue;
     byte[] block=new byte[8192];int n;
     while((n=in.read(block))!=-1){if(buf.size()+n>2000000)throw new IOException("License too large");buf.write(block,0,n);}
     found=true;break;
    }
    if(!found)throw new IOException("Gecko license missing");
    CharSequence notice=android.text.Html.fromHtml(buf.toString("UTF-8"),android.text.Html.FROM_HTML_MODE_LEGACY);
    a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed())new AlertDialog.Builder(a).setTitle("GeckoView — lisensi dan atribusi").setMessage(notice).setPositiveButton("Tutup",null).show();});
   }catch(Exception e){toast("Lisensi GeckoView tidak dapat dibuka");}
  }).start();
 }
 void stats(){
  Calendar c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
  long today=c.getTimeInMillis();c.set(Calendar.DAY_OF_MONTH,1);
  long day=0,month=0,total=0;int count=0;
  for(Job j:jobs)if(DONE.equals(j.state)){count++;total+=j.n;if(j.finished>=today)day+=j.n;if(j.finished>=c.getTimeInMillis())month+=j.n;}
  new AlertDialog.Builder(a).setTitle("Statistik unduhan").setMessage("Hari ini     "+a.size(day)+"\nBulan ini   "+a.size(month)+"\nSemua      "+a.size(total)+" • "+count+" file\n\nUkuran file selesai dalam riwayat. Waktu selesai dicatat mulai v18. Pemakaian kuota bisa berbeda.").setPositiveButton("Tutup",null).show();
 }
 void toast(String text){a.runOnUiThread(()->Toast.makeText(a,text,1).show());}
 void write(Uri uri){
  try{
   JSONObject obj=new JSONObject();obj.put("format","Laju18");
   JSONArray links=new JSONArray();
   for(Job j:jobs){String safe=BrowserPolicy.persistedUrl(j.url);if(!safe.isEmpty())links.put(safe);}
   obj.put("urls",links);obj.put("connections",a.prefs.getInt("connections",4));obj.put("files",a.prefs.getInt("files",1));
   obj.put("limit",a.prefs.getInt("limit",0));obj.put("wifi",a.prefs.getBoolean("wifi",false));obj.put("auto",a.prefs.getBoolean("auto",true));obj.put("dark",a.dark);
   byte[] data=obj.toString().getBytes("UTF-8");
   if(data.length>4000000){toast("Daftar melebihi 4 MB");return;}
   new Thread(()->{try(OutputStream out=a.getContentResolver().openOutputStream(uri,"wt")){out.write(data);toast("Cadangan disimpan");}catch(Exception e){toast("Gagal menulis cadangan");}}).start();
  }catch(Exception e){toast("Ekspor gagal");}
 }
 void read(Uri uri){
  new Thread(()->{
   try(InputStream in=a.getContentResolver().openInputStream(uri)){
    ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] bytes=new byte[8192];int n;
    while((n=in.read(bytes))!=-1){if(buf.size()+n>4000000)throw new IOException();buf.write(bytes,0,n);}
    JSONObject obj=new JSONObject(buf.toString("UTF-8"));
    if(!"Laju18".equals(obj.getString("format")))throw new IOException();
    JSONArray urls=obj.getJSONArray("urls");Set<String> set=new LinkedHashSet<>();
    for(int i=0;i<urls.length();i++){String url=urls.getString(i);if(Smart.valid(url))set.add(url);}
    a.runOnUiThread(()->{
     if(a.isFinishing()||a.isDestroyed())return;
     for(Job j:jobs)set.remove(j.url);
     new AlertDialog.Builder(a).setTitle("Pulihkan "+set.size()+" URL baru?").setMessage("Tugas dipulihkan dalam kondisi dijeda. Pengaturan tema, Wi-Fi, pemulihan otomatis, batas laju dan jumlah koneksi akan diganti.").setNegativeButton("Batal",null).setPositiveButton("Pulihkan",(d,i)->{
      for(String url:set){Job j=new Job(a,url,a.safeName(url),UUID.randomUUID().toString());j.state=PAUSE;jobs.add(j);}
      a.prefs.edit().putInt("connections",Math.min(16,Math.max(1,obj.optInt("connections",4)))).putInt("files",Math.min(3,Math.max(1,obj.optInt("files",1)))).putInt("limit",Math.min(4096,Math.max(0,obj.optInt("limit",0)))).putBoolean("wifi",obj.optBoolean("wifi",true)).putBoolean("auto",obj.optBoolean("auto",true)).putBoolean("dark",obj.optBoolean("dark",true)).apply();
      persist(a);a.recreate();
     }).show();
    });
   }catch(Exception e){toast("Cadangan tidak valid atau melebihi 4 MB");}
  }).start();
 }
}
