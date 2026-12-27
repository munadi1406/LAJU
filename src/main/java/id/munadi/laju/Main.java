package id.munadi.laju;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.*;
import android.graphics.*;
import java.util.*;
import static id.munadi.laju.Worker.*;

public class Main extends Activity {
 static boolean started; SharedPreferences prefs; Dashboard dashboard;
 Locker locker;
 Tools extras;
 int pageIndex;
 ScrollView home;
 int blue=0xff1049df,line=0xffdedfe4;
 Typeface regular=Typeface.DEFAULT,strong=Typeface.DEFAULT_BOLD;
 boolean dark;
 int paper=Color.WHITE,canvas=Color.WHITE,body=0xff121317;
 int ink=0xff121317,accent=0xff1049df,grey=0xff555960,pale=0xfff1f2f5;
 LinearLayout list,tabs;
 TextView summary,rate;RateGraph graph;
 int filter,kind,sort;
 String query="";
 TextView searchBtn;
 void resetSearch(){pageIndex=0;kind=0;query="";signature="";}
 void search(){
  LinearLayout p=box(null,false,16);
  EditText field=new EditText(this);field.setSingleLine();field.setHint("Nama file atau domain");field.setText(query);p.addView(field);
  Spinner types=new Spinner(this),order=new Spinner(this);
  types.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,Catalog.labels));types.setSelection(kind);
  order.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Terbaru","Terlama","Terbesar dahulu","Nama A–Z"}));order.setSelection(sort);
  p.addView(types,-1,dp(54));p.addView(order,-1,dp(54));
  new AlertDialog.Builder(this).setTitle("Cari dan urutkan").setView(p).setPositiveButton("Terapkan",(d,i)->{
   query=field.getText().toString().trim();kind=types.getSelectedItemPosition();sort=order.getSelectedItemPosition();signature="";render();
  }).setNegativeButton("Batal",null).setNeutralButton("Reset",(d,i)->{resetSearch();sort=0;render();}).show();
 }
 void verify(Job j){
  Toast.makeText(this,"Menghitung SHA-256…",0).show();
  new Thread(()->{
   try(java.io.InputStream in=getContentResolver().openInputStream(Uri.parse(j.result))){
    java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
    byte[] buf=new byte[65536];int k;
    while((k=in.read(buf))!=-1)digest.update(buf,0,k);
    StringBuilder hex=new StringBuilder();
    for(byte a:digest.digest())hex.append(String.format(Locale.US,"%02x",a&255));
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed())return;
     EditText ref=new EditText(this);ref.setHint("SHA-256 dari penerbit");
     new AlertDialog.Builder(this).setTitle("SHA-256").setMessage(hex).setView(ref).setNegativeButton("Tutup",null)
      .setPositiveButton("Bandingkan",(d,i)->Toast.makeText(this,ref.getText().toString().trim().equalsIgnoreCase(hex.toString())?"Cocok":"Tidak cocok",1).show()).show();
    });
   }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Gagal membaca file",1).show());}
  }).start();
 }
 void play(Job j){
  startActivityForResult(new Intent(this,Player.class).setData(Uri.parse(j.result)),240);
 }
 void replaceLink(Job j,String link){
  int version=j.version;
  new Thread(()->{
   try{
    Smart r=Smart.inspect(link);
    runOnUiThread(()->{
     if(version!=j.version||j.busy||!jobs.contains(j)||isFinishing()||isDestroyed())return;
     if(Objects.equals(Uri.parse(j.url).getEncodedPath(),Uri.parse(r.url).getEncodedPath())&&j.tag.startsWith("\"")&&j.tag.equals(r.etag)&&j.total>0&&j.total==r.size&&j.file.length()<r.size&&Uri.parse(j.url).getHost().equalsIgnoreCase(Uri.parse(r.url).getHost())){
      j.url=r.url;j.state=WAIT;start();
     }else{Toast.makeText(this,"Kecocokan belum pasti. Buat tugas baru.",1).show();add(link);}
    });
   }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Tautan tidak dapat diperiksa",1).show());}
  }).start();
 }
 void sendFile(Job j){
  try{
   Uri u=Uri.parse(j.result);Intent i=new Intent(Intent.ACTION_SEND).setType(getContentResolver().getType(u)).putExtra(Intent.EXTRA_STREAM,u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   i.setClipData(ClipData.newUri(getContentResolver(),j.name,u));startActivity(Intent.createChooser(i,"Bagikan"));
  }catch(Exception e){Toast.makeText(this,"File tidak tersedia",1).show();}
 }
 void convertJob(Job j){
  ArrayList<Uri> items=new ArrayList<>();items.add(Uri.parse(j.result));dashboard.configure(items,-1);
 }
 void more(Job j){
  boolean done=DONE.equals(j.state);
  if(j.sessionOnly&&!done){
   new AlertDialog.Builder(this).setTitle(j.name).setMessage("Unduhan memakai respons sesi browser, tidak menyimpan cookie atau URL. Jika sesi berakhir, buka tautan kembali dari browser.").setNegativeButton("Tutup",null).setPositiveButton("Batalkan / hapus",(d,k)->{if(SAVE.equals(j.state))return;j.version++;j.closeSession();jobs.remove(j);if(!j.busy)j.erase();persist(this);render();}).show();return;
  }
  if(j.url.startsWith("local://")){
   String[] local={j.sessionOnly?"Konversi":"Konversi lagi","Bagikan file","Putar media","Cek SHA-256","Salin ke ruang privat","Audio latar belakang","Hapus dari riwayat"};
   new AlertDialog.Builder(this).setTitle(j.name).setItems(local,(dialog,k)->{
    if(k==6)removeEntry(j);if(k==0)convertJob(j);if(k==1)sendFile(j);if(k==2)play(j);if(k==3)verify(j);if(k==4)locker.save(j);
    if(k==5)startForegroundService(new Intent(this,Audio.class).setData(Uri.parse(j.result)).putExtra("title",j.name));
   }).show();return;
  }
  String[] ops=done?new String[]{"Bagikan file","Salin tautan","Unduh lagi","Cek SHA-256","Putar media","Audio latar belakang","Salin ke ruang privat","Konversi","Hapus dari riwayat"}:new String[]{"Salin tautan","Prioritaskan antrean","Ganti tautan","Jadwalkan","Batalkan unduhan"};
  new AlertDialog.Builder(this).setTitle(j.name).setItems(ops,(d,i)->{
   if(done&&i==8){removeEntry(j);return;}if(done&&i==7){convertJob(j);return;}
   if(done&&i==5){
    startForegroundService(new Intent(this,Audio.class).setData(Uri.parse(j.result)).putExtra("title",j.name));
    if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
    return;
   }
   if(done&&i==6){locker.save(j);return;}
   if(done&&i==3){verify(j);return;}
   if(done&&i==4){play(j);return;}
   if(!done&&i==4){
    new AlertDialog.Builder(this).setMessage("Hapus data unduhan sementara?").setNegativeButton("Kembali",null).setPositiveButton("Hapus",(dlg,w)->{
     if(SAVE.equals(j.state)||DONE.equals(j.state))return;
     Timed.cancel(this,j);j.version++;jobs.remove(j);j.erase();persist(this);render();}).show();return;
   }
   if(!done&&i==3){
    if(j.busy||RUN.equals(j.state)||SAVE.equals(j.state)||WAIT.equals(j.state)){Toast.makeText(this,"Jeda dan tunggu transfer berhenti",1).show();return;}
    Calendar cal=Calendar.getInstance();
    new TimePickerDialog(this,(picker,h,m)->{
     if(j.busy||!jobs.contains(j)||DONE.equals(j.state))return;
     cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,m);cal.set(Calendar.SECOND,0);
     if(cal.getTimeInMillis()<=System.currentTimeMillis())cal.add(Calendar.DATE,1);
     Timed.plan(this,j,cal.getTimeInMillis());render();
    },cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),true).show();return;
   }
   if(done&&i==0){
    try{
     Uri uri=Uri.parse(j.result);String mime=getContentResolver().getType(uri);
     Intent share=new Intent(Intent.ACTION_SEND).setType(mime==null?"application/octet-stream":mime).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
     share.setClipData(ClipData.newUri(getContentResolver(),j.name,uri));
     startActivity(Intent.createChooser(share,"Bagikan file"));
    }catch(Exception ex){Toast.makeText(this,"File tidak tersedia",1).show();}
   }else if(i==(done?1:0)){
    getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("URL",j.url));
   }else if(done)add(j.url);
   else if(i==1){
    if(WAIT.equals(j.state)){jobs.remove(j);jobs.add(0,j);persist(this);render();Toast.makeText(this,"Diproses setelah slot tersedia",0).show();}
    else Toast.makeText(this,"Hanya untuk file yang sedang mengantre",0).show();
   }else{
    if(!PAUSE.equals(j.state)&&!j.state.startsWith("Gagal")){Toast.makeText(this,"Jeda unduhan lebih dahulu",0).show();return;}
    EditText input=new EditText(this);input.setHint("URL HTTPS baru");input.setSingleLine();
    new AlertDialog.Builder(this).setTitle("Ganti tautan").setMessage("Lanjut jika host, jalur, ETag kuat dan ukuran cocok. Jika berbeda, buka formulir baru.").setView(input).setNegativeButton("Batal",null).setPositiveButton("Periksa",(dialog,k)->{
     String link=input.getText().toString().trim();if(Smart.valid(link))replaceLink(j,link);else Toast.makeText(this,"URL tidak valid",0).show();
    }).show();
   }
  }).show();
 }
 String signature="";
 ArrayList<Runnable> refresh=new ArrayList<>();
 Handler handler=new Handler(Looper.getMainLooper());
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
 LinearLayout box(LinearLayout parent,boolean row,int pad){
  LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);l.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));
  if(parent!=null)parent.addView(l,-1,-2);return l;
 }
 TextView label(LinearLayout p,String s,int size,int color,boolean bold){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  t.setTypeface(bold?strong:regular);p.addView(t);return t;
 }
 void gap(LinearLayout p,int n){p.addView(new View(this),dp(n),dp(n));}
 TextView button(LinearLayout p,String s,int color,Runnable action){
  TextView t=label(p,s,14,color==ink||color==accent?Color.WHITE:color==pale&&dark?body:ink,true);
  t.setBackground(bg(color,10));t.setGravity(17);
  t.setLayoutParams(new LinearLayout.LayoutParams(0,dp(48),1));
  t.setOnClickListener(v->{v.setScaleX(.96f);v.setScaleY(.96f);v.animate().scaleX(1).scaleY(1).setDuration(150).start();action.run();});return t;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);load(this);locker=new Locker(this);extras=new Tools(this);if(b!=null)locker.restore(b);Timed.scheduleQueue(this);
  prefs=getSharedPreferences("prefs",0);dark=prefs.getBoolean("dark",false);
  if(dark){paper=canvas=0xff101114;body=0xfff4f5f8;grey=0xffb9bcc3;pale=0xff24262b;line=0xff34363c;blue=0xff91afff;}
  try{regular=Typeface.createFromAsset(getAssets(),"inter.ttf");strong=Typeface.create(regular,650,false);}catch(Exception ignored){}
  getWindow().setNavigationBarColor(canvas);
  LinearLayout frame=box(null,false,0);frame.setBackgroundColor(canvas);frame.setPadding(dp(16),dp(6),dp(16),0);
  frame.setOnApplyWindowInsetsListener((v,i)->{
   v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(6)+i.getSystemWindowInsetTop(),dp(16)+i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
  });
  getWindow().getDecorView().setSystemUiVisibility(dark?0:8208);
  getWindow().setStatusBarColor(canvas);
  setContentView(frame);
  dashboard=new Dashboard(this,frame);
  dashboard.mode=b==null?-1:b.getInt("mode",-1);
  int first=b!=null?b.getInt("page",0):getIntent().getBooleanExtra("convert",false)?3:prefs.getInt("initial",0);dashboard.go(first==1?0:first);if(first==1)dashboard.go(1);
  if(b==null){String from=getIntent().getStringExtra("fromBrowser");if(Smart.valid(from))add(from);else share(getIntent());if(!started&&Intent.ACTION_MAIN.equals(getIntent().getAction())){started=true;Intro.show(this);}}
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(i.hasExtra("fromBrowser")){String url=i.getStringExtra("fromBrowser");if(Smart.valid(url))add(url);return;}if(i.getBooleanExtra("convert",false))dashboard.go(3);share(i);}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",dashboard.page);b.putInt("mode",dashboard.mode);locker.saveState(b);}
 public void onBackPressed(){if(dashboard.page!=0)dashboard.go(0);else moveTaskToBack(true);}
 String eta(long seconds){
  return seconds<60?seconds+" dtk lagi":seconds<3600?(seconds/60)+" mnt lagi":(seconds/3600)+" jam "+(seconds%3600/60)+" mnt";
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(result==RESULT_OK&&data!=null&&request==200){dashboard.picked(data);return;}
  if((request==240||request==42)&&result==RESULT_OK&&data!=null&&data.hasExtra("page")){dashboard.go(data.getIntExtra("page",0));return;}
  if(result==RESULT_OK&&data!=null&&data.getData()!=null){
   if(request==91)locker.export(data.getData());
   if(request==92)extras.write(data.getData());
   if(request==93)extras.read(data.getData());
  }
  if((request==240||request==42)&&result==RESULT_OK&&data!=null)add(data.getStringExtra("url"));
 }
 void queue(){
  String[] options={"Jeda semua","Lanjutkan yang dijeda","Coba ulang yang gagal","Unduhan bersamaan • "+prefs.getInt("files",1)};
  new AlertDialog.Builder(this).setTitle("Antrean").setItems(options,(d,i)->{
   if(i==3){
    new AlertDialog.Builder(this).setTitle("Maksimum file aktif").setItems(new String[]{"1 file","2 file","3 file"},(dlg,k)->{
     prefs.edit().putInt("files",k+1).apply();
     for(Job j:jobs)if(WAIT.equals(j.state)){start();break;}
    }).show();return;
   }
   boolean go=false;
   for(Job j:jobs){
    if(i==0&&(RUN.equals(j.state)||WAIT.equals(j.state)||j.due>0)){Timed.cancel(this,j);j.version++;j.recover=false;j.closeSession();j.state=j.sessionOnly&&!j.ready?"Gagal • Buka tautan di browser lagi":PAUSE;}
    if((!j.sessionOnly||j.ready)&&((i==1&&PAUSE.equals(j.state))||(i==2&&j.state.startsWith("Gagal")))){Timed.cancel(this,j);j.recover=false;j.state=WAIT;go=true;}
   }
   if(go)start();else{persist(this);render();}
  }).show();
 }
 void batch(){
  EditText field=new EditText(this);field.setHint("Satu URL HTTPS per baris");field.setMinLines(4);field.setMaxLines(7);
  LinearLayout p=box(null,false,16);p.addView(field);
  label(p,"Maksimal 30 tautan langsung. Duplikat aktif dan URL tidak valid dilewati.",13,0xff50545a,false);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Unduh massal").setView(p).setPositiveButton("Periksa",null).setNegativeButton("Batal",null).show();
  d.getButton(-1).setOnClickListener(v->{
   Set<String> existing=new HashSet<>();
   for(Job j:jobs)if(!DONE.equals(j.state))existing.add(j.url);
   List<String> links=QueueRules.parse(field.getText().toString(),existing);
   if(links.isEmpty()){field.setError("Tidak ada tautan baru");return;}
   StringBuilder preview=new StringBuilder();
   for(String link:links)preview.append(Uri.parse(link).getHost()).append("  •  ").append(safeName(link)).append("\n");
   new AlertDialog.Builder(this).setTitle(links.size()+" file").setMessage(preview.toString()).setNegativeButton("Batal",null).setPositiveButton("Unduh",(dlg,w)->{
    for(String link:links)jobs.add(new Job(this,link,safeName(link),UUID.randomUUID().toString()));
    d.dismiss();resetSearch();filter=0;start();
    if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
   }).show();
  });
 }
 String safeName(String link){
  String s=Uri.parse(link).getLastPathSegment();
  if(s==null||s.trim().isEmpty()||s.getBytes().length>210)return "unduhan.bin";
  return (s.startsWith(".")?"file":"")+s.replaceAll("[^\\p{L}\\p{N}._ ()-]","_");
 }
 void settings(){
  int[] counts={1,2,4},limits={0,128,256,512,1024,2048,4096};
  String[] items={"Koneksi maksimum • "+Math.min(4,prefs.getInt("connections",4)),"Batas kecepatan • "+(prefs.getInt("limit",0)==0?"Bebas":prefs.getInt("limit",0)+" KB/s"),dark?"Gunakan tema terang":"Gunakan tema gelap",prefs.getBoolean("wifi",false)?"Hanya Wi-Fi • aktif":"Hanya Wi-Fi • mati","Folder • Download/"+prefs.getString("folder","Laju"),"Lanjut otomatis • "+(prefs.getBoolean("auto",true)?"aktif":"mati")};
  new AlertDialog.Builder(this).setTitle("Pengaturan Laju by Axelia").setItems(items,(d,i)->{
   if(i==5){prefs.edit().putBoolean("auto",!prefs.getBoolean("auto",true)).apply();return;}
   if(i==3){prefs.edit().putBoolean("wifi",!prefs.getBoolean("wifi",false)).apply();render();return;}
   if(i==4){
    EditText folder=new EditText(this);folder.setSingleLine();folder.setText(prefs.getString("folder","Laju"));
    new AlertDialog.Builder(this).setTitle("Subfolder Download").setView(folder).setNegativeButton("Batal",null).setPositiveButton("Simpan",(dlg,k)->{
     String name=folder.getText().toString().trim();
     if(name.matches("[a-zA-Z0-9 _-]{1,48}"))prefs.edit().putString("folder",name).apply();
     else Toast.makeText(this,"Gunakan huruf, angka, spasi, - atau _",1).show();
    }).show();return;
   }
   if(i==2){prefs.edit().putBoolean("dark",!dark).apply();recreate();return;}
   int[] values=i==0?counts:limits;
   String[] options=new String[values.length];
   for(int k=0;k<values.length;k++)options[k]=values[k]==0?"Tanpa batas":values[k]+(i==0?" koneksi":" KB/s");
   new AlertDialog.Builder(this).setTitle("Berlaku saat mulai atau lanjut").setItems(options,(dialog,k)->prefs.edit().putInt(i==0?"connections":"limit",values[k]).apply()).show();
  }).show();
 }
 void share(Intent i){
  if(Intent.ACTION_SEND.equals(i.getAction())){
   String s=i.getStringExtra(Intent.EXTRA_TEXT);
   if(s!=null){java.util.regex.Matcher m=java.util.regex.Pattern.compile("https://\\S+").matcher(s);add(m.find()?m.group():"");}
  }
 }
 void start(){
  persist(this);startForegroundService(new Intent(this,Worker.class));render();
 }
 void add(String initial){
  LinearLayout p=box(null,false,20);
  EditText url=new EditText(this),name=new EditText(this);
  url.setHint("https://…");url.setText(initial);url.setInputType(17);
  name.setHint("Nama file (opsional)");name.setSingleLine();
  url.setMaxLines(2);p.addView(url);
  LinearLayout tools=box(p,true,0);
  TextView paste=button(tools,"Tempel",pale,()->{
   ClipData clip=getSystemService(ClipboardManager.class).getPrimaryClip();
   CharSequence text=clip==null||clip.getItemCount()==0?null:clip.getItemAt(0).getText();
   if(text==null){url.setError("Salin URL terlebih dahulu");return;}
   java.util.regex.Matcher match=java.util.regex.Pattern.compile("https://\\S+").matcher(text);
   if(match.find())url.setText(match.group());else url.setError("Tidak ada tautan HTTPS");
  });
  gap(tools,8);
  Button scan=new Button(this);scan.setText("Analisis");scan.setAllCaps(false);
  tools.addView(scan,new LinearLayout.LayoutParams(0,dp(48),1));
  p.addView(name);
  Button preview=new Button(this);preview.setAllCaps(false);preview.setText("Pratinjau media");
  preview.setOnClickListener(v->{
   String link=url.getText().toString().trim();
   if(!Smart.valid(link)){url.setError("Gunakan HTTPS");return;}
   if(!Worker.allowed(this)){Toast.makeText(this,"Wi-Fi diperlukan",0).show();return;}
   Job j=new Job(this,link,"preview","preview");j.result=link;play(j);
  });p.addView(preview);
  CheckBox schedule=new CheckBox(this);schedule.setText("Jadwalkan unduhan");p.addView(schedule);
  String prompt="Analisis tautan untuk melihat jenis, ukuran dan pilihan file.";
  TextView info=label(p,prompt,14,0xff50545a,false);
  ScrollView sc=new ScrollView(this);sc.addView(p);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Unduh dari tautan").setView(sc).setNegativeButton("Batal",null).setPositiveButton("Unduh",null).show();
  String[] auto={""};
  url.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(android.text.Editable e){
    if(name.getText().toString().equals(auto[0]))name.setText("");
    info.setText(prompt);d.getButton(-1).setEnabled(true);
   }
  });
  scan.setOnClickListener(v->{
   String link=url.getText().toString().trim();
   if(!Smart.valid(link)){url.setError("Perlu tautan HTTPS");return;}
   info.setText("Memeriksa tautan…");scan.setEnabled(false);paste.setEnabled(false);url.setEnabled(false);d.getButton(-1).setEnabled(false);
   new Thread(()->{
    Smart result=null;String message="";
    try{result=Smart.inspect(link);}catch(Exception ex){message=ex.getMessage();}
    Smart r=result;String error=message;
    runOnUiThread(()->{
     if(!d.isShowing()||isDestroyed()||isFinishing())return;
     scan.setEnabled(true);paste.setEnabled(true);url.setEnabled(true);
     if(r==null){info.setText(error==null?"Analisis gagal":error);d.getButton(-1).setEnabled(true);return;}
     if(!r.choices.isEmpty()){
      String[] keys=r.choices.keySet().toArray(new String[0]);
      info.setText(keys.length+" pilihan ditemukan. Tekan Analisis untuk memilih lagi.");
      new AlertDialog.Builder(this).setTitle("Pilih file atau kualitas").setItems(r.choices.values().toArray(new String[0]),(dialog,i)->{
       url.setText(keys[i]);scan.performClick();
      }).show();return;
     }
     url.setText(r.url);auto[0]=r.name;if(name.length()==0)name.setText(r.name);
     int count=prefs.getInt("connections",4);
     info.setText(Uri.parse(r.url).getHost()+"\n"+r.type+" • "+(r.size<0?"Ukuran belum diketahui":size(r.size))+"\n"+(r.multi&&count>1?"Paralel • hingga "+Math.min(count,1+(r.size-1)/Fast.BLOCK)+" koneksi":"Satu koneksi")+" • Download/"+prefs.getString("folder","Laju"));
     d.getButton(-1).setEnabled(true);
    });
   }).start();
  });
  d.getButton(-1).setOnClickListener(v->{
   String s=url.getText().toString().trim();
   Uri u=Uri.parse(s);
   if(!s.startsWith("https://")||u.getUserInfo()!=null||u.getHost()==null||s.contains(" ")){url.setError("Masukkan tautan HTTPS");return;}
   String n=name.getText().toString().trim();
   if(n.isEmpty())n=u.getLastPathSegment();
   if(n==null||n.isEmpty())n="unduhan.bin";
   n=n.replaceAll("[^\\p{L}\\p{N}._ ()-]","_");
   if(n.startsWith("."))n="file"+n;
   if(n.getBytes().length>220){name.setError("Persingkat nama file");return;}
   Job item=new Job(this,s,n,UUID.randomUUID().toString());
   if(schedule.isChecked()){
    Calendar cal=Calendar.getInstance();
    new TimePickerDialog(this,(picker,h,m)->{
     cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,m);cal.set(Calendar.SECOND,0);
     if(cal.getTimeInMillis()<=System.currentTimeMillis())cal.add(Calendar.DATE,1);
     item.state=PAUSE;jobs.add(item);Timed.plan(this,item,cal.getTimeInMillis());resetSearch();filter=0;d.dismiss();render();
    },cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),true).show();return;
   }
   jobs.add(item);resetSearch();filter=0;d.dismiss();start();
   if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
  });
 }
 String size(long n){
  double x=n;int i=0;while(x>=1024&&i<4){x/=1024;i++;}
  return String.format(Locale.US,"%.1f %s",x,new String[]{"B","KB","MB","GB","TB"}[i]);
 }
 void removeEntry(Job j){
  new AlertDialog.Builder(this).setMessage("Hapus dari riwayat? File tetap tersimpan.").setNegativeButton("Batal",null).setPositiveButton("Hapus",(d,k)->{jobs.remove(j);persist(this);render();}).show();
 }
 void openResult(Job j){
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(j.result)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}
  catch(Exception e){Toast.makeText(this,"Buka file lewat Download/"+j.folder,1).show();}
 }
 void card(Job j){
  boolean done=DONE.equals(j.state),running=RUN.equals(j.state),save=SAVE.equals(j.state);
  LinearLayout title=box(list,true,0);title.setGravity(Gravity.CENTER_VERTICAL);title.setPadding(0,dp(7),0,dp(7));
  int cat=Catalog.category(j.name);int idx=cat==1?0:cat==2?1:cat==5?2:cat==3?3:5;
  FrameLayout thumb=new FrameLayout(this);thumb.setBackground(bg(pale,8));thumb.setClipToOutline(true);
  title.addView(thumb,new LinearLayout.LayoutParams(dp(60),dp(58)));
  thumb.addView(new Symbol(this,dashboard.icons[idx],body),new FrameLayout.LayoutParams(dp(27),dp(27),17));
  if(done&&(cat==1||cat==5||j.name.toLowerCase(Locale.ROOT).endsWith(".pdf")))Preview.load(this,thumb,j.result,j.name);
  gap(title,12);LinearLayout c=box(null,false,0);title.addView(c,new LinearLayout.LayoutParams(0,-2,1));
  TextView name=label(c,j.name,16,body,true);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);gap(c,4);
  TextView menu=label(title,"⋮",24,body,true);menu.setGravity(17);menu.setLayoutParams(new LinearLayout.LayoutParams(dp(44),dp(48)));menu.setContentDescription("Opsi file");menu.setOnClickListener(v->more(j));
  if(done){
   String date=android.text.format.DateUtils.isToday(j.created)?android.text.format.DateFormat.getTimeFormat(this).format(new Date(j.created)):android.text.format.DateFormat.getMediumDateFormat(this).format(new Date(j.created));
   label(c,size(j.n)+" · "+date,13,grey,false);
   if(j.total<0)label(c,"Ukuran sumber tidak terverifikasi",12,grey,false);
   if(j.original>0)label(c,Savings.report(j.original,j.n)+" · "+size(j.original)+" → "+size(j.n),13,blue,true);
   title.setOnClickListener(v->openResult(j));title.setOnLongClickListener(v->{more(j);return true;});refresh.add(()->{});return;
  }
  TextView state=label(c,j.state,14,j.state.startsWith("Gagal")?(dark?0xffffa99d:0xffad402e):(blue),true);
  ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  bar.setProgressTintList(android.content.res.ColorStateList.valueOf(blue));
  if(!done)c.addView(bar,-1,dp(19));
  TextView info=label(c,"",13,grey,false);
  refresh.add(()->{
   if(running)state.setText(j.until>System.currentTimeMillis()?"Server membatasi • tunggu "+((j.until-System.currentTimeMillis()+999)/1000)+" dtk":j.retry>0?"Menghubungkan ulang • "+j.retry+"/3":RUN+" • "+j.connections+" koneksi"+(j.speed>0&&j.total>j.n?" • "+eta((j.total-j.n)/j.speed):""));
   int pct=j.total>0?(int)(100.0*j.n/j.total):0;
   bar.setIndeterminate(running&&j.total<0);bar.setProgress(pct);
   info.setText(size(j.n)+(done?"  •  Download/"+j.folder:(j.total>0?" / "+size(j.total)+"   "+pct+"%":"")+(running?"   •   "+size(j.speed)+"/s":"")));
   if(done&&j.original>0){info.setSingleLine(false);info.setMaxLines(5);info.setText(Savings.report(j.original,j.n)+" • "+size(j.original)+" → "+size(j.n)+"\nDownload/"+j.folder);}
  });
  if(!save){
   boolean active=running||WAIT.equals(j.state)||j.due>0;
   menu.setText(active?"Ⅱ":"▷");menu.setTextSize(18);menu.setContentDescription(active?"Jeda":"Lanjut");
   menu.setOnClickListener(v->{if(j.sessionOnly&&!active&&!j.ready){Toast.makeText(this,"Buka tautan di browser lagi",1).show();return;}if(!active&&(j.state.contains("HTTP 403")||j.state.contains("HTTP 404"))){new AlertDialog.Builder(this).setTitle("Periksa tautan").setMessage(j.state).setPositiveButton("Ganti tautan",(d,k)->{EditText t=new EditText(this);t.setHint("https://");new AlertDialog.Builder(this).setView(t).setPositiveButton("Periksa",(x,y)->{String u=t.getText().toString().trim();if(Smart.valid(u))replaceLink(j,u);else Toast.makeText(this,"Gunakan tautan HTTPS",0).show();}).show();}).setNegativeButton("Tutup",null).setNeutralButton("Coba lagi",(d,k)->{j.state=WAIT;start();}).show();return;}if(active){Timed.cancel(this,j);j.version++;j.recover=false;j.closeSession();j.state=j.sessionOnly&&!j.ready?"Gagal • Buka tautan di browser lagi":PAUSE;persist(this);render();}else{j.state=WAIT;start();}});
   title.setOnClickListener(v->more(j));
  }
  gap(list,6);
 }
 void render(){
  StringBuilder b=new StringBuilder("tab"+filter);int done=0;long speed=0;
  for(Job j:jobs){b.append(j.id).append(j.state);if(DONE.equals(j.state))done++;if(RUN.equals(j.state))speed+=j.speed;}
  rate.setText(size(speed)+"/s");graph.sample(speed);
  summary.setText((jobs.size()-done)+" belum selesai   •   "+done+" selesai"+(prefs.getBoolean("wifi",false)?"   •   Wi-Fi":""));
  dashboard.status();
  b.append(dashboard.page).append(Convert.revision);
  if(!signature.equals(b.toString())){
   signature=b.toString();list.removeAllViews();tabs.removeAllViews();refresh.clear();
   for(int i=0;i<3;i++){
    int f=i;if(i>0)gap(tabs,6);
    TextView tab=button(tabs,new String[]{"Semua","Proses","Selesai"}[i],paper,()->{filter=f;pageIndex=0;render();});
    tab.setTextColor(filter==i?blue:grey);tab.setSelected(filter==i);tab.setBackgroundColor(canvas);
    android.graphics.drawable.LayerDrawable stripe=new LayerDrawable(new Drawable[]{new ColorDrawable(filter==i?blue:line)});stripe.setLayerGravity(0,Gravity.BOTTOM|Gravity.FILL_HORIZONTAL);stripe.setLayerHeight(0,dp(filter==i?2:1));tab.setBackground(stripe);
   }
   boolean searching=kind!=0||!query.isEmpty();
   if(searchBtn!=null)searchBtn.setText(searching?"Filter •":"Cari");
   if(searching){
    TextView reset=label(list,Catalog.labels[kind]+"   "+query+"   × Hapus filter",14,body,true);
    reset.setPadding(10,16,10,30);reset.setOnClickListener(v->{resetSearch();render();});
   }
   ArrayList<Job> visible=new ArrayList<>();
   for(Job j:jobs){
    boolean converted="local://converter".equals(j.url);
    if(dashboard.page==2&&converted||dashboard.page==3&&!converted)continue;
    if((filter==0||(filter==2)==DONE.equals(j.state))&&Catalog.match(j.name,Uri.parse(j.url).getHost(),kind,query))visible.add(j);
   }
   if(sort==0)Collections.sort(visible,(a,z)->Long.compare(z.created,a.created));
   if(sort==1)Collections.sort(visible,(a,z)->Long.compare(a.created,z.created));
   if(sort==2)Collections.sort(visible,(a,z)->Long.compare(Math.max(z.total,z.n),Math.max(a.total,a.n)));
   if(sort==3)Collections.sort(visible,(a,z)->a.name.compareToIgnoreCase(z.name));
   if(dashboard.page==2)Collections.sort(visible,(x,z)->Boolean.compare(DONE.equals(x.state),DONE.equals(z.state)));
   if(dashboard.page==0&&visible.size()>5)visible.subList(5,visible.size()).clear();
   int pages=Math.max(1,(visible.size()+14)/15);pageIndex=Math.min(pageIndex,pages-1);
   for(int idx=pageIndex*15;idx<Math.min(visible.size(),(pageIndex+1)*15);idx++){
    Job task=visible.get(idx);
    if(dashboard.page==2&&(idx==pageIndex*15||DONE.equals(task.state)!=DONE.equals(visible.get(idx-1).state))){
     gap(list,12);label(list,DONE.equals(task.state)?"Selesai":"Belum selesai",18,body,true);gap(list,10);
    }
    card(task);
   }
   if(pages>1){
    LinearLayout pager=box(list,true,0);
    if(pageIndex>0)button(pager,"‹ Kembali",pale,()->{pageIndex--;signature="";render();home.scrollTo(0,0);});
    label(pager,"  "+(pageIndex+1)+" / "+pages+"  ",14,body,true);
    if(pageIndex+1<pages)button(pager,"Lanjut ›",pale,()->{pageIndex++;signature="";render();home.scrollTo(0,0);});
   }
   if(refresh.isEmpty()){
    gap(list,30);
    TextView symbol=label(list,"↓",30,dark?accent:ink,true);symbol.setGravity(17);symbol.setBackground(bg(dark?ink:pale,20));
    LinearLayout.LayoutParams iconBox=new LinearLayout.LayoutParams(dp(58),dp(58));iconBox.gravity=Gravity.CENTER_HORIZONTAL;symbol.setLayoutParams(iconBox);gap(list,10);
    label(list,searching?"Tidak ditemukan":dashboard.page==3?"Belum ada hasil":dashboard.page==4?"Belum ada file":"Belum ada unduhan",20,body,true).setGravity(17);
    gap(list,8);
    label(list,searching?"Coba kata kunci lain.":dashboard.page==3?"Pilih file untuk memulai konversi.":dashboard.page==4?"Hasil unduhan dan konversi akan muncul di sini.":dashboard.page==2?"Ketuk + untuk menambah unduhan.":"Tempel tautan di atas atau buka Browser.",15,grey,false).setGravity(17);
   }
  }
  for(Runnable r:refresh)r.run();
 }
 Runnable tick=new Runnable(){public void run(){render();long delay=Convert.pending>0?250:1800;for(Job j:jobs)if(RUN.equals(j.state)){delay=500;break;}handler.postDelayed(this,delay);}};
 protected void onResume(){super.onResume();tick.run();}
 protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
}
