package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static id.munadi.laju.Worker.*;

class Dashboard {
 final Main a;
 final LinearLayout top,root,bottom;
 int page,mode=-1;
 String[] titles={"Beranda","Browser","Unduhan","Konversi","File Saya"};
 int[] colors={0xff79c4ff,0xffc29bff,0xff6be4b8,0xffff9997,0xfff9d475,0xffffb780};
 String[] types={"Video","Audio","Gambar","Dokumen","Kompres","Arsip"};
 int[] icons={7,8,9,10,6,11};
 TextView message;
 Dashboard(Main a,LinearLayout frame){
  this.a=a;
  top=a.box(frame,true,0);top.setGravity(Gravity.CENTER_VERTICAL);
  a.home=new ScrollView(a);frame.addView(a.home,new LinearLayout.LayoutParams(-1,0,1));
  root=a.box(null,false,0);a.home.addView(root);
  bottom=a.box(frame,true,0);
  a.graph=new RateGraph(a);a.summary=new TextView(a);a.rate=new TextView(a);
 }
 static void nav(Activity host,LinearLayout bar,int active,int muted,int selected,java.util.function.IntConsumer choose){
  float density=host.getResources().getDisplayMetrics().density;
  String[] names={"Beranda","Browser","Unduhan","Konversi","File Saya"};
  bar.removeAllViews();
  for(int i=0;i<5;i++){
   int idx=i,color=i==active?selected:muted;
   LinearLayout item=new LinearLayout(host);item.setOrientation(1);item.setGravity(17);
   item.addView(new Symbol(host,i,color),(int)(density*23),(int)(density*23));
   TextView caption=new TextView(host);caption.setText(names[i]);caption.setTextColor(color);caption.setTextSize(12);caption.setGravity(17);
   caption.setSingleLine();caption.setAutoSizeTextTypeUniformWithConfiguration(10,12,1,2);
   item.addView(caption,-1,(int)(density*22));
   item.setOnClickListener(v->choose.accept(idx));item.setSelected(i==active);
   bar.addView(item,new LinearLayout.LayoutParams(0,(int)(density*66),1));
  }
 }
 LinearLayout cell(LinearLayout row,boolean horizontal,int pad){
  LinearLayout c=a.box(null,horizontal,pad);c.setGravity(17);
  row.addView(c,new LinearLayout.LayoutParams(0,-2,1));return c;
 }
 GradientDrawable outline(int radius){
  GradientDrawable g=a.bg(a.paper,radius);g.setStroke(a.dp(1),a.dark?0xff28372f:0xffdeebe6);return g;
 }
 Symbol icon(LinearLayout row,int id,int color,int size){
  Symbol s=new Symbol(a,id,color);row.addView(s,a.dp(size),a.dp(size));return s;
 }
 void titleAction(int id,String description,Runnable run){
  LinearLayout wrap=a.box(null,true,12);top.addView(wrap);wrap.setContentDescription(description);
  icon(wrap,id,a.body,24);wrap.setOnClickListener(v->run.run());
 }
 void go(int which){
  if(which==1){a.startActivity(new Intent(a,GeckoBrowser.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));return;}
  page=which;a.resetSearch();a.filter=which==4?2:0;a.sort=0;
  top.removeAllViews();root.removeAllViews();a.home.scrollTo(0,0);
  nav(a,bottom,page,a.body,a.blue,this::go);
  message=null;a.searchBtn=null;
  top.setMinimumHeight(a.dp(62));
  if(page==0){
   ImageView mark=new ImageView(a);mark.setImageDrawable(a.getApplicationInfo().loadIcon(a.getPackageManager()));mark.setContentDescription("Axelia");top.addView(mark,a.dp(42),a.dp(42));a.gap(top,9);
   LinearLayout brand=cell(top,false,0);brand.setGravity(Gravity.START);
   TextView t=a.label(brand,"Laju",26,a.body,true);t.setLetterSpacing(-.04f);
   a.label(brand,"by Axelia",12,a.grey,false);
  }else a.label(top,titles[page],26,a.body,true).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  if(page==2||page==4)titleAction(16,"Cari",a::search);
  if(page==2)titleAction(14,"Tambah unduhan",()->a.add(""));
  if(page==4)titleAction(14,"Pilih file di perangkat",()->pick(-1));
  if(page==0)titleAction(15,"Pengaturan",()->new Options(a).show());
  if(page==2)titleAction(17,"Antrean dan unduhan massal",()->new AlertDialog.Builder(a).setItems(new String[]{"Antrean","Unduh massal","Alat"},(d,i)->{if(i==0)a.queue();else if(i==1)a.batch();else a.extras.menu();}).show());
  a.gap(root,10);
  if(page==0)home();
  if(page==3)converter();
  if(page==4)storage();
  a.gap(root,12);a.tabs=a.box(root,true,0);a.tabs.setVisibility(page==2?View.VISIBLE:View.GONE);
  if(page==2)a.gap(root,10);
  a.list=a.box(root,false,0);a.render();
 }
 void rule(LinearLayout row){View v=new View(a);v.setBackgroundColor(a.line);row.addView(v,-1,Math.max(1,a.dp(1)));}
 void home(){
  a.gap(root,9);a.label(root,"Unduh dari tautan",23,a.body,true);a.gap(root,16);
  LinearLayout entry=a.box(root,true,0);entry.setBackground(a.bg(a.pale,11));entry.setGravity(Gravity.CENTER_VERTICAL);
  a.gap(entry,12);icon(entry,13,a.grey,21);a.gap(entry,9);
  EditText link=new EditText(a);link.setBackground(null);link.setTextSize(15);link.setTextColor(a.body);link.setHintTextColor(a.grey);link.setHint("Masukkan tautan");link.setInputType(17);link.setSingleLine();link.setImeOptions(2);
  entry.addView(link,new LinearLayout.LayoutParams(0,a.dp(54),1));
  TextView paste=a.label(entry,"Tempel",15,a.blue,true);paste.setPadding(a.dp(10),a.dp(16),a.dp(14),a.dp(16));
  link.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence c,int a,int b,int d){}public void onTextChanged(CharSequence c,int a,int b,int d){}public void afterTextChanged(android.text.Editable t){paste.setText(t.toString().trim().isEmpty()?"Tempel":"Lanjut");}});
  paste.setOnClickListener(v->{
   String input=link.getText().toString().trim();
   if(input.isEmpty()){
    ClipData data=a.getSystemService(ClipboardManager.class).getPrimaryClip();
    CharSequence text=data==null||data.getItemCount()==0?null:data.getItemAt(0).getText();
    java.util.regex.Matcher m=java.util.regex.Pattern.compile("https://[^\\s]+").matcher(text==null?"":text);
    if(!m.find()){link.setError("Salin tautan HTTPS dahulu");return;}input=m.group();link.setText(input);
   }
   a.add(input);
  });
  link.setOnEditorActionListener((v,k,e)->{paste.performClick();return true;});
  a.gap(root,14);LinearLayout row=a.box(root,true,0);
  String[] names={"Konversi","Kompres","Ke PDF","Privat"};
  int[] glyphs={3,6,10,5};
  Runnable[] tasks={()->go(3),()->pick(4),()->pick(6),()->a.locker.show()};
  for(int i=0;i<4;i++){
   int k=i;LinearLayout item=cell(row,false,0);item.setMinimumHeight(a.dp(78));icon(item,glyphs[i],a.body,28);a.gap(item,7);
   item.setGravity(Gravity.CENTER);TextView caption=a.label(item,names[i],13,a.body,false);caption.setGravity(Gravity.CENTER);caption.setSingleLine();caption.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,2);item.setOnClickListener(v->tasks[k].run());
  }
  a.gap(root,14);rule(root);a.gap(root,15);
  LinearLayout recent=a.box(root,true,0);recent.setGravity(Gravity.CENTER_VERTICAL);
  a.label(recent,"Terbaru",20,a.body,true).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  TextView all=a.label(recent,"Lihat semua",14,a.blue,true);all.setGravity(17);all.setMinHeight(a.dp(46));all.setOnClickListener(v->go(4));
 }
 void heading(String text){a.gap(root,18);a.label(root,text,19,a.body,true);a.gap(root,10);}
 void storage(){
  android.os.StatFs fs=new android.os.StatFs(a.getFilesDir().getPath());
  long total=fs.getTotalBytes(),used=total-fs.getAvailableBytes();
  LinearLayout head=a.box(root,false,0);
  a.label(head,"Penyimpanan perangkat",16,a.body,true);a.gap(head,6);
  a.label(head,a.size(used)+" dari "+a.size(total),14,a.grey,false);
  ProgressBar pb=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
  pb.setProgressTintList(android.content.res.ColorStateList.valueOf(a.blue));pb.setProgress((int)(100*used/total));head.addView(pb,-1,a.dp(22));
  a.gap(root,12);LinearLayout row=a.box(root,true,0);
  for(int i=0;i<4;i++){
   if(i>0)a.gap(row,5);int k=i;
   LinearLayout c=cell(row,false,5);a.gap(c,5);icon(c,icons[i],a.body,24);a.gap(c,5);
   TextView text=a.label(c,types[i],12,a.body,true);text.setGravity(17);text.setSingleLine();text.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,2);text.setHeight(a.dp(21));
   c.setOnClickListener(v->{a.resetSearch();a.kind=new int[]{1,2,5,3}[k];a.render();});
  }
  a.gap(root,10);a.button(a.box(root,true,0),"Ruang privat  ›",a.pale,()->a.locker.show());
  heading("File Laju");
 }
 ProgressBar conversion;TextView stage24,cancelConversion;
 void converter(){
  a.label(root,"File diproses langsung di perangkat.",14,a.grey,false);a.gap(root,15);
  a.button(a.box(root,true,0),"Pilih file",a.accent,()->pick(-1));
  message=a.label(root,"",14,a.body,true);
  conversion=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);conversion.setProgressTintList(android.content.res.ColorStateList.valueOf(a.blue));conversion.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(a.blue));root.addView(conversion,-1,a.dp(16));
  stage24=a.label(root,"",13,a.grey,false);
  cancelConversion=a.button(a.box(root,true,0),"Batalkan konversi",a.pale,()->new AlertDialog.Builder(a).setTitle("Batalkan semua konversi?").setMessage("File yang sudah selesai tetap tersimpan.").setNegativeButton("Kembali",null).setPositiveButton("Batalkan",(d,i)->{Convert.status="Konversi dibatalkan";a.stopService(new Intent(a,Convert.class));status();}).show());status();
  heading("Alat konversi");
  String[] notes={"MP4, MKV, MOV, WebM","MP3, M4A, WAV, FLAC","JPG, PNG, WebP, PDF","DOCX ke PDF dan lainnya","Video, audio, foto, PDF","Buat atau ekstrak ZIP"};
  for(int i=0;i<6;i++){
   int k=i;LinearLayout r=a.box(root,true,0);r.setGravity(Gravity.CENTER_VERTICAL);r.setMinimumHeight(a.dp(66));icon(r,icons[i],a.body,24);a.gap(r,16);
   LinearLayout text=cell(r,false,0);text.setGravity(Gravity.START);a.label(text,types[i],16,a.body,true);a.label(text,notes[i],13,a.grey,false);
   a.label(r,"›",23,a.grey,false);r.setOnClickListener(v->pick(k));rule(root);
  }heading("Hasil konversi");
 }
 void status(){
  if(message!=null){
   boolean active=Convert.pending>0||Convert.status.startsWith("Menyiapkan");
   int total=Convert.pages,done=Convert.complete;
   conversion.setVisibility(active?0:8);stage24.setVisibility(active?0:8);cancelConversion.setVisibility(active?0:8);
   conversion.setIndeterminate(total<=0);
   if(total>0){conversion.setMax(total);conversion.setProgress(Math.min(done,total));}
   stage24.setText(total<=0?"Sedang diproses…":done>=total?"Semua halaman diproses • Menyimpan…":done+" dari "+total+" halaman selesai • "+(100*done/total)+"%");
   message.setVisibility(Convert.status.isEmpty()?View.GONE:View.VISIBLE);
   message.setPadding(0,a.dp(10),0,0);message.setText(Convert.status+(Convert.pending>1?" • "+Convert.pending+" tugas":""));
  }
 }
 void pick(int type){
  mode=type;
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type==0?"video/*":type==2?"image/*":"*/*");
  i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);a.startActivityForResult(i,200);
 }
 void picked(Intent data){
  ArrayList<Uri> items=new ArrayList<>();
  if(data.getClipData()!=null){ClipData clip=data.getClipData();for(int i=0;i<clip.getItemCount();i++)items.add(clip.getItemAt(i).getUri());}
  else if(data.getData()!=null)items.add(data.getData());
  if(items.isEmpty())return;
  if(items.size()>20){Toast.makeText(a,"Pilih maksimal 20 file",1).show();return;}
  configure(items,mode);
 }
 void configure(ArrayList<Uri> items,int type){
  String name=Convert.name(a,items.get(0));int category=Catalog.category(name);
  int group=type;
  if(group<0)group=category==1?0:category==2?1:category==5?2:category==3?3:5;
  boolean pdf=name.toLowerCase(Locale.ROOT).endsWith(".pdf");
  boolean word=group==3&&name.toLowerCase(Locale.ROOT).matches(".*[.]docx?");
  if(group==3&&items.size()>1)for(Uri item:items)if(word!=Convert.name(a,item).toLowerCase(Locale.ROOT).endsWith(".docx")||Convert.name(a,item).toLowerCase(Locale.ROOT).endsWith(".doc")){
   Toast.makeText(a,"Pilih sesama file DOCX",1).show();return;
  }
  String[] formats;
  String info="Hasil disimpan di Download/Laju/Convert";
  if(group==6){
   for(Uri item:items){String n=Convert.name(a,item).toLowerCase(Locale.ROOT);
    if(category==5?Catalog.category(n)!=5:!n.endsWith(".docx")){Toast.makeText(a,"Pilih gambar atau dokumen DOCX sejenis",1).show();return;}}
   formats=new String[]{category==5?"img_pdf":"doc_pdf"};info="Satu PDF per file. Font dan tata letak DOCX bisa berbeda.";
  }else if(group==0)formats=new String[]{"mp4","mkv","mov","webm","mp3","m4a","wav","flac"};
  else if(group==1)formats=new String[]{"mp3","m4a","aac","flac","wav","ogg"};
  else if(group==2)formats=new String[]{"img_jpg","img_png","img_webp","img_pdf"};
  else if(group==3){
   if(word){
    if(name.toLowerCase(Locale.ROOT).endsWith(".doc")){Toast.makeText(a,"Format DOC lama belum didukung. Pilih DOCX.",1).show();return;}
    formats=new String[]{"doc_pdf","doc_txt"};
    info="PDF dibuat langsung di HP mengikuti ukuran kertas dan margin DOCX. Font pengganti dan tata letak kompleks dapat mengubah hasil. TXT hanya mengambil teks.";
   }else if(pdf){formats=new String[]{"pdf_zip","pdf_pdf"};info="Ekspor JPG per halaman ke ZIP atau buat PDF berbasis gambar. Teks PDF hasil kompresi tidak dapat dicari.";}
   else if(category==5)formats=new String[]{"img_pdf"};
   else{formats=new String[]{"doc_pdf","doc_txt"};info="XLSX, PPTX, CSV atau TXT. Hanya teks, tanpa gambar dan tata letak asli.";}
  }else if(group==4){
   if(pdf){formats=new String[]{"pdf_pdf"};info="PDF menjadi gambar. Teks tidak dapat dicari. Ukuran hasil dapat berbeda.";}
   else if(category==5)formats=new String[]{"img_jpg","img_webp"};
   else if(category==2)formats=new String[]{"mp3","m4a"};
   else formats=new String[]{"mp4","webm"};
  }else{formats=name.toLowerCase(Locale.ROOT).endsWith(".zip")?new String[]{"unzip","zip"}:new String[]{"zip"};info="Satu ZIP per file. Ekstrak hingga 200 file ke satu folder tanpa struktur direktori.";}
  String[] choices=new String[formats.length];
  for(int i=0;i<formats.length;i++){String f=formats[i];choices[i]=f.equals("unzip")?"Ekstrak ZIP":f.equals("pdf_zip")?"JPG per halaman (ZIP)":f.substring(f.lastIndexOf('_')+1).toUpperCase(Locale.ROOT);}
  LinearLayout p=a.box(null,false,18);
  a.label(p,items.size()==1?name:items.size()+" file • pilih format yang sama",15,0xff151820,true);
  Spinner dest=new Spinner(a),quality=new Spinner(a);
  dest.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,choices));
  String[] options=category==1?new String[]{"Hemat · 480p","Standar · 720p","Tinggi · 1080p"}:category==2?new String[]{"Hemat · 96 kbps","Standar · 160 kbps","Tinggi · 256 kbps"}:new String[]{"Hemat ruang","Seimbang","Kualitas tinggi"};
  quality.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,options));quality.setSelection(a.prefs.getInt("quality",group==4?0:1));
  a.label(p,"Format hasil",13,0xff535964,false);p.addView(dest,-1,a.dp(54));if(group!=5&&group!=6&&!(group==3&&!pdf)){a.label(p,"Kualitas",13,0xff535964,false);p.addView(quality,-1,a.dp(54));}
  a.label(p,info,14,0xff515462,false);
  final boolean compress=group==4;
  new AlertDialog.Builder(a).setTitle(group==4?"Kompres file":"Format hasil").setView(p).setNegativeButton("Batal",null).setPositiveButton("Mulai",(d,i)->{
   go(3);Convert.status="Menyiapkan konversi…";status();
   for(Uri uri:items){
    Intent intent=new Intent(a,Convert.class).setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      .putExtra("compress",compress).putExtra("fmt",formats[dest.getSelectedItemPosition()]).putExtra("q",new int[]{42,78,94}[quality.getSelectedItemPosition()]);
    a.startForegroundService(intent);
   }
   if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
  }).show();
 }
}
