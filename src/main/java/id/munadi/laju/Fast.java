package id.munadi.laju;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

class Fast {
 static final int BLOCK=512*1024;
 interface Watch extends Transfer.Observer {default void waitUntil(long t){} void mode(int count,int retry);}
 static class Stop extends IOException { Stop(String message){super(message);} }
 static class Single extends IOException {}
 static class Gate {
  long next=System.nanoTime();
  int limit;
  Gate(int kb){limit=kb;}
  void take(int size,Transfer.Observer w)throws IOException{
   if(limit==0)return;
   long until;
   synchronized(this){
    next=until=Math.max(System.nanoTime(),next)+size*1000000000L/(limit*1024L);
   }
   while(w.running()&&until>System.nanoTime()){
    try{Thread.sleep(Math.max(1,Math.min(100,1+(until-System.nanoTime())/1000000)));}
    catch(InterruptedException e){throw new InterruptedIOException();}
   }
  }
 }
 interface Route{HttpURLConnection connect(URL url)throws IOException;}
 static final InheritableThreadLocal<Route> route=new InheritableThreadLocal<>();
 static HttpURLConnection open(String s)throws IOException{
  URL u=new URL(s);HttpURLConnection h=route.get()==null?(HttpURLConnection)u.openConnection():route.get().connect(u);
  h.setConnectTimeout(12000);h.setReadTimeout(15000);
  h.setRequestProperty("Accept-Encoding","identity");
  return h;
 }
 static byte[] part(String url,long start,long total,String tag,Watch w,Gate gate,int span)throws IOException{
  int len=(int)Math.min(span,total-start);
  String range=start+"-"+(start+len-1);
  HttpURLConnection h=open(url);
  try{
   h.setRequestProperty("Range","bytes="+range);
   h.setRequestProperty("If-Range",tag);
   int code=h.getResponseCode();
   if(code==403||code==404||code==401||code==429)throw error(h,code);
   if(code!=206||!("bytes "+range+"/"+total).equals(h.getHeaderField("Content-Range"))
     || !tag.equals(h.getHeaderField("ETag")))throw new Single();
   byte[] data=new byte[len];
   try(InputStream in=h.getInputStream()){
    for(int i=0;i<len;){
     if(!w.running()||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
     int k=in.read(data,i,Math.min(16384,len-i));
     if(k<0)throw new EOFException();
     gate.take(k,w);i+=k;
    }
   }
   return data;
  }finally{h.disconnect();}
 }
 static class Limited extends IOException{
  final long delay;
  Limited(long d){super("HTTP 429 • Server membatasi unduhan. Coba lagi nanti");delay=d;}
 }
 static IOException error(HttpURLConnection h,int code){
  if(code!=429)return error(code);
  String raw=h.getHeaderField("Retry-After");long ms=-1;
  if(raw!=null)try{ms=Math.multiplyExact(Long.parseLong(raw.trim()),1000L);}catch(Exception e){ms=h.getHeaderFieldDate("Retry-After",0)-System.currentTimeMillis();}
  return new Limited(ms);
 }
 static IOException error(int code){
  if(code>=500||code==408)return new IOException("HTTP "+code+" • Server bermasalah");
  String msg=code==403?"Akses ditolak. Periksa izin atau tautan kedaluwarsa":code==404?"File tidak ditemukan":code==401?"Perlu login":code==429?"Terlalu banyak permintaan. Coba nanti":code==416?"Bagian file tidak tersedia. Tambahkan ulang":"Periksa tautan";
  return new Stop("HTTP "+code+" • "+msg);
 }
 static int chunk(long remaining,int workers,long written){
  if(written==0)return BLOCK;
  long fair=remaining/Math.max(1,workers);
  return (int)Math.max(65536,Math.min(BLOCK,fair));
 }
 static void parallel(String url,File f,String old,Watch w,int count,Gate gate)throws Exception{
  HttpURLConnection h=open(url);
  long total;String tag;
  try{
   h.setRequestProperty("Range","bytes=0-0");
   int status=h.getResponseCode();
   if(status==429||status==403||status==401||status==404||status>=500)throw error(h,status);
   if(status!=206)throw new Single();
   String r=h.getHeaderField("Content-Range");
   tag=h.getHeaderField("ETag");
   if(tag==null||!tag.startsWith("\"")||r==null||!r.matches("bytes 0-0/[0-9]+")||
      String.valueOf(h.getContentType()).startsWith("text/html"))throw new Single();
   total=Long.parseLong(r.substring(10));
   if(total>=128L*1024*1024||total<2L*BLOCK)throw new Single();
  }finally{h.disconnect();}
  long n=old.equals(tag)?f.length():0;
  if(n>=total)throw new Single();
  int threads=(int)Math.min(count,1+(total-n-1)/BLOCK);
  Window window=new Window(threads);
  ExecutorService pool=Executors.newFixedThreadPool(threads);
  ArrayDeque<Future<byte[]>> queue=new ArrayDeque<>();
  try(FileOutputStream out=new FileOutputStream(f,n>0)){
   w.mode(window.target,0);w.progress(n,total,tag);
   long pos=n;
   while(w.running()&&n<total){
    while(queue.size()<window.target&&pos<total){
     long at=pos;
     int span=chunk(total-pos,window.target,n);
     pos+=span;
     queue.add(pool.submit(()->part(url,at,total,tag,w,gate,span)));
    }
    byte[] data;
    try{data=queue.remove().get();}
    catch(ExecutionException e){throw (Exception)e.getCause();}
    if(!w.running())break;
    out.write(data);n+=data.length;w.progress(n,total,tag);
    if(window.sample(data.length,System.nanoTime()))w.mode(window.target,0);
   }
  }finally{pool.shutdownNow();pool.awaitTermination(18,TimeUnit.SECONDS);}
 }
 static void fetch(String url,File f,String old,Watch w,int count,int kb)throws Exception{
  if(Streams.playlist(url)){Streams.download(url,f,w,kb);return;}
  Gate gate=new Gate(kb);
  String[] current={old};
  Watch proxy=new Watch(){
   public boolean running(){return w.running();}
   public void mode(int n,int r){w.mode(n,r);}
   public void waitUntil(long t){w.waitUntil(t);}
   public void progress(long n,long t,String tag){current[0]=tag;w.progress(n,t,tag);}
  };
  int retry=0;long highWater=f.length();
  while(w.running()){
   try{
    if(count>1){
     try{parallel(url,f,current[0],proxy,count,gate);return;}
     catch(Single e){count=1;}
    }
    if(!w.running())return;
    w.mode(1,0);Transfer.fetch(url,f,current[0],proxy,gate);return;
   }catch(Stop e){throw e;}
   catch(Limited e){
    if(f.length()>highWater){highWater=f.length();retry=0;}
    if(++retry>3||e.delay>900000)throw new Stop(e.delay>900000?"HTTP 429 • Coba setelah "+(1+(e.delay-1)/60000)+" menit":e.getMessage());
    count=1;w.mode(0,retry);
    long delay=e.delay>=0?Math.max(1000,e.delay):(15000L<<(retry-1));
    w.waitUntil(System.currentTimeMillis()+delay);
    try{for(long left=delay;left>0&&w.running();left-=200)Thread.sleep(Math.min(200,left));}finally{w.waitUntil(0);}
   }catch(IOException e){
    if(f.length()>highWater){highWater=f.length();retry=0;}
    count=1;
    if(++retry>3)throw e;
    w.mode(0,retry);
    for(int i=0;i<(10<<retry)&&w.running();i++)Thread.sleep(100);
   }
  }
 }
}
