package id.munadi.check;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.os.*;
import java.io.*;
import java.lang.reflect.*;
public class Suite extends Instrumentation{
 public void onCreate(Bundle in){super.onCreate(in);start();}
 public void onStart(){
  Bundle result=new Bundle();
  Activity a=startActivitySync(new Intent(Intent.ACTION_MAIN).setClassName(getTargetContext(),"id.munadi.laju.Main").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  SystemClock.sleep(2600);
  runOnMainSync(()->{try{
   Class<?> cls=Class.forName("id.munadi.laju.Intro");
   Constructor<?> make=cls.getDeclaredConstructor(a.getClass());make.setAccessible(true);
   Field time=cls.getDeclaredField("elapsed");time.setAccessible(true);
   for(int w:new int[]{720,1080,640}){
    int h=w*2;View v=(View)make.newInstance(a);v.layout(0,0,w,h);
    for(int ms:new int[]{370,700,1100}){
     time.setFloat(v,ms);Bitmap img=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);v.draw(new Canvas(img));
     if(w==720)try(FileOutputStream f=new FileOutputStream(new File(a.getExternalFilesDir(null),"Intro"+ms+".png"))){img.compress(Bitmap.CompressFormat.PNG,100,f);}
     float unit=Math.min(a.getResources().getDisplayMetrics().density,w/360f);
     int bg=img.getPixel(0,0);String info="";
     for(int[] range:new int[][]{{-135,27},{30,83},{86,125}}){
      int l=w,r=-1;
      for(int y=h/2+(int)(range[0]*unit);y<h/2+(int)(range[1]*unit);y++)
       for(int x=0;x<w;x++)if(img.getPixel(x,y)!=bg){l=Math.min(x,l);r=Math.max(x,r);}
      if(r<0&&ms<700)continue;
      float err=Math.abs(l+r+1-w)/2f;info+= (r-l+1)+"px@"+err+" ";
      if(r<0||err>3)result.putString("alignmentError",w+"/"+ms+" "+info);
     }
     result.putString(w+"_"+ms,info);img.recycle();
    }
   }
  }catch(Throwable e){result.putString("error",e.toString()+" "+e.getCause());}});
  finish(0,result);
 }
}
