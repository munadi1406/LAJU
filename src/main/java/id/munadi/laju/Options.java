package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;
final class Options{
 final Main a;final SharedPreferences p;final Dialog d;LinearLayout list;String group;
 Options(Main m){a=m;p=a.prefs;d=new Dialog(m,android.R.style.Theme_Material_Light_NoActionBar);}
 void section(String name){group=name;a.gap(list,15);TextView title=a.label(list,name,14,a.blue,true);title.setTag(name);}
 LinearLayout line(String name){
  LinearLayout r=a.box(list,true,0);r.setTag(group+" "+name);r.setMinimumHeight(a.dp(54));r.setGravity(16);
  a.label(r,name,15,a.body,false).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));return r;
 }
 void action(String name,Runnable run){LinearLayout r=line(name);a.label(r,"›",24,a.grey,false);r.setOnClickListener(v->run.run());}
 void toggle(String name,String key,boolean def){
  toggleFor(p,name,key,def);
 }
 void toggleFor(SharedPreferences settings,String name,String key,boolean def){
  LinearLayout r=line(name);Switch sw=new Switch(a);sw.setChecked(settings.getBoolean(key,def));sw.setContentDescription(name);r.addView(sw);
  sw.setOnCheckedChangeListener((v,on)->settings.edit().putBoolean(key,on).apply());r.setOnClickListener(v->sw.toggle());
 }
 void choose(String name,String key,int def,String...values){
  LinearLayout r=line(name);TextView value=a.label(r,values[p.getInt(key,def)],14,a.blue,true);
  r.setOnClickListener(v->new AlertDialog.Builder(a).setTitle(name).setSingleChoiceItems(values,p.getInt(key,def),(dlg,i)->{p.edit().putInt(key,i).apply();value.setText(values[i]);dlg.dismiss();}).show());
 }
 void show(){
  LinearLayout root=a.box(null,false,0);root.setBackgroundColor(a.canvas);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(a.dp(18),i.getSystemWindowInsetTop()+a.dp(6),a.dp(18),i.getSystemWindowInsetBottom());return i;});
  LinearLayout head=a.box(root,true,0);head.setGravity(16);TextView back=a.label(head,"←",26,a.body,false);back.setMinWidth(a.dp(48));back.setMinHeight(a.dp(52));back.setGravity(16);back.setOnClickListener(v->d.dismiss());a.label(head,"Pengaturan",23,a.body,true);
  EditText query=new EditText(a);query.setSingleLine();query.setHint("Cari pengaturan");query.setTextSize(15);query.setTextColor(a.body);query.setHintTextColor(a.grey);query.setPadding(a.dp(16),0,a.dp(16),0);query.setBackground(a.bg(a.pale,24));root.addView(query,-1,a.dp(48));
  ScrollView sc=new ScrollView(a);root.addView(sc,-1,-1);list=a.box(null,false,0);sc.addView(list);
  section("Umum");toggle("Animasi saat membuka Laju","intro",true);
  action(a.dark?"Gunakan tema terang":"Gunakan tema gelap",()->{p.edit().putBoolean("dark",!a.dark).apply();d.dismiss();a.recreate();});
  choose("Halaman awal","initial",0,"Beranda","Browser","Unduhan","Konversi","File Saya");
  section("Unduhan");action("Koneksi, Wi-Fi, kecepatan dan folder",a::settings);action("Antrean dan unduhan bersamaan",a::queue);
  toggle("Selalu gunakan satu koneksi","single24",false);
  section("Browser");toggle("Pulihkan sesi otomatis","restore24",true);toggle("Gunakan DuckDuckGo","duck",false);toggle("JavaScript untuk halaman baru","js24",true);
  section("AdBlock");toggleFor(a.getSharedPreferences("gecko25",0),"Tinjau perpindahan domain baru","shield27_strict",true);
  action("Reset pengecualian dan aturan situs",()->new AlertDialog.Builder(a).setMessage("Hapus izin, daftar blokir manual dan aturan per situs?").setPositiveButton("Reset",(x,y)->{a.getSharedPreferences("gecko25",0).edit().remove("shield26_exceptions").apply();a.getSharedPreferences("shield",0).edit().clear().apply();a.getSharedPreferences("browser6",0).edit().remove("allow24").remove("deny").apply();Toast.makeText(a,"Berlaku saat memuat halaman berikutnya",1).show();}).setNegativeButton("Batal",null).show());
  section("Pemutar video");choose("Kecepatan awal","speed24",3,"0,25×","0,5×","0,75×","1×","1,25×","1,5×","1,75×","2×","2,5×","3×");
  toggle("Lanjutkan posisi tontonan","resume24",true);toggle("Gestur video","gesture24",true);choose("Teks subtitle eksternal","font24",1,"Kecil","Sedang","Besar");
  section("Konversi dan kompresi");choose("Kualitas awal","quality",1,"Hemat","Standar","Tinggi");
  section("Privasi dan keamanan");action("Ruang privat",a.locker::show);action("Hapus posisi tontonan",()->{a.getSharedPreferences("play24",0).edit().clear().apply();Toast.makeText(a,"Posisi dihapus",0).show();});
  section("Penyimpanan");action("File saya",()->{d.dismiss();a.dashboard.go(4);});action("Bersihkan cache pratinjau",()->{Preview.cache.evictAll();History.icons.evictAll();Toast.makeText(a,"Cache memori dibersihkan",0).show();});
  section("Notifikasi");toggle("Konversi selesai","notify24",true);action("Notifikasi sistem Android",()->a.startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,a.getPackageName())));
  section("Tentang Laju by Axelia");action("Tentang aplikasi",a.extras::about);action("Statistik unduhan",a.extras::stats);action("Diagnostik",()->new Diagnostics(a).show());action("Alat dan cadangan",a.extras::menu);a.gap(list,28);
  query.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int i,int j,int k){}public void onTextChanged(CharSequence s,int i,int j,int k){}public void afterTextChanged(android.text.Editable s){for(int i=0;i<list.getChildCount();i++){View r=list.getChildAt(i);r.setVisibility(String.valueOf(r.getTag()).toLowerCase(Locale.ROOT).contains(s.toString().toLowerCase(Locale.ROOT))?0:8);}sc.scrollTo(0,0);}});
  d.setContentView(root);d.show();
 }
}
