package id.munadi.laju;

import android.app.*;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import org.mozilla.geckoview.*;
import java.util.*;
import java.io.*;

/** GeckoView pilot. Each tab owns a live GeckoSession, even when its display is detached. */
public final class GeckoBrowser extends Activity {
 private static final int MAX_TABS=8, PICK_FILE=720;
 private static GeckoRuntime runtime;
 private final List<Tab> tabs=new ArrayList<>();
 private Tab active;
 private GeckoView page;
 private LinearLayout root,top,bottom;
 private EditText address;
 private ProgressBar progress;
 private TextView back,forward,reload,count,shield,status;
 private FrameLayout stage;
 private ScrollView home,errorView;
 private TextView errorText;
 private boolean fullscreen,paused;
 private int priorOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
 private int fg,bg,muted,accent,soft;
 private SharedPreferences prefs,store;
 private GeckoSession.PromptDelegate.FilePrompt pendingFile;
 private GeckoResult<GeckoSession.PromptDelegate.PromptResponse> fileResult;
 private Tab fileTab;
 private volatile boolean disposed;

 private static final class Tab {
  final GeckoSession session;
  final boolean priv;
  String url="",title="Tab baru",error="";
  boolean back,forward,loading,desktop,protection=true,secure,home=true,attachedActive,waitingForWindow;
  int progress,blocked,errorCode,errorCategory;
  String diagnostic="";
  GeckoSession.SessionState state;
  Tab(boolean p){priv=p;session=new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(p).useTrackingProtection(true).build());}
 }

 @Override public void onCreate(Bundle saved) {
  super.onCreate(saved);
  prefs=getSharedPreferences("prefs",MODE_PRIVATE);
  store=getSharedPreferences("gecko25",MODE_PRIVATE);
  boolean dark=prefs.getBoolean("dark",false);
  bg=dark?0xff111319:Color.WHITE;fg=dark?0xfff1f3f8:0xff151619;muted=dark?0xffb6bbc5:0xff575c65;
  accent=dark?0xff9eb7ff:0xff1049df;soft=dark?0xff252831:0xfff0f2f5;
  if(runtime==null){
   GeckoRuntimeSettings settings=new GeckoRuntimeSettings.Builder().remoteDebuggingEnabled(false).contentBlocking(new ContentBlocking.Settings.Builder().antiTracking(ContentBlocking.AntiTracking.DEFAULT).safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT).build()).build();
   configureDns(settings,dnsMode(),store.getString("dns25_custom",""));
   runtime=GeckoRuntime.create(getApplicationContext(),settings);
  }
  makeUi();
  try(InputStream in=getAssets().open("adaway.txt")){AdList.domains=AdList.parse(in);}catch(IOException ignored){}
  restoreTabs();
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private TextView label(String text,int size,int color){
  TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);return v;
 }
 private TextView action(String text,String description,Runnable work){
  TextView v=label(text,21,fg);v.setGravity(Gravity.CENTER);v.setMinWidth(dp(48));v.setMinHeight(dp(48));
  v.setContentDescription(description);v.setOnClickListener(w->work.run());return v;
 }
 private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private void grow(LinearLayout parent,View child){parent.addView(child,new LinearLayout.LayoutParams(0,-1,1));}
 private void makeUi(){
  root=column();root.setBackgroundColor(bg);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(fullscreen?0:i.getSystemWindowInsetLeft(),fullscreen?0:i.getSystemWindowInsetTop(),fullscreen?0:i.getSystemWindowInsetRight(),fullscreen?0:i.getSystemWindowInsetBottom());return i;});
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
  getWindow().getDecorView().setSystemUiVisibility(bg==Color.WHITE?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
  setContentView(root);
  top=row();root.addView(top,-1,dp(58));
  top.addView(action("‹","Kembali ke Laju",()->leave("")));
  LinearLayout pill=row();pill.setBackground(shape(soft,24));grow(top,pill);
  shield=action("◈","Perlindungan situs",this::protection);pill.addView(shield);
  address=new EditText(this);address.setSingleLine(true);address.setTextColor(fg);address.setHintTextColor(muted);address.setTextSize(15);
  address.setHint("Cari atau ketik alamat");address.setBackground(null);address.setSelectAllOnFocus(true);
  address.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
  address.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
  address.setOnEditorActionListener((v,id,event)->{if(event==null||event.getAction()==KeyEvent.ACTION_DOWN)submit();return true;});grow(pill,address);
  reload=action("↻","Muat ulang atau hentikan",()->{if(active==null)return;if(address.hasFocus()&&!address.getText().toString().equals(active.url)){submit();return;}hideKeyboard();if(!active.session.isOpen()){retry();return;}if(active.loading)active.session.stop();else if(!active.error.isEmpty())retry();else if(!active.home)active.session.reload();});pill.addView(reload);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));root.addView(progress,-1,dp(3));progress.setVisibility(View.INVISIBLE);
  status=label("",13,muted);status.setPadding(dp(16),dp(8),dp(16),dp(8));root.addView(status,-1,-2);status.setVisibility(View.GONE);
  status.setOnClickListener(v->{if(active!=null&&!active.error.isEmpty())retry();});
  stage=new FrameLayout(this);root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
  page=new GeckoView(this);stage.addView(page,new FrameLayout.LayoutParams(-1,-1));page.setFocusableInTouchMode(true);
  home=new ScrollView(this);home.setBackgroundColor(bg);home.setVisibility(View.GONE);stage.addView(home,new FrameLayout.LayoutParams(-1,-1));
  errorView=new ScrollView(this);errorView.setBackgroundColor(bg);errorView.setVisibility(View.GONE);stage.addView(errorView,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout errors=column();errors.setPadding(dp(24),dp(36),dp(24),dp(24));errorView.addView(errors);
  TextView errorTitle=label("Halaman tidak dapat dimuat",24,fg);errorTitle.setTypeface(null,Typeface.BOLD);errors.addView(errorTitle);
  errorText=label("",15,muted);errorText.setPadding(0,dp(16),0,dp(16));errors.addView(errorText);
  TextView again=action("Coba lagi","Coba muat alamat yang gagal",this::retry);again.setTextSize(16);again.setTextColor(accent);errors.addView(again,-1,dp(52));
  TextView check=action("Diagnosis koneksi","Periksa koneksi HTTPS Android",this::diagnose);check.setTextSize(16);errors.addView(check,-1,dp(52));
  TextView dnsAction=action("DNS aman","Ubah pengaturan DNS browser",this::dnsDialog);dnsAction.setTextSize(16);errors.addView(dnsAction,-1,dp(52));
  TextView returnHome=action("Beranda browser","Kembali ke beranda browser",()->{if(active!=null){active.home=true;home.removeAllViews();sync();}});returnHome.setTextSize(16);errors.addView(returnHome,-1,dp(52));
  bottom=row();root.addView(bottom,-1,dp(58));
  back=action("←","Kembali",this::backStep);forward=action("→","Maju",()->{if(active!=null&&active.forward){active.home=false;active.session.goForward(true);sync();}});
  grow(bottom,back);grow(bottom,forward);grow(bottom,action("⌂","Beranda browser",()->{if(active!=null){active.home=true;hideKeyboard();home.removeAllViews();sync();}}));
  count=action("1","Kelola tab",this::tabDialog);grow(bottom,count);grow(bottom,action("⋮","Menu browser",this::menu));
 }
 private void hideKeyboard(){if(address!=null){getSystemService(InputMethodManager.class).hideSoftInputFromWindow(address.getWindowToken(),0);address.clearFocus();page.requestFocus();}}
 private void submit(){
  String url=BrowserPolicy.search(address.getText().toString(),prefs.getBoolean("duck",false));
  if(url==null){address.setError("Ketik alamat HTTPS atau kata kunci");return;}hideKeyboard();navigate(active,url);
 }
 private void navigate(Tab tab,String url){
  if(tab==null||!BrowserPolicy.https(url))return;
  tab.home=false;tab.url=url;tab.error="";tab.diagnostic="";tab.errorCode=0;tab.errorCategory=0;tab.secure=false;tab.loading=true;tab.progress=0;
  if(tab==active&&!address.hasFocus())address.setText(url);
  if(!tab.session.isOpen())tab.session.open(runtime);
  if(tab==active&&page.getSession()!=tab.session){if(page.getSession()!=null)page.releaseSession();page.setSession(tab.session);}
  tab.session.loadUri(url);sync();
 }
 private Tab createTab(boolean priv,boolean open){
  if(tabs.size()>=MAX_TABS){toast("Maksimal "+MAX_TABS+" tab. Tutup satu tab dahulu.");return null;}
  Tab t=new Tab(priv);install(t);tabs.add(t);if(open)t.session.open(runtime);return t;
 }
 private void addTab(boolean priv,String url,boolean foreground){
  Tab t=createTab(priv,true);if(t==null)return;if(foreground||active==null)select(t);
  if(BrowserPolicy.https(url))navigate(t,url);else sync();
 }
 private void select(Tab t){
  if(disposed||t==null||!tabs.contains(t))return;
  if(fullscreen)exitFullscreen();
  if(active!=null&&active!=t){if(fileTab==active)cancelFile();setTabActive(active,false);if(page.getSession()!=null)page.releaseSession();}
  active=t;if(t.priv)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);if(!t.session.isOpen()&&t.error.isEmpty())t.session.open(runtime);
  if(t.session.isOpen()&&page.getSession()!=t.session)page.setSession(t.session);
  setTabActive(t,!paused&&!t.home);address.setText(t.url);if(t.home){home.removeAllViews();drawHome();}sync();
 }
 private void closeTab(Tab t){
  if(!tabs.contains(t))return;
  if(fileTab==t)cancelFile();
  int i=tabs.indexOf(t);
  if(t==active){if(fullscreen)exitFullscreen();if(page.getSession()!=null)page.releaseSession();active=null;}
  tabs.remove(t);if(t.session.isOpen())t.session.close();
  if(tabs.isEmpty())addTab(false,"",true);else if(active==null)select(tabs.get(Math.min(i,tabs.size()-1)));else sync();
 }
 private void install(Tab t){
  t.session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
   @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest request){
    if(BrowserPolicy.initialBlank(request.uri,request.isDirectNavigation,request.target==TARGET_WINDOW_NEW,t.home))return null;
    boolean known=AdList.block(BrowserPolicy.host(request.uri))||Shield.block(BrowserPolicy.host(request.uri),false,true);
    boolean block=BrowserPolicy.blockTop(request.uri,t.protection,request.hasUserGesture,request.isDirectNavigation,request.target==TARGET_WINDOW_NEW,known);
    if(block){t.blocked++;if(active==t)sync();return GeckoResult.fromValue(AllowOrDeny.DENY);}
    return GeckoResult.fromValue(AllowOrDeny.ALLOW);
   }
   @Override public GeckoResult<AllowOrDeny> onSubframeLoadRequest(GeckoSession s,LoadRequest r){
    // Only known ad domains; leave normal iframe navigation and authentication intact.
    if(t.protection&&(AdList.block(BrowserPolicy.host(r.uri))||Shield.block(BrowserPolicy.host(r.uri),false,true))){t.blocked++;if(active==t)sync();return GeckoResult.fromValue(AllowOrDeny.DENY);}
    return null;
   }
   @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession s,String uri){
    if(!BrowserPolicy.https(uri)||disposed)return null;
    Tab child=createTab(t.priv,false);if(child==null)return null;
    child.home=false;child.url=uri;
    // Gecko opens this newly-created session itself. Attach only after it reports a location.
    child.waitingForWindow=true;return GeckoResult.fromValue(child.session);
   }
   @Override public void onLocationChange(GeckoSession s,String url,List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean gesture){
    if(disposed||!tabs.contains(t))return;
    if(BrowserPolicy.https(url)){t.url=url;t.home=false;if(active==t&&!address.hasFocus())address.setText(url);}
    if(t.waitingForWindow&&t.session.isOpen()){t.waitingForWindow=false;select(t);}remember(t);sync();
   }
   @Override public void onCanGoBack(GeckoSession s,boolean value){t.back=value;sync();}
   @Override public void onCanGoForward(GeckoSession s,boolean value){t.forward=value;sync();}
   @Override public GeckoResult<String> onLoadError(GeckoSession s,String uri,WebRequestError err){
    if(disposed||!tabs.contains(t)||t.home)return null;
    if(BrowserPolicy.https(uri))t.url=uri;
    if(!BrowserPolicy.https(t.url))return null;
    t.loading=false;t.secure=false;t.errorCode=err.code;t.errorCategory=err.category;t.diagnostic="";
    t.error=errorMessage(err);
    if(active==t&&!address.hasFocus())address.setText(t.url);
    sync();return null; // Never install a certificate exception.
   }
  });
  t.session.setProgressDelegate(new GeckoSession.ProgressDelegate(){
   @Override public void onPageStart(GeckoSession s,String url){if(t.home||!BrowserPolicy.https(url))return;t.loading=true;t.progress=0;t.blocked=0;t.secure=false;t.error="";sync();}
   @Override public void onProgressChange(GeckoSession s,int value){t.progress=value;sync();}
   @Override public void onPageStop(GeckoSession s,boolean success){if(t.home)return;t.loading=false;if(!success&&t.error.isEmpty())t.error="Pemuatan berhenti. Ketuk untuk memuat ulang.";if(success&&t.error.isEmpty())remember(t);sync();}
   @Override public void onSessionStateChange(GeckoSession s,GeckoSession.SessionState state){if(!t.priv)t.state=state;}
   @Override public void onSecurityChange(GeckoSession s,SecurityInformation info){t.secure=info.isSecure&&!info.isException;sync();}
  });
  t.session.setContentDelegate(new GeckoSession.ContentDelegate(){
   @Override public void onTitleChange(GeckoSession s,String title){if(title!=null&&!title.isEmpty())t.title=title;remember(t);}
   @Override public void onFullScreen(GeckoSession s,boolean on){if(t==active)setFullscreen(on);}
   @Override public void onContextMenu(GeckoSession s,int x,int y,ContextElement element){if(t==active)context(t,element);}
   @Override public void onExternalResponse(GeckoSession s,WebResponse response){
    // Re-fetching an authenticated response would lose the original credentials. V29 handles this.
    if(response.body!=null)try{response.body.close();}catch(IOException ignored){}
    if(t==active&&BrowserPolicy.https(response.uri))new AlertDialog.Builder(GeckoBrowser.this).setTitle("Unduh file?")
      .setMessage("Laju akan mencoba tautan langsung. Unduhan dengan sesi login belum didukung.")
      .setPositiveButton("Unduh",(d,i)->{if(active==t)leave(response.uri);}).setNegativeButton("Batal",null).show();
   }
   @Override public void onCrash(GeckoSession s){recover(t);}
   @Override public void onKill(GeckoSession s){recover(t);}
   @Override public void onCloseRequest(GeckoSession s){if(tabs.contains(t))closeTab(t);}
  });
  t.session.setPromptDelegate(new GeckoSession.PromptDelegate(){
   @Override public GeckoResult<PromptResponse> onFilePrompt(GeckoSession s,FilePrompt p){return pickFile(t,p);}
  });
 }
 private void setTabActive(Tab t,boolean on){
  if(t.session.isOpen()&&t.attachedActive!=on){t.attachedActive=on;t.session.setActive(on);}
 }
 private void recover(Tab t){
  if(disposed||!tabs.contains(t))return;
  if(fileTab==t)cancelFile();t.waitingForWindow=false;
  if(t==active){if(fullscreen)setFullscreen(false);if(page.getSession()!=null)page.releaseSession();}
  t.attachedActive=false;t.loading=false;t.secure=false;t.error="Tab berhenti. Ketuk untuk memulihkan.";
  // A killed renderer is recovered only on user request, avoiding crash loops.
  if(t==active){t.home=false;sync();}
 }
 private void retry(){
  if(active==null)return;Tab t=active;
  if(BrowserPolicy.https(t.url)){navigate(t,t.url);return;}
  t.home=true;t.error="";home.removeAllViews();sync();
 }
 private String errorMessage(WebRequestError err){
  if(err.category==WebRequestError.ERROR_CATEGORY_SAFEBROWSING)return "Situs ditandai berisiko. Perlindungan tetap aktif.";
  if(err.code==WebRequestError.ERROR_SECURITY_BAD_CERT||err.code==WebRequestError.ERROR_BAD_HSTS_CERT)return "Sertifikat HTTPS tidak dapat diverifikasi. Pastikan tanggal dan waktu HP otomatis.";
  if(err.code==WebRequestError.ERROR_SECURITY_SSL||err.category==WebRequestError.ERROR_CATEGORY_SECURITY)return "Negosiasi HTTPS gagal. Periksa koneksi, VPN, atau Private DNS.";
  if(err.code==WebRequestError.ERROR_UNKNOWN_HOST)return "Nama domain tidak ditemukan. Periksa DNS atau alamat.";
  if(err.code==WebRequestError.ERROR_NET_TIMEOUT)return "Koneksi melewati batas waktu.";
  if(err.code==WebRequestError.ERROR_OFFLINE)return "Tidak ada koneksi internet.";
  return "Gecko tidak dapat memuat halaman. Coba lagi atau jalankan diagnosis.";
 }
 private void diagnose(){
  Tab t=active;if(t==null)return;String origin=BrowserPolicy.origin(t.url);if(origin.isEmpty())return;
  final String requested=t.url;
  t.diagnostic="Memeriksa HTTPS Android (DNS sistem)…";sync();
  new Thread(()->{
   String result;javax.net.ssl.HttpsURLConnection c=null;
   try{
    c=(javax.net.ssl.HttpsURLConnection)new java.net.URL(origin).openConnection();
    c.setConnectTimeout(10000);c.setReadTimeout(10000);c.setInstanceFollowRedirects(false);c.setRequestMethod("HEAD");
    int response=c.getResponseCode();
    result="HTTPS Android via DNS sistem berhasil (HTTP "+response+"). Jika Gecko tetap gagal, laporkan kode Gecko di atas.";
   }catch(javax.net.ssl.SSLException ex){result="HTTPS Android via DNS sistem juga gagal verifikasi TLS ("+ex.getClass().getSimpleName()+").";}
   catch(Exception ex){result="Koneksi Android via DNS sistem gagal ("+ex.getClass().getSimpleName()+").";}
   finally{if(c!=null)c.disconnect();}
   String report=result;
   runOnUiThread(()->{if(!disposed&&tabs.contains(t)&&requested.equals(t.url)&&!t.error.isEmpty()){t.diagnostic=report;sync();}});
  },"laju-https-diagnostic").start();
 }
 private GeckoResult<GeckoSession.PromptDelegate.PromptResponse> pickFile(Tab tab,GeckoSession.PromptDelegate.FilePrompt prompt){
  if(tab!=active||pendingFile!=null||prompt.type==GeckoSession.PromptDelegate.FilePrompt.Type.FOLDER)
   return GeckoResult.fromValue(prompt.dismiss());
  pendingFile=prompt;fileResult=new GeckoResult<>();fileTab=tab;
  GeckoResult<GeckoSession.PromptDelegate.PromptResponse> result=fileResult;
  Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
  if(prompt.mimeTypes!=null&&prompt.mimeTypes.length==1&&prompt.mimeTypes[0].contains("/"))intent.setType(prompt.mimeTypes[0]);
  else if(prompt.mimeTypes!=null&&prompt.mimeTypes.length>0)intent.putExtra(Intent.EXTRA_MIME_TYPES,prompt.mimeTypes);
  intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,prompt.type==GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE);
  try{startActivityForResult(intent,PICK_FILE);}catch(Exception e){cancelFile();}
  return result;
 }
 private void cancelFile(){
  if(pendingFile!=null&&fileResult!=null)try{fileResult.complete(pendingFile.dismiss());}catch(Exception ignored){}
  pendingFile=null;fileResult=null;fileTab=null;
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=PICK_FILE||pendingFile==null)return;
  if(result!=RESULT_OK||data==null||fileTab!=active){cancelFile();return;}
  ArrayList<Uri> files=new ArrayList<>();
  if(data.getClipData()!=null)for(int i=0;i<Math.min(32,data.getClipData().getItemCount());i++){Uri u=data.getClipData().getItemAt(i).getUri();if(u!=null&&"content".equals(u.getScheme()))files.add(u);}
  else if(data.getData()!=null&&"content".equals(data.getData().getScheme()))files.add(data.getData());
  if(files.isEmpty()||(pendingFile.type==GeckoSession.PromptDelegate.FilePrompt.Type.SINGLE&&files.size()!=1)){cancelFile();return;}
  try{fileResult.complete(pendingFile.confirm(getApplicationContext(),files.toArray(new Uri[0])));}
  catch(Exception e){cancelFile();return;}pendingFile=null;fileResult=null;fileTab=null;
 }
 private void setFullscreen(boolean on){
  if(fullscreen==on)return;fullscreen=on;
  if(on){priorOrientation=getRequestedOrientation();hideKeyboard();if(!getResources().getConfiguration().isLayoutSizeAtLeast(android.content.res.Configuration.SCREENLAYOUT_SIZE_LARGE))setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);}
  else setRequestedOrientation(priorOrientation);
  getWindow().getDecorView().setSystemUiVisibility(on?5894:(bg==Color.WHITE?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
  root.requestApplyInsets();sync();
 }
 private void exitFullscreen(){if(active!=null&&active.session.isOpen())active.session.exitFullScreen();setFullscreen(false);}
 private void backStep(){
  if(active==null){leave("");return;}
  if(fullscreen){exitFullscreen();return;}
  if(active.home){if(BrowserPolicy.https(active.url)){active.home=false;sync();}else leave("");return;}
  if(active.back){active.session.goBack(true);return;}active.home=true;home.removeAllViews();sync();
 }
 @Override public void onBackPressed(){backStep();}
 private void sync(){
  if(disposed||active==null||page==null)return;
  boolean chrome=!fullscreen;
  top.setVisibility(chrome?View.VISIBLE:View.GONE);bottom.setVisibility(chrome?View.VISIBLE:View.GONE);
  progress.setVisibility(chrome&&active.loading&&!active.home?View.VISIBLE:View.GONE);progress.setProgress(active.progress);
  status.setText("");status.setVisibility(View.GONE);
  if(active.home){page.setVisibility(View.GONE);if(home.getVisibility()!=View.VISIBLE||home.getChildCount()==0)drawHome();home.setVisibility(View.VISIBLE);}
  else{home.setVisibility(View.GONE);page.setVisibility(View.VISIBLE);}
  boolean failed=chrome&&!active.home&&!active.error.isEmpty();
  errorView.setVisibility(failed?View.VISIBLE:View.GONE);
  if(failed)errorText.setText(BrowserPolicy.host(active.url)+"\n\n"+active.error+(active.errorCode!=0?"\n\nKode Gecko: 0x"+Integer.toHexString(active.errorCode)+" / kategori 0x"+Integer.toHexString(active.errorCategory):"")+(active.diagnostic.isEmpty()?"":"\n\n"+active.diagnostic));
  back.setEnabled(active.back||active.home||!active.url.isEmpty());forward.setEnabled(active.forward);forward.setAlpha(active.forward?1f:.35f);
  count.setText(String.valueOf(tabs.size()));count.setContentDescription("Kelola "+tabs.size()+" tab");
  shield.setText(active.protection?"◈":"◇");shield.setTextColor(active.protection?accent:muted);
  shield.setContentDescription("Perlindungan "+(active.protection?"aktif":"nonaktif"));
  reload.setText(active.loading?"×":"↻");reload.setContentDescription(active.loading?"Hentikan pemuatan":"Muat ulang");
  setTabActive(active,!paused&&!active.home);
 }
 private void drawHome(){
  home.removeAllViews();LinearLayout list=column();list.setPadding(dp(22),dp(24),dp(22),dp(20));home.addView(list);
  TextView mark=label(active.priv?"Penjelajahan privat":"Laju",32,fg);mark.setTypeface(null,Typeface.BOLD);mark.setGravity(Gravity.CENTER);list.addView(mark,-1,dp(68));
  TextView sub=label(active.priv?"Riwayat tab privat tidak disimpan. Unduhan tetap tersimpan.":"by Axelia",14,muted);sub.setGravity(Gravity.CENTER);list.addView(sub,-1,-2);
  if(active.priv)return;
  LinearLayout shortcuts=row();list.addView(shortcuts,-1,dp(80));
  String[] names={"Google","DuckDuckGo","Wikipedia","GitHub"};
  String[] urls={"https://www.google.com/","https://duckduckgo.com/","https://id.wikipedia.org/","https://github.com/"};
  for(int i=0;i<names.length;i++){String url=urls[i];TextView item=action(names[i],names[i],()->navigate(active,url));item.setTextSize(12);item.setTextColor(accent);grow(shortcuts,item);}
  TextView title=label("Baru dikunjungi",19,fg);title.setTypeface(null,Typeface.BOLD);list.addView(title,-1,dp(48));
  JSONArray recent=readArray("history");for(int i=0;i<Math.min(6,recent.length());i++){JSONObject item=recent.optJSONObject(i);if(item==null)continue;String url=item.optString("url");TextView v=label(item.optString("title",BrowserPolicy.host(url))+"\n"+BrowserPolicy.host(url),15,fg);v.setPadding(0,dp(12),0,dp(12));v.setOnClickListener(w->navigate(active,url));list.addView(v,-1,-2);}
 }
 private void tabDialog(){
  hideKeyboard();LinearLayout list=column();list.setPadding(dp(16),dp(8),dp(16),dp(10));
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Tab • "+tabs.size()+"/"+MAX_TABS).setView(list).setPositiveButton("Selesai",null).create();
  for(Tab t:new ArrayList<>(tabs)){LinearLayout r=row();list.addView(r,-1,dp(62));TextView name=label((t==active?"● ":"")+(t.priv?"Privat · ":"")+t.title+"\n"+BrowserPolicy.host(t.url),15,fg);name.setMaxLines(2);grow(r,name);name.setOnClickListener(v->{d.dismiss();select(t);});r.addView(action("×","Tutup tab",()->{d.dismiss();closeTab(t);tabDialog();}));}
  LinearLayout r=row();list.addView(r,-1,dp(52));TextView n=action("+ Tab","Tab baru",()->{d.dismiss();addTab(false,"",true);});n.setTextSize(16);grow(r,n);
  TextView p=action("+ Privat","Tab privat",()->{d.dismiss();addTab(true,"",true);});p.setTextSize(16);grow(r,p);d.show();
 }
 private void context(Tab t,GeckoSession.ContentDelegate.ContextElement e){
  String url=BrowserPolicy.https(e.linkUri)?e.linkUri:e.srcUri;if(!BrowserPolicy.https(url))return;
  new AlertDialog.Builder(this).setTitle(BrowserPolicy.host(url)).setItems(new String[]{"Buka di tab baru","Buka di latar belakang","Salin tautan","Unduh tautan"},(d,i)->{
   if(i==0||i==1)addTab(t.priv,url,i==0);
   else if(i==2)getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Tautan",url));
   else if(active==t)leave(url);
  }).show();
 }
 private void protection(){
  if(active==null)return;Tab t=active;
  new AlertDialog.Builder(this).setTitle("Perlindungan Gecko")
    .setMessage((t.secure?"Koneksi aman":"Keamanan koneksi belum terverifikasi")+"\n"+BrowserPolicy.host(t.url)+"\n"+t.blocked+" navigasi/frame ditahan\nDNS dipilih: "+dnsMode().label+"\n\nFilter tracker Gecko dan domain iklan dasar. Ini bukan AdBlock lengkap.")
    .setPositiveButton(t.protection?"Nonaktifkan pada tab":"Aktifkan pada tab",(d,k)->{t.protection=!t.protection;t.session.getSettings().setUseTrackingProtection(t.protection);if(!t.home&&t.session.isOpen()){if(!t.error.isEmpty())retry();else t.session.reload();}sync();})
    .setNegativeButton("Tutup",null).show();
 }
 private DnsPolicy.Mode dnsMode(){return DnsPolicy.read(store.getString("dns25_mode","auto"),store.getString("dns25_custom",""));}
 private static void configureDns(GeckoRuntimeSettings settings,DnsPolicy.Mode mode,String custom){
  settings.setDohAutoselectEnabled(false);
  settings.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_DISABLED);
  settings.setTrustedRecursiveResolverUri(DnsPolicy.endpoint(mode,custom));
  if(mode==DnsPolicy.Mode.AUTO){
   settings.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_OFF);
   settings.setDohAutoselectEnabled(true);
  }else if(mode!=DnsPolicy.Mode.SYSTEM){
   settings.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_ONLY);
  }
 }
 private void dnsDialog(){
  hideKeyboard();
  ScrollView scroll=new ScrollView(this);
  LinearLayout body=column();body.setPadding(dp(20),dp(8),dp(20),dp(12));scroll.addView(body);
  TextView intro=new TextView(this);intro.setText("DNS aman mengenkripsi permintaan nama domain. Pilihan berlaku untuk seluruh tab Gecko, termasuk tab privat. Penyedia yang dipilih dapat mengetahui domain yang diminta.");body.addView(intro);
  RadioGroup group=new RadioGroup(this);group.setOrientation(RadioGroup.VERTICAL);body.addView(group);
  DnsPolicy.Mode[] modes=DnsPolicy.Mode.values();int[] ids=new int[modes.length];
  for(int i=0;i<modes.length;i++){
   RadioButton option=new RadioButton(this);ids[i]=View.generateViewId();option.setId(ids[i]);
   option.setText(modes[i].label+"\n"+modes[i].description);option.setTextSize(14);option.setPadding(0,dp(8),0,dp(8));option.setMinHeight(dp(54));
   group.addView(option,new RadioGroup.LayoutParams(-1,-2));
  }
  EditText custom=new EditText(this);custom.setSingleLine(true);custom.setHint("https://dns.example.org/dns-query");
  custom.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
  custom.setText(store.getString("dns25_custom",""));body.addView(custom,-1,-2);
  group.check(ids[dnsMode().ordinal()]);
  custom.setVisibility(dnsMode()==DnsPolicy.Mode.CUSTOM?View.VISIBLE:View.GONE);
  group.setOnCheckedChangeListener((g,id)->{custom.setVisibility(id==ids[DnsPolicy.Mode.CUSTOM.ordinal()]?View.VISIBLE:View.GONE);custom.setError(null);});
  TextView note=new TextView(this);note.setText("Mode penyedia manual tidak otomatis kembali ke DNS sistem jika DNS gagal. Gunakan Otomatis atau DNS sistem jika koneksi bermasalah. Pemeriksaan sertifikat HTTPS tetap aktif.");note.setPadding(0,dp(12),0,dp(4));body.addView(note);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("DNS aman").setView(scroll).setNegativeButton("Batal",null).setPositiveButton("Terapkan",null).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   DnsPolicy.Mode chosen=DnsPolicy.Mode.AUTO;
   for(int i=0;i<ids.length;i++)if(group.getCheckedRadioButtonId()==ids[i]){chosen=modes[i];break;}
   String uri=custom.getText().toString().trim();
   if(chosen==DnsPolicy.Mode.CUSTOM&&!DnsPolicy.validCustom(uri)){custom.setError("Gunakan URL HTTPS DNS-over-HTTPS yang valid");return;}
   if(chosen!=DnsPolicy.Mode.CUSTOM)uri=store.getString("dns25_custom","");
   configureDns(runtime.getSettings(),chosen,uri);
   store.edit().putString("dns25_mode",chosen.id).putString("dns25_custom",uri).apply();
   dialog.dismiss();toast("DNS: "+chosen.label+". Muat ulang halaman atau buka tab baru.");
  }));
  dialog.show();
 }
 private void menu(){
  if(active==null)return;Tab t=active;
  String[] choices={"Tab baru","Tab privat baru","Riwayat","Bookmark","Simpan bookmark",t.desktop?"Situs seluler":"Situs desktop","Bagikan halaman","Unduh tautan","Mesin pencari","Perlindungan","Browser lama (WebView)","DNS aman"};
  new AlertDialog.Builder(this).setTitle("Menu browser").setItems(choices,(d,i)->{
   switch(i){
    case 0:addTab(false,"",true);break;case 1:addTab(true,"",true);break;
    case 2:if(t.priv)toast("Riwayat tidak tersedia di tab privat");else listSaved("history","Riwayat");break;
    case 3:if(t.priv)toast("Bookmark tidak tersedia di tab privat");else listSaved("marks","Bookmark");break;
    case 4:if(t.priv||!BrowserPolicy.https(t.url))toast("Buka halaman biasa terlebih dahulu");else {saveEntry(t,"marks",200);toast("Bookmark disimpan");}break;
    case 5:t.desktop=!t.desktop;t.session.getSettings().setUserAgentMode(t.desktop?GeckoSessionSettings.USER_AGENT_MODE_DESKTOP:GeckoSessionSettings.USER_AGENT_MODE_MOBILE);t.session.getSettings().setViewportMode(t.desktop?GeckoSessionSettings.VIEWPORT_MODE_DESKTOP:GeckoSessionSettings.VIEWPORT_MODE_MOBILE);if(!t.home)t.session.reload();break;
    case 6:if(BrowserPolicy.https(t.url))startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,t.url),"Bagikan"));break;
    case 7:if(BrowserPolicy.https(t.url))leave(t.url);break;
    case 8:new AlertDialog.Builder(this).setTitle("Mesin pencari").setSingleChoiceItems(new String[]{"Google","DuckDuckGo"},prefs.getBoolean("duck",false)?1:0,(x,j)->{prefs.edit().putBoolean("duck",j==1).apply();x.dismiss();}).show();break;
    case 9:protection();break;
    case 10:startActivity(new Intent(this,Browser.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));break;
    case 11:dnsDialog();break;
   }
  }).show();
 }
 private JSONArray readArray(String key){try{return new JSONArray(store.getString(key,"[]"));}catch(Exception e){return new JSONArray();}}
 private void remember(Tab t){if(!t.priv&&!t.home&&BrowserPolicy.https(t.url))saveEntry(t,"history",200);}
 private void saveEntry(Tab t,String key,int max){
  String url=BrowserPolicy.persistedUrl(t.url);if(url.isEmpty())return;
  try{JSONArray old=readArray(key),next=new JSONArray();next.put(new JSONObject().put("url",url).put("title",t.title).put("time",System.currentTimeMillis()));
   for(int i=0;i<old.length()&&next.length()<max;i++){JSONObject item=old.optJSONObject(i);if(item!=null&&!url.equals(item.optString("url")))next.put(item);}store.edit().putString(key,next.toString()).apply();
  }catch(JSONException ignored){}
 }
 private void listSaved(String key,String title){
  JSONArray entries=readArray(key);List<String> labels=new ArrayList<>(),urls=new ArrayList<>();
  for(int i=0;i<entries.length();i++){JSONObject item=entries.optJSONObject(i);if(item==null)continue;String url=item.optString("url");if(!BrowserPolicy.https(url))continue;urls.add(url);labels.add(item.optString("title",BrowserPolicy.host(url))+"\n"+BrowserPolicy.host(url));}
  new AlertDialog.Builder(this).setTitle(title).setItems(labels.toArray(new String[0]),(d,i)->navigate(active,urls.get(i))).setNegativeButton("Tutup",null).setNeutralButton("Hapus semua",(d,i)->new AlertDialog.Builder(this).setMessage("Hapus semua "+title.toLowerCase(Locale.ROOT)+"?").setNegativeButton("Batal",null).setPositiveButton("Hapus",(x,j)->store.edit().remove(key).apply()).show()).show();
 }
 private void persist(){
  if(tabs.isEmpty())return;
  JSONArray normal=new JSONArray();int index=0;
  for(Tab t:tabs)if(!t.priv){if(t==active)index=normal.length();normal.put(t.home?"":BrowserPolicy.persistedUrl(t.url));}
  store.edit().putString("tabs",normal.toString()).putInt("active",index).apply();
 }
 private void restoreTabs(){
  JSONArray saved=prefs.getBoolean("restore24",true)?readArray("tabs"):new JSONArray();
  int size=Math.min(MAX_TABS,saved.length());if(size==0){addTab(false,"",true);return;}
  int index=Math.min(size-1,Math.max(0,store.getInt("active",0)));
  for(int i=0;i<size;i++){Tab t=createTab(false,true);if(t==null)break;String url=saved.optString(i);if(BrowserPolicy.https(url)){t.url=url;t.home=false;t.session.loadUri(url);}}
  select(tabs.get(index));
 }
 private void leave(String url){
  persist();if(BrowserPolicy.https(url)&&active!=null&&active.priv)new AlertDialog.Builder(this).setMessage("Unduhan dari tab privat akan tersimpan di luar mode privat. Lanjutkan?").setNegativeButton("Batal",null).setPositiveButton("Unduh",(d,i)->goMain(url)).show();else goMain(url);
 }
 private void goMain(String url){startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("fromBrowser",url));}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 @Override protected void onPause(){super.onPause();paused=true;if(active!=null)setTabActive(active,false);persist();}
 @Override protected void onResume(){super.onResume();paused=false;sync();}
 @Override protected void onDestroy(){persist();disposed=true;cancelFile();if(page!=null&&page.getSession()!=null)page.releaseSession();for(Tab t:tabs)if(t.session.isOpen())t.session.close();tabs.clear();super.onDestroy();}
}
