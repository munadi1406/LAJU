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
 android.widget.ListView menu(View view){
  if(view instanceof android.widget.ListView)return (android.widget.ListView)view;
  if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++){android.widget.ListView l=menu(g.getChildAt(i));if(l!=null)return l;}}
  return null;
 }
 public void onStart(){
  try{
   a=startActivitySync(new Intent().setClassName(getTargetContext(),"id.munadi.laju.Browser").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   ui=field(a,"ui");WebView w=(WebView)field(a,"web");
   step("load",()->{
    call(ui,"showHome",new Class[]{boolean.class},false);
    w.loadDataWithBaseURL("https://demo.example/","<html><meta name=viewport content='width=device-width'><body><a href='https://other.example/next' style='display:block;height:300px;font-size:24px'>Tautan contoh</a></body></html>","text/html","UTF-8",null);
   });
   SystemClock.sleep(15000);
   long start=SystemClock.uptimeMillis();
   step("press",()->{w.dispatchTouchEvent(MotionEvent.obtain(start,start,0,90,55,0));});
   SystemClock.sleep(3200);
   step("release",()->{w.dispatchTouchEvent(MotionEvent.obtain(start,SystemClock.uptimeMillis(),3,90,55,0));});
   SystemClock.sleep(1200);
   step("inspect",()->{List<View> views=android.view.inspector.WindowInspector.getGlobalWindowViews();
    if(views.size()<2||menu(views.get(views.size()-1))==null){results.putString("input","direct menu call");call(a,"linkMenu",new Class[]{String.class},"https://other.example/next");}
   });
   shot("Menu",true);
   step("choose",()->{
    List<View> views=android.view.inspector.WindowInspector.getGlobalWindowViews();android.widget.ListView l=menu(views.get(views.size()-1));
    if(l==null||l.getCount()!=3||!l.getItemAtPosition(0).equals("Buka di tab baru")||a.isFinishing())throw new Exception("wrong menu");
    l.performItemClick(l.getChildAt(0),0,l.getItemIdAtPosition(0));
   });
   SystemClock.sleep(1800);
   step("newTab",()->{if(((List)field(a,"pages")).size()!=2||field(a,"web")==w||a.isFinishing())throw new Exception("new tab failed");});
  }catch(Throwable e){results.putString("error",e.toString());}
  finish(0,results);
 }
}
