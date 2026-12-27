package id.munadi.laju;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import android.graphics.*;
import android.graphics.pdf.*;
import android.os.*;
import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import com.arthenica.ffmpegkit.*;
class MediaTools {
 static class Doc extends PdfDocument implements AutoCloseable {}
 static String[] command(File src,File dst,String format,int q){
  ArrayList<String> a=new ArrayList<>(Arrays.asList("-hide_banner","-loglevel","error","-nostdin","-y","-protocol_whitelist","file","-format_whitelist","mov,mp4,m4a,3gp,3g2,mj2,matroska,webm,mpegts,avi,mp3,flac,aac,wav,ogg,amr,mpeg,flv","-codec_whitelist",MediaPolicy.INPUT_CODECS,"-threads","2","-i",src.getPath(),"-map_metadata","-1","-sn","-dn"));
  String bitrate=q<50?"96k":q<85?"160k":"256k";
  if(Arrays.asList("mp3","wav","flac","m4a","aac","ogg").contains(format)){
   Collections.addAll(a,"-map","0:a:0","-vn","-ac","2","-ar","44100","-c:a",format.equals("mp3")?"libmp3lame":format.equals("wav")?"pcm_s16le":format.equals("flac")?"flac":format.equals("ogg")?"libvorbis":"aac");
   if(!format.equals("flac")&&!format.equals("wav"))Collections.addAll(a,"-b:a",bitrate);
  }else{
   boolean web=format.equals("webm");
   int width=q<50?854:q<85?1280:1920;
   Collections.addAll(a,"-map","0:v:0","-map","0:a:0?","-vf","scale=w='min("+width+",iw)':h='min("+width+",ih)':force_original_aspect_ratio=decrease:force_divisible_by=2,setsar=1","-pix_fmt","yuv420p","-threads","2","-c:v",web?"libvpx":"libopenh264","-b:v",q<50?"800k":q<85?"2000k":"4500k","-c:a",web?"libvorbis":"aac","-b:a","128k");
  }
  a.add(dst.getPath());return a.toArray(new String[0]);
 }
 static void media(File src,File dst,String fmt,int q)throws Exception{
  FFmpegSession s=FFmpegKit.executeWithArguments(command(src,dst,fmt,q));
  if(!ReturnCode.isSuccess(s.getReturnCode()))throw new IOException("Format atau trek media tidak didukung");
 }
 static Bitmap read(File src)throws Exception{
  ImageDecoder.Source source=ImageDecoder.createSource(src);
  return ImageDecoder.decodeBitmap(source,(d,info,s)->{
   d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
   int max=Math.max(info.getSize().getWidth(),info.getSize().getHeight());
   if(max>3500)d.setTargetSampleSize((max+3499)/3500);
  });
 }
 static void bitmap(Bitmap b,OutputStream out,String fmt,int q)throws Exception{
  Bitmap.CompressFormat type=fmt.equals("png")?Bitmap.CompressFormat.PNG:fmt.equals("webp")?Bitmap.CompressFormat.WEBP:Bitmap.CompressFormat.JPEG;
  if(!b.compress(type,q,out))throw new IOException("Gagal mengubah gambar");
 }
 static void page(PdfDocument doc,Bitmap b){
  PdfDocument.Page page=doc.startPage(new PdfDocument.PageInfo.Builder(b.getWidth(),b.getHeight(),doc.getPages().size()+1).create());
  page.getCanvas().drawBitmap(b,0,0,null);doc.finishPage(page);
 }
 static void image(File file,File result,String fmt,int q)throws Exception{
  Bitmap b=read(file);
  try(OutputStream out=new FileOutputStream(result)){
   if(fmt.equals("pdf")){try(Doc d=new Doc()){page(d,b);d.writeTo(out);}}
   else bitmap(b,out,fmt,q);
  }finally{b.recycle();}
 }
 static void pdf(File file,File result,int q,boolean compress)throws Exception{
  try(PdfRenderer input=new PdfRenderer(ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY));
      Doc doc=new Doc();OutputStream os=new FileOutputStream(result);
      ZipOutputStream zip=compress?null:new ZipOutputStream(os)){
   if(input.getPageCount()>(compress?35:300))throw new IOException("Terlalu banyak halaman");
   Convert.pages=input.getPageCount();for(int i=0;i<input.getPageCount();i++){
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    try(PdfRenderer.Page p=input.openPage(i)){
     float scale=(compress?(q<50?720:1050):1700f)/Math.max(p.getWidth(),p.getHeight());
     Bitmap b=Bitmap.createBitmap(Math.max(1,(int)(scale*p.getWidth())),Math.max(1,(int)(scale*p.getHeight())),Bitmap.Config.ARGB_8888);
     b.eraseColor(Color.WHITE);p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
     if(compress){
      ByteArrayOutputStream tmp=new ByteArrayOutputStream();bitmap(b,tmp,"jpg",q);
      byte[] buf=tmp.toByteArray();Bitmap small=BitmapFactory.decodeByteArray(buf,0,buf.length);page(doc,small);small.recycle();
     }else{
      zip.putNextEntry(new ZipEntry(String.format(Locale.ROOT,"halaman-%03d.jpg",i+1)));bitmap(b,zip,"jpg",q);zip.closeEntry();
     }
     b.recycle();Convert.complete=i+1;
    }
   }
   if(compress)doc.writeTo(os);
  }
 }
 static void copy(InputStream in,OutputStream out,long limit)throws IOException{
  byte[] buf=new byte[65536];int n;
  while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();limit-=n;if(limit<0)throw new IOException("Batas ukuran terlampaui");out.write(buf,0,n);}
 }
 static String text(File src,String name)throws Exception{
  if(name.toLowerCase(Locale.ROOT).matches(".*\\.(txt|csv|md)$")){
   ByteArrayOutputStream b=new ByteArrayOutputStream();try(InputStream in=new FileInputStream(src)){copy(in,b,1500000);}return b.toString("UTF-8");
  }
  StringBuilder s=new StringBuilder();
  try(ZipFile z=new ZipFile(src)){
   List<? extends ZipEntry> entries=Collections.list(z.entries());long remaining=16000000;
   ArrayList<String> shared=new ArrayList<>();
   for(int pass=0;pass<2;pass++)for(ZipEntry e:entries){
    String path=e.getName();boolean table=path.equals("xl/sharedStrings.xml");
    if(table!=(pass==0)||!table&&!path.matches("word/document.xml|ppt/slides/slide[0-9]+.xml|xl/worksheets/sheet[0-9]+.xml"))continue;
    if(e.getSize()<0||(remaining-=e.getSize())<0)throw new IOException("Dokumen terlalu besar");
    try(InputStream in=z.getInputStream(e)){
     XmlPullParser p=Xml.newPullParser();p.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);p.setInput(in,null);
     boolean ref=false;StringBuilder item=new StringBuilder();
     for(int event=p.next();event!=XmlPullParser.END_DOCUMENT;event=p.next()){
      String tag=p.getName();
      if(event==XmlPullParser.START_TAG){
       if("c".equals(tag))ref="s".equals(p.getAttributeValue(null,"t"));
       if("t".equals(tag)||"v".equals(tag)){
        String value=p.nextText();
        if(ref&&"v".equals(tag))value=shared.get(Integer.parseInt(value));
        if(table)item.append(value);else s.append(value);
       }
      }else if(event==XmlPullParser.END_TAG){
       if("si".equals(tag)){shared.add(item.toString());item.setLength(0);}
       if("c".equals(tag))s.append("  ");
       if("p".equals(tag)||"row".equals(tag))s.append('\n');
      }
      if(s.length()>1000000)throw new IOException("Teks terlalu panjang");
     }
     s.append('\n');
    }
   }
  }
  if(s.toString().trim().isEmpty())throw new IOException("Tidak ditemukan teks Office");
  return s.toString();
 }
 static void document(File src,String name,File dst,String fmt)throws Exception{
  if(fmt.equals("pdf")&&name.toLowerCase(Locale.ROOT).endsWith(".docx")){WordPdf.write(src,dst);return;}
  String value=text(src,name);
  try(OutputStream out=new FileOutputStream(dst)){
   if(fmt.equals("txt")){out.write(value.getBytes("UTF-8"));return;}
   try(Doc pdf=new Doc()){
    Paint font=new Paint(Paint.ANTI_ALIAS_FLAG);font.setTextSize(12);
    int pos=0;
    while(pos<value.length()){
     if(pdf.getPages().size()>=300)throw new IOException("Melebihi 300 halaman");
     PdfDocument.Page p=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,pdf.getPages().size()+1).create());
     for(int y=50;y<810&&pos<value.length();y+=17){
      int end=Math.min(value.length(),pos+Math.max(1,font.breakText(value,pos,Math.min(value.length(),pos+200),true,515,null)));
      int nl=value.substring(pos,end).indexOf('\n');
      if(nl>=0)end=pos+nl;
      p.getCanvas().drawText(value,pos,end,40,y,font);pos=end+(nl>=0?1:0);
     }
     pdf.finishPage(p);
    }
    if(pos==0)throw new IOException("Teks kosong");pdf.writeTo(out);
   }
  }
 }
}
