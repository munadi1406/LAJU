package id.munadi.laju;
import java.util.*;
import java.net.*;
import java.io.*;
import java.util.regex.*;

class Streams {
 List<String> parts=new ArrayList<>();
 Map<String,String> options=new LinkedHashMap<>();
 static boolean playlist(String link){
  try{return new URL(link).getPath().toLowerCase(Locale.ROOT).endsWith(".m3u8");}catch(Exception e){return false;}
 }
 static Streams read(String link)throws IOException{
  HttpURLConnection h=Fast.open(link);
  try{
   int code=h.getResponseCode();if(code!=200)throw Fast.error(h,code);
   byte[] b=new byte[1048576];int n=0,k;
   try(InputStream in=h.getInputStream()){
    while(n<b.length&&(k=in.read(b,n,b.length-n))>0)n+=k;
   }
   if(n==b.length)throw new IOException("Daftar video terlalu panjang");
   return parse(h.getURL(),new String(b,0,n,"UTF-8"));
  }finally{h.disconnect();}
 }
 static Streams parse(URL base,String s)throws IOException{
  if(!s.trim().startsWith("#EXTM3U"))throw new IOException("Playlist tidak valid");
  Streams x=new Streams();String label=null;boolean end=false;
  for(String raw:s.split("\n")){
   String line=raw.trim();
   if(line.startsWith("#EXT-X-KEY:")||line.startsWith("#EXT-X-SESSION-KEY:")||line.startsWith("#EXT-X-BYTERANGE")||line.startsWith("#EXT-X-MAP")||line.startsWith("#EXT-X-DISCONTINUITY")||line.startsWith("#EXT-X-MEDIA:")&&line.contains("TYPE=AUDIO"))
    throw new IOException("Perlu HLS TS tanpa enkripsi dengan audio gabungan");
   if(line.equals("#EXT-X-ENDLIST"))end=true;
   if(line.startsWith("#EXT-X-STREAM-INF:")){
    Matcher m=Pattern.compile("RESOLUTION=(\\d+x\\d+)").matcher(line);
    label=m.find()?m.group(1):"Varian "+(x.options.size()+1);
   }
   if(line.isEmpty()||line.startsWith("#"))continue;
   URL url=new URL(base,line);
   if(!Smart.valid(url.toString()))throw new IOException("Segmen harus HTTPS");
   if(label!=null){x.options.put(url.toString(),label+" • "+url.getHost());label=null;}
   else x.parts.add(url.toString());
  }
  if(x.options.isEmpty()&&(!end||x.parts.isEmpty()))throw new IOException("Hanya video selesai, bukan live");
  return x;
 }
 static File mark(File f){return new File(f.getPath()+".progress");}
 static String signature(List<String> parts)throws IOException{
  try{
   java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");
   for(String s:parts)md.update((s+"\n").getBytes("UTF-8"));
   return Arrays.toString(md.digest());
  }catch(Exception e){throw new IOException(e);}
 }
 static void retry(Fast.Watch w,IOException e,int attempt)throws IOException{
  long delay=e instanceof Fast.Limited?((Fast.Limited)e).delay:-1;
  if(attempt>3||delay>900000)throw e;
  delay=delay>=0?Math.max(1000,delay):(e instanceof Fast.Limited?15000L:1000L)<<(attempt-1);
  w.mode(0,attempt);w.waitUntil(System.currentTimeMillis()+delay);
  try{for(long left=delay;left>0&&w.running();left-=200)Thread.sleep(Math.min(left,200));}
  catch(InterruptedException ex){Thread.currentThread().interrupt();throw new InterruptedIOException();}
  finally{w.waitUntil(0);}
 }
 static void download(String url,File f,Fast.Watch w,int limit)throws IOException{
  Streams x=null;
  for(int r=0;w.running();){try{x=read(url);break;}catch(Fast.Stop e){throw e;}catch(IOException e){retry(w,e,++r);}}
  if(x==null)return;
  if(!x.options.isEmpty())throw new IOException("Pilih kualitas melalui Smart Link → Analisis");
  Fast.Gate gate=new Fast.Gate(limit);
  w.mode(1,0);
  String sig=signature(x.parts);int index=0;long total=0;
  try(DataInputStream in=new DataInputStream(new FileInputStream(mark(f)))){
   String old=in.readUTF();int i=in.readInt();long n=in.readLong();
   if(old.equals(sig)&&i>0&&i<=x.parts.size()&&n>0&&n<=f.length()&&n%188==0){index=i;total=n;}
  }catch(IOException ignored){}
  try(RandomAccessFile out=new RandomAccessFile(f,"rw")){
   out.setLength(total);out.seek(total);w.progress(total,-1,"");
   byte[] b=new byte[16384];
   for(;index<x.parts.size();index++){
    String part=x.parts.get(index);
    if(!w.running())return;
    long start=total;int tries=0;
    while(w.running()){
    HttpURLConnection h=null;
    try{
     h=Fast.open(part);int c=h.getResponseCode();if(c!=200)throw Fast.error(h,c);
     try(InputStream in=h.getInputStream()){
      long n=0;int k;
      while(w.running()&&(k=in.read(b))!=-1){
       if(k==0)continue;
       int offset=(int)((188-n%188)%188);
       for(int i=offset;i<k;i+=188)if(b[i]!=0x47)throw new IOException("Segmen bukan MPEG-TS");
       gate.take(k,w);out.write(b,0,k);n+=k;total+=k;w.progress(total,-1,"");
      }
      if(!w.running())return;
      if(n==0||n%188!=0||h.getContentLengthLong()>=0&&n!=h.getContentLengthLong())throw new IOException("Segmen tidak lengkap");
     }
     out.getFD().sync();
     File tmp=new File(f.getPath()+".next");
     try(DataOutputStream checkpoint=new DataOutputStream(new FileOutputStream(tmp))){
      checkpoint.writeUTF(sig);checkpoint.writeInt(index+1);checkpoint.writeLong(total);
     }
     if(!tmp.renameTo(mark(f)))throw new IOException("Gagal menyimpan progres");
     w.mode(1,0);break;
    }catch(Fast.Stop e){throw e;}catch(IOException e){
     out.setLength(start);out.seek(start);total=start;w.progress(total,-1,"");retry(w,e,++tries);
    }finally{if(h!=null)h.disconnect();}
    }
    if(!w.running())return;
   }
   w.progress(total,total,"");
  }
 }
}
