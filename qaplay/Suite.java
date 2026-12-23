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
 public void onStart(){
  ContentResolver cr=getTargetContext().getContentResolver();android.net.Uri uri=null;
  try{
   File dir=getTargetContext().getCacheDir();File src=new File(dir,"qa.pdf"),zip=new File(dir,"qa.zip");
   android.graphics.pdf.PdfDocument doc=new android.graphics.pdf.PdfDocument();try(FileOutputStream os=new FileOutputStream(src)){
    for(int i=1;i<=3;i++){android.graphics.pdf.PdfDocument.Page p=doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(320,480,i).create());p.getCanvas().drawText("Test "+i,20,30,new Paint());doc.finishPage(p);}doc.writeTo(os);doc.close();
   }
   Method m=Class.forName("id.munadi.laju.MediaTools").getDeclaredMethod("pdf",File.class,File.class,int.class,boolean.class);m.setAccessible(true);m.invoke(null,src,zip,78,false);
   try(java.util.zip.ZipFile z=new java.util.zip.ZipFile(zip)){if(z.size()!=3)throw new Exception("PDF");}
   for(String k:new String[]{"pages","complete"}){Field f=Class.forName("id.munadi.laju.Convert").getDeclaredField(k);f.setAccessible(true);results.putInt(k,f.getInt(null));}
   ContentValues vals=new ContentValues();vals.put("_display_name","LajuPlayerTest.mp4");vals.put("mime_type","video/mp4");
   uri=cr.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,vals);
   try(InputStream in=getContext().getAssets().open("sample.mp4");OutputStream out=cr.openOutputStream(uri)){byte[] b=new byte[4096];for(int n;(n=in.read(b))>0;)out.write(b,0,n);}
   a=startActivitySync(new Intent().setClassName(getTargetContext(),"id.munadi.laju.Player").setData(uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   for(int i=0;i<60&&!((Boolean)field(a,"ready"));i++)SystemClock.sleep(500);
   results.putBoolean("prepared",(Boolean)field(a,"ready"));step("controls",()->call(a,"show"));shot("Player",false);
   step("subtitles",()->call(a,"subtitles"));shot("CC",true);
  }catch(Throwable t){results.putString("error",t.toString()+" "+t.getCause());}finally{if(uri!=null)cr.delete(uri,null,null);}
  finish(0,results);
 }
}
