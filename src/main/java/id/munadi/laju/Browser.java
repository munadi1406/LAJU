package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;

public class Browser extends Activity {
 BrowserUI ui; volatile boolean ads=true,redirect=true,popup=true;
 WebView web;
 Button floatFile;
 void hideAds(WebView view){
  if(!enabled||!ads||!browserPrefs.getBoolean("cosmetic",true))return;
  view.evaluateJavascript("(function(){if(document.getElementById('laju-filter'))return;let el=document.createElement('style');el.id='laju-filter';el.textContent='ins.adsbygoogle,div[id^=google_ads_],iframe[id^=aswift_],.ad-banner,.ad-container,.adsbox,.ad-slot,.popup-ads,.ad-overlay,[data-ad-slot],[id^=div-gpt-ad],.sponsored-ad{display:none!important;pointer-events:none!important}';(document.head||document.documentElement).appendChild(el)})()",null);
 }
 String current="";
 int pendingScroll; boolean strict;
 final ArrayList<Bundle> pages=new ArrayList<>();
 final ArrayList<String> titles=new ArrayList<>();
 int selected=0;
 void switchPage(int pos,boolean remove){
  if(pos==selected&&!remove)return;
  if(remove){
   pages.remove(selected);titles.remove(selected);ui.shots.remove(selected);ui.homes.remove(selected);
   if(pages.isEmpty()){pages.add(null);titles.add("Tab baru");ui.shots.add(null);ui.homes.add(true);}
   pos=Math.max(0,selected-1);
  }else{
   ui.capture();Bundle saved=new Bundle();web.saveState(saved);saved.putString("laju.fallback",current);saved.putInt("scroll23",web.getScrollY());pages.set(selected,saved);
   if(pos==pages.size()){pages.add(null);titles.add("Tab baru");ui.shots.add(null);ui.homes.add(true);}
  }
  web.stopLoading();clearNotice();page++;urls.clear();floatFile.setVisibility(View.GONE);found.setText("File (0)");
  current=host=approved="";strict=false;enabled=true;blocked=0;showShield();
  address.setText("");selected=pos;
  Bundle state=pages.get(pos);
  android.view.ViewGroup parent=(android.view.ViewGroup)web.getParent();
  int index=parent.indexOfChild(web);parent.removeView(web);web.destroy();
  createWeb(parent,index);
  pendingScroll=state==null?0:state.getInt("scroll23");if(state!=null){
   WebBackForwardList history=web.restoreState(state);
   if(history!=null&&history.getCurrentItem()!=null&&valid(history.getCurrentItem().getUrl())){
    current=history.getCurrentItem().getUrl();address.setText(current);host=hostname(current);
    approved=current;ui.loadRules();
   }else if(valid(state.getString("laju.fallback"))){
    current=state.getString("laju.fallback");host=hostname(current);address.setText(current);approved=current;ui.loadRules();web.loadUrl(current);
   }
  }
  ui.showHome(current.isEmpty()||ui.homes.get(selected));ui.sync();
 }
 void tabs(){ui.tabs();}
 void updateRules(boolean manual){
  new Thread(()->{
   boolean ok=true;
   try{if(AdList.domains.isEmpty())AdList.domains=AdList.parse(getAssets().open("adaway.txt"));AdList.refresh(getFilesDir(),manual);}catch(Exception e){ok=false;}
   String result=(ok?"AdAway • ":"Pembaruan gagal • ")+AdList.domains.size()+" domain";
   if(manual)runOnUiThread(()->Toast.makeText(this,result,1).show());
  }).start();
 }
 SharedPreferences browserPrefs;
 Set<String> saved(String key){
  return new TreeSet<>(browserPrefs.getStringSet(key,Collections.emptySet()));
 }
 void toggle(String key,String value){
  Set<String> set=saved(key);
  if(!set.remove(value))set.add(value);
  browserPrefs.edit().putStringSet(key,set).apply();
 }
 void manage(boolean bookmarks){
  String key=bookmarks?"marks":"deny";
  String[] entries=saved(key).toArray(new String[0]);
  if(entries.length==0){Toast.makeText(this,"Daftar kosong",0).show();return;}
  new AlertDialog.Builder(this).setTitle(bookmarks?"Bookmark":"Domain diblokir").setItems(entries,(d,i)->{
   String val=entries[i];
   AlertDialog.Builder box=new AlertDialog.Builder(this).setMessage(val).setNegativeButton("Batal",null)
    .setNeutralButton(bookmarks?"Hapus":"Izinkan",(a,b)->toggle(key,val));
   if(bookmarks)box.setPositiveButton("Buka",(a,b)->openTyped(val));
   box.show();
  }).show();
 }
 void menu(){
  String[] items={strict?"Matikan kunci halaman":"Kunci halaman saat ini",saved("marks").contains(current)?"Hapus bookmark":"Simpan bookmark","Daftar bookmark","Domain diblokir","Muat ulang","Bagikan halaman","Kelola tab ("+pages.size()+")","Perbarui AdAway • "+AdList.domains.size()+" domain","Mode privat",browserPrefs.getBoolean("cosmetic",true)?"Matikan penyaring banner":"Aktifkan penyaring banner","Riwayat situs","Cari file di halaman","AdBlock situs ini","Tab baru"};
  ui.menu(items,(d,i)->{
   if(i==10){ui.history();return;}
   if(i==13){ui.addTab();return;}
   if((i==0||i==1||i==4||i==5||i==11||i==12)&&ui.atHome()){ui.toast("Buka situs dahulu");return;}
   if(i==11){found.performClick();return;}
   if(i==12){ui.panel();return;}
   if(i==9){browserPrefs.edit().putBoolean("cosmetic",!browserPrefs.getBoolean("cosmetic",true)).apply();approved=current;web.reload();return;}
   if(i==6){tabs();return;}
   if(i==7){updateRules(true);return;}
   if(i==8){
    if(this instanceof PrivateBrowser){finish();return;}
    startActivityForResult(new Intent(this,PrivateBrowser.class),60);return;
   }
   if(this instanceof PrivateBrowser&&(i==1||i==2)){Toast.makeText(this,"Bookmark dinonaktifkan",0).show();return;}
   if(i==2&&this instanceof PrivateBrowser){Toast.makeText(this,"Bookmark dinonaktifkan",0).show();return;}
   if(i==2||i==3){manage(i==2);return;}
   if(!valid(current)){Toast.makeText(this,"Buka situs lebih dahulu",0).show();return;}
   if(i==0){strict=!strict;ui.save("max:"+host,strict);if(strict){enabled=true;ui.save(host,true);}showShield();}
   if(i==1)toggle("marks",current);
   if(i==4){approved=current;web.reload();}
   if(i==5)startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,current),"Bagikan"));
  });
 }
 TextView notice;
 String approved="",held="";
 String hostname(String url){
  String h=Uri.parse(url).getHost();
  return h==null?"":h.toLowerCase(Locale.ROOT);
 }
 void clearNotice(){held="";notice.setVisibility(View.GONE);}
 void openTyped(String url){
  if(!valid(url))return;ui.showHome(false);clearNotice();approved=url;address.setText(url);web.loadUrl(url);web.requestFocus();
 }
 boolean stopNavigation(String url){
  if(!valid(url))return true;
  if(url.equals(approved))return false;
  String dest=hostname(url);
  int decision=Shield.decide(host,dest,enabled&&(redirect||strict),strict,false,!current.isEmpty()&&!url.equals(current));
  if(enabled&&(saved("deny").contains(dest)||ads&&!host.equals(dest)&&(AdList.block(dest)||Shield.block(dest,false,true))))decision=2;
  else if(decision==2&&!ads)decision=1;
  if(decision==0||decision==1&&!strict&&!ui.priv&&saved("allow24").contains(host+" > "+dest))return false;
  blocked++;showShield();
  if(decision==2){notice.setText("Diblokir • "+dest);notice.setVisibility(View.VISIBLE);held="";}if(decision==1&&!held.equals(url)){
   held=url;
   notice.setText("Ditahan • "+hostname(url)+"   ›   Tinjau");
   notice.setVisibility(View.VISIBLE);
  }
  return true;
 }
 void review(){
  String target=held;
  if(target.isEmpty())return;
  new AlertDialog.Builder(this).setTitle("Pindah situs?")
   .setMessage("Dari "+host+" ke "+hostname(target)+"\n\n"+target)
   .setNeutralButton(hostname(target).equals(host)?null:"Blokir domain",(d,i)->{
    if(!hostname(target).equals(host)&&!saved("deny").contains(hostname(target)))toggle("deny",hostname(target));
    clearNotice();
   })
   .setNegativeButton("Tetap di sini",(d,i)->clearNotice())
   .setPositiveButton("Buka sekali",(d,i)->{if(target.equals(held))openTyped(target);}).show();
 }
 EditText address;
 Button found;
 volatile boolean enabled=true;
 int blocked;
 String host="";
 void showShield(){ui.sync();}
 LinkedHashSet<String> urls=new LinkedHashSet<>();
 volatile int page;
 boolean valid(String url){
  if(url==null||!url.startsWith("https://"))return false;
  Uri u=Uri.parse(url);return u.getHost()!=null&&u.getUserInfo()==null;
 }
 void leave(){backToMain("");}
 void backToMain(String url){
  if(this instanceof PrivateBrowser){if(valid(url))setResult(RESULT_OK,new Intent().putExtra("url",url));finish();return;}
  startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("fromBrowser",url));
 }
 protected void onPause(){super.onPause();if(web!=null)web.onPause();}
 protected void onResume(){super.onResume();if(web!=null&&!ui.atHome())web.onResume();}
 void send(String url){
  if(!valid(url)){Toast.makeText(this,"Hanya tautan HTTPS langsung",0).show();return;}
  backToMain(url);
 }
 void detect(String url){
  if(!valid(url))return;
  String path=Uri.parse(url).getPath();
  if(path==null||!path.matches("(?i).*\\.(m3u8|mp4|webm|mov|mkv|mp3|m4a|pdf|zip|rar|7z|apk|epub|docx|xlsx|iso|gz)$"))return;
  int current=page;
  runOnUiThread(()->{if(page==current&&urls.size()<60&&urls.add(url)){found.setText("File ("+urls.size()+")");if(!ui.atHome())floatFile.setVisibility(View.VISIBLE);}});
 }
 int surface=Color.WHITE,fg=0xff151619,muted=0xff545963,action=0xff1049df;
 Button button(LinearLayout l,String s,Runnable r){
  Button b=new Button(this);b.setText(s);b.setTextColor(action);b.setBackgroundColor(surface);b.setAllCaps(false);b.setOnClickListener(v->r.run());l.addView(b);return b;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);browserPrefs=getSharedPreferences("browser6",0);
  if(this instanceof PrivateBrowser||getSharedPreferences("prefs",0).getBoolean("dark",false)){surface=0xff101114;fg=Color.WHITE;muted=0xffc5c8d0;action=0xff91afff;}else getWindow().getDecorView().setSystemUiVisibility(8208);getWindow().setStatusBarColor(surface);getWindow().setNavigationBarColor(surface);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});root.setBackgroundColor(surface);setContentView(root);
  ui=new BrowserUI(this);ui.header(root);
  notice=new TextView(this);notice.setGravity(17);notice.setTextColor(0xff123b39);
  notice.setBackgroundColor(0xffffdf98);notice.setMaxLines(2);
  notice.setMinHeight((int)(46*getResources().getDisplayMetrics().density));
  notice.setOnClickListener(v->review());root.addView(notice,-1,-2);clearNotice();
  pages.add(null);titles.add("Tab kosong");updateRules(false);
  FrameLayout stage=new FrameLayout(this);
  root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
  createWeb(stage,0);
  floatFile=new Button(this);floatFile.setText("↓");floatFile.setTextSize(22);floatFile.setMinWidth(0);floatFile.setPadding(0,0,0,0);
  floatFile.setContentDescription("File terdeteksi");floatFile.setVisibility(View.GONE);
  android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();circle.setColor(0xff1049df);circle.setShape(1);
  floatFile.setBackground(circle);floatFile.setTextColor(Color.WHITE);
  int edge=(int)(getResources().getDisplayMetrics().density*52);
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(edge,edge,Gravity.BOTTOM|Gravity.END);lp.setMargins(0,0,edge/4,edge/4);stage.addView(floatFile,lp);
  floatFile.setOnClickListener(v->found.performClick());
  floatFile.setOnLongClickListener(v->{v.setVisibility(View.GONE);return true;});
  LinearLayout bottom=new LinearLayout(this);
  found=button(bottom,"File (0)",()->{
   int id=page;
   web.evaluateJavascript("(function(){return Array.from(document.querySelectorAll('video,audio,source')).slice(0,30).map(e=>e.currentSrc||e.src).concat(performance.getEntriesByType('resource').slice(-250).map(e=>e.name))})()",raw->{
   if(isFinishing()||isDestroyed()||id!=page)return;
   try{org.json.JSONArray entries=new org.json.JSONArray(raw);for(int i=0;i<entries.length();i++)detect(entries.optString(i));}catch(Exception ignored){}

   String[] items=urls.toArray(new String[0]);
   if(items.length==0){Toast.makeText(this,"Belum ada file terdeteksi. Coba putar video atau tekan lama tautan.",1).show();return;}
   new AlertDialog.Builder(this).setTitle("Pilih file").setItems(items,(d,i)->send(items[i])).show();
  });
  });
  ui.mount(root,stage);ui.offerRestore();if(getSharedPreferences("prefs",0).getBoolean("restore24",true))ui.restore();
 }
 protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);if(req==60&&result==RESULT_OK){backToMain(data.getStringExtra("url"));}
  if(req==62&&result==RESULT_OK&&data!=null&&ui.atHome()){ArrayList<String> words=data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);if(words!=null&&!words.isEmpty()){ui.input.setText(words.get(0));ui.input.requestFocus();}}
 }
 void createWeb(android.view.ViewGroup root,int index){
  web=new WebView(this);root.addView(web,index,new FrameLayout.LayoutParams(-1,-1));
  if(this instanceof PrivateBrowser){web.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);web.getSettings().setSaveFormData(false);}
  WebSettings settings=web.getSettings();
  settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
  settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  settings.setJavaScriptEnabled(getSharedPreferences("prefs",0).getBoolean("js24",true));
  settings.setJavaScriptCanOpenWindowsAutomatically(false);
  settings.setSupportMultipleWindows(true);
  settings.setDomStorageEnabled(!(this instanceof PrivateBrowser));
  web.setOnScrollChangeListener((v,x,y,ox,oy)->{
   if(v!=web||ui.atHome()||address.hasFocus())return;
   if(y<ui.dp(35)||oy-y>ui.dp(5))ui.toolbar.setVisibility(0);
   else if(y-oy>ui.dp(8)&&y>ui.dp(100))ui.toolbar.setVisibility(8);
  });
  web.setWebChromeClient(new WebChromeClient(){
   public void onReceivedIcon(WebView v,Bitmap icon){if(v==web&&icon!=null&&valid(v.getUrl())&&hostname(v.getUrl()).equals(host))ui.cacheIcon(host,icon);}
   public void onProgressChanged(WebView v,int value){
    if(v!=web||ui.atHome())return;
    ui.progress.setVisibility(value>=100?8:0);ui.progress.setProgress(value);
   }
   public boolean onCreateWindow(WebView view,boolean dialog,boolean gesture,Message result){
    if(view!=web)return false;
    if(!gesture){if(enabled){blocked++;showShield();}return false;}
    WebView temp=new WebView(Browser.this);
    temp.getSettings().setBlockNetworkLoads(true);temp.getSettings().setAllowFileAccess(false);temp.getSettings().setAllowContentAccess(false);
    int generation=page;
    temp.setWebViewClient(new WebViewClient(){
     boolean used;
     public boolean shouldOverrideUrlLoading(WebView child,WebResourceRequest req){
      String target=req.getUrl().toString();
      if(!used&&valid(target)&&generation==page&&!isFinishing()){
       used=true;
       String dest=hostname(target),pair=host+" > "+dest;
       if(enabled&&(saved("deny").contains(dest)||ads&&(AdList.block(dest)||Shield.block(dest,false,true)))){blocked++;showShield();ui.toast("Diblokir • "+dest);return true;}
       Runnable open=()->{
        if(generation!=page)return;
        if(pages.size()>=12){ui.toast("Tutup tab dahulu");return;}
        ui.addTab();openTyped(target);
       };
       if(!strict&&(!enabled||!popup||!ui.priv&&saved("allow24").contains(pair))){open.run();return true;}
       String[] actions=ui.priv?new String[]{"Buka sekali","Batal"}:new String[]{"Buka sekali","Selalu izinkan dari "+host+" ke "+dest,"Blokir "+dest,"Batal"};
       new AlertDialog.Builder(Browser.this).setTitle("Buka tab baru?").setMessage(null).setTitle("Tujuan • "+dest).setItems(actions,(d,k)->{
        if(generation!=page)return;
        if(k==0)open.run();
        else if(!ui.priv&&k==1){if(!saved("allow24").contains(pair))toggle("allow24",pair);open.run();}
        else if(!ui.priv&&k==2&&!saved("deny").contains(dest))toggle("deny",dest);
       }).show();
      }return true;
     }
    });
    ((WebView.WebViewTransport)result.obj).setWebView(temp);result.sendToTarget();
    new Handler(Looper.getMainLooper()).postDelayed(()->temp.destroy(),8000);return true;
   }
  });
  web.setWebViewClient(new WebViewClient(){
   public void onPageFinished(WebView v,String s){if(v==web){hideAds(v);ui.sync();if(valid(s)&&s.equals(current)){ui.remember(s);if(pendingScroll>0){int y=pendingScroll;pendingScroll=0;v.postDelayed(()->{if(v==web&&s.equals(current)&&v.getScrollY()==0)v.scrollTo(0,y);},300);}}}}
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return r.isForMainFrame()?stopNavigation(r.getUrl().toString()):!valid(r.getUrl().toString());}
   public void onPageStarted(WebView v,String s,Bitmap icon){
    if(v!=web)return;
    if(stopNavigation(s)){v.stopLoading();approved="";address.setText(current);return;}
    String prior=host;current=s;approved="";clearNotice();
    page++;blocked=0;
    host=Uri.parse(s).getHost();if(host==null)host="";
    host=host.toLowerCase(Locale.ROOT);
    if(!prior.equals(host))strict=false;ui.loadRules();urls.clear();floatFile.setVisibility(View.GONE);found.setText("File (0)");if(!address.hasFocus())address.setText(s);ui.toolbar.setVisibility(0);
   }
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    if(v!=web)return null;
    if(enabled&&!r.isForMainFrame()&&(ads&&(Shield.block(r.getUrl().getHost(),false,true)||AdList.block(r.getUrl().getHost()))||browserPrefs.getStringSet("deny",Collections.emptySet()).contains(String.valueOf(r.getUrl().getHost())))){
     int id=page;
     runOnUiThread(()->{if(id==page&&enabled){blocked++;showShield();}});
     return new WebResourceResponse("text/plain","UTF-8",204,"No Content",Collections.emptyMap(),new java.io.ByteArrayInputStream(new byte[0]));
    }
    if("GET".equals(r.getMethod()))detect(r.getUrl().toString());return null;
   }
  });
  web.setDownloadListener((url,ua,disposition,mime,length)->send(url));
  web.setOnLongClickListener(v->{
   WebView view=(WebView)v;
   WebView.HitTestResult hit=view.getHitTestResult();
   if(hit==null||view!=web)return false;
   int type=hit.getType();
   if(type==WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE){
    int id=page;
    Handler handler=new Handler(Looper.getMainLooper(),msg->{
     if(view!=web||id!=page||isFinishing()||isDestroyed())return true;
     String dest=msg.getData().getString("url");
     if(valid(dest))linkMenu(dest);else ui.toast("Alamat tujuan HTTPS tidak tersedia");
     return true;
    });
    view.requestFocusNodeHref(handler.obtainMessage());return true;
   }
   if(!valid(hit.getExtra()))return false;
   linkMenu(hit.getExtra());return true;
  });
 }
 void linkMenu(String target){
  if(!valid(target)||isFinishing()||isDestroyed())return;
  WebView from=web;int id=page;
  String hostName=hostname(target);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(hostName)
   .setItems(new String[]{"Buka di tab baru","Salin tautan","Unduh tautan"},(d,i)->{
    if(isFinishing()||isDestroyed()||from!=web||id!=page)return;
    if(i==0){
     if(pages.size()>=12){ui.toast("Batas 12 tab. Tutup satu tab dahulu.");return;}
     if(enabled&&(saved("deny").contains(hostName)||ads&&(AdList.block(hostName)||Shield.block(hostName,false,true)))){ui.toast("Diblokir • "+hostName);return;}
     ui.addTab();openTyped(target);
    }else if(i==1){
     getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Tautan",target));
     if(Build.VERSION.SDK_INT<33)ui.toast("Tautan disalin");
    }else if(i==2)send(target);
   }).setNegativeButton("Batal",null).create();
  dialog.show();dialog.getWindow().setGravity(Gravity.BOTTOM);
 }
 public void onBackPressed(){
  if(ui.atHome()){if(!current.isEmpty())ui.showHome(false);else leave();return;}
  if(web.canGoBack()){
  WebBackForwardList history=web.copyBackForwardList();
  WebHistoryItem item=history.getItemAtIndex(history.getCurrentIndex()-1);
  if(item!=null&&valid(item.getUrl()))approved=item.getUrl();
  web.goBack();
 }else ui.showHome(true);}
 protected void onStop(){super.onStop();if(ui!=null)ui.persist();}
 protected void onDestroy(){web.stopLoading();((ViewGroup)web.getParent()).removeView(web);web.destroy();super.onDestroy();}
}
