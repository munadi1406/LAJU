package id.munadi.check;
import android.app.*;
import android.os.*;
import android.view.*;
import android.content.*;
import android.graphics.*;
import android.webkit.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
public class Suite extends Instrumentation{
 Activity a;Object ui;Bundle results=new Bundle();boolean failed;
 public void onCreate(Bundle b){super.onCreate(b);start();}
 interface Work{void test()throws Exception;}
 Object field(Object ref,String name)throws Exception{Field f=ref.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(ref);}
 Object call(Object ref,String name,Class[] types,Object... args)throws Exception{Method m=ref.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(ref,args);}
 void call(Object ref,String name)throws Exception{call(ref,name,new Class[0]);}
 void step(String label,Work w){
  if(failed)return;
  runOnMainSync(()->{try{w.test();results.putString(label,"OK");}catch(Throwable e){failed=true;results.putString(label,e.toString()+" "+e.getCause());android.util.Log.e("LajuTest",label,e);}});
 }
 int checkCards(View v)throws Exception{
  int n=0;
  if("tab23".equals(v.getTag())){
   if(v.getWidth()<100||v.getHeight()<100||!v.isShown()||!v.getGlobalVisibleRect(new Rect()))throw new Exception("Invisible card "+v.getWidth()+"x"+v.getHeight());
   View preview=((ViewGroup)v).getChildAt(1);
   if(preview.getHeight()<100||!(preview instanceof android.widget.ImageView)||((android.widget.ImageView)preview).getDrawable()==null)throw new Exception("No thumbnail");
   n++;
  }
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)n+=checkCards(g.getChildAt(i));}
  return n;
 }
 void shot(String name,boolean dialog){
  SystemClock.sleep(2500);
  step(name,()->{
   View v=a.getWindow().getDecorView();
   if(dialog){List<View> views=android.view.inspector.WindowInspector.getGlobalWindowViews();if(views.size()<2)throw new Exception("Dialog missing");v=views.get(views.size()-1);}
   Bitmap bmp=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
   bmp.eraseColor(Color.WHITE);v.draw(new Canvas(bmp));
   try(OutputStream o=new FileOutputStream(new File(a.getExternalFilesDir(null),name+".png"))){bmp.compress(Bitmap.CompressFormat.PNG,100,o);}bmp.recycle();if(name.equals("Tabs")&&checkCards(v)!=2)throw new Exception("Missing cards");
  });
 }
 void shotMain(Activity main){Activity old=a;a=main;shot("Downloads",false);a=old;}
 public void onStart(){
  try{
   a=startActivitySync(new Intent(Intent.ACTION_MAIN).setClassName(getTargetContext(),"id.munadi.laju.Main").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   Activity main=a;Object dash=field(main,"dashboard");SystemClock.sleep(2300);shot("Main",false);
   step("settings",()->{Constructor<?> c=Class.forName("id.munadi.laju.Options").getDeclaredConstructor(main.getClass());c.setAccessible(true);call(c.newInstance(main),"show");});
   shot("Settings",true);
   step("settingsClose",()->{List<View> views=android.view.inspector.WindowInspector.getGlobalWindowViews();View v=views.get(views.size()-1);v.dispatchKeyEvent(new KeyEvent(0,4));v.dispatchKeyEvent(new KeyEvent(1,4));});
   Class<?> convert=Class.forName("id.munadi.laju.Convert");
   step("bar",()->{for(String k:new String[]{"pending","pages","complete","status"}){Field f=convert.getDeclaredField(k);f.setAccessible(true);if(k.equals("status"))f.set(null,"Memproses contoh.pdf");else f.setInt(null,k.equals("pending")?1:k.equals("pages")?100:43);}call(dash,"go",new Class[]{int.class},3);});
   shot("Conversion",false);
   step("reset",()->{Field f=convert.getDeclaredField("pending");f.setAccessible(true);f.setInt(null,0);call(dash,"go",new Class[]{int.class},2);});
   ActivityMonitor browserMonitor=addMonitor("id.munadi.laju.Browser",null,false);
   step("enterBrowser",()->call(dash,"go",new Class[]{int.class},1));
   a=waitForMonitorWithTimeout(browserMonitor,45000);if(a==null)throw new Exception("Browser did not launch");
   removeMonitor(browserMonitor);
   ui=field(a,"ui");
   shot("Home",false);
   step("session",()->{call(ui,"persist");});step("open",()->{
    call(ui,"showHome",new Class[]{boolean.class},false);
    ((WebView)field(a,"web")).loadDataWithBaseURL("https://demo.example/","<html><meta name=viewport content='width=device-width'><body style='padding:14px;font:18px sans-serif'><h2>Uji browser</h2><p>Halaman lokal untuk memeriksa navigasi Laju.</p><p class='ad-banner'>IKLAN</p></body></html>","text/html","UTF-8",null);
   });
   for(int wait=0;wait<60&&!"demo.example".equals(field(a,"host"));wait++)SystemClock.sleep(500);
   SystemClock.sleep(14000);
   step("navigate",()->{
    if(!"demo.example".equals(field(a,"host"))){WebView browser=(WebView)field(a,"web");browser.getWebViewClient().onPageStarted(browser,"https://demo.example/",null);results.putString("manual","simulated page start");}
    if(!(Boolean)call(a,"stopNavigation",new Class[]{String.class},"https://other.example/"))throw new Exception("cross-site");
    call(a,"clearNotice");if(!(Boolean)call(a,"stopNavigation",new Class[]{String.class},"https://doubleclick.net/ad"))throw new Exception("ad");
   });
   shot("Page",false);
   Object web=field(a,"web");
   step("leave",()->call(a,"leave"));for(int w=0;w<60&&main.getWindow().getDecorView().getWindowVisibility()!=0;w++)SystemClock.sleep(300);SystemClock.sleep(1500);shotMain(main);
   results.putBoolean("mainFocused",main.hasWindowFocus());
   step("resumeBrowser",()->{if(main.isDestroyed())throw new Exception("main destroyed");call(dash,"go",new Class[]{int.class},1);});for(int w=0;w<60&&a.getWindow().getDecorView().getWindowVisibility()!=0;w++)SystemClock.sleep(300);SystemClock.sleep(1500);shot("AfterReturn",false);
   step("samePage",()->{results.putBoolean("browserWindowFocused",a.hasWindowFocus());if(a.isDestroyed()||web!=field(a,"web")||!"demo.example".equals(field(a,"host"))||!((WebView)web).isShown()||!((WebView)web).getGlobalVisibleRect(new Rect()))throw new Exception("destroyed="+a.isDestroyed()+" sameWeb="+(web==field(a,"web"))+" host="+field(a,"host")+" focus="+a.hasWindowFocus());call(ui,"history");});
   shot("History",true);
   step("historyClose",()->{List<View> views=android.view.inspector.WindowInspector.getGlobalWindowViews();View v=views.get(views.size()-1);v.dispatchKeyEvent(new KeyEvent(0,4));v.dispatchKeyEvent(new KeyEvent(1,4));});SystemClock.sleep(900);
   step("tabs",()->{call(ui,"addTab");if(((List)field(a,"pages")).size()!=2)throw new Exception("new tab");});
   SystemClock.sleep(2000);step("grid",()->call(ui,"tabs"));shot("Tabs",true);
   step("close",()->{List<View> views=android.view.inspector.WindowInspector.getGlobalWindowViews();View v=views.get(views.size()-1);v.dispatchKeyEvent(new KeyEvent(0,4));v.dispatchKeyEvent(new KeyEvent(1,4));});
   SystemClock.sleep(1000);
   step("restore",()->call(ui,"closeTab",new Class[]{int.class},1));
   SystemClock.sleep(3000);
   step("panel",()->{if(!"demo.example".equals(field(a,"host"))){results.putString("restoreSite","missing");return;}call(ui,"panel");});shot("Shield",true);
   step("dismiss",()->{List<View> views=android.view.inspector.WindowInspector.getGlobalWindowViews();View v=views.get(views.size()-1);v.dispatchKeyEvent(new KeyEvent(0,4));v.dispatchKeyEvent(new KeyEvent(1,4));});
   SystemClock.sleep(1200);
   step("reopen",()->{
    call(ui,"persist");call(ui,"closeTab",new Class[]{int.class},0);call(ui,"offerRestore");call(ui,"restore");
    if(!"https://demo.example/".equals(field(a,"approved"))&&!"demo.example".equals(field(a,"host")))throw new Exception("session missing");
   });
   step("menu",()->call(a,"menu"));shot("Menu",true);
  }catch(Throwable e){results.putString("error",e.toString());}
  finish(0,results);
 }
}
