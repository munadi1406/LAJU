package id.munadi.check;
import android.app.*;
import android.os.*;
import android.util.*;
import android.graphics.*;
import java.io.*;
import java.lang.reflect.*;
public class Suite extends Instrumentation{
 public void onCreate(Bundle b){super.onCreate(b);start();}
 public void onStart(){
  Bundle results=new Bundle();
  try{
   Class<?> cls=Class.forName("id.munadi.laju.MediaTools");
   File root=getTargetContext().getCacheDir();
   File word=new File(root,"layout.docx"),pdf=new File(root,"layout.pdf");
   try(InputStream in=getContext().getAssets().open("layout.docx");FileOutputStream out=new FileOutputStream(word)){
    byte[] buf=new byte[8192];int size;while((size=in.read(buf))!=-1)out.write(buf,0,size);
   }
   Method render=cls.getDeclaredMethod("document",File.class,String.class,File.class,String.class);render.setAccessible(true);
   render.invoke(null,word,"layout.docx",pdf,"pdf");
   try(android.graphics.pdf.PdfRenderer renderer=new android.graphics.pdf.PdfRenderer(ParcelFileDescriptor.open(pdf,ParcelFileDescriptor.MODE_READ_ONLY));android.graphics.pdf.PdfRenderer.Page page=renderer.openPage(0)){
    Bitmap bmp=Bitmap.createBitmap(page.getWidth(),page.getHeight(),Bitmap.Config.ARGB_8888);bmp.eraseColor(Color.WHITE);
    page.render(bmp,null,null,1);int left=9999,top=9999,right=0,red=0;
    int[] pix=new int[bmp.getWidth()*bmp.getHeight()];bmp.getPixels(pix,0,bmp.getWidth(),0,0,bmp.getWidth(),bmp.getHeight());
    for(int k=0;k<pix.length;k++){if(pix[k]==Color.WHITE)continue;int x=k%bmp.getWidth(),y=k/bmp.getWidth();left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x);if(Color.red(pix[k])>220&&Color.green(pix[k])<40)red++;}
    results.putString("layout",renderer.getPageCount()+" pages "+page.getWidth()+"x"+page.getHeight()+" left "+left+" right "+right+" top "+top+" red pixels "+red);
   }
   finish(0,results);if(word.exists())return;
   File sample=new File(root,"test.mp4");
   try(InputStream in=getContext().getAssets().open("sample.mp4");OutputStream out=new FileOutputStream(sample)){
    byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
   }
   File img=new File(root,"image.png");
   try(OutputStream out=new FileOutputStream(img)){Bitmap.createBitmap(160,120,Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG,100,out);}
   for(String fmt:new String[]{"mp3","mp4","wav","webm","jpg","pdf","zip","txt"}){
    try{
     File dst=new File(root,"testOut."+fmt);
     boolean pic=fmt.equals("jpg")||fmt.equals("pdf");
     if(fmt.equals("zip")){
      Method m=cls.getDeclaredMethod("pdf",File.class,File.class,int.class,boolean.class);m.setAccessible(true);m.invoke(null,new File(root,"testOut.pdf"),dst,72,false);
     }else if(fmt.equals("txt")){
      File t=new File(root,"sample.txt");try(FileOutputStream o=new FileOutputStream(t)){o.write("Laju by Axelia".getBytes());}
      Method m=cls.getDeclaredMethod("document",File.class,String.class,File.class,String.class);m.setAccessible(true);m.invoke(null,t,"sample.txt",dst,"pdf");
     }else{
      Method m=cls.getDeclaredMethod(pic?"image":"media",File.class,File.class,String.class,int.class);m.setAccessible(true);m.invoke(null,pic?img:sample,dst,fmt,72);
     }
     if(fmt.matches("mp3|mp4|wav|webm")){android.media.MediaExtractor ex=new android.media.MediaExtractor();try{ex.setDataSource(dst.getPath()); int n=ex.getTrackCount(); if(n==0)throw new IOException("No tracks"); for(int j=0;j<n;j++){ex.selectTrack(j);if(ex.getSampleTime()<0)throw new IOException("Empty");ex.unselectTrack(j);}results.putInt(fmt+"Tracks",n);}finally{ex.release();}}
     results.putString(fmt,"bytes "+dst.length());
    }catch(Throwable e){results.putString(fmt,"ERROR "+e.getCause());Log.e("ConvertTest",fmt,e);}
   }
  }catch(Exception e){results.putString("error",e.toString()+e.getCause());}
  finish(0,results);
 }
}
