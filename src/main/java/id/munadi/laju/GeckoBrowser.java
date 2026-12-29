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
 private String tabQuery="";
 private final android.util.LruCache<String,Bitmap> icons=new android.util.LruCache<>(48);
 private float downX,downY;
 private void swipeTabs(int step){
  if(active==null)return;
  int index=tabs.indexOf(active);
  for(int i=index+step;i>=0&&i<tabs.size();i+=step)if(tabs.get(i).priv==active.priv){select(tabs.get(i));return;}
  toast("Tidak ada tab lagi di arah ini");
 }
 private boolean tabTouch(View view,MotionEvent e){
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:downX=e.getRawX();downY=e.getRawY();view.setPressed(true);return true;
   case MotionEvent.ACTION_CANCEL:view.setPressed(false);return true;
   case MotionEvent.ACTION_UP:
    view.setPressed(false);float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
    int step=BrowserWorkspace.swipe(dx,dy,dp(42));
    if(step!=0)swipeTabs(step);else if(Math.hypot(dx,dy)<dp(16))view.performClick();
    return true;
   default:return true;
  }
 }
 private LinearLayout suggestionBox,findBar;
 private Tab findTab;
 private int findSequence;
 private final ArrayDeque<String> recentlyClosed=new ArrayDeque<>();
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
  int progress,blocked,geckoBlocked,errorCode,errorCategory,previewGeneration;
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
    switch(glyph){case "‹":case "←":icon=18;break;case "→":icon=19;break;case "↻":icon=20;break;case "⌂":icon=0;break;case "◈":icon=21;break;case "◇":icon=30;break;case "⋮":icon=17;break;case "×":icon=22;break;case "⌕":icon=16;break;case "+":icon=14;break;}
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
 private void watch(EditText field,java.util.function.Consumer<String> callback){
  field.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence c,int a,int b,int d){}
   public void onTextChanged(CharSequence c,int a,int b,int d){callback.accept(c.toString());}
   public void afterTextChanged(android.text.Editable e){}
  });
 }
 private EditText input(String hint){
  EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(15);e.setTextColor(fg);e.setHintTextColor(muted);e.setHint(hint);e.setPadding(dp(15),0,dp(15),0);e.setBackground(shape(soft,14));return e;
 }
 private TextView smallAction(String name,Runnable work){TextView v=action(name,name,work);v.setTextSize(14);v.setTextColor(accent);return v;}
 private void receiveIcon(Tab t,WebExtension.Port port,JSONObject o){
  if(t.priv||t!=active||t.home||paused||disposed||port!=t.pagePort||!BrowserPolicy.origin(t.url).equals(BrowserPolicy.origin(port.sender.url)))return;
  String data=o.optString("png");if(data.isEmpty()||data.length()>20000)return;
  try{
   byte[] bytes=android.util.Base64.decode(data,android.util.Base64.DEFAULT);
   android.graphics.BitmapFactory.Options opt=new android.graphics.BitmapFactory.Options();opt.inJustDecodeBounds=true;
   android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
   if(opt.outWidth!=48||opt.outHeight!=48||!"image/png".equals(opt.outMimeType))return;
   Bitmap bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);
   if(bitmap!=null)icons.put(BrowserPolicy.origin(t.url),bitmap);
  }catch(IllegalArgumentException ignored){}
 }
 private View siteIcon(String url,int size){
  Bitmap b=icons.get(BrowserPolicy.origin(url));if(b==null)return siteMark(url);
  ImageView image=new ImageView(this);image.setImageBitmap(b);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setBackground(shape(soft,14));int pad=dp(size/5);image.setPadding(pad,pad,pad,pad);return image;
 }
 private TextView siteMark(String url){
  TextView mark=label(BrowserWorkspace.monogram(url),20,accent);mark.setGravity(Gravity.CENTER);mark.setTypeface(null,Typeface.BOLD);mark.setBackground(shape(soft,14));return mark;
 }
 private String shownUrl(Tab t){return t==null?"":BrowserWorkspace.address(t.home,t.url);}
 private String shownTitle(Tab t){return BrowserWorkspace.title(t.home,t.title,t.url);}
 private void showHome(){
  if(active==null)return;closeFind();capturePreview(active);hideKeyboard();active.home=true;if(active.loading){active.hadPage=false;if(active.session.isOpen())active.session.stop();}active.loading=false;active.previewGeneration++;home.removeAllViews();sync();persist();
 }
 private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private void grow(LinearLayout parent,View child){parent.addView(child,new LinearLayout.LayoutParams(0,-1,1));}
 private void makeUi(){
  root=column();root.setBackgroundColor(bg);root.setFocusableInTouchMode(true);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(fullscreen?0:i.getSystemWindowInsetLeft(),fullscreen?0:i.getSystemWindowInsetTop(),fullscreen?0:i.getSystemWindowInsetRight(),fullscreen?0:i.getSystemWindowInsetBottom());return i;});
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
  getWindow().getDecorView().setSystemUiVisibility(bg==Color.WHITE?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
  setContentView(root);
  top=row();top.setPadding(dp(4),dp(5),dp(12),dp(5));root.addView(top,-1,dp(62));
  top.addView(action("‹","Kembali ke Laju",()->leave("")));
  LinearLayout pill=row();pill.setBackground(shape(soft,24));grow(top,pill);
  shield=action("◈","Perlindungan situs",this::protection);pill.addView(shield);
  address=new EditText(this);address.setSingleLine(true);address.setTextColor(fg);address.setHintTextColor(muted);address.setTextSize(15);
  address.setHint("Cari atau ketik alamat");address.setBackground(null);address.setSelectAllOnFocus(true);
  address.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
  address.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
  address.setOnFocusChangeListener((v,focused)->{if(focused){refreshSuggestions(address.getText().toString());}else{if(suggestionBox!=null)suggestionBox.setVisibility(View.GONE);if(active!=null&&!shownUrl(active).equals(address.getText().toString()))address.setText(shownUrl(active));}});
  watch(address,q->{if(address.hasFocus())refreshSuggestions(q);});
  address.setOnEditorActionListener((v,id,event)->{if(event==null||event.getAction()==KeyEvent.ACTION_DOWN)submit();return true;});grow(pill,address);
  reload=action("↻","Muat ulang atau hentikan",()->{if(active==null)return;if(address.hasFocus()&&!address.getText().toString().equals(shownUrl(active))){submit();return;}hideKeyboard();if(!active.session.isOpen()){retry();return;}if(active.home){address.requestFocus();getSystemService(InputMethodManager.class).showSoftInput(address,InputMethodManager.SHOW_IMPLICIT);}else if(active.loading)active.session.stop();else if(!active.error.isEmpty())retry();else active.session.reload();});pill.addView(reload);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));root.addView(progress,-1,dp(3));progress.setVisibility(View.INVISIBLE);
  status=label("",13,muted);status.setPadding(dp(16),dp(8),dp(16),dp(8));root.addView(status,-1,-2);status.setVisibility(View.GONE);
  status.setOnClickListener(v->protection());
  stage=new FrameLayout(this);root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
  page=new GeckoView(this);stage.addView(page,new FrameLayout.LayoutParams(-1,-1));page.setFocusableInTouchMode(true);
  home=new ScrollView(this);home.setBackgroundColor(bg);home.setVisibility(View.GONE);stage.addView(home,new FrameLayout.LayoutParams(-1,-1));
  errorView=new ScrollView(this);errorView.setBackgroundColor(bg);errorView.setVisibility(View.GONE);stage.addView(errorView,new FrameLayout.LayoutParams(-1,-1));
  suggestionBox=column();suggestionBox.setBackgroundColor(bg);suggestionBox.setElevation(dp(6));suggestionBox.setVisibility(View.GONE);stage.addView(suggestionBox,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
  LinearLayout errors=column();errors.setPadding(dp(24),dp(36),dp(24),dp(24));errorView.addView(errors);
  TextView errorTitle=label("Halaman tidak dapat dimuat",24,fg);errorTitle.setTypeface(null,Typeface.BOLD);errors.addView(errorTitle);
  errorText=label("",15,muted);errorText.setPadding(0,dp(16),0,dp(16));errors.addView(errorText);
  TextView again=action("Coba lagi","Coba muat alamat yang gagal",this::retry);again.setTextSize(16);again.setTextColor(accent);errors.addView(again,-1,dp(52));
  TextView check=action("Diagnosis koneksi","Periksa koneksi HTTPS Android",this::diagnose);check.setTextSize(16);errors.addView(check,-1,dp(52));
  TextView dnsAction=action("DNS aman","Ubah pengaturan DNS browser",this::dnsDialog);dnsAction.setTextSize(16);errors.addView(dnsAction,-1,dp(52));
  TextView shieldAction=action("Pengaturan AdBlock","Ubah perlindungan situs",this::protection);shieldAction.setTextSize(16);errors.addView(shieldAction,-1,dp(52));
  TextView returnHome=action("Beranda browser","Kembali ke beranda browser",this::showHome);returnHome.setTextSize(16);errors.addView(returnHome,-1,dp(52));
  fullMedia=action("×","Keluar dari layar penuh",this::exitFullscreen);fullMedia.setOnLongClickListener(v->{scanPage(true);return true;});fullMedia.setTextColor(Color.WHITE);fullMedia.setBackground(shape(0x99000000,22));FrameLayout.LayoutParams mediaParams=new FrameLayout.LayoutParams(dp(44),dp(44),Gravity.TOP|Gravity.RIGHT);mediaParams.setMargins(0,dp(8),dp(8),0);stage.addView(fullMedia,mediaParams);fullMedia.setVisibility(View.GONE);
  findBar=row();findBar.setVisibility(View.GONE);findBar.setPadding(dp(10),dp(4),dp(8),dp(4));root.addView(findBar,-1,dp(56));
  toolbarDivider=new View(this);toolbarDivider.setBackgroundColor(soft);root.addView(toolbarDivider,-1,dp(1));bottom=row();root.addView(bottom,-1,dp(58));
  back=action("←","Kembali",this::backStep);forward=action("→","Maju",()->{if(active!=null&&canForward(active)){active.home=false;active.historyUntil=SystemClock.elapsedRealtime()+2000;if(active.forward)active.session.goForward(true);else active.session.gotoHistoryIndex(active.historyIndex+1);sync();}});
  grow(bottom,back);grow(bottom,forward);grow(bottom,action("⌂","Beranda browser",this::showHome));
  count=action("1","Kelola tab",this::tabDialog);count.setOnTouchListener(this::tabTouch);count.setTooltipText("Geser untuk pindah tab");grow(bottom,count);grow(bottom,action("⋮","Menu browser",this::menu));
 }
 private void hideKeyboard(){if(address!=null){getSystemService(InputMethodManager.class).hideSoftInputFromWindow(address.getWindowToken(),0);address.clearFocus();root.requestFocus();}}
 private void submit(){
  String url=BrowserPolicy.search(address.getText().toString(),prefs.getBoolean("duck",false));
  if(url==null){address.setError("Ketik alamat HTTPS atau kata kunci");return;}hideKeyboard();navigate(active,url);
 }
 private void navigate(Tab tab,String url){
  if(tab==null||!BrowserPolicy.https(url))return;
  if(tab==active)closeFind();tab.previewGeneration++;tab.title="Tab baru";
  if(navigationTab==tab)finishNavigation(false);
  tab.blockedTarget="";tab.hadPage=false;tab.preview=null;tab.previewUrl="";tab.redirects=0;tab.historyUntil=0;tab.popupGrant="";
  tab.pagePort=null;tab.reply=null;tab.pendingRestore=false;tab.home=false;tab.url=url;updateProtection(tab);tab.error="";tab.diagnostic="";tab.errorCode=0;tab.errorCategory=0;tab.secure=false;tab.loading=true;tab.progress=0;
  if(tab==active&&!address.hasFocus())address.setText(url);
  if(!tab.session.isOpen())tab.session.open(runtime);
  if(tab==active&&page.getSession()!=tab.session){if(page.getSession()!=null)page.releaseSession();page.setSession(tab.session);}
  tab.session.loadUri(url);sync();persist();
 }
 private Tab createTab(boolean priv,boolean open){
  if(tabs.size()>=MAX_TABS){toast("Maksimal "+MAX_TABS+" tab. Tutup satu tab dahulu.");return null;}
  Tab t=new Tab(priv,prefs.getBoolean("js24",true));install(t);tabs.add(t);bindPage(t);updateProtection(t);if(open)t.session.open(runtime);return t;
 }
 private void addTab(boolean priv,String url,boolean foreground){
  Tab t=createTab(priv,true);if(t==null)return;if(foreground||active==null)select(t);
  if(BrowserPolicy.https(url))navigate(t,url);else sync();
 }
 private final BrowserWorkspace.Trail<Tab> normalTrail=new BrowserWorkspace.Trail<>(),privateTrail=new BrowserWorkspace.Trail<>();
 private BrowserWorkspace.Trail<Tab> trail(Tab t){return t.priv?privateTrail:normalTrail;}
 private void select(Tab t){select(t,true);}
 private void select(Tab t,boolean record){
  if(disposed||t==null||!tabs.contains(t))return;
  if(record&&active!=null&&active!=t)trail(active).visit(active,active.priv==t.priv?t:null);
  trail(t).forget(t);
  if(fullscreen)exitFullscreen();closeFind();hideKeyboard();
  if(active!=null&&active!=t){capturePreview(active);if(navigationTab==active)finishNavigation(false);active.reply=null;if(fileTab==active)cancelFile();setTabActive(active,false);if(page.getSession()!=null)page.releaseSession();}
  active=t;if(t.priv)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);if(!t.session.isOpen()&&t.error.isEmpty())t.session.open(runtime);
  if(t.session.isOpen()&&page.getSession()!=t.session)page.setSession(t.session);
  if(t.pendingRestore&&!t.home){String savedTitle=t.title;navigate(t,t.url);t.title=savedTitle;persist();return;}
  setTabActive(t,!paused&&!t.home);address.setText(shownUrl(t));if(t.home){home.removeAllViews();drawHome();}sync();schedulePreview(t);persist();
 }
 private void closeTab(Tab t){
  if(!tabs.contains(t))return;
  String closed=BrowserWorkspace.stored(t.priv,t.home?"":t.url);if(!closed.isEmpty()){recentlyClosed.remove(closed);recentlyClosed.addFirst(closed);while(recentlyClosed.size()>12)recentlyClosed.removeLast();}
  if(t==active)closeFind();
  if(navigationTab==t)finishNavigation(false);
  if(fileTab==t)cancelFile();
  trail(t).forget(t);int i=tabs.indexOf(t);
  if(t==active){if(fullscreen)exitFullscreen();if(page.getSession()!=null)page.releaseSession();active=null;}
  t.reply=null;t.pagePort=null;t.preview=null;previewViews.remove(t);tabs.remove(t);if(t.session.isOpen())t.session.close();
  if(tabs.isEmpty())addTab(false,"",true);else if(active==null){Tab last=trail(t).pop();select(last!=null?last:tabs.get(Math.min(i,tabs.size()-1)),false);}else sync();persist();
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
    if(t.home&&!t.waitingForWindow)return;
    if(BrowserPolicy.https(url)){if(!url.equals(t.url)){t.preview=null;t.previewUrl="";t.previewGeneration++;t.title=BrowserPolicy.host(url);}t.url=url;t.home=false;updateProtection(t);if(active==t&&!address.hasFocus())address.setText(url);}
    if(t.waitingForWindow&&t.session.isOpen()){t.waitingForWindow=false;if(active==t.opener&&!paused)select(t);t.opener=null;}remember(t);sync();persist();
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
   @Override public void onPageStart(GeckoSession s,String url){if(t.home||!BrowserPolicy.https(url))return;if(t==findTab)closeFind();if(!url.equals(t.url)){t.preview=null;t.previewUrl="";t.previewGeneration++;t.title=BrowserPolicy.host(url);}t.url=url;updateProtection(t);t.pagePort=null;t.reply=null;t.loading=true;t.progress=0;t.blocked=0;t.geckoBlocked=0;t.secure=false;t.error="";sync();}
   @Override public void onProgressChange(GeckoSession s,int value){t.progress=value;sync();}
   @Override public void onPageStop(GeckoSession s,boolean success){if(t.home)return;t.loading=false;if(!success&&t.error.isEmpty()&&!(t.hadPage&&!t.blockedTarget.isEmpty()&&SystemClock.elapsedRealtime()-t.blockedAt<5000))t.error="Pemuatan berhenti. Ketuk untuk memuat ulang.";if(success&&t.error.isEmpty()){t.hadPage=true;t.redirects=0;remember(t);}sync();if(success)schedulePreview(t);}
   @Override public void onSessionStateChange(GeckoSession s,GeckoSession.SessionState state){if(!t.priv)t.state=state;try{t.historySize=state.size();t.historyIndex=state.getCurrentIndex();}catch(Exception ignored){t.historySize=0;t.historyIndex=-1;}}
   @Override public void onSecurityChange(GeckoSession s,SecurityInformation info){t.secure=info.isSecure&&!info.isException;sync();}
  });
  t.session.setContentBlockingDelegate(new ContentBlocking.Delegate(){
   @Override public void onContentBlocked(GeckoSession s,ContentBlocking.BlockEvent event){t.geckoBlocked++;}
  });
  t.session.setContentDelegate(new GeckoSession.ContentDelegate(){
   @Override public void onTitleChange(GeckoSession s,String title){if(t.home)return;if(title!=null&&!title.isEmpty())t.title=BrowserWorkspace.clean(title,140);remember(t);persist();}
   @Override public void onFirstComposite(GeckoSession s){schedulePreview(t);}
   @Override public void onFullScreen(GeckoSession s,boolean on){if(t==active&&(!on||(!t.home&&page.getSession()==s)))setFullscreen(on);}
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
 private void applyBars(){
  if(disposed||root==null)return;
  if(Build.VERSION.SDK_INT>=30){
   android.view.WindowInsetsController c=getWindow().getInsetsController();
   if(c!=null){
    if(fullscreen){
     c.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
     c.hide(WindowInsets.Type.systemBars());
    }else{
     c.show(WindowInsets.Type.systemBars());
     c.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_BARS_BY_TOUCH);
    }
   }
  }else{
   getWindow().getDecorView().setSystemUiVisibility(fullscreen?5894:(bg==Color.WHITE?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
  }
  root.requestApplyInsets();root.requestLayout();
 }
 @Override public void onWindowFocusChanged(boolean focused){
  super.onWindowFocusChanged(focused);if(focused&&fullscreen)applyBars();
 }
 @Override public void onConfigurationChanged(android.content.res.Configuration config){
  super.onConfigurationChanged(config);if(fullscreen)root.post(this::applyBars);
 }
 private void setFullscreen(boolean on){
  if(fullscreen==on)return;fullscreen=on;
  if(on){
   closeFind();suggestionBox.setVisibility(View.GONE);
   getSystemService(InputMethodManager.class).hideSoftInputFromWindow(page.getWindowToken(),0);
   page.requestFocus();
  }
  sync();applyBars();
 }
 private void exitFullscreen(){
  if(active!=null&&active.session.isOpen())active.session.exitFullScreen();
  setFullscreen(false);
 }
 private boolean canBack(Tab t){return t!=null&&BrowserPolicy.canHistoryBack(t.session.isOpen(),t.back,t.historyIndex);}
 private boolean canForward(Tab t){return t!=null&&BrowserPolicy.canHistoryForward(t.session.isOpen(),t.forward,t.historyIndex,t.historySize);}
 private void backStep(){backStep(false);}
 private void backStep(boolean system){
  if(tabManager!=null&&tabManager.isShowing()){tabManager.dismiss();return;}
  if(pendingNavigation!=null){finishNavigation(false);return;}
  if(fullscreen){exitFullscreen();return;}
  if(findTab!=null){closeFind();hideKeyboard();return;}
  if(address!=null&&address.hasFocus()){hideKeyboard();if(active!=null)address.setText(shownUrl(active));return;}
  if(active==null){if(system)leave("");return;}
  Tab t=active;
  BrowserPolicy.BackAction decision=BrowserPolicy.back(t.home,BrowserPolicy.https(t.url),canBack(t),system);
  if(decision==BrowserPolicy.BackAction.RESTORE_PAGE){t.home=false;if(t.pendingRestore||!t.hadPage){navigate(t,t.url);return;}sync();schedulePreview(t);return;}
  if(decision==BrowserPolicy.BackAction.HISTORY){
   t.historyUntil=SystemClock.elapsedRealtime()+2000;
   if(t.back)t.session.goBack(true);else t.session.gotoHistoryIndex(t.historyIndex-1);
   return;
  }
  Tab previous=trail(t).pop();
  if(previous!=null){select(previous,false);return;}
  if(decision==BrowserPolicy.BackAction.EXIT_BROWSER)leave("");
 }
 @Override public void onBackPressed(){backStep(true);}
 private void sync(){
  if(disposed||active==null||page==null)return;
  if(!address.hasFocus()&&!address.getText().toString().equals(shownUrl(active)))address.setText(shownUrl(active));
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
  boolean backPossible=active.home?BrowserPolicy.https(active.url):canBack(active);backPossible|=trail(active).previous()!=null;back.setEnabled(backPossible);back.setAlpha(backPossible?1f:.35f);boolean nextPossible=!active.home&&canForward(active);forward.setEnabled(nextPossible);forward.setAlpha(nextPossible?1f:.35f);
  int modeCount=0;for(Tab t:tabs)if(t.priv==active.priv)modeCount++;count.setText(String.valueOf(modeCount));count.setContentDescription("Kelola "+modeCount+" tab "+(active.priv?"privat":"biasa"));
  boolean protecting=active.home?filter.enabled():active.protection;shield.setText(protecting?"◈":"◇");shield.setTextColor(protecting?accent:muted);
  shield.setContentDescription("Filter iklan "+(protecting?"aktif":"nonaktif"));
  reload.setText(active.home?"⌕":active.loading?"×":"↻");reload.setContentDescription(active.home?"Cari":active.loading?"Hentikan pemuatan":"Muat ulang");
  setTabActive(active,!paused&&!active.home);
 }
 private JSONArray shortcuts(){
  if(store.contains("shortcuts26"))return readArray("shortcuts26");
  JSONArray a=new JSONArray();String[] names={"Google","DuckDuckGo","Wikipedia","GitHub"};String[] urls={"https://www.google.com/","https://duckduckgo.com/","https://id.wikipedia.org/","https://github.com/"};
  for(int i=0;i<names.length;i++)try{a.put(new JSONObject().put("title",names[i]).put("url",urls[i]));}catch(JSONException ignored){}
  return a;
 }
 private void redrawHome(){if(active!=null&&!active.priv&&active.home){home.removeAllViews();drawHome();}}
 private void editShortcut(int index){
  if(active==null||active.priv)return;
  JSONArray old=shortcuts();JSONObject entry=index>=0?old.optJSONObject(index):null;
  LinearLayout fields=column();fields.setPadding(dp(20),dp(12),dp(20),0);
  EditText title=input("Nama situs"),url=input("https://alamat-situs");
  if(entry!=null){title.setText(entry.optString("title"));url.setText(entry.optString("url"));}
  fields.addView(title,-1,dp(52));fields.addView(url,-1,dp(52));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(entry==null?"Tambah pintasan":"Edit pintasan").setView(fields).setNegativeButton("Batal",null).setPositiveButton("Simpan",null).setNeutralButton(entry==null?null:"Hapus",(d,i)->{if(index<0)return;JSONArray next=new JSONArray();for(int j=0;j<old.length();j++)if(j!=index)next.put(old.opt(j));store.edit().putString("shortcuts26",next.toString()).apply();redrawHome();}).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String link=BrowserWorkspace.stored(false,url.getText().toString().trim());String name=BrowserWorkspace.clean(title.getText().toString(),40);
   if(link.isEmpty()){url.setError("Masukkan alamat HTTPS");return;}if(name.isEmpty())name=BrowserPolicy.host(link);
   try{JSONObject item=new JSONObject().put("title",name).put("url",link);JSONArray next=new JSONArray();for(int j=0;j<old.length();j++)next.put(j==index?item:old.opt(j));if(index<0&&next.length()<8)next.put(item);store.edit().putString("shortcuts26",next.toString()).apply();dialog.dismiss();redrawHome();}catch(JSONException ignored){}
  }));dialog.show();
 }
 private View savedRow(String name,String url,String detail,Runnable open,Runnable more){
  LinearLayout line=row();line.setPadding(dp(6),dp(5),dp(3),dp(5));line.setMinimumHeight(dp(65));line.addView(siteIcon(url,42),dp(42),dp(42));
  LinearLayout text=column();text.setPadding(dp(12),0,dp(6),0);line.addView(text,new LinearLayout.LayoutParams(0,-2,1));
  TextView h=label(BrowserWorkspace.clean(name,140),15,fg);h.setMaxLines(2);h.setEllipsize(android.text.TextUtils.TruncateAt.END);text.addView(h,-1,-2);
  TextView d=label(detail,12,muted);d.setMaxLines(1);d.setEllipsize(android.text.TextUtils.TruncateAt.END);text.addView(d,-1,-2);
  line.setOnClickListener(v->open.run());text.setOnClickListener(v->open.run());
  if(more!=null){line.addView(action("⋮","Pilihan "+name,more),dp(46),dp(46));line.setOnLongClickListener(v->{more.run();return true;});}
  return line;
 }
 private void drawHome(){
  home.removeAllViews();LinearLayout list=column();list.setPadding(dp(18),dp(16),dp(18),dp(22));home.addView(list);
  LinearLayout brand=row();brand.setGravity(Gravity.CENTER);list.addView(brand,-1,dp(76));
  if(!active.priv){ImageView logo=new ImageView(this);int id=getApplicationInfo().icon;if(id!=0)logo.setImageResource(id);logo.setContentDescription("Axelia");logo.setScaleType(ImageView.ScaleType.FIT_CENTER);brand.addView(logo,dp(48),dp(48));}
  TextView mark=label(active.priv?"Penjelajahan privat":"Laju",30,fg);mark.setTypeface(null,Typeface.BOLD);mark.setPadding(dp(10),0,0,0);brand.addView(mark,-2,-2);
  TextView sub=label(active.priv?"Riwayat tab privat tidak disimpan. Unduhan tetap tersimpan.":"by Axelia",14,muted);sub.setGravity(Gravity.CENTER);list.addView(sub,-1,-2);
  if(active.priv)return;
  LinearLayout pinHeader=row();TextView pins=label("Pintasan",18,fg);pins.setTypeface(null,Typeface.BOLD);pinHeader.addView(pins,new LinearLayout.LayoutParams(0,-2,1));
  if(shortcuts().length()<8)pinHeader.addView(smallAction("Tambah",()->editShortcut(-1)),dp(76),dp(48));
  list.addView(pinHeader,-1,dp(68));
  JSONArray all=shortcuts();int number=Math.min(8,all.length());int total=number;
  for(int i=0;i<total;i+=4){LinearLayout line=row();list.addView(line,-1,dp(88));for(int j=i;j<i+4;j++){
    LinearLayout slot=column();slot.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);line.addView(slot,new LinearLayout.LayoutParams(0,-1,1));if(j>=total)continue;
    final int index=j;JSONObject item=all.optJSONObject(j);if(item==null)continue;String u=item.optString("url");String name=item.optString("title",BrowserPolicy.host(u));
    View icon=siteIcon(u,46);slot.addView(icon,dp(46),dp(46));
    TextView text=label(name,12,fg);text.setGravity(Gravity.CENTER);text.setMaxLines(1);text.setEllipsize(android.text.TextUtils.TruncateAt.END);text.setPadding(dp(2),dp(6),dp(2),0);slot.addView(text,-1,-2);
    Runnable open=()->navigate(active,u);slot.setOnClickListener(v->open.run());slot.setOnLongClickListener(v->{editShortcut(index);return true;});
  }}
  LinearLayout quick=row();list.addView(quick,-1,dp(54));
  quick.addView(smallAction("Bookmark",()->listSaved("marks","Bookmark")),new LinearLayout.LayoutParams(0,-1,1));
  quick.addView(smallAction("Tab privat",()->addTab(true,"",true)),new LinearLayout.LayoutParams(0,-1,1));
  quick.addView(smallAction("Pengaturan",this::browserSettings),new LinearLayout.LayoutParams(0,-1,1));
  LinearLayout head=row();head.setPadding(0,dp(10),0,0);list.addView(head,-1,dp(52));TextView title=label("Baru dikunjungi",19,fg);title.setTypeface(null,Typeface.BOLD);head.addView(title,new LinearLayout.LayoutParams(0,-2,1));head.addView(smallAction("Riwayat",()->listSaved("history","Riwayat")),-2,dp(48));
  JSONArray recent=readArray("history");int added=0;for(int i=0;i<recent.length()&&added<6;i++){JSONObject item=recent.optJSONObject(i);if(item==null)continue;String u=item.optString("url");if(!BrowserPolicy.https(u))continue;list.addView(savedRow(item.optString("title",BrowserPolicy.host(u)),u,BrowserPolicy.host(u),()->navigate(active,u),()->savedActions("history",item,this::redrawHome)),-1,-2);added++;}
  if(added==0){TextView empty=label("Situs yang Anda kunjungi akan muncul di sini.",14,muted);empty.setPadding(0,dp(15),0,dp(15));list.addView(empty);}
 }
 private void refreshSuggestions(String raw){
  if(suggestionBox==null||active==null||!address.hasFocus())return;
  suggestionBox.removeAllViews();
  String q=BrowserWorkspace.clean(raw,256);if(q.isEmpty()){suggestionBox.setVisibility(View.GONE);return;}
  String direct=BrowserPolicy.search(q,prefs.getBoolean("duck",false));
  if(direct!=null){TextView search=smallAction("Buka / cari: "+q,()->{address.setText(q);submit();});search.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);search.setPadding(dp(18),0,dp(12),0);search.setMaxLines(1);suggestionBox.addView(search,-1,dp(52));}
  if(!active.priv){HashSet<String> seen=new HashSet<>();int count=0;for(String key:new String[]{"marks","history"}){JSONArray a=readArray(key);for(int i=0;i<a.length()&&count<5;i++){JSONObject item=a.optJSONObject(i);if(item==null)continue;String u=item.optString("url"),name=item.optString("title");if(!BrowserPolicy.https(u)||!BrowserWorkspace.matches(q,name,u)||!seen.add(u))continue;suggestionBox.addView(savedRow(name,u,BrowserPolicy.host(u),()->{hideKeyboard();navigate(active,u);},null),-1,-2);count++;}}}
  suggestionBox.setVisibility(suggestionBox.getChildCount()>0?View.VISIBLE:View.GONE);
 }
 private GradientDrawable bordered(int fill,int border,int radius,int stroke){
  GradientDrawable d=shape(fill,radius);d.setStroke(dp(stroke),border);return d;
 }
 private void capturePreview(Tab t){
  if(t==null||!BrowserWorkspace.capture(t.priv,t.home,t.loading,t==active,!paused&&!disposed&&page.getVisibility()==View.VISIBLE&&page.getSession()==t.session)||!t.error.isEmpty())return;
  final String captured=t.url;final int generation=++t.previewGeneration;
  if(!BrowserPolicy.https(captured))return;
  try{page.capturePixels().accept(bitmap->{
   if(bitmap==null||disposed||t.priv||t!=active||page.getSession()!=t.session||generation!=t.previewGeneration||!tabs.contains(t)||!captured.equals(t.url)||t.home)return;
   int w=bitmap.getWidth(),h=bitmap.getHeight();if(w<1||h<1)return;
   float scale=Math.min(1f,Math.min(384f/w,520f/h));
   t.preview=Bitmap.createScaledBitmap(bitmap,Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),true);t.previewUrl=captured;
   ImageView v=previewViews.get(t);if(v!=null&&tabManager!=null&&tabManager.isShowing()){v.setImageBitmap(t.preview);v.setVisibility(View.VISIBLE);}
  },error->{});}catch(Exception ignored){}
 }
 private void schedulePreview(Tab t){if(t==null||t.priv)return;ui.postDelayed(()->capturePreview(t),450);}
 private void tabDialog(){
  if(active==null)return;hideKeyboard();capturePreview(active);
  if(tabManager!=null&&tabManager.isShowing())return;
  tabManagerPrivate=active.priv;tabQuery="";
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
  for(int i=0;i<2;i++){final boolean mode=i==1;TextView chip=label((mode?"Privat":"Biasa")+" ("+(mode?priv:normal)+")",15,mode==tabManagerPrivate?accent:muted);chip.setGravity(Gravity.CENTER);chip.setTypeface(null,mode==tabManagerPrivate?Typeface.BOLD:Typeface.NORMAL);if(mode==tabManagerPrivate)chip.setBackground(shape(bg,11));chip.setOnClickListener(v->{tabManagerPrivate=mode;tabQuery="";renderTabManager();});grow(modes,chip);}
  EditText search=input("Cari judul atau alamat tab");search.setText(tabQuery);search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  LinearLayout.LayoutParams searchParams=new LinearLayout.LayoutParams(-1,dp(48));searchParams.setMargins(dp(16),0,dp(16),dp(12));tabManagerBody.addView(search,searchParams);
  ScrollView sc=new ScrollView(this);sc.setFillViewport(true);tabManagerBody.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout cards=column();cards.setPadding(dp(16),dp(2),dp(16),dp(16));sc.addView(cards);
  LinearLayout footer=row();footer.setPadding(dp(16),dp(8),dp(16),dp(12));tabManagerBody.addView(footer,-1,dp(68));
  Runnable refresh=()->{cards.removeAllViews();footer.removeAllViews();previewViews.clear();sc.scrollTo(0,0);drawTabResults(cards,footer);};
  watch(search,q->{tabQuery=q;refresh.run();});refresh.run();
 }
 private void drawTabResults(LinearLayout cards,LinearLayout footer){
  ArrayList<Tab> visible=new ArrayList<>();for(Tab t:tabs)if(t.priv==tabManagerPrivate&&BrowserWorkspace.matches(tabQuery,shownTitle(t),shownUrl(t)))visible.add(t);
  if(visible.isEmpty()){TextView empty=label(!tabQuery.isEmpty()?"Tidak ada tab yang cocok":tabManagerPrivate?"Belum ada tab privat":"Belum ada tab biasa",16,muted);empty.setGravity(Gravity.CENTER);cards.addView(empty,-1,dp(108));}
  for(int i=0;i<visible.size();i+=2){
   LinearLayout line=row();line.setGravity(Gravity.TOP);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);cards.addView(line,lp);
   for(int j=i;j<Math.min(i+2,visible.size());j++){Tab t=visible.get(j);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);if(j==i)cp.rightMargin=dp(6);else cp.leftMargin=dp(6);line.addView(tabCard(t),cp);}
   if(i+1==visible.size()){View spacer=new View(this);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,1,1);p.leftMargin=dp(6);line.addView(spacer,p);}
  }
  TextView add=action(tabManagerPrivate?"+  Tab privat":"+  Tab baru","Buat tab baru",()->{boolean mode=tabManagerPrivate;if(tabs.size()>=MAX_TABS){toast("Maksimal "+MAX_TABS+" tab");return;}tabManager.dismiss();addTab(mode,"",true);});add.setTextSize(16);add.setTextColor(Color.WHITE);add.setBackground(shape(0xff1049df,14));grow(footer,add);
  TextView all=action("Tutup semua","Tutup semua tab dalam mode ini",()->{
   if(visible.isEmpty())return;new AlertDialog.Builder(this).setTitle(tabQuery.isEmpty()?"Tutup semua tab?":"Tutup hasil pencarian?").setMessage("Hanya tab "+(tabManagerPrivate?"privat":"biasa")+" yang akan ditutup.").setNegativeButton("Batal",null).setPositiveButton("Tutup",(z,k)->{for(Tab t:visible)if(tabs.contains(t))closeTab(t);renderTabManager();}).show();
  });if(!tabQuery.isEmpty()){all.setText("Tutup hasil");all.setContentDescription("Tutup tab hasil pencarian");}all.setTextSize(13);all.setTextColor(muted);all.setEnabled(!visible.isEmpty());footer.addView(all,dp(104),-1);
 }
 private View tabCard(Tab t){
  LinearLayout card=column();card.setPadding(dp(2),dp(2),dp(2),dp(2));card.setBackground(bordered(bg,t==active?accent:soft,16,t==active?2:1));
  Runnable open=()->{if(tabManager!=null)tabManager.dismiss();select(t);};
  LinearLayout bar=row();bar.setPadding(dp(8),0,0,0);card.addView(bar,-1,dp(48));
  if(!t.priv&&!t.home){View mark=siteIcon(t.url,26);if(mark instanceof TextView)((TextView)mark).setTextSize(13);bar.addView(mark,dp(26),dp(26));}
  TextView state=label(t==active?"Aktif":t.pendingRestore?"Belum dimuat":t.priv?"Privat":"",12,t==active?accent:muted);state.setPadding(dp(6),0,0,0);bar.addView(state,new LinearLayout.LayoutParams(0,-2,1));state.setOnClickListener(v->open.run());
  TextView close=action("×","Tutup "+(t.title==null?"tab":t.title),()->{closeTab(t);renderTabManager();});bar.addView(close,dp(44),dp(44));
  FrameLayout sample=new FrameLayout(this);sample.setBackground(shape(soft,10));sample.setClipToOutline(true);
  LinearLayout.LayoutParams previewParams=new LinearLayout.LayoutParams(-1,dp(158));previewParams.setMargins(dp(6),0,dp(6),0);card.addView(sample,previewParams);
  LinearLayout placeholder=column();placeholder.setGravity(Gravity.CENTER);sample.addView(placeholder,new FrameLayout.LayoutParams(-1,-1));
  Symbol symbol=new Symbol(this,t.priv?23:1,muted);placeholder.addView(symbol,dp(32),dp(32));
  TextView sub=label(t.priv?"Pratinjau privat disembunyikan":t.home?"Tab baru":t.pendingRestore?"Muat saat dibuka":"Pratinjau belum tersedia",11,muted);sub.setGravity(Gravity.CENTER);sub.setPadding(dp(5),dp(6),dp(5),0);placeholder.addView(sub,-1,-2);
  if(!t.priv&&!t.home){ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);sample.addView(image,new FrameLayout.LayoutParams(-1,-1));if(t.preview!=null&&t.url.equals(t.previewUrl)){image.setImageBitmap(t.preview);image.setVisibility(View.VISIBLE);}else image.setVisibility(View.GONE);previewViews.put(t,image);}
  sample.setOnClickListener(v->open.run());
  LinearLayout info=column();info.setPadding(dp(10),dp(8),dp(10),dp(11));card.addView(info,-1,dp(66));
  String host=BrowserPolicy.host(shownUrl(t));String heading=shownTitle(t);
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
      if(disposed||t!=active||paused||src!=t.pagePort||!(message instanceof JSONObject))return;
      if("fullscreenFailed".equals(((JSONObject)message).optString("type"))){toast("Situs menolak layar penuh. Coba tombol pemutar situs.");return;}
      if("siteIcon".equals(((JSONObject)message).optString("type"))){receiveIcon(t,src,(JSONObject)message);return;}
      if(t.reply==null)return;
      JSONObject o=(JSONObject)message;
      if(!"reply".equals(o.optString("type"))||o.optInt("id",-1)!=t.requestId)return;
      if(!BrowserPolicy.origin(t.url).equals(BrowserPolicy.origin(src.sender.url))){t.reply=null;return;}
      java.util.function.Consumer<JSONObject> callback=t.reply;t.reply=null;callback.accept(o);
     }
     @Override public void onDisconnect(WebExtension.Port p){if(p==t.pagePort){t.pagePort=null;t.reply=null;}}
    });
    if(t==active&&!t.priv&&!t.home&&!paused&&icons.get(BrowserPolicy.origin(sender.url))==null){
     try{port.postMessage(new JSONObject().put("type","readIcon"));}catch(Exception ignored){}
    }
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
  else if(media.optBoolean("video"))actions.add("Layar penuh");
  new AlertDialog.Builder(this).setTitle("Kontrol media").setItems(actions.toArray(new String[0]),(d,i)->{
   if(t!=active)return;
   if(i==0){double[] speeds={.5,.75,1,1.25,1.5,1.75,2};String[] names=Arrays.stream(speeds).mapToObj(v->v+"×").toArray(String[]::new);new AlertDialog.Builder(this).setTitle("Kecepatan").setItems(names,(x,j)->mediaCommand(t,index,"speed",speeds[j])).show();}
   else if(i==1){JSONArray tracks=media.optJSONArray("tracks");ArrayList<String> names=new ArrayList<>();names.add("Nonaktifkan subtitle");if(tracks!=null)for(int k=0;k<Math.min(24,tracks.length());k++){JSONObject item=tracks.optJSONObject(k);names.add(item==null?"Track "+(k+1):cleanLabel(item.optString("label"))+("showing".equals(item.optString("mode"))?" ✓":""));}
    if(names.size()==1){toast("Tidak ada subtitle HTML5 internal");return;}new AlertDialog.Builder(this).setTitle("Subtitle").setItems(names.toArray(new String[0]),(x,j)->mediaCommand(t,index,"subtitle",j-1)).show();}
   else if(i==2||i==3)mediaCommand(t,index,"seek",i==2?-10:10);
   else if(actions.get(i).startsWith("Putar"))playMedia(t,url);
   else if(actions.get(i).equals("Layar penuh")){
    try{pageRequest(t,command("media").put("index",index).put("action","fullscreen"),o->{
     if(!o.optBoolean("ok"))toast("Layar penuh tidak tersedia pada video ini");
    });}catch(JSONException ignored){}
   }else exitFullscreen();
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
  if(active==null)return;Tab t=active;String host=BrowserPolicy.host(shownUrl(t));
  ScrollView sc=new ScrollView(this);LinearLayout body=column();body.setPadding(dp(20),dp(8),dp(20),dp(12));sc.addView(body);
  TextView message=new TextView(this);message.setText((t.home?"Perlindungan browser":t.secure?"Koneksi HTTPS aman":"Keamanan koneksi belum terverifikasi")+"\n"+(host.isEmpty()?"Beranda":host)+"\n\n"+filter.status(t.priv)+"\n"+filter.count()+" permintaan jaringan diblokir (sejak browser berjalan)\n"+t.blocked+" navigasi/frame ditahan di tab ini\n"+t.geckoBlocked+" peristiwa pemblokiran oleh Gecko di tab ini\nDNS: "+dnsMode().label);body.addView(message);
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
 private void closeFind(){
  Tab t=findTab;findTab=null;findSequence++;if(t!=null&&findBar!=null)getSystemService(InputMethodManager.class).hideSoftInputFromWindow(findBar.getWindowToken(),0);if(findBar!=null){findBar.removeAllViews();findBar.setVisibility(View.GONE);}
  if(t!=null&&t.session.isOpen())try{t.session.getFinder().clear();}catch(RuntimeException ignored){}
 }
 private void runFind(Tab t,String query,boolean backwards,TextView result){
  if(t!=active||t!=findTab||!t.session.isOpen())return;
  int sequence=++findSequence;
  if(query.trim().isEmpty()){t.session.getFinder().clear();result.setText("");return;}
  try{t.session.getFinder().find(query,backwards?GeckoSession.FINDER_FIND_BACKWARDS:0).accept(r->ui.post(()->{
   if(disposed||t!=findTab||sequence!=findSequence)return;
   result.setText(r==null||!r.found?"0 hasil":r.total>0?r.current+"/"+r.total:"Ditemukan");
  }),e->ui.post(()->{if(t==findTab&&sequence==findSequence)result.setText("Gagal");}));}catch(RuntimeException ex){result.setText("Gagal");}
 }
 private void showFind(){
  if(active==null||active.home||!active.error.isEmpty()||!active.session.isOpen()){toast("Buka halaman terlebih dahulu");return;}
  closeFind();hideKeyboard();Tab t=active;findTab=t;
  EditText query=input("Cari di halaman");query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
  findBar.addView(query,new LinearLayout.LayoutParams(0,dp(46),1));TextView result=label("",12,muted);result.setGravity(Gravity.CENTER);findBar.addView(result,dp(60),dp(46));
  findBar.addView(action("↑","Hasil sebelumnya",()->runFind(t,query.getText().toString(),true,result)),dp(48),dp(48));
  findBar.addView(action("↓","Hasil berikutnya",()->runFind(t,query.getText().toString(),false,result)),dp(48),dp(48));
  findBar.addView(action("×","Tutup pencarian",()->{getSystemService(InputMethodManager.class).hideSoftInputFromWindow(query.getWindowToken(),0);closeFind();root.requestFocus();}),dp(48),dp(48));
  watch(query,q->runFind(t,q,false,result));query.setOnEditorActionListener((v,id,event)->{if(event==null||event.getAction()==KeyEvent.ACTION_DOWN)runFind(t,query.getText().toString(),false,result);return true;});
  findBar.setVisibility(View.VISIBLE);query.requestFocus();getSystemService(InputMethodManager.class).showSoftInput(query,InputMethodManager.SHOW_IMPLICIT);
 }
 private void searchEngine(){
  new AlertDialog.Builder(this).setTitle("Mesin pencari").setSingleChoiceItems(new String[]{"Google","DuckDuckGo"},prefs.getBoolean("duck",false)?1:0,(x,j)->{prefs.edit().putBoolean("duck",j==1).apply();x.dismiss();}).setNegativeButton("Tutup",null).show();
 }
 private void menuRow(LinearLayout body,String name,String detail,int icon,boolean enabled,Runnable work){
  LinearLayout line=row();line.setMinimumHeight(dp(50));line.setPadding(dp(12),dp(8),dp(12),dp(8));
  line.addView(new Symbol(this,icon,enabled?fg:muted),dp(24),dp(24));
  LinearLayout words=column();words.setPadding(dp(16),0,dp(10),0);line.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  words.addView(label(name,16,enabled?fg:muted));if(!detail.isEmpty())words.addView(label(detail,12,muted));
  body.addView(line,-1,-2);line.setEnabled(enabled);line.setAlpha(enabled?1f:.45f);if(enabled)line.setOnClickListener(v->work.run());
 }
 private void menuSection(LinearLayout body,String name){
  TextView label=label(name,12,muted);label.setTypeface(null,Typeface.BOLD);label.setPadding(dp(12),dp(14),0,dp(4));body.addView(label,-1,-2);
 }
 private void browserSettings(){
  LinearLayout panel=column(),header=row();panel.addView(header,-1,dp(62));TextView close=action("←","Kembali",()->{});header.addView(close,dp(52),dp(48));TextView heading=label("Pengaturan browser",22,fg);heading.setTypeface(null,Typeface.BOLD);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
  ScrollView sc=new ScrollView(this);panel.addView(sc,new LinearLayout.LayoutParams(-1,0,1));LinearLayout body=column();body.setPadding(dp(16),0,dp(16),dp(16));sc.addView(body);
  Dialog dialog=fullPanel(panel);close.setOnClickListener(v->dialog.dismiss());
  menuSection(body,"Pencarian dan koneksi");
  menuRow(body,"Mesin pencari",prefs.getBoolean("duck",false)?"DuckDuckGo":"Google",16,true,()->{dialog.dismiss();searchEngine();});
  menuRow(body,"DNS aman",dnsMode().label,21,true,()->{dialog.dismiss();dnsDialog();});
  menuRow(body,"AdBlock dan perlindungan","Filter, pop-up, pengecualian situs",21,true,()->{dialog.dismiss();protection();});
  menuSection(body,"Preferensi");
  Switch restore=new Switch(this);restore.setText("Pulihkan tab biasa saat aplikasi dibuka");restore.setTextColor(fg);restore.setChecked(prefs.getBoolean("restore24",true));restore.setPadding(dp(12),dp(12),dp(12),dp(12));body.addView(restore,-1,-2);
  restore.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("restore24",on).apply();if(!on)store.edit().remove("tabs").remove("active").apply();else persist();});
  TextView disclaimer=label("Pemulihan menyimpan alamat tanpa parameter, bukan salinan sesi login atau halaman privat.",13,muted);disclaimer.setPadding(dp(12),0,dp(12),dp(12));body.addView(disclaimer);
 }
 private void quickTool(LinearLayout tools,int icon,String text,Runnable run){
  LinearLayout item=column();item.setGravity(Gravity.CENTER);item.setBackground(shape(soft,14));item.setOnClickListener(v->run.run());item.addView(new Symbol(this,icon,accent),dp(24),dp(24));
  TextView title=label(text,12,fg);title.setPadding(0,dp(5),0,0);title.setGravity(Gravity.CENTER);item.addView(title,-1,-2);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(3),0,dp(3),0);tools.addView(item,lp);
 }
 private void menu(){
  if(active==null)return;hideKeyboard();Tab t=active;boolean site=!t.home&&BrowserPolicy.https(t.url);
  Dialog dialog=new Dialog(this);LinearLayout panel=column();panel.setBackground(shape(bg,20));panel.setPadding(dp(12),dp(8),dp(12),dp(8));
  LinearLayout head=row();TextView title=label("Browser",21,fg);title.setTypeface(null,Typeface.BOLD);title.setPadding(dp(12),0,0,0);head.addView(title,new LinearLayout.LayoutParams(0,-2,1));head.addView(action("×","Tutup menu",dialog::dismiss),dp(48),dp(48));panel.addView(head,-1,dp(52));
  ScrollView sc=new ScrollView(this);LinearLayout body=column();sc.addView(body);panel.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  boolean ready=site&&t.error.isEmpty()&&!t.loading;
  if(ready){
   LinearLayout tools=row();body.addView(tools,-1,dp(78));
   quickTool(tools,13,"SmartLink",()->{dialog.dismiss();scanPage(false);});
   quickTool(tools,7,"Media",()->{dialog.dismiss();scanPage(true);});
   if(!t.priv)quickTool(tools,26,"Simpan",()->{dialog.dismiss();saveCurrentBookmark();});
   quickTool(tools,16,"Cari teks",()->{dialog.dismiss();showFind();});
  }
  menuRow(body,"Tab baru","",14,true,()->{dialog.dismiss();addTab(false,"",true);});
  menuRow(body,"Tab privat baru","",23,true,()->{dialog.dismiss();addTab(true,"",true);});
  if(!t.priv){
   menuRow(body,"Bookmark","",26,true,()->{dialog.dismiss();listSaved("marks","Bookmark");});
   menuRow(body,"Riwayat","",24,true,()->{dialog.dismiss();listSaved("history","Riwayat");});
   if(!recentlyClosed.isEmpty())
  menuRow(body,"Buka kembali tab","Tab biasa yang baru ditutup",20,!t.priv&&!recentlyClosed.isEmpty(),()->{dialog.dismiss();if(tabs.size()<MAX_TABS&&!recentlyClosed.isEmpty())addTab(false,recentlyClosed.removeFirst(),true);else toast("Tutup satu tab dahulu");});
  }
  if(site){
   menuRow(body,"Salin alamat","",29,true,()->{dialog.dismiss();getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Alamat",t.url));toast("Alamat disalin");});
   menuRow(body,"Bagikan halaman","",27,true,()->{dialog.dismiss();startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,t.url),"Bagikan"));});
   menuRow(body,"Unduh tautan","",2,true,()->{dialog.dismiss();leave(t.url);});
  menuRow(body,t.desktop?"Situs seluler":"Situs desktop","",28,site,()->{dialog.dismiss();t.desktop=!t.desktop;t.session.getSettings().setUserAgentMode(t.desktop?GeckoSessionSettings.USER_AGENT_MODE_DESKTOP:GeckoSessionSettings.USER_AGENT_MODE_MOBILE);t.session.getSettings().setViewportMode(t.desktop?GeckoSessionSettings.VIEWPORT_MODE_DESKTOP:GeckoSessionSettings.VIEWPORT_MODE_MOBILE);t.session.reload();persist();});
  }
  menuRow(body,"Pengaturan browser","",15,true,()->{dialog.dismiss();browserSettings();});
  dialog.setContentView(panel);dialog.show();android.view.Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(Gravity.BOTTOM);w.setLayout(-1,Math.min(dp(site?660:recentlyClosed.isEmpty()?370:450),(int)(getResources().getDisplayMetrics().heightPixels*.82)));if(t.priv)w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);}
 }
 private JSONArray readArray(String key){try{return new JSONArray(store.getString(key,"[]"));}catch(Exception e){return new JSONArray();}}
 private void remember(Tab t){if(!t.priv&&!t.home&&BrowserPolicy.https(t.url))saveEntry(t,"history",200);}
 private void saveEntry(Tab t,String key,int max){
  String url=BrowserPolicy.persistedUrl(t.url);if(url.isEmpty())return;
  try{JSONArray old=readArray(key),next=new JSONArray();next.put(new JSONObject().put("url",url).put("title",t.title).put("time",System.currentTimeMillis()));
   for(int i=0;i<old.length()&&next.length()<max;i++){JSONObject item=old.optJSONObject(i);if(item!=null&&!url.equals(item.optString("url")))next.put(item);}store.edit().putString(key,next.toString()).apply();
  }catch(JSONException ignored){}
 }
 private void editBookmark(JSONObject existing,String address,String original,Runnable done){
  if(active==null||active.priv)return;
  String url=BrowserWorkspace.bookmark(address);if(url.isEmpty())return;
  LinearLayout fields=column();fields.setPadding(dp(20),dp(12),dp(20),0);
  EditText title=input("Nama bookmark"),folder=input("Folder (opsional)");title.setText(existing==null?original:existing.optString("title",original));folder.setText(existing==null?"":existing.optString("folder"));fields.addView(title,-1,dp(52));fields.addView(folder,-1,dp(52));
  TextView note=label("Alamat yang akan disimpan:\n"+url,12,muted);note.setPadding(0,dp(12),0,dp(8));fields.addView(note);
  new AlertDialog.Builder(this).setTitle(existing==null?"Simpan bookmark":"Edit bookmark").setView(fields).setNegativeButton("Batal",null).setPositiveButton("Simpan",(d,i)->{
    try{String n=BrowserWorkspace.clean(title.getText().toString(),140),f=BrowserWorkspace.clean(folder.getText().toString(),60);if(n.isEmpty())n=BrowserPolicy.host(url);JSONArray next=new JSONArray();next.put(new JSONObject().put("title",n).put("url",url).put("folder",f).put("time",System.currentTimeMillis()));
    JSONArray old=readArray("marks");for(int j=0;j<old.length()&&next.length()<200;j++){JSONObject obj=old.optJSONObject(j);if(obj!=null&&!url.equals(obj.optString("url")))next.put(obj);}store.edit().putString("marks",next.toString()).apply();toast("Bookmark disimpan");done.run();}catch(JSONException ignored){}
  }).show();
 }
 private void saveCurrentBookmark(){
  if(active==null||active.priv||active.home||!BrowserPolicy.https(active.url)){toast("Buka halaman biasa terlebih dahulu");return;}
  String url=BrowserWorkspace.bookmark(active.url);JSONArray a=readArray("marks");JSONObject existing=null;for(int i=0;i<a.length();i++){JSONObject item=a.optJSONObject(i);if(item!=null&&url.equals(item.optString("url"))){existing=item;break;}}
  editBookmark(existing,url,shownTitle(active),()->{});
 }
 private void removeSaved(String key,String url){
  JSONArray old=readArray(key),next=new JSONArray();for(int i=0;i<old.length();i++){JSONObject item=old.optJSONObject(i);if(item!=null&&!url.equals(item.optString("url")))next.put(item);}
  store.edit().putString(key,next.toString()).apply();
 }
 private void savedActions(String key,JSONObject item,Runnable refresh){
  String url=item.optString("url");boolean bookmarks="marks".equals(key);
  String[] choices=bookmarks?new String[]{"Edit nama / folder","Salin alamat","Hapus bookmark"}:new String[]{"Salin alamat","Hapus dari riwayat"};
  new AlertDialog.Builder(this).setTitle(BrowserWorkspace.clean(item.optString("title",BrowserPolicy.host(url)),140)).setItems(choices,(d,i)->{
   if(bookmarks&&i==0){editBookmark(item,url,item.optString("title"),refresh);return;}
   if(i==choices.length-1){removeSaved(key,url);refresh.run();redrawHome();return;}
   getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Alamat",url));toast("Alamat disalin");
  }).show();
 }
 private String dateHeading(long time){
  if(time<=0)return "Tanpa tanggal";
  Calendar a=Calendar.getInstance(),b=Calendar.getInstance();b.setTimeInMillis(time);
  if(a.get(Calendar.YEAR)==b.get(Calendar.YEAR)&&a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR))return "Hari ini";
  a.add(Calendar.DAY_OF_YEAR,-1);if(a.get(Calendar.YEAR)==b.get(Calendar.YEAR)&&a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR))return "Kemarin";
  return new java.text.SimpleDateFormat("EEEE, d MMM yyyy",new Locale("id","ID")).format(new Date(time));
 }
 private Dialog fullPanel(LinearLayout content){
  Dialog d=new Dialog(this,android.R.style.Theme_Material_Light_NoActionBar);content.setBackgroundColor(bg);d.setContentView(content);
  content.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  d.show();android.view.Window w=d.getWindow();if(w!=null){w.setLayout(-1,-1);w.setStatusBarColor(bg);w.setNavigationBarColor(bg);if(active!=null&&active.priv)w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);w.getDecorView().setSystemUiVisibility(bg==Color.WHITE?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);}
  return d;
 }
 private void listSaved(String key,String title){
  if(active==null||active.priv){toast("Tidak tersedia di tab privat");return;}
  hideKeyboard();LinearLayout panel=column(),header=row();panel.addView(header,-1,dp(62));boolean marks="marks".equals(key);
  TextView heading=label(title,24,fg);heading.setTypeface(null,Typeface.BOLD);
  TextView close=action("←","Kembali",()->{});header.addView(close,dp(52),dp(48));header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
  TextView clear=smallAction("Hapus semua",()->{});header.addView(clear,dp(110),dp(48));
  EditText search=input(marks?"Cari bookmark atau folder":"Cari riwayat");LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,dp(52));params.setMargins(dp(16),0,dp(16),dp(10));panel.addView(search,params);
  ScrollView scroll=new ScrollView(this);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout body=column();body.setPadding(dp(16),0,dp(16),dp(16));scroll.addView(body);
  Dialog dialog=fullPanel(panel);close.setOnClickListener(v->dialog.dismiss());
  Runnable render=new Runnable(){public void run(){
   body.removeAllViews();JSONArray entries=readArray(key);String q=search.getText().toString();LinkedHashMap<String,List<JSONObject>> groups=new LinkedHashMap<>();
   for(int i=0;i<entries.length();i++){JSONObject item=entries.optJSONObject(i);if(item==null)continue;String u=item.optString("url"),name=item.optString("title"),folder=item.optString("folder");if(!BrowserPolicy.https(u)||!BrowserWorkspace.matches(q,name,u,folder))continue;
   String group=marks?(folder.isEmpty()?"Bookmark":folder):dateHeading(item.optLong("time"));groups.computeIfAbsent(group,k->new ArrayList<>()).add(item);}
   if(groups.isEmpty()){TextView em=label(q.isEmpty()?(marks?"Belum ada bookmark. Simpan halaman dari menu browser.":"Belum ada riwayat kunjungan."):"Tidak ada hasil yang cocok.",15,muted);em.setGravity(Gravity.CENTER);em.setPadding(dp(18),dp(40),dp(18),dp(20));body.addView(em,-1,-2);}
   for(Map.Entry<String,List<JSONObject>> group:groups.entrySet()){TextView section=label(group.getKey(),14,muted);section.setTypeface(null,Typeface.BOLD);section.setPadding(dp(6),dp(16),0,dp(5));body.addView(section);for(JSONObject item:group.getValue()){String u=item.optString("url");body.addView(savedRow(item.optString("title",BrowserPolicy.host(u)),u,BrowserPolicy.host(u),()->{dialog.dismiss();navigate(active,u);},()->savedActions(key,item,this)),-1,-2);}}
   clear.setEnabled(entries.length()>0);clear.setAlpha(entries.length()>0?1f:.4f);
  }};
  watch(search,q->render.run());render.run();
  clear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Hapus semua "+title.toLowerCase(Locale.ROOT)+"?").setMessage(marks?"Semua bookmark dan folder akan dihapus.":"Riwayat Laju dihapus. Cookie dan sesi website tidak terpengaruh.").setNegativeButton("Batal",null).setPositiveButton("Hapus",(d,i)->{store.edit().remove(key).apply();if(!marks){recentlyClosed.clear();icons.evictAll();}render.run();redrawHome();}).show());
 }
 private void persist(){
  if(tabs.isEmpty()||!prefs.getBoolean("restore24",true))return;
  JSONArray normal=new JSONArray();int index=0;
  for(Tab t:tabs)if(!t.priv){if(t==active)index=normal.length();try{normal.put(new JSONObject().put("url",BrowserWorkspace.stored(false,t.url)).put("title",shownTitle(t)).put("home",t.home).put("desktop",t.desktop).put("backRank",normalTrail.rank(t)));}catch(JSONException ignored){}}
  store.edit().putString("tabs",normal.toString()).putInt("active",index).apply();
 }
 private void restoreTabs(){
  JSONArray saved=prefs.getBoolean("restore24",true)?readArray("tabs"):new JSONArray();
  int size=Math.min(MAX_TABS,saved.length());if(size==0){addTab(false,"",true);return;}
  int index=Math.min(size-1,Math.max(0,store.getInt("active",0)));
  for(int i=0;i<size;i++){Tab t=createTab(false,false);if(t==null)break;JSONObject item=saved.optJSONObject(i);String url=BrowserWorkspace.stored(false,item==null?saved.optString(i):item.optString("url"));if(BrowserPolicy.https(url)){t.url=url;t.home=item!=null&&item.optBoolean("home");t.title=item==null?BrowserPolicy.host(url):BrowserWorkspace.title(false,item.optString("title"),url);t.pendingRestore=true;updateProtection(t);}if(item!=null&&item.optBoolean("desktop")){t.desktop=true;t.session.getSettings().setUserAgentMode(GeckoSessionSettings.USER_AGENT_MODE_DESKTOP);t.session.getSettings().setViewportMode(GeckoSessionSettings.VIEWPORT_MODE_DESKTOP);}}
  for(int rank=0;rank<size;rank++)for(int i=0;i<tabs.size();i++){
   JSONObject item=saved.optJSONObject(i);
   if(i!=index&&item!=null&&item.optInt("backRank",-1)==rank)normalTrail.restore(tabs.get(i));
  }
  select(tabs.get(index),false);root.requestFocus();
 }
 private void leave(String url){
  persist();if(BrowserPolicy.https(url)&&active!=null&&active.priv)new AlertDialog.Builder(this).setMessage("Unduhan dari tab privat akan tersimpan di luar mode privat. Lanjutkan?").setNegativeButton("Batal",null).setPositiveButton("Unduh",(d,i)->goMain(url)).show();else goMain(url);
 }
 private void goMain(String url){startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra("fromBrowser",url));}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 @Override protected void onPause(){super.onPause();paused=true;finishNavigation(false);if(active!=null)setTabActive(active,false);persist();}
 @Override protected void onResume(){super.onResume();paused=false;if(filter!=null){filter.reloadPreferences();for(Tab t:tabs){t.session.getSettings().setAllowJavascript(prefs.getBoolean("js24",true));updateProtection(t);}}sync();}
 @Override protected void onDestroy(){persist();disposed=true;closeFind();if(tabManager!=null)tabManager.dismiss();if(Build.VERSION.SDK_INT>=33&&systemBack!=null)getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(systemBack);finishNavigation(false);filter.detach();ui.removeCallbacksAndMessages(null);cancelFile();if(page!=null&&page.getSession()!=null)page.releaseSession();for(Tab t:tabs)if(t.session.isOpen())t.session.close();tabs.clear();super.onDestroy();}
}
