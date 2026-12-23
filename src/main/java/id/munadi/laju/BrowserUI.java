package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import android.net.Uri;
import java.util.*;
import org.json.JSONArray;

final class BrowserUI {
 final Browser b;
 final boolean priv;
 final int fg,bg,mut,blue,soft;
 final Typeface font,bold;
 FrameLayout stage;
 LinearLayout top,landing,toolbar;
 ScrollView home;
 ProgressBar progress;
 TextView counter;
 View back,next,shield;
 EditText input;
 final ArrayList<Bitmap> shots=new ArrayList<>();
 final ArrayList<Boolean> homes=new ArrayList<>();
 BrowserUI(Browser host){
  b=host;priv=b instanceof PrivateBrowser;fg=b.fg;bg=b.surface;mut=b.muted;blue=b.action;soft=bg==Color.WHITE?0xfff1f2f5:0xff292b33;
  font=Typeface.createFromAsset(b.getAssets(),"inter.ttf");bold=Typeface.create(font,650,false);
  shots.add(null);homes.add(true);
 }
 int dp(int d){return Math.round(b.getResources().getDisplayMetrics().density*d);}
 GradientDrawable round(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 LinearLayout box(boolean row){LinearLayout l=new LinearLayout(b);l.setOrientation(row?0:1);l.setGravity(row?Gravity.CENTER_VERTICAL:Gravity.START);return l;}
 void space(LinearLayout p,int h){p.addView(new View(b),dp(h),dp(h));}
 void grow(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 TextView text(String s,int size,int color,boolean heavy){TextView t=new TextView(b);t.setText(s);t.setTextSize(size);t.setTypeface(heavy?bold:font);t.setTextColor(color);return t;}
 TextView action(String s,Runnable run){TextView t=text(s,15,blue,true);t.setGravity(17);t.setMinHeight(dp(48));t.setPadding(dp(8),0,dp(8),0);t.setOnClickListener(v->run.run());return t;}
 View icon(int n,String label,Runnable run){
  FrameLayout frame=new FrameLayout(b);frame.setMinimumWidth(dp(46));frame.setMinimumHeight(dp(48));frame.setContentDescription(label);
  frame.addView(new Symbol(b,n,n==21?blue:fg),new FrameLayout.LayoutParams(dp(23),dp(23),17));
  frame.setOnClickListener(v->run.run());return frame;
 }
 void rule(LinearLayout p){View l=new View(b);l.setBackgroundColor(bg==Color.WHITE?0xffdee0e4:0xff373a40);p.addView(l,-1,dp(1));}
 void toast(String s){Toast.makeText(b,s,0).show();}
 void keyboardOff(){b.getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(stage.getWindowToken(),0);stage.requestFocus();}
 EditText field(){
  EditText t=new EditText(b);t.setSingleLine();t.setInputType(0x80001);t.setImeOptions(2|0x1000000);t.setHint("Cari atau ketik alamat");t.setTextSize(15);t.setTextColor(fg);t.setHintTextColor(mut);t.setTypeface(font);t.setBackground(null);t.setPadding(0,0,0,0);t.setMinimumHeight(dp(48));t.setSelectAllOnFocus(true);
  t.setOnEditorActionListener((v,id,e)->{if(e==null||e.getAction()==KeyEvent.ACTION_DOWN)submit(t);return true;});return t;
 }
 void voice(){try{b.startActivityForResult(new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM),62);}catch(Exception e){toast("Pencarian suara tidak tersedia di perangkat ini");}}
 void submit(EditText t){String url=Navigator.parse(t.getText().toString());if(url==null){t.setError("Masukkan kata kunci atau alamat HTTPS");return;}if(b.getSharedPreferences("prefs",0).getBoolean("duck",false)&&url.startsWith("https://www.google.com/search?q=")&&!t.getText().toString().contains("google.com"))url=url.replace("https://www.google.com/search?q=","https://duckduckgo.com/?q=");keyboardOff();b.openTyped(url);}
 void header(LinearLayout root){
  top=box(true);root.addView(top,-1,dp(60));top.addView(icon(18,"Kembali ke Laju",b::leave));
  LinearLayout pill=box(true);pill.setBackground(round(soft,26));grow(top,pill);space(top,10);
  shield=icon(21,"Perlindungan situs",this::panel);pill.addView(shield);
  b.address=field();grow(pill,b.address);b.address.setOnFocusChangeListener((v,has)->{if(!has&&!b.current.isEmpty())b.address.setText(b.current);});
  pill.addView(icon(20,"Muat ulang",()->{if(b.address.hasFocus()&&!b.address.getText().toString().equals(b.current))submit(b.address);else{keyboardOff();b.approved=b.current;b.web.reload();}}));
  progress=new ProgressBar(b,null,android.R.attr.progressBarStyleHorizontal);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(blue));root.addView(progress,-1,dp(3));progress.setVisibility(View.GONE);
 }
 void mount(LinearLayout root,FrameLayout frame){
  stage=frame;stage.setFocusableInTouchMode(true);home=new ScrollView(b);home.setBackgroundColor(bg);landing=box(false);home.addView(landing);stage.addView(home,1,new FrameLayout.LayoutParams(-1,-1));
  rule(root);toolbar=box(true);root.addView(toolbar,-1,dp(58));
  back=icon(18,"Kembali",b::onBackPressed);next=icon(19,"Maju",this::forward);
  grow(toolbar,back);grow(toolbar,next);grow(toolbar,icon(0,"Beranda browser",()->showHome(true)));
  FrameLayout tab=new FrameLayout(b);counter=text("1",13,fg,true);counter.setGravity(17);GradientDrawable outline=round(bg,5);outline.setStroke(dp(2),fg);counter.setBackground(outline);tab.addView(counter,new FrameLayout.LayoutParams(dp(25),dp(25),17));tab.setMinimumHeight(dp(48));tab.setContentDescription("Kelola tab");tab.setOnClickListener(v->tabs());grow(toolbar,tab);
  grow(toolbar,icon(17,"Menu browser",b::menu));showHome(true);
 }
 boolean atHome(){return home!=null&&home.getVisibility()==0;}
 void forward(){
  if(atHome()){if(!b.current.isEmpty())showHome(false);return;}
  if(!b.web.canGoForward())return;
  WebBackForwardList h=b.web.copyBackForwardList();WebHistoryItem item=h.getItemAtIndex(h.getCurrentIndex()+1);
  if(item!=null&&b.valid(item.getUrl())){b.approved=item.getUrl();b.web.goForward();}
 }
 void sync(){
  if(counter==null)return;counter.setText(""+b.pages.size());
  next.setEnabled(atHome()?!b.current.isEmpty():b.web.canGoForward());next.setAlpha(next.isEnabled()?1:.32f);
  shield.setAlpha(b.enabled?1:.4f);shield.setContentDescription("AdBlock "+(b.enabled?"aktif":"nonaktif")+", "+b.blocked+" diblokir");
 }
 void showHome(boolean on){
  if(home==null)return;
  keyboardOff();b.clearNotice();home.setVisibility(on?0:8);top.setVisibility(on?8:0);
  b.web.setVisibility(on?8:0);if(on){b.web.onPause();progress.setVisibility(8);buildHome();}else b.web.onResume();
  b.floatFile.setVisibility(on||b.urls.isEmpty()?8:0);toolbar.setVisibility(0);sync();
 }
 void privateMode(){if(priv)b.finish();else b.startActivityForResult(new Intent(b,PrivateBrowser.class),60);}
 void buildHome(){
  landing.removeAllViews();landing.setPadding(dp(18),dp(4),dp(18),dp(16));
  LinearLayout bar=box(true);landing.addView(bar,-1,-2);
  bar.addView(icon(18,"Kembali ke Laju",b::leave));TextView title=text(priv?"Privat":"Laju",16,fg,true);title.setOnClickListener(v->b.leave());grow(bar,title);
  bar.addView(icon(23,priv?"Keluar mode privat":"Mode privat",this::privateMode));
  space(landing,29);LinearLayout brand=box(true);brand.setGravity(17);ImageView logo=new ImageView(b);logo.setImageDrawable(b.getApplicationInfo().loadIcon(b.getPackageManager()));brand.addView(logo,dp(68),dp(68));space(brand,7);brand.addView(text("Laju",35,fg,true));landing.addView(brand,-1,-2);space(landing,24);
  LinearLayout search=box(true);search.setBackground(round(soft,28));landing.addView(search,-1,dp(54));input=field();
  search.addView(icon(16,"Cari",()->submit(input)));grow(search,input);search.addView(icon(25,"Pencarian suara",this::voice));
  space(landing,17);
  if(!pending.isEmpty()&&!priv){LinearLayout resume=box(true);landing.addView(resume,-1,-2);grow(resume,action("Pulihkan sesi terakhir",this::restore));resume.addView(icon(22,"Buang sesi",()->{pending="";b.browserPrefs.edit().remove("session23").apply();buildHome();}));}
  if(priv){landing.addView(text("Mode privat",20,fg,true));space(landing,10);landing.addView(text("Laju tidak menyimpan riwayat penjelajahan ini. Unduhan tetap tersimpan. Pencarian dikirim ke mesin pencari yang dipilih.",14,mut,false));return;}
  LinearLayout heading=box(true);landing.addView(heading,-1,-2);grow(heading,text("Favorit",19,fg,true));heading.addView(action("Edit",this::edit));
  LinearLayout links=box(true);landing.addView(links,-1,-2);
  for(int i=0;i<4;i++){
   String url=fav(i);String name=shortHost(url);LinearLayout item=box(false);item.setGravity(17);item.setMinimumHeight(dp(83));grow(links,item);
   TextView symbol=text(name.substring(0,1).toUpperCase(Locale.ROOT),21,fg,true);symbol.setBackground(round(soft,14));symbol.setGravity(17);Bitmap logoSite=siteIcon(b.hostname(url));if(logoSite==null)item.addView(symbol,dp(42),dp(42));else{ImageView image=new ImageView(b);image.setImageBitmap(logoSite);image.setBackground(round(soft,14));int pad=dp(7);image.setPadding(pad,pad,pad,pad);item.addView(image,dp(42),dp(42));}space(item,7);
   TextView label=text(name,12,fg,false);label.setGravity(17);label.setSingleLine();label.setEllipsize(android.text.TextUtils.TruncateAt.END);item.addView(label);item.setOnClickListener(v->b.openTyped(url));
  }
  space(landing,13);LinearLayout rec=box(true);landing.addView(rec,-1,-2);grow(rec,text("Baru dikunjungi",18,fg,true));rec.addView(icon(24,"Riwayat",this::history));
  List<String> recent=recent();
  if(recent.isEmpty())landing.addView(text("Situs yang Anda buka akan muncul di sini.",14,mut,false));
  for(int i=0;i<Math.min(4,recent.size());i++){
   String url=recent.get(i);LinearLayout item=box(true);item.setMinimumHeight(dp(54));item.addView(new Symbol(b,1,mut),dp(21),dp(21));space(item,12);
   TextView label=text(b.hostname(url),15,fg,true);label.setSingleLine();grow(item,label);item.setOnClickListener(v->b.openTyped(url));landing.addView(item,-1,-2);
  }
 }
 final String[] defaults={"https://www.google.com/","https://www.youtube.com/","https://id.wikipedia.org/","https://github.com/"};
 String fav(int i){return b.browserPrefs.getString("fav"+i,defaults[i]);}
 String shortHost(String url){String h=b.hostname(url).replaceFirst("^www[.]","");if(h.equals("id.wikipedia.org"))return "Wikipedia";if(h.equals("youtube.com"))return "YouTube";if(h.equals("github.com"))return "GitHub";if(h.isEmpty())return "Situs";return h.substring(0,1).toUpperCase(Locale.ROOT)+h.substring(1).split("[.]")[0];}
 void edit(){
  String[] names=new String[4];for(int i=0;i<4;i++)names[i]=b.hostname(fav(i));
  new AlertDialog.Builder(b).setTitle("Ubah favorit").setItems(names,(d,i)->{
   EditText field=new EditText(b);field.setSingleLine();field.setText(fav(i));field.setSelectAllOnFocus(true);
   new AlertDialog.Builder(b).setTitle("Alamat situs").setView(field).setNegativeButton("Batal",null).setPositiveButton("Simpan",(z,k)->{
    String raw=field.getText().toString().trim();String url=Navigator.parse(raw);
    if(url==null||!raw.contains(".")||raw.matches(".*\\s.*")){toast("Alamat tidak valid");return;}
    b.browserPrefs.edit().putString("fav"+i,url).apply();buildHome();
   }).show();
  }).show();
 }
 List<String> recent(){
  List<String> entries=new ArrayList<>();if(priv)return entries;
  try{JSONArray a=new JSONArray(b.browserPrefs.getString("recent","[]"));for(int i=0;i<a.length();i++)entries.add(a.getString(i));}catch(Exception ignored){}return entries;
 }
 void remember(String url){
  if(priv||!b.valid(url))return;
  Uri u=Uri.parse(url);String safe=u.buildUpon().clearQuery().fragment(null).build().toString();if(safe.length()>1024)return;
  List<String> entries=recent();entries.remove(safe);entries.add(0,safe);
  android.content.SharedPreferences.Editor meta=b.getSharedPreferences("visit24",0).edit();
  if(entries.size()>200){String last=entries.get(200);meta.remove(last).remove("t"+last);}
  String title=b.web.getTitle();if(title==null||title.startsWith("http"))title=b.hostname(safe);
  meta.putString(safe,title.substring(0,Math.min(180,title.length()))).putLong("t"+safe,System.currentTimeMillis()).apply();
  b.browserPrefs.edit().putString("recent",new JSONArray(entries.subList(0,Math.min(200,entries.size()))).toString()).apply();
 }
 void history(){
  if(priv){toast("Riwayat dinonaktifkan");return;}
  new History(this).show();
 }
 void capture(){
  int i=b.selected;homes.set(i,atHome());b.titles.set(i,atHome()?"Tab baru":b.host);
  View target=atHome()?home:b.web;
  if(target.getWidth()<1||target.getHeight()<1)return;
  try{
   Bitmap bmp=Bitmap.createBitmap(320,420,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(bmp);c.drawColor(bg);float scale=320f/target.getWidth();c.scale(scale,scale);c.translate(-target.getScrollX(),-target.getScrollY());target.draw(c);shots.set(i,bmp);
  }catch(RuntimeException ignored){}
 }
 void addTab(){if(b.pages.size()>=12){toast("Tutup salah satu dari 12 tab dulu");return;}b.switchPage(b.pages.size(),false);}
 void closeTab(int i){
  String old=urlAt(i);if(b.valid(old))closed=old;
  if(i==b.selected){b.switchPage(i,true);return;}
  b.pages.remove(i);b.titles.remove(i);shots.remove(i);homes.remove(i);if(b.selected>i)b.selected--;sync();
 }
 void tabs(){
  keyboardOff();capture();Dialog dialog=new Dialog(b,android.R.style.Theme_Material_Light_NoActionBar);
  LinearLayout root=box(false);root.setBackgroundColor(bg);root.setPadding(dp(12),dp(10),dp(12),dp(10));
  LinearLayout head=box(true);root.addView(head,-1,-2);head.addView(icon(18,"Kembali",dialog::dismiss));
  grow(head,text(b.pages.size()+(priv?" tab privat":" tab"),20,fg,true));head.addView(icon(23,"Mode privat",()->{dialog.dismiss();privateMode();}));head.addView(icon(17,"Menu",()->{dialog.dismiss();b.menu();}));
  ScrollView sc=new ScrollView(b);LinearLayout group=box(false);sc.addView(group);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));sc.setFillViewport(true);group.setGravity(Gravity.TOP);
  LinearLayout row=null;
  for(int i=0;i<b.pages.size();i++){
   if(i%2==0){space(group,10);row=box(true);group.addView(row,-1,-2);}else space(row,10);
   final int index=i;
   LinearLayout cell=box(false);cell.setTag("tab23");row.addView(cell,new LinearLayout.LayoutParams(0,dp(230),1));GradientDrawable g=round(soft,13);g.setStroke(dp(i==b.selected?2:1),i==b.selected?blue:mut);
   cell.setBackground(g);cell.setPadding(dp(3),dp(2),dp(3),dp(4));cell.setOnClickListener(v->{dialog.dismiss();b.switchPage(index,false);});
   LinearLayout label=box(true);cell.addView(label,-1,-2);space(label,7);
   TextView title=text(b.titles.get(i),13,fg,true);title.setSingleLine();title.setEllipsize(android.text.TextUtils.TruncateAt.END);grow(label,title);
   label.addView(icon(22,"Tutup tab "+(i+1),()->{dialog.dismiss();closeTab(index);if(!b.isFinishing())tabs();}));
   ImageView preview=new ImageView(b);preview.setImageBitmap(shots.get(i));preview.setScaleType(ImageView.ScaleType.FIT_START);preview.setBackground(round(bg,9));preview.setClipToOutline(true);if(shots.get(i)!=null)cell.addView(preview,-1,dp(174));else{
    TextView fallback=text(homes.get(i)?"Laju":b.titles.get(i),16,fg,true);fallback.setGravity(17);fallback.setBackground(round(bg,9));cell.addView(fallback,-1,dp(174));}
   cell.setContentDescription("Tab "+(i+1)+" "+b.titles.get(i));
   cell.setOnTouchListener(new View.OnTouchListener(){
    float start;
    public boolean onTouch(View view,MotionEvent e){
     float dx=e.getRawX()-start;
     switch(e.getActionMasked()){
      case 0:start=e.getRawX();break;
      case 2:if(Math.abs(dx)>dp(14)){view.getParent().requestDisallowInterceptTouchEvent(true);view.setTranslationX(dx);}break;
      case 1:case 3:view.setTranslationX(0);if(e.getActionMasked()==1&&Math.abs(dx)>dp(65)){dialog.dismiss();closeTab(index);tabs();return true;}
     }return false;
    }
   });
  }
  if(b.pages.size()%2!=0){space(row,10);row.addView(new View(b),new LinearLayout.LayoutParams(0,1,1));}
  LinearLayout foot=box(true);root.addView(foot,-1,-2);foot.addView(action("＋ Tab baru",()->{dialog.dismiss();addTab();}));foot.addView(new View(b),new LinearLayout.LayoutParams(0,1,1));if(!closed.isEmpty())foot.addView(action("Pulihkan",()->{if(b.pages.size()>=12){toast("Batas 12 tab");return;}dialog.dismiss();addTab();b.openTyped(closed);closed="";}));foot.addView(action("Selesai",dialog::dismiss));
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(12)+i.getSystemWindowInsetLeft(),dp(10)+i.getSystemWindowInsetTop(),dp(12)+i.getSystemWindowInsetRight(),dp(10)+i.getSystemWindowInsetBottom());return i;});dialog.setContentView(root,new ViewGroup.LayoutParams(-1,-1));dialog.show();dialog.getWindow().setLayout(-1,-1);
 }
 final Map<String,Boolean> ephemeral=new HashMap<>();
 boolean pref(String key){return priv?ephemeral.getOrDefault(key,true):b.getSharedPreferences("shield",0).getBoolean(key,true);}
 void save(String key,boolean v){if(priv)ephemeral.put(key,v);else b.getSharedPreferences("shield",0).edit().putBoolean(key,v).apply();}
 void loadRules(){b.enabled=pref(b.host);b.ads=pref("ads:"+b.host);b.redirect=priv?pref("redirect:"+b.host):b.getSharedPreferences("shield",0).getBoolean("redirect:"+b.host,b.getSharedPreferences("prefs",0).getBoolean("redirect24",true));b.popup=pref("popup:"+b.host);b.strict=b.enabled&&(priv?ephemeral.getOrDefault("max:"+b.host,false):b.getSharedPreferences("shield",0).getBoolean("max:"+b.host,false));sync();}
 Switch option(LinearLayout container,String name,boolean value){
  Switch s=new Switch(b);s.setText(name);s.setTextSize(15);s.setTypeface(font);s.setTextColor(fg);s.setChecked(value);s.setMinHeight(dp(56));s.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
  s.setTrackTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{0xff1049df,0xff989da4}));
  container.addView(s,-1,-2);return s;
 }
 void panel(){
  if(b.host.isEmpty()){toast("Buka situs terlebih dahulu");return;}
  keyboardOff();String site=b.host;int generation=b.page;
  Dialog d=new Dialog(b);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
  ScrollView sc=new ScrollView(b);LinearLayout content=box(false);sc.addView(content);content.setPadding(dp(22),dp(14),dp(22),dp(22));content.setBackground(round(bg,20));
  LinearLayout head=box(true);content.addView(head,-1,-2);head.addView(new Symbol(b,21,blue),dp(28),dp(28));space(head,11);
  LinearLayout lines=box(false);grow(head,lines);lines.addView(text("AdBlock",21,fg,true));lines.addView(text(site,13,mut,false));head.addView(icon(22,"Tutup",d::dismiss));space(content,12);rule(content);
  Switch master=option(content,"Lindungi situs ini",b.enabled);rule(content);
  TextView count=text(b.blocked+" permintaan diblokir",15,fg,true);count.setMinHeight(dp(52));count.setGravity(Gravity.CENTER_VERTICAL);content.addView(count);rule(content);
  Switch ads=option(content,"Blokir iklan",b.ads),redirect=option(content,"Cegah pengalihan",b.redirect),popup=option(content,"Blokir pop-up",b.popup);
  LinearLayout modes=box(true);content.addView(modes,-1,-2);
  String[] labels={"Standar","Ketat","Maksimal"};boolean[] max={b.strict};
  TextView hint=text("",13,mut,false);content.addView(hint);
  Runnable describe=()->hint.setText(max[0]?"Maksimal · Tinjau perpindahan halaman, termasuk di situs ini.":redirect.isChecked()?"Ketat · Tinjau perpindahan antarhost.":"Standar · Izinkan perpindahan biasa.");
  redirect.setOnCheckedChangeListener((v,on)->{max[0]=false;describe.run();});describe.run();
  for(int i=0;i<3;i++){int n=i;grow(modes,action(labels[i],()->{master.setChecked(true);ads.setChecked(true);popup.setChecked(true);redirect.setChecked(n>0);max[0]=n==2;describe.run();}));}
  Runnable update=()->{for(Switch s:new Switch[]{ads,redirect,popup}){s.setEnabled(master.isChecked());s.setAlpha(s.isEnabled()?1:.4f);}};master.setOnCheckedChangeListener((v,on)->update.run());update.run();
  content.addView(text("Perubahan akan memuat ulang halaman.",13,mut,false));space(content,10);
  TextView apply=action("Terapkan",()->{
   d.dismiss();if(generation!=b.page||!site.equals(b.host)){toast("Halaman telah berubah");return;}
   save("max:"+site,max[0]);save(site,master.isChecked());save("ads:"+site,ads.isChecked());save("redirect:"+site,redirect.isChecked());save("popup:"+site,popup.isChecked());loadRules();
   if(!b.enabled)b.strict=false;b.approved=b.current;b.web.reload();
  });apply.setTextColor(Color.WHITE);apply.setBackground(round(0xff1049df,12));content.addView(apply,-1,-2);
  d.setContentView(sc);android.view.Window window=d.getWindow();window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.setGravity(Gravity.BOTTOM);d.show();window.setLayout(-1,-2);
 }
 String closed="",pending="";
 boolean skipSave;
 String urlAt(int i){
  if(i==b.selected)return b.current;
  Bundle state=b.pages.get(i);return state==null?"":state.getString("laju.fallback","");
 }
 void persist(){
  if(priv||skipSave)return;
  JSONArray positions=new JSONArray();JSONArray urls=new JSONArray();boolean any=false;
  for(int i=0;i<b.pages.size();i++){
   String url=urlAt(i);
   if(!b.valid(url)||url.length()>2048)url="";
   else{url=Uri.parse(url).buildUpon().clearQuery().fragment(null).build().toString();any=true;}
   urls.put(url);positions.put(i==b.selected?b.web.getScrollY():b.pages.get(i)==null?0:b.pages.get(i).getInt("scroll23"));
  }
  if(!any&&!pending.isEmpty())return;
  pending="";
  b.browserPrefs.edit().putString("session23",any?urls.toString():"").putString("pos24",positions.toString()).putInt("active23",b.selected).apply();
 }
 void offerRestore(){
  if(priv)return;
  pending=b.browserPrefs.getString("session23","");
  if(!pending.isEmpty())buildHome();
 }
 void restore(){
  if(priv||pending.isEmpty())return;
  if(b.pages.size()!=1||!b.current.isEmpty()){toast("Tutup tab aktif sebelum memulihkan");return;}
  try{
   JSONArray urls=new JSONArray(pending);JSONArray positions=new JSONArray(b.browserPrefs.getString("pos24","[]"));
   int count=Math.min(12,urls.length());if(count==0)return;
   int active=Math.max(0,Math.min(count-1,b.browserPrefs.getInt("active23",0)));
   pending="";
   for(int i=0;i<count;i++){
    String url=urls.optString(i);boolean empty=!b.valid(url);
    if(i>0){b.pages.add(null);b.titles.add("Tab baru");shots.add(null);homes.add(true);}
    if(!empty){
     Bundle state=new Bundle();state.putString("laju.fallback",url);state.putInt("scroll23",positions.optInt(i));
     b.pages.set(i,state);b.titles.set(i,b.hostname(url));homes.set(i,false);
    }
   }
   if(active!=0){Bundle first=b.pages.get(0);String title=b.titles.get(0);boolean homeFirst=homes.get(0);
    b.switchPage(active,false);b.pages.set(0,first);b.titles.set(0,title);homes.set(0,homeFirst);shots.set(0,null);
   }else if(!homes.get(0)){b.pendingScroll=positions.optInt(0);b.openTyped(urls.optString(0));}else buildHome();
   sync();
  }catch(Exception e){toast("Sesi tidak dapat dibuka");}
 }
 void cacheIcon(String host,Bitmap icon){
  if(priv||skipSave)return;
  History.icons.put(host,Bitmap.createScaledBitmap(icon,48,48,true));
  for(int i=0;i<4;i++)if(b.hostname(fav(i)).equals(host)){
   try{
    java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
    Bitmap.createScaledBitmap(icon,64,64,true).compress(Bitmap.CompressFormat.PNG,100,bytes);
    b.browserPrefs.edit().putString("site23"+i,host+" "+android.util.Base64.encodeToString(bytes.toByteArray(),2)).apply();
   }catch(Exception ignored){}return;
  }
 }
 Bitmap siteIcon(String host){
  if(priv)return null;if(History.icons.get(host)!=null)return History.icons.get(host);
  for(int i=0;i<4;i++){
   String data=b.browserPrefs.getString("site23"+i,"");
   if(data.startsWith(host+" "))try{byte[] bytes=android.util.Base64.decode(data.substring(host.length()+1),2);return BitmapFactory.decodeByteArray(bytes,0,bytes.length);}catch(Exception ignored){}
  }return null;
 }
 void menu(String[] items,DialogInterface.OnClickListener run){
  Dialog d=new Dialog(b);d.requestWindowFeature(1);
  ScrollView scroll=new ScrollView(b);LinearLayout list=box(false);scroll.addView(list);
  list.setPadding(dp(20),dp(14),dp(20),dp(28));list.setBackground(round(bg,22));
  LinearLayout header=box(true);list.addView(header,-1,-2);grow(header,text("Menu browser",20,fg,true));header.addView(icon(22,"Tutup",d::dismiss));
  int[][] groups={{13,6,8,10,2},{1,5,11,4},{12,0,3,7,9}};
  int[][] icons={{14,12,23,24,1},{1,13,16,20},{21,21,21,20,21}};
  String[] names={"Penjelajahan","Halaman ini","Perlindungan"};
  for(int g=0;g<3;g++){
   if(g==1&&atHome())continue;
   rule(list);space(list,10);list.addView(text(names[g],13,blue,true));
   for(int j=0;j<groups[g].length;j++){
    int id=groups[g][j];if((priv&&(id==1||id==2||id==10))||(atHome()&&(id==12||id==0||id==9)))continue;
    LinearLayout row=box(true);row.setMinimumHeight(dp(48));row.addView(new Symbol(b,icons[g][j],fg),dp(21),dp(21));space(row,14);
    grow(row,text(priv&&id==8?"Keluar mode privat":items[id],16,fg,false));list.addView(row,-1,-2);
    row.setOnClickListener(v->{d.dismiss();run.onClick(d,id);});
   }
  }
  d.setContentView(scroll);android.view.Window w=d.getWindow();w.setGravity(Gravity.BOTTOM);w.setBackgroundDrawable(new ColorDrawable(0));d.show();w.setLayout(-1,-2);
 }

}
