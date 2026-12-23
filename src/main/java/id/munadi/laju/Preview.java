package id.munadi.laju;
import android.graphics.*;
import android.widget.*;
import android.os.*;
import android.net.Uri;
import java.util.concurrent.*;
final class Preview{
 static final ExecutorService pool=Executors.newSingleThreadExecutor();
 static final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<>(22);
 static void load(Main a,FrameLayout box,String url,String name){
  ImageView iv=new ImageView(a);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);box.addView(iv,-1,-1);
  Bitmap old=cache.get(url);if(old!=null){iv.setImageBitmap(old);return;}
  android.content.ContentResolver cr=a.getContentResolver();java.lang.ref.WeakReference<ImageView> w=new java.lang.ref.WeakReference<>(iv);
  pool.execute(()->{
   try{
    Bitmap bitmap;Uri uri=Uri.parse(url);
    if(name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")){
     try(ParcelFileDescriptor fd=cr.openFileDescriptor(uri,"r");android.graphics.pdf.PdfRenderer pdf=new android.graphics.pdf.PdfRenderer(fd);android.graphics.pdf.PdfRenderer.Page first=pdf.openPage(0)){
      bitmap=Bitmap.createBitmap(180,220,Bitmap.Config.ARGB_8888);bitmap.eraseColor(Color.WHITE);first.render(bitmap,null,null,1);
     }
    }else bitmap=cr.loadThumbnail(uri,new android.util.Size(180,180),null);
    cache.put(url,bitmap);ImageView v=w.get();if(v!=null)v.post(()->v.setImageBitmap(bitmap));
   }catch(Exception ignored){}
  });
 }
}
