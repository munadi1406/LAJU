package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import java.util.*;
import org.json.JSONArray;
final class History{
 static final android.util.LruCache<String,Bitmap> icons=new android.util.LruCache<>(64);
 final BrowserUI u;final Browser b;final Dialog dialog;final SharedPreferences meta;
 LinearLayout list;EditText input;
 History(BrowserUI ui){u=ui;b=u.b;dialog=new Dialog(b,android.R.style.Theme_Material_Light_NoActionBar);meta=b.getSharedPreferences("visit24",0);}
 void show(){
  LinearLayout root=u.box(false);root.setBackgroundColor(u.bg);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(u.dp(16),i.getSystemWindowInsetTop()+u.dp(8),u.dp(16),i.getSystemWindowInsetBottom());return i;});
  LinearLayout head=u.box(true);root.addView(head,-1,-2);head.addView(u.icon(18,"Kembali",dialog::dismiss));u.grow(head,u.text("Riwayat",22,u.fg,true));head.addView(u.action("Hapus semua",()->new AlertDialog.Builder(b).setMessage("Hapus riwayat dan sesi tersimpan?").setNegativeButton("Batal",null).setPositiveButton("Hapus",(d,k)->{
   u.skipSave=true;u.pending=u.closed="";icons.evictAll();meta.edit().clear().apply();
   b.browserPrefs.edit().remove("recent").remove("session23").remove("pos24").remove("site230").remove("site231").remove("site232").remove("site233").apply();update();
  }).show()));
  input=new EditText(b);input.setSingleLine();input.setHint("Cari judul atau situs");input.setHintTextColor(u.mut);input.setTextColor(u.fg);input.setBackground(u.round(u.soft,22));input.setPadding(u.dp(16),0,u.dp(16),0);root.addView(input,-1,u.dp(48));
  ScrollView sc=new ScrollView(b);list=u.box(false);sc.addView(list);root.addView(sc,-1,-1);
  input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int i,int j,int k){}public void onTextChanged(CharSequence s,int i,int j,int k){}public void afterTextChanged(android.text.Editable s){draw();sc.scrollTo(0,0);}});
  draw();dialog.setContentView(root);dialog.show();
 }
 void update(){draw();if(u.atHome())u.buildHome();}
 void draw(){
  list.removeAllViews();String query=input.getText().toString().trim().toLowerCase(Locale.ROOT),prior="";
  java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("d MMMM yyyy",new Locale("id","ID")),time=new java.text.SimpleDateFormat("HH:mm",Locale.ROOT);
  Calendar now=Calendar.getInstance();String today=fmt.format(now.getTime());now.add(Calendar.DATE,-1);String yesterday=fmt.format(now.getTime());
  for(String url:u.recent()){
   String host=b.hostname(url),title=meta.getString(url,host);
   if(!(title+" "+url).toLowerCase(Locale.ROOT).contains(query))continue;
   long t=meta.getLong("t"+url,0);String date=t==0?"Sebelumnya":fmt.format(new Date(t));
   if(!prior.equals(date)){prior=date;u.space(list,18);list.addView(u.text(date.equals(today)?"Hari ini":date.equals(yesterday)?"Kemarin":date,14,u.blue,true));}
   LinearLayout row=u.box(true);row.setMinimumHeight(u.dp(72));list.addView(row,-1,-2);
   Bitmap img=u.siteIcon(host);if(img==null)row.addView(new Symbol(b,1,u.mut),u.dp(26),u.dp(26));else{ImageView iv=new ImageView(b);iv.setImageBitmap(img);row.addView(iv,u.dp(26),u.dp(26));}
   u.space(row,12);LinearLayout col=u.box(false);u.grow(row,col);TextView name=u.text(title,15,u.fg,true);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);col.addView(name);col.addView(u.text(host+(t==0?"":"  ·  "+time.format(new Date(t))),13,u.mut,false));
   row.addView(u.icon(22,"Hapus "+title,()->{List<String> all=u.recent();all.remove(url);b.browserPrefs.edit().putString("recent",new JSONArray(all).toString()).apply();meta.edit().remove(url).remove("t"+url).apply();update();}));
   row.setOnClickListener(v->{dialog.dismiss();b.openTyped(url);});
   row.setOnLongClickListener(v->{new AlertDialog.Builder(b).setTitle(host).setItems(new String[]{"Buka di tab baru","Salin tautan"},(d,k)->{
    if(k==1)b.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("URL",url));else if(b.pages.size()<12){dialog.dismiss();u.addTab();b.openTyped(url);}else u.toast("Batas 12 tab");
   }).show();return true;});
  }
  if(list.getChildCount()==0){u.space(list,22);list.addView(u.text("Tidak ada riwayat yang cocok.",15,u.mut,false));}
 }
}
