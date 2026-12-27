package id.munadi.laju;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Bitmap;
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
 private static GeckoShield filter;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private int requestSequence;
 private AlertDialog navigationPrompt;
 private Dialog tabManager;
 private LinearLayout tabManagerBody;
 private boolean tabManagerPrivate;
 private final Map<Tab,ImageView> previewViews=new HashMap<>();
 private android.window.OnBackInvokedCallback systemBack;
 private GeckoResult<AllowOrDeny> pendingNavigation;
 private Tab navigationTab;
 private String pendingTarget="";
 private boolean pendingNewWindow;
 private final List<Tab> tabs=new ArrayList<>();
 private Tab active;
 private GeckoView page;
 private LinearLayout root,top,bottom;
 private EditText address;
 private ProgressBar progress;
 private TextView back,forward,reload,count,shield,status;
 private FrameLayout stage;
 private ScrollView home,errorView;
 private TextView errorText,fullMedia;
 private View toolbarDivider;
 private boolean fullscreen,paused;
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
  int progress,blocked,geckoBlocked,errorCode,errorCategory;
  String diagnostic="";
  GeckoSession.SessionState state;
  boolean pendingRestore;
  String popupGrant="",blockedTarget="";
  long popupUntil,blockedAt,historyUntil;
  int redirects;
  boolean hadPage;
  Tab opener;
  Bitmap preview;
  String previewUrl="";
  int historyIndex=-1,historySize=0;
  WebExtension.Port pagePort;
  int requestId;
  java.util.function.Consumer<JSONObject> reply;
  Tab(boolean p,boolean js){priv=p;session=new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(p).useTrackingProtection(true).allowJavascript(js).build());}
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
  new Thread(()->{
   try{File cache=new File(getFilesDir(),"adaway-hosts");Set<String> cached=cache.isFile()?AdList.parse(new FileInputStream(cache)):Collections.emptySet();
    if(cached.size()>=500)AdList.domains=cached;
    else if(AdList.domains.isEmpty())try(InputStream in=getAssets().open("adaway.txt")){AdList.domains=AdList.parse(in);}
   }catch(IOException e){try(InputStream in=getAssets().open("adaway.txt")){if(AdList.domains.isEmpty())AdList.domains=AdList.parse(in);}catch(IOException ignored){}}
  },"laju-filter-load").start();
  if(filter==null)filter=new GeckoShield(store);
  filter.attach(()->{if(!disposed)for(Tab t:tabs)bindPage(t);});
  filter.start(runtime);
  restoreTabs();
  if(Build.VERSION.SDK_INT>=33){
   systemBack=()->backStep(true);
   getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,systemBack);
  }
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private TextView label(String text,int size,int color){
  TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);return v;
 }
 private TextView action(String text,String description,Runnable work){
  TextView v=new TextView(this){
   @Override protected void onDraw(android.graphics.Canvas canvas){
    String glyph=getText().toString();int icon=-1;
    switch(glyph){case "‹":case "←":icon=18;break;case "→":icon=19;break;case "↻":icon=20;break;case "⌂":icon=0;break;case "◈":case "◇":icon=21;break;case "⋮":icon=17;break;case "×":icon=22;break;}
    if(icon<0){
     if(getContentDescription()!=null&&getContentDescription().toString().startsWith("Kelola ")){
      android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);paint.setColor(getCurrentTextColor());paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(dp(2));
      float cx=getWidth()/2f,cy=getHeight()/2f,w=dp(24);canvas.drawRoundRect(cx-w/2,cy-w/2,cx+w/2,cy+w/2,dp(5),dp(5),paint);
      paint.setStyle(android.graphics.Paint.Style.FILL);paint.setTextAlign(android.graphics.Paint.Align.CENTER);paint.setTextSize(dp(13));canvas.drawText(glyph,cx,cy-(paint.ascent()+paint.descent())/2,paint);return;
     }
     super.onDraw(canvas);return;
    }
    int size=dp(24);Symbol symbol=new Symbol(GeckoBrowser.this,icon,getCurrentTextColor());symbol.layout(0,0,size,size);
    canvas.save();canvas.translate((getWidth()-size)/2f,(getHeight()-size)/2f);symbol.draw(canvas);canvas.restore();
   }
  };v.setText(text);v.setTextSize(21);v.setTextColor(fg);v.setGravity(Gravity.CENTER);v.setMinWidth(dp(48));v.setMinHeight(dp(48));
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
  top=row();top.setPadding(0,dp(4),dp(8),dp(4));root.addView(top,-1,dp(58));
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
  status.setOnClickListener(v->protection());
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
  TextView shieldAction=action("Pengaturan AdBlock","Ubah perlindungan situs",this::protection);shieldAction.setTextSize(16);errors.addView(shieldAction,-1,dp(52));
  TextView returnHome=action("Beranda browser","Kembali ke beranda browser",()->{if(active!=null){active.home=true;home.removeAllViews();sync();}});returnHome.setTextSize(16);errors.addView(returnHome,-1,dp(52));
  fullMedia=action("⋮","Kontrol video layar penuh",()->scanPage(true));fullMedia.setTextColor(Color.WHITE);fullMedia.setBackground(shape(0x99000000,22));FrameLayout.LayoutParams mediaParams=new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.TOP|Gravity.RIGHT);mediaParams.setMargins(0,dp(8),dp(8),0);stage.addView(fullMedia,mediaParams);fullMedia.setVisibility(View.GONE);
  toolbarDivider=new View(this);toolbarDivider.setBackgroundColor(soft);root.addView(toolbarDivider,-1,dp(1));bottom=row();root.addView(bottom,-1,dp(58));
  back=action("←","Kembali",this::backStep);forward=action("→","Maju",()->{if(active!=null&&canForward(active)){active.home=false;active.historyUntil=SystemClock.elapsedRealtime()+2000;if(active.forward)active.session.goForward(true);else active.session.gotoHistoryIndex(active.historyIndex+1);sync();}});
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
  if(navigationTab==tab)finishNavigation(false);
  tab.blockedTarget="";tab.hadPage=false;tab.preview=null;tab.previewUrl="";tab.redirects=0;tab.historyUntil=0;tab.popupGrant="";
  tab.pagePort=null;tab.reply=null;tab.pendingRestore=false;tab.home=false;tab.url=url;updateProtection(tab);tab.error="";tab.diagnostic="";tab.errorCode=0;tab.errorCategory=0;tab.secure=false;tab.loading=true;tab.progress=0;
  if(tab==active&&!address.hasFocus())address.setText(url);
  if(!tab.session.isOpen())tab.session.open(runtime);
  if(tab==active&&page.getSession()!=tab.session){if(page.getSession()!=null)page.releaseSession();page.setSession(tab.session);}
  tab.session.loadUri(url);sync();
 }
 private Tab createTab(boolean priv,boolean open){
  if(tabs.size()>=MAX_TABS){toast("Maksimal "+MAX_TABS+" tab. Tutup satu tab dahulu.");return null;}
  Tab t=new Tab(priv,prefs.getBoolean("js24",true));install(t);tabs.add(t);bindPage(t);updateProtection(t);if(open)t.session.open(runtime);return t;
 }
 private void addTab(boolean priv,String url,boolean foreground){
  Tab t=createTab(priv,true);if(t==null)return;if(foreground||active==null)select(t);
  if(BrowserPolicy.https(url))navigate(t,url);else sync();
 }
 private void select(Tab t){
  if(disposed||t==null||!tabs.contains(t))return;
  if(fullscreen)exitFullscreen();
  if(active!=null&&active!=t){capturePreview(active);if(navigationTab==active)finishNavigation(false);active.reply=null;if(fileTab==active)cancelFile();setTabActive(active,false);if(page.getSession()!=null)page.releaseSession();}
  active=t;if(t.priv)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);if(!t.session.isOpen()&&t.error.isEmpty())t.session.open(runtime);
  if(t.session.isOpen()&&page.getSession()!=t.session)page.setSession(t.session);
  if(t.pendingRestore){navigate(t,t.url);return;}
  setTabActive(t,!paused&&!t.home);address.setText(t.url);if(t.home){home.removeAllViews();drawHome();}sync();
 }
 private void closeTab(Tab t){
  if(!tabs.contains(t))return;
  if(navigationTab==t)finishNavigation(false);
  if(fileTab==t)cancelFile();
  int i=tabs.indexOf(t);
  if(t==active){if(fullscreen)exitFullscreen();if(page.getSession()!=null)page.releaseSession();active=null;}
  t.reply=null;t.pagePort=null;t.preview=null;previewViews.remove(t);tabs.remove(t);if(t.session.isOpen())t.session.close();
  if(tabs.isEmpty())addTab(false,"",true);else if(active==null)select(tabs.get(Math.min(i,tabs.size()-1)));else sync();
 }
 private void grantPopup(Tab t,String uri){t.popupGrant=uri;t.popupUntil=SystemClock.elapsedRealtime()+3000;}
 private void recordBlocked(Tab t,String uri){
  t.blocked++;t.blockedTarget=uri;t.blockedAt=SystemClock.elapsedRealtime();
  if(active==t){sync();ui.postDelayed(()->{if(!disposed&&active==t)sync();},5100);}
 }
 private GeckoResult<AllowOrDeny> askNavigation(Tab t,String uri,boolean newWindow){
  GeckoResult<AllowOrDeny> response=new GeckoResult<>();pendingNavigation=response;navigationTab=t;pendingTarget=uri;pendingNewWindow=newWindow;
  navigationPrompt=new AlertDialog.Builder(this).setTitle(newWindow?"Situs meminta tab baru":"Situs meminta pengalihan")
   .setMessage("Dari: "+BrowserPolicy.host(t.url)+"\nKe: "+BrowserPolicy.host(uri)+"\n\nLaju Shield menahan navigasi ini. Izinkan hanya jika Anda memang ingin membukanya.")
   .setNegativeButton("Tetap di halaman",(d,i)->finishNavigation(false))
   .setPositiveButton("Izinkan sekali",(d,i)->finishNavigation(true)).create();
  navigationPrompt.setOnCancelListener(d->finishNavigation(false));navigationPrompt.show();
  ui.postDelayed(()->{if(pendingNavigation==response)finishNavigation(false);},20000);
  return response;
 }
 private void finishNavigation(boolean allow){
  GeckoResult<AllowOrDeny> result=pendingNavigation;if(result==null)return;
  Tab tab=navigationTab;String target=pendingTarget;boolean popup=pendingNewWindow;
  AlertDialog dialog=navigationPrompt;pendingNavigation=null;navigationPrompt=null;navigationTab=null;pendingTarget="";
  if(dialog!=null&&dialog.isShowing())dialog.dismiss();
  boolean permitted=allow&&!disposed&&!paused&&tab==active&&tabs.contains(tab);
  if(permitted){if(popup)grantPopup(tab,target);else tab.redirects++;}
  else if(tab!=null&&!disposed&&tabs.contains(tab))recordBlocked(tab,target);
  result.complete(permitted?AllowOrDeny.ALLOW:AllowOrDeny.DENY);
 }
 private void install(Tab t){
  t.session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
   @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest request){
    if(BrowserPolicy.initialBlank(request.uri,request.isDirectNavigation,request.target==TARGET_WINDOW_NEW,t.home))return null;
    String source=BrowserPolicy.https(t.url)?t.url:request.triggerUri;
    String host=BrowserPolicy.host(source),target=BrowserPolicy.host(request.uri);
    boolean protect=filter.protects(host),newWindow=request.target==TARGET_WINDOW_NEW;
    boolean known=AdList.block(target)||Shield.block(target,false,true);
    boolean nativeHistory=t.historyUntil>SystemClock.elapsedRealtime()&&!request.isRedirect&&!newWindow;
    t.historyUntil=0;
    BrowserPolicy.Decision decision=BrowserPolicy.navigation(source,request.uri,protect,filter.strict(),request.hasUserGesture,request.isDirectNavigation||nativeHistory,newWindow,request.isRedirect,known);
    if(decision==BrowserPolicy.Decision.ASK){
     if(t!=active||paused||disposed||navigationPrompt!=null||t.redirects>=3){recordBlocked(t,request.uri);return GeckoResult.fromValue(AllowOrDeny.DENY);}
     return askNavigation(t,request.uri,newWindow);
    }
    if(decision==BrowserPolicy.Decision.BLOCK){if(active==t&&!BrowserPolicy.https(request.uri))toast("Laju hanya mengizinkan alamat HTTPS");recordBlocked(t,request.uri);return GeckoResult.fromValue(AllowOrDeny.DENY);}
    if(newWindow&&protect)grantPopup(t,request.uri);
    return GeckoResult.fromValue(AllowOrDeny.ALLOW);
   }
   @Override public GeckoResult<AllowOrDeny> onSubframeLoadRequest(GeckoSession s,LoadRequest r){
    // Only known ad domains; leave normal iframe navigation and authentication intact.
    String target=BrowserPolicy.host(r.uri),site=BrowserPolicy.host(t.url);
    if(!target.equals(site)&&!target.endsWith("."+site)&&filter.protects(site)&&(AdList.block(target)||Shield.block(target,false,true))){t.blocked++;if(active==t)sync();return GeckoResult.fromValue(AllowOrDeny.DENY);}
    return null;
   }
   @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession s,String uri){
    if(!BrowserPolicy.https(uri)||disposed)return null;
    if(filter.protects(BrowserPolicy.host(t.url))){
     boolean approved=uri.equals(t.popupGrant)&&SystemClock.elapsedRealtime()<=t.popupUntil;
     t.popupGrant="";t.popupUntil=0;
     if(!approved){recordBlocked(t,uri);return null;}
    }
    Tab child=createTab(t.priv,false);if(child==null)return null;
    child.home=false;child.url=uri;updateProtection(child);
    // Gecko opens this newly-created session itself. Attach only after it reports a location.
    child.waitingForWindow=true;child.opener=t;return GeckoResult.fromValue(child.session);
   }
   @Override public void onLocationChange(GeckoSession s,String url,List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean gesture){
    if(disposed||!tabs.contains(t))return;
    if(BrowserPolicy.https(url)){if(!url.equals(t.url)){t.preview=null;t.previewUrl="";}t.url=url;t.home=false;updateProtection(t);if(active==t&&!address.hasFocus())address.setText(url);}
    if(t.waitingForWindow&&t.session.isOpen()){t.waitingForWindow=false;if(active==t.opener&&!paused)select(t);t.opener=null;}remember(t);sync();
   }
   @Override public void onCanGoBack(GeckoSession s,boolean value){t.back=value;sync();}
   @Override public void onCanGoForward(GeckoSession s,boolean value){t.forward=value;sync();}
   @Override public GeckoResult<String> onLoadError(GeckoSession s,String uri,WebRequestError err){
    if(disposed||!tabs.contains(t)||t.home)return null;
    if(uri.equals(t.blockedTarget)&&SystemClock.elapsedRealtime()-t.blockedAt<5000&&t.hadPage){t.loading=false;sync();return null;}
    if(BrowserPolicy.https(uri))t.url=uri;
    if(!BrowserPolicy.https(t.url))return null;
    t.loading=false;t.secure=false;t.errorCode=err.code;t.errorCategory=err.category;t.diagnostic="";
    t.error=errorMessage(err);
    if(active==t&&!address.hasFocus())address.setText(t.url);
    sync();return null; // Never install a certificate exception.
   }
  });
  t.session.setProgressDelegate(new GeckoSession.ProgressDelegate(){
   @Override public void onPageStart(GeckoSession s,String url){if(t.home||!BrowserPolicy.https(url))return;if(!url.equals(t.url)){t.preview=null;t.previewUrl="";}t.url=url;updateProtection(t);t.pagePort=null;t.reply=null;t.loading=true;t.progress=0;t.blocked=0;t.geckoBlocked=0;t.secure=false;t.error="";sync();}
   @Override public void onProgressChange(GeckoSession s,int value){t.progress=value;sync();}
   @Override public void onPageStop(GeckoSession s,boolean success){if(t.home)return;t.loading=false;if(!success&&t.error.isEmpty()&&!(t.hadPage&&!t.blockedTarget.isEmpty()&&SystemClock.elapsedRealtime()-t.blockedAt<5000))t.error="Pemuatan berhenti. Ketuk untuk memuat ulang.";if(success&&t.error.isEmpty()){t.hadPage=true;t.redirects=0;remember(t);}sync();}
   @Override public void onSessionStateChange(GeckoSession s,GeckoSession.SessionState state){if(!t.priv)t.state=state;try{t.historySize=state.size();t.historyIndex=state.getCurrentIndex();}catch(Exception ignored){t.historySize=0;t.historyIndex=-1;}}
   @Override public void onSecurityChange(GeckoSession s,SecurityInformation info){t.secure=info.isSecure&&!info.isException;sync();}
  });
  t.session.setContentBlockingDelegate(new ContentBlocking.Delegate(){
   @Override public void onContentBlocked(GeckoSession s,ContentBlocking.BlockEvent event){t.geckoBlocked++;}
  });
  t.session.setContentDelegate(new GeckoSession.ContentDelegate(){
   @Override public void onTitleChange(GeckoSession s,String title){if(title!=null&&!title.isEmpty())t.title=title;remember(t);}
   @Override public void onFullScreen(GeckoSession s,boolean on){if(t==active)setFullscreen(on);}
   @Override public void onContextMenu(GeckoSession s,int x,int y,ContextElement element){if(t==active)context(t,element);}
   @Override public void onExternalResponse(GeckoSession s,WebResponse response){
    if(response.body==null||t!=active||disposed||!BrowserPolicy.https(response.uri)||!response.isSecure||response.statusCode!=200){
     closeResponse(response.body);
     if(t==active&&BrowserPolicy.https(response.uri))toast("Respons unduhan tidak lengkap atau tidak aman. Buka tautan langsung.");
     return;
    }
    String provided;
    try{provided=Smart.filename(new java.net.URL(response.uri),response.headers.get("content-disposition"));}catch(Exception e){provided="unduhan.bin";}
    final String name=Convert.clean(provided);
    final long length=SessionTransfer.contentLength(response.headers.get("content-length"),response.headers.get("content-encoding"));
    final boolean[] accepted={false};
    AlertDialog confirm=new AlertDialog.Builder(GeckoBrowser.this).setTitle("Unduh "+name+"?")
      .setMessage((t.priv?"File akan tersimpan di luar tab privat. ":"")+"Gunakan respons langsung dari sesi browser. Tidak ada cookie yang disalin. Jika terputus, buka tautan kembali.")
      .setPositiveButton("Unduh",(d,i)->{
       if(active!=t||disposed||!Worker.allowed(GeckoBrowser.this)){toast("Sesi berubah atau Wi-Fi diperlukan");return;}
       Worker.load(GeckoBrowser.this);Worker.Job j=new Worker.Job(GeckoBrowser.this,"local://browser-session",name,UUID.randomUUID().toString());
       j.sessionOnly=true;j.sessionStream=response.body;j.total=length;
       Worker.jobs.add(j);Worker.persist(GeckoBrowser.this);
       try{startForegroundService(new Intent(GeckoBrowser.this,Worker.class));accepted[0]=true;toast("Unduhan sesi browser ditambahkan");goMain("");}
       catch(RuntimeException e){Worker.jobs.remove(j);j.closeSession();Worker.persist(GeckoBrowser.this);toast("Unduhan tidak dapat dimulai");}
      }).setNegativeButton("Batal",null).create();
    confirm.setOnDismissListener(d->{if(!accepted[0])closeResponse(response.body);});confirm.show();
   }
   @Override public void onCrash(GeckoSession s){recover(t);}
   @Override public void onKill(GeckoSession s){recover(t);}
   @Override public void onCloseRequest(GeckoSession s){if(tabs.contains(t))closeTab(t);}
  });
  t.session.setPromptDelegate(new GeckoSession.PromptDelegate(){
   @Override public GeckoResult<PromptResponse> onFilePrompt(GeckoSession s,FilePrompt p){return pickFile(t,p);}
  });
 }
 private static void closeResponse(InputStream in){if(in!=null)new Thread(()->{try{in.close();}catch(IOException ignored){}},"laju-close-response").start();}
 private void setTabActive(Tab t,boolean on){
  if(t.session.isOpen()&&t.attachedActive!=on){t.attachedActive=on;t.session.setActive(on);}
 }
 private void recover(Tab t){
  if(disposed||!tabs.contains(t))return;
  if(fileTab==t)cancelFile();t.waitingForWindow=false;
  if(t==active){if(fullscreen)setFullscreen(false);if(page.getSession()!=null)page.releaseSession();}
  t.pagePort=null;t.reply=null;t.attachedActive=false;t.loading=false;t.secure=false;t.error="Tab berhenti. Ketuk untuk memulihkan.";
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
  if(request==721){if(result==RESULT_OK&&data!=null&&mediaLink(data.getStringExtra("url")))leave(data.getStringExtra("url"));return;}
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
  // Fullscreen hides browser chrome; Android retains the user’s auto-rotate/rotation-lock preference.
  if(on)hideKeyboard();
  getWindow().getDecorView().setSystemUiVisibility(on?5894:(bg==Color.WHITE?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
  root.requestApplyInsets();sync();
 }
 private void exitFullscreen(){if(active!=null&&active.session.isOpen())active.session.exitFullScreen();setFullscreen(false);}
 private boolean canBack(Tab t){return t!=null&&BrowserPolicy.canHistoryBack(t.session.isOpen(),t.back,t.historyIndex);}
 private boolean canForward(Tab t){return t!=null&&BrowserPolicy.canHistoryForward(t.session.isOpen(),t.forward,t.historyIndex,t.historySize);}
 private void backStep(){backStep(false);}
 private void backStep(boolean system){
  if(tabManager!=null&&tabManager.isShowing()){tabManager.dismiss();return;}
  if(pendingNavigation!=null){finishNavigation(false);return;}
  if(fullscreen){exitFullscreen();return;}
  if(address!=null&&address.hasFocus()&&!address.getText().toString().equals(active==null?"":active.url)){hideKeyboard();if(active!=null)address.setText(active.url);return;}
  if(active==null){if(system)leave("");return;}
  Tab t=active;
  BrowserPolicy.BackAction decision=BrowserPolicy.back(t.home,BrowserPolicy.https(t.url),canBack(t),system);
  if(decision==BrowserPolicy.BackAction.RESTORE_PAGE){t.home=false;sync();return;}
  if(decision==BrowserPolicy.BackAction.HISTORY){
   t.historyUntil=SystemClock.elapsedRealtime()+2000;
   if(t.back)t.session.goBack(true);else t.session.gotoHistoryIndex(t.historyIndex-1);
   return;
  }
  // Android Back exits the browser screen without destroying its live session.
  // The browser arrow is disabled at the first history entry; Home is explicit.
  if(decision==BrowserPolicy.BackAction.EXIT_BROWSER)leave("");
 }
 @Override public void onBackPressed(){backStep(true);}
 private void sync(){
  if(disposed||active==null||page==null)return;
  boolean chrome=!fullscreen;toolbarDivider.setVisibility(chrome?View.VISIBLE:View.GONE);fullMedia.setVisibility(fullscreen?View.VISIBLE:View.GONE);
  top.setVisibility(chrome?View.VISIBLE:View.GONE);bottom.setVisibility(chrome?View.VISIBLE:View.GONE);
  progress.setVisibility(chrome&&active.loading&&!active.home?View.VISIBLE:View.GONE);progress.setProgress(active.progress);
  boolean blockedRecently=chrome&&!active.home&&!active.blockedTarget.isEmpty()&&SystemClock.elapsedRealtime()-active.blockedAt<5000;
  status.setText(blockedRecently?(active.blockedTarget.startsWith("http://")?"Alamat HTTP tidak aman. Laju hanya mengizinkan HTTPS.":"Laju Shield menahan pengalihan atau pop-up • Ketuk untuk pengaturan"):"");status.setVisibility(blockedRecently?View.VISIBLE:View.GONE);
  if(active.home){page.setVisibility(View.GONE);if(home.getVisibility()!=View.VISIBLE||home.getChildCount()==0)drawHome();home.setVisibility(View.VISIBLE);}
  else{home.setVisibility(View.GONE);page.setVisibility(View.VISIBLE);}
  boolean failed=chrome&&!active.home&&!active.error.isEmpty();
  errorView.setVisibility(failed?View.VISIBLE:View.GONE);
  if(failed)errorText.setText(BrowserPolicy.host(active.url)+"\n\n"+active.error+(active.errorCode!=0?"\n\nKode Gecko: 0x"+Integer.toHexString(active.errorCode)+" / kategori 0x"+Integer.toHexString(active.errorCategory):"")+(active.diagnostic.isEmpty()?"":"\n\n"+active.diagnostic));
  boolean backPossible=active.home?BrowserPolicy.https(active.url):canBack(active);back.setEnabled(backPossible);back.setAlpha(backPossible?1f:.35f);boolean nextPossible=canForward(active);forward.setEnabled(nextPossible);forward.setAlpha(nextPossible?1f:.35f);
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
 private GradientDrawable bordered(int fill,int border,int radius,int stroke){
  GradientDrawable d=shape(fill,radius);d.setStroke(dp(stroke),border);return d;
 }
 private void capturePreview(Tab t){
  if(t==null||t.priv||t.home||t.loading||!t.error.isEmpty()||paused||disposed||page.getSession()!=t.session)return;
  final String captured=t.url;
  if(!BrowserPolicy.https(captured))return;
  try{page.capturePixels().accept(bitmap->{
   if(bitmap==null||disposed||t.priv||!tabs.contains(t)||!captured.equals(t.url)||t.home)return;
   int w=bitmap.getWidth(),h=bitmap.getHeight();if(w<1||h<1)return;
   float scale=Math.min(1f,Math.min(360f/w,250f/h));
   t.preview=Bitmap.createScaledBitmap(bitmap,Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),true);t.previewUrl=captured;
   ImageView v=previewViews.get(t);if(v!=null&&tabManager!=null&&tabManager.isShowing()){v.setImageBitmap(t.preview);v.setVisibility(View.VISIBLE);}
  },error->{});}catch(Exception ignored){}
 }
 private void tabDialog(){
  if(active==null)return;hideKeyboard();capturePreview(active);
  if(tabManager!=null&&tabManager.isShowing())return;
  tabManagerPrivate=active.priv;
  Dialog d=new Dialog(this,android.R.style.Theme_Material_Light_NoActionBar);
  tabManager=d;
  tabManagerBody=column();tabManagerBody.setBackgroundColor(bg);
  tabManagerBody.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  d.setContentView(tabManagerBody);
  d.setOnDismissListener(x->{if(tabManager==d){tabManager=null;tabManagerBody=null;previewViews.clear();}});
  d.show();
  if(d.getWindow()!=null){android.view.Window w=d.getWindow();w.setLayout(-1,-1);w.setStatusBarColor(bg);w.setNavigationBarColor(bg);w.getDecorView().setSystemUiVisibility(bg==Color.WHITE?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);}
  renderTabManager();
 }
 private void renderTabManager(){
  if(tabManager==null||tabManagerBody==null)return;
  previewViews.clear();tabManagerBody.removeAllViews();
  android.view.Window w=tabManager.getWindow();if(w!=null){if(tabManagerPrivate)w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);else w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);}
  LinearLayout header=row();header.setPadding(dp(16),dp(4),dp(8),dp(4));tabManagerBody.addView(header,-1,dp(60));
  TextView title=label("Tab",26,fg);title.setTypeface(null,Typeface.BOLD);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  TextView done=action("Selesai","Tutup pengelola tab",()->tabManager.dismiss());done.setTextSize(15);done.setTextColor(accent);header.addView(done,-2,dp(48));
  int normal=0,priv=0;for(Tab t:tabs){if(t.priv)priv++;else normal++;}
  LinearLayout modes=row();modes.setBackground(shape(soft,14));modes.setPadding(dp(4),dp(4),dp(4),dp(4));
  LinearLayout.LayoutParams modeParams=new LinearLayout.LayoutParams(-1,dp(50));modeParams.setMargins(dp(16),dp(0),dp(16),dp(12));tabManagerBody.addView(modes,modeParams);
  for(int i=0;i<2;i++){final boolean mode=i==1;TextView chip=label((mode?"Privat":"Biasa")+" ("+(mode?priv:normal)+")",15,mode==tabManagerPrivate?accent:muted);chip.setGravity(Gravity.CENTER);chip.setTypeface(null,mode==tabManagerPrivate?Typeface.BOLD:Typeface.NORMAL);if(mode==tabManagerPrivate)chip.setBackground(shape(bg,11));chip.setOnClickListener(v->{tabManagerPrivate=mode;renderTabManager();});grow(modes,chip);}
  ScrollView sc=new ScrollView(this);sc.setFillViewport(true);tabManagerBody.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout cards=column();cards.setPadding(dp(16),dp(2),dp(16),dp(16));sc.addView(cards);
  ArrayList<Tab> visible=new ArrayList<>();for(Tab t:tabs)if(t.priv==tabManagerPrivate)visible.add(t);
  if(visible.isEmpty()){TextView empty=label(tabManagerPrivate?"Belum ada tab privat":"Belum ada tab biasa",16,muted);empty.setGravity(Gravity.CENTER);cards.addView(empty,-1,dp(108));}
  for(int i=0;i<visible.size();i+=2){
   LinearLayout line=row();line.setGravity(Gravity.TOP);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);cards.addView(line,lp);
   for(int j=i;j<Math.min(i+2,visible.size());j++){Tab t=visible.get(j);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);if(j==i)cp.rightMargin=dp(6);else cp.leftMargin=dp(6);line.addView(tabCard(t),cp);}
   if(i+1==visible.size()){View spacer=new View(this);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,1,1);p.leftMargin=dp(6);line.addView(spacer,p);}
  }
  LinearLayout footer=row();footer.setPadding(dp(16),dp(8),dp(16),dp(12));tabManagerBody.addView(footer,-1,dp(68));
  TextView add=action(tabManagerPrivate?"+  Tab privat":"+  Tab baru","Buat tab baru",()->{boolean mode=tabManagerPrivate;if(tabs.size()>=MAX_TABS){toast("Maksimal "+MAX_TABS+" tab");return;}tabManager.dismiss();addTab(mode,"",true);});add.setTextSize(16);add.setTextColor(Color.WHITE);add.setBackground(shape(0xff1049df,14));grow(footer,add);
  TextView all=action("Tutup semua","Tutup semua tab dalam mode ini",()->{
   if(visible.isEmpty())return;new AlertDialog.Builder(this).setTitle("Tutup semua tab?").setMessage("Hanya tab "+(tabManagerPrivate?"privat":"biasa")+" yang akan ditutup.").setNegativeButton("Batal",null).setPositiveButton("Tutup",(z,k)->{for(Tab t:visible)if(tabs.contains(t))closeTab(t);renderTabManager();}).show();
  });all.setTextSize(13);all.setTextColor(muted);all.setEnabled(!visible.isEmpty());footer.addView(all,dp(104),-1);
 }
 private View tabCard(Tab t){
  LinearLayout card=column();card.setPadding(dp(2),dp(2),dp(2),dp(2));card.setBackground(bordered(bg,t==active?accent:soft,16,t==active?2:1));
  Runnable open=()->{if(tabManager!=null)tabManager.dismiss();select(t);};
  LinearLayout bar=row();bar.setPadding(dp(8),0,0,0);card.addView(bar,-1,dp(48));
  TextView state=label(t==active?"Aktif":t.pendingRestore?"Belum dimuat":t.priv?"Privat":"",12,t==active?accent:muted);bar.addView(state,new LinearLayout.LayoutParams(0,-2,1));state.setOnClickListener(v->open.run());
  TextView close=action("×","Tutup "+(t.title==null?"tab":t.title),()->{closeTab(t);renderTabManager();});bar.addView(close,dp(44),dp(44));
  FrameLayout sample=new FrameLayout(this);sample.setBackground(shape(soft,10));sample.setClipToOutline(true);
  LinearLayout.LayoutParams previewParams=new LinearLayout.LayoutParams(-1,dp(116));previewParams.setMargins(dp(6),0,dp(6),0);card.addView(sample,previewParams);
  LinearLayout placeholder=column();placeholder.setGravity(Gravity.CENTER);sample.addView(placeholder,new FrameLayout.LayoutParams(-1,-1));
  Symbol symbol=new Symbol(this,t.priv?23:1,muted);placeholder.addView(symbol,dp(32),dp(32));
  TextView sub=label(t.priv?"Pratinjau privat disembunyikan":t.home?"Tab baru":t.pendingRestore?"Muat saat dibuka":"Pratinjau belum tersedia",11,muted);sub.setGravity(Gravity.CENTER);sub.setPadding(dp(5),dp(6),dp(5),0);placeholder.addView(sub,-1,-2);
  if(!t.priv){ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);sample.addView(image,new FrameLayout.LayoutParams(-1,-1));if(t.preview!=null&&t.url.equals(t.previewUrl)){image.setImageBitmap(t.preview);image.setVisibility(View.VISIBLE);}else image.setVisibility(View.GONE);previewViews.put(t,image);}
  sample.setOnClickListener(v->open.run());
  LinearLayout info=column();info.setPadding(dp(10),dp(8),dp(10),dp(11));card.addView(info,-1,dp(66));
  String host=BrowserPolicy.host(t.url);String heading=t.home?"Tab baru":t.title.equals("Tab baru")&&!host.isEmpty()?host:t.title;
  TextView name=label(heading,14,fg);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setTypeface(null,Typeface.BOLD);info.addView(name,-1,-2);
  TextView domain=label(host.isEmpty()?"Laju":host,12,muted);domain.setMaxLines(1);domain.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(domain,-1,-2);info.setOnClickListener(v->open.run());card.setOnClickListener(v->open.run());return card;
 }
 private void context(Tab t,GeckoSession.ContentDelegate.ContextElement e){
  String url=BrowserPolicy.https(e.linkUri)?e.linkUri:e.srcUri;if(!BrowserPolicy.https(url))return;
  new AlertDialog.Builder(this).setTitle(BrowserPolicy.host(url)).setItems(new String[]{"Buka di tab baru","Buka di latar belakang","Salin tautan","Unduh tautan"},(d,i)->{
   if(i==0||i==1)addTab(t.priv,url,i==0);
   else if(i==2)getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Tautan",url));
   else if(active==t)leave(url);
  }).show();
 }
 private void bindPage(Tab t){
  WebExtension e=filter.extension();if(e==null)return;
  t.session.getWebExtensionController().setMessageDelegate(e,new WebExtension.MessageDelegate(){
   @Override public void onConnect(WebExtension.Port port){
    WebExtension.MessageSender sender=port.sender;
    if(disposed||!tabs.contains(t)||sender.session!=t.session||!sender.isTopLevel()||sender.environmentType!=WebExtension.MessageSender.ENV_TYPE_CONTENT_SCRIPT||!GeckoShield.ID.equals(sender.webExtension.id)||!BrowserPolicy.https(sender.url)){port.disconnect();return;}
    t.pagePort=port;t.reply=null;
    port.setDelegate(new WebExtension.PortDelegate(){
     @Override public void onPortMessage(Object message,WebExtension.Port src){
      if(disposed||t!=active||paused||src!=t.pagePort||t.reply==null||!(message instanceof JSONObject))return;
      JSONObject o=(JSONObject)message;
      if(!"reply".equals(o.optString("type"))||o.optInt("id",-1)!=t.requestId)return;
      if(!BrowserPolicy.origin(t.url).equals(BrowserPolicy.origin(src.sender.url))){t.reply=null;return;}
      java.util.function.Consumer<JSONObject> callback=t.reply;t.reply=null;callback.accept(o);
     }
     @Override public void onDisconnect(WebExtension.Port p){if(p==t.pagePort){t.pagePort=null;t.reply=null;}}
    });
   }
  },"lajuPage");
 }
 private void pageRequest(Tab t,JSONObject message,java.util.function.Consumer<JSONObject> callback){
  if(t==null||t!=active||t.home||t.pagePort==null||t.loading||!t.error.isEmpty()||!BrowserPolicy.origin(t.url).equals(BrowserPolicy.origin(t.pagePort.sender.url))){
   toast("Halaman belum siap. Muat ulang dan coba lagi.");return;
  }
  final int id=++requestSequence;t.requestId=id;t.reply=callback;
  try{message.put("id",id);t.pagePort.postMessage(message);}catch(Exception e){t.reply=null;toast("Tidak bisa memeriksa halaman");return;}
  ui.postDelayed(()->{if(!disposed&&t.requestId==id&&t.reply!=null){t.reply=null;if(t==active&&!paused)toast("Halaman tidak merespons. Coba lagi.");}},5000);
 }
 private JSONObject command(String type){try{return new JSONObject().put("type",type);}catch(JSONException e){throw new IllegalStateException(e);}}
 private void scanPage(boolean mediaOnly){
  Tab t=active;if(t==null)return;
  pageRequest(t,command("scan"),o->{
   if(!o.optBoolean("ok")){toast("Analisis halaman gagal");return;}
   if(mediaOnly)showMedia(t,o.optJSONArray("media"));else showFiles(t,o.optJSONArray("files"));
  });
 }
 private String cleanLabel(String value){return value.replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").trim();}
 private boolean directLink(String value){
  if(!Smart.valid(value)||value.length()>4096)return false;
  try{return new java.net.URI(value).getPath().matches("(?i).*\\.(mp4|webm|mkv|mov|m4v|mp3|m4a|aac|ogg|opus|wav|flac|m3u8|pdf|zip|7z|rar|apk|docx?|xlsx?|pptx?|epub|jpg|jpeg|png|webp|gif|svg|txt|csv|tar|gz)$");}catch(Exception e){return false;}
 }
 private boolean mediaLink(String value){
  if(!directLink(value))return false;
  try{return new java.net.URI(value).getPath().matches("(?i).*\\.(mp4|webm|mkv|mov|m4v|mp3|m4a|aac|ogg|opus|wav|flac|m3u8)$");}catch(Exception e){return false;}
 }
 private void showFiles(Tab t,JSONArray data){
  ArrayList<String> labels=new ArrayList<>(),urls=new ArrayList<>();
  if(data!=null)for(int i=0;i<Math.min(30,data.length());i++){
   JSONObject f=data.optJSONObject(i);if(f==null)continue;String url=f.optString("url");if(!directLink(url)||urls.contains(url))continue;
   urls.add(url);String name=cleanLabel(f.optString("name"));if(name.length()>120)name=name.substring(0,120);
   labels.add((name.isEmpty()?"File":name)+"\n"+BrowserPolicy.host(url));
  }
  if(urls.isEmpty()){new AlertDialog.Builder(this).setTitle("SmartLink").setMessage("Tidak ada tautan file langsung pada halaman ini. Tautan biasa, blob, media terproteksi dan halaman login tidak diambil otomatis.").setPositiveButton("Tutup",null).show();return;}
  new AlertDialog.Builder(this).setTitle("SmartLink • "+urls.size()+" file").setItems(labels.toArray(new String[0]),(d,i)->{
   if(t==active){String url=urls.get(i);String[] choices=mediaLink(url)?new String[]{"Unduh dengan Laju","Putar di Laju Player","Salin tautan"}:new String[]{"Unduh dengan Laju","Salin tautan"};
    new AlertDialog.Builder(this).setTitle(BrowserPolicy.host(url)).setItems(choices,(x,j)->{if(t!=active)return;if(j==0)leave(url);else if(j==1&&mediaLink(url))playMedia(t,url);else getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Tautan",url));}).show();
   }
  }).setNegativeButton("Tutup",null).show();
 }
 private void showMedia(Tab t,JSONArray data){
  ArrayList<JSONObject> items=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
  if(data!=null)for(int i=0;i<Math.min(12,data.length());i++){JSONObject m=data.optJSONObject(i);if(m!=null&&m.optInt("id",-1)>=0&&m.optInt("id",-1)<12){items.add(m);names.add(cleanLabel(m.optString("title","Media")));}}
  if(items.isEmpty()){toast("Tidak ada pemutar HTML5 pada halaman utama.");return;}
  if(items.size()==1){mediaOptions(t,items.get(0));return;}
  new AlertDialog.Builder(this).setTitle("Pilih media").setItems(names.toArray(new String[0]),(d,i)->mediaOptions(t,items.get(i))).setNegativeButton("Tutup",null).show();
 }
 private void mediaOptions(Tab t,JSONObject media){
  if(t!=active)return;int index=media.optInt("id",-1);String url=media.optString("url");
  ArrayList<String> actions=new ArrayList<>(Arrays.asList("Kecepatan • "+media.optDouble("speed",1)+"×","Subtitle internal","Mundur 10 detik","Maju 10 detik"));
  if(mediaLink(url))actions.add("Putar di Laju Player (kualitas & subtitle eksternal)");
  if(fullscreen)actions.add("Keluar layar penuh");
  new AlertDialog.Builder(this).setTitle("Kontrol media").setItems(actions.toArray(new String[0]),(d,i)->{
   if(t!=active)return;
   if(i==0){double[] speeds={.5,.75,1,1.25,1.5,1.75,2};String[] names=Arrays.stream(speeds).mapToObj(v->v+"×").toArray(String[]::new);new AlertDialog.Builder(this).setTitle("Kecepatan").setItems(names,(x,j)->mediaCommand(t,index,"speed",speeds[j])).show();}
   else if(i==1){JSONArray tracks=media.optJSONArray("tracks");ArrayList<String> names=new ArrayList<>();names.add("Nonaktifkan subtitle");if(tracks!=null)for(int k=0;k<Math.min(24,tracks.length());k++){JSONObject item=tracks.optJSONObject(k);names.add(item==null?"Track "+(k+1):cleanLabel(item.optString("label"))+("showing".equals(item.optString("mode"))?" ✓":""));}
    if(names.size()==1){toast("Tidak ada subtitle HTML5 internal");return;}new AlertDialog.Builder(this).setTitle("Subtitle").setItems(names.toArray(new String[0]),(x,j)->mediaCommand(t,index,"subtitle",j-1)).show();}
   else if(i==2||i==3)mediaCommand(t,index,"seek",i==2?-10:10);
   else if(actions.get(i).startsWith("Putar"))playMedia(t,url);else exitFullscreen();
  }).setNegativeButton("Tutup",null).show();
 }
 private void mediaCommand(Tab t,int index,String action,double value){
  try{pageRequest(t,command("media").put("index",index).put("action",action).put("value",value),o->toast(o.optBoolean("ok")?"Kontrol diterapkan":"Kontrol tidak didukung oleh media ini"));}catch(JSONException ignored){}
 }
 private void playMedia(Tab t,String url){
  if(t!=active||!mediaLink(url))return;
  if(!Worker.allowed(this)){toast("Pemutaran membutuhkan Wi-Fi sesuai pengaturan Laju");return;}
  new AlertDialog.Builder(this).setTitle("Buka Laju Player?").setMessage("Pemutar terpisah memakai tautan HTTPS langsung, tanpa cookie login Gecko. Kualitas hanya tersedia jika sumber menyediakan beberapa varian."+(t.priv?"\n\nMode privat: koneksi dilakukan di luar Gecko; posisi putar tidak disimpan.":"")).setNegativeButton("Batal",null).setPositiveButton("Putar",(d,i)->{
   if(t!=active)return;if(fullscreen)exitFullscreen();startActivityForResult(new Intent(this,Player.class).setData(Uri.parse(url)).putExtra("privatePlayback",t.priv),721);
  }).show();
 }
 private void updateProtection(Tab t){
  boolean enabled=filter.protects(BrowserPolicy.host(t.url));
  if(t.protection!=enabled){t.protection=enabled;t.session.getSettings().setUseTrackingProtection(enabled);}
 }
 private void protection(){
  if(active==null)return;Tab t=active;String host=BrowserPolicy.host(t.url);
  ScrollView sc=new ScrollView(this);LinearLayout body=column();body.setPadding(dp(20),dp(8),dp(20),dp(12));sc.addView(body);
  TextView message=new TextView(this);message.setText((t.secure?"Koneksi HTTPS aman":"Keamanan koneksi belum terverifikasi")+"\n"+(host.isEmpty()?"Beranda":host)+"\n\n"+filter.status(t.priv)+"\n"+filter.count()+" permintaan jaringan diblokir (sejak browser berjalan)\n"+t.blocked+" navigasi/frame ditahan di tab ini\n"+t.geckoBlocked+" peristiwa pemblokiran oleh Gecko di tab ini\nDNS: "+dnsMode().label);body.addView(message);
  CheckBox enabled=new CheckBox(this);enabled.setText("AdBlock & perlindungan tracker");enabled.setChecked(filter.enabled());body.addView(enabled);
  CheckBox strict=new CheckBox(this);strict.setText("Cegah pengalihan & pop-up paksa (ketat)");strict.setChecked(filter.strict());body.addView(strict);
  TextView strictNote=new TextView(this);strictNote.setText("Tautan lintas situs yang belum dikenal meminta izin; pengalihan otomatis tanpa interaksi ditahan. Izin sekali tidak mengubah pengecualian.");body.addView(strictNote);
  CheckBox cosmetics=new CheckBox(this);cosmetics.setText("Sembunyikan elemen iklan");cosmetics.setChecked(filter.cosmetic());body.addView(cosmetics);
  Set<String> exceptions=filter.exceptions();
  CheckBox exception=new CheckBox(this);exception.setText("Jangan blokir iklan pada situs ini");exception.setChecked(exceptions.contains(host));exception.setEnabled(!host.isEmpty()&&!t.priv);body.addView(exception);
  TextView note=new TextView(this);note.setText(t.priv?"Pengecualian situs tidak dapat disimpan dari tab privat.":"Pengecualian tersimpan per domain. Aktifkan jika login, video atau tautan terganggu.");body.addView(note);
  Button update=new Button(this);update.setAllCaps(false);update.setText("Perbarui daftar domain");body.addView(update);
  TextView listDate=new TextView(this);listDate.setText(filter.lastUpdate());body.addView(listDate);
  update.setOnClickListener(v->{update.setEnabled(false);listDate.setText("Memeriksa daftar AdAway…");filter.refresh(result->{if(disposed)return;update.setEnabled(true);listDate.setText(result+"\n"+filter.lastUpdate());toast(result);});new Thread(()->{try{AdList.refresh(getFilesDir(),true);}catch(IOException ignored){}},"laju-native-filter-update").start();});
  new AlertDialog.Builder(this).setTitle("AdBlock • Laju Shield").setView(sc).setNegativeButton("Tutup",null).setPositiveButton("Terapkan",(d,i)->{
   if(!host.isEmpty()&&!t.priv){if(exception.isChecked()){if(exceptions.size()>=256&&!exceptions.contains(host)){toast("Daftar pengecualian penuh");return;}exceptions.add(host);}else exceptions.remove(host);}
   filter.setStrict(strict.isChecked());
   filter.change(enabled.isChecked(),cosmetics.isChecked(),exceptions,()->{
    if(disposed)return;
    for(Tab tab:tabs)updateProtection(tab);
    if(t==active&&!t.home&&!t.loading&&t.session.isOpen()){if(!t.error.isEmpty())retry();else t.session.reload();}
    sync();toast(filter.ready(t.priv)?"Pengaturan AdBlock diterapkan":"Pengaturan disimpan; filter jaringan belum siap");
   });
   for(Tab tab:tabs)updateProtection(tab);sync();
  }).setNeutralButton("Pengecualian",(d,i)->showExceptions()).show();
 }
 private void showExceptions(){
  ArrayList<String> sites=new ArrayList<>(filter.exceptions());Collections.sort(sites);
  if(sites.isEmpty()){toast("Belum ada pengecualian");return;}
  new AlertDialog.Builder(this).setTitle("Ketuk untuk menghapus pengecualian").setItems(sites.toArray(new String[0]),(d,i)->{
   Set<String> next=filter.exceptions();next.remove(sites.get(i));filter.change(filter.enabled(),filter.cosmetic(),next,()->{if(!disposed){for(Tab t:tabs)updateProtection(t);sync();toast("Pengecualian dihapus. Muat ulang situs.");}});
  }).setNegativeButton("Tutup",null).show();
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
  String[] choices={"Tab baru","Tab privat baru","Riwayat","Bookmark","Simpan bookmark",t.desktop?"Situs seluler":"Situs desktop","Bagikan halaman","Unduh tautan","Mesin pencari","Perlindungan","DNS aman","SmartLink • cari file","Kontrol media"};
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
    case 10:dnsDialog();break;
    case 11:scanPage(false);break;
    case 12:scanPage(true);break;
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
  for(int i=0;i<size;i++){Tab t=createTab(false,false);if(t==null)break;String url=saved.optString(i);if(BrowserPolicy.https(url)){if(!url.equals(t.url)){t.preview=null;t.previewUrl="";}t.url=url;t.home=false;t.pendingRestore=true;updateProtection(t);}}
  select(tabs.get(index));
 }
 private void leave(String url){
  persist();if(BrowserPolicy.https(url)&&active!=null&&active.priv)new AlertDialog.Builder(this).setMessage("Unduhan dari tab privat akan tersimpan di luar mode privat. Lanjutkan?").setNegativeButton("Batal",null).setPositiveButton("Unduh",(d,i)->goMain(url)).show();else goMain(url);
 }
 private void goMain(String url){startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("fromBrowser",url));}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 @Override protected void onPause(){super.onPause();paused=true;finishNavigation(false);if(active!=null)setTabActive(active,false);persist();}
 @Override protected void onResume(){super.onResume();paused=false;if(filter!=null){filter.reloadPreferences();for(Tab t:tabs){t.session.getSettings().setAllowJavascript(prefs.getBoolean("js24",true));updateProtection(t);}}sync();}
 @Override protected void onDestroy(){persist();disposed=true;if(tabManager!=null)tabManager.dismiss();if(Build.VERSION.SDK_INT>=33&&systemBack!=null)getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(systemBack);finishNavigation(false);filter.detach();ui.removeCallbacksAndMessages(null);cancelFile();if(page!=null&&page.getSession()!=null)page.releaseSession();for(Tab t:tabs)if(t.session.isOpen())t.session.close();tabs.clear();super.onDestroy();}
}
