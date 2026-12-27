package id.munadi.laju;
import java.io.*;
import java.net.*;

class Transfer {
 interface Observer {
  boolean running();
  void progress(long size,long total,String tag);
 }
 static void fetch(String url,File file,String tag,Observer o)throws IOException {
  fetch(url,file,tag,o,new Fast.Gate(0));
 }
 static void fetch(String url,File file,String tag,Observer o,Fast.Gate gate)throws IOException {
  HttpURLConnection h=Fast.open(url);
  try {
   h.setConnectTimeout(15000);
   h.setReadTimeout(15000);
   h.setRequestProperty("Accept-Encoding","identity");
   long n=file.length();
   if(n>0 && !tag.isEmpty()){
    h.setRequestProperty("Range","bytes="+n+"-");
    h.setRequestProperty("If-Range",tag);
   }
   int code=h.getResponseCode();
   long total=h.getContentLengthLong();
   String validator=h.getHeaderField("ETag");
   if(validator==null || validator.startsWith("W/")) validator=h.getHeaderField("Last-Modified");
   if(validator==null) validator="";
   if(code==206){
    String r=h.getHeaderField("Content-Range");
    if(r==null || !r.startsWith("bytes "+n+"-") || tag.isEmpty() || !tag.equals(validator))
     throw new Fast.Stop("Data berubah. Hapus dan tambah ulang.");
    total=Long.parseLong(r.substring(r.lastIndexOf('/')+1));
   }else if(code==416&&n>0&&!tag.isEmpty()&&tag.equals(validator)&&("bytes */"+n).equals(h.getHeaderField("Content-Range"))){
    o.progress(n,n,validator);return;
   }else if(code==200) n=0;
   else throw Fast.error(h,code);
   if("text/html".equalsIgnoreCase(String.valueOf(h.getContentType()).split(";")[0]))
    throw new Fast.Stop("Gunakan tautan file langsung");
   if(!o.running())return;
   try(InputStream in=h.getInputStream(); OutputStream out=new FileOutputStream(file,n>0)){
    o.progress(n,total,validator);
    byte[] b=new byte[16384];
    int k;
    while(o.running() && (k=in.read(b))!=-1){
     gate.take(k,o);
     out.write(b,0,k);
     n+=k;
     o.progress(n,total,validator);
    }
    if(o.running() && total>=0 && total!=n)throw new IOException("File belum lengkap");
   }
  }finally{h.disconnect();}
 }
}
