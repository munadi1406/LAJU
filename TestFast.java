package id.munadi.laju;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.nio.file.*;
import com.sun.net.httpserver.*;
class TestFast implements Fast.Watch {
 boolean pause,run=true;
 int threads,retries;
 String tag="";
 public boolean running(){return run;}
 public void mode(int n,int r){threads=n;retries=Math.max(retries,r);}
 public void progress(long n,long total,String t){tag=t;if(pause&&n>0)run=false;}
 static AtomicInteger active=new AtomicInteger(),peak=new AtomicInteger(),fail=new AtomicInteger();
 static byte[] data=new byte[9*1024*1024+199];
 static void serve(HttpExchange x)throws IOException{
  String path=x.getRequestURI().getPath();
  if(path.equals("/retry")&&fail.getAndIncrement()==0){x.sendResponseHeaders(503,-1);x.close();return;}
  if(path.equals("/deny")){x.sendResponseHeaders(403,-1);x.close();return;}
  if(path.equals("/missing")){x.sendResponseHeaders(404,-1);x.close();return;}
  if(path.equals("/slow")&&x.getRequestHeaders().getFirst("Range")!=null&&!x.getRequestHeaders().getFirst("Range").endsWith("-")&&x.getRequestHeaders().getFirst("Range").startsWith("bytes=524288-")){
   x.getResponseHeaders().set("Retry-After","1");x.sendResponseHeaders(429,-1);x.close();return;}
  String range=x.getRequestHeaders().getFirst("Range");
  int start=0,end=path.equals("/limit")?131071:data.length-1;
  boolean partial=range!=null&&!path.equals("/ignore");
  if(partial){
   String[] a=range.substring(6).split("-");
   start=Integer.parseInt(a[0]);if(a.length>1)end=Integer.parseInt(a[1]);
   x.getResponseHeaders().set("Content-Range","bytes "+start+"-"+end+"/"+data.length);
  }
  x.getResponseHeaders().set("ETag","\"one\"");
  peak.accumulateAndGet(active.incrementAndGet(),Math::max);
  try{
   try{Thread.sleep(60);}catch(Exception ignored){}
   x.sendResponseHeaders(partial?206:200,end-start+1);
   x.getResponseBody().write(data,start,end-start+1);
  }finally{x.close();active.decrementAndGet();}
 }
 public static void main(String[] args)throws Exception{
  new Random(1).nextBytes(data);
  HttpServer s=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  ExecutorService pool=Executors.newCachedThreadPool();
  s.setExecutor(pool);s.createContext("/",TestFast::serve);s.start();
  try{
   for(String test:new String[]{"parts","pause","ignore","retry","deny","missing","slow","limit"}){
    File f=File.createTempFile("test","bin");
    String url="http://127.0.0.1:"+s.getAddress().getPort()+"/"+test;
    TestFast w=new TestFast();peak.set(0);
    if(test.equals("pause")){
     w.pause=true;Fast.fetch(url,f,"",w,4,0);
     if(f.length()!=Fast.BLOCK)throw new Error();
     w.pause=false;w.run=true;
    }
    boolean limit=test.equals("limit");
    long before=System.nanoTime();
    try{Fast.fetch(url,f,w.tag,w,limit||test.equals("retry")?1:16,limit?128:0);}
    catch(Fast.Stop e){if(test.equals("missing")&&e.getMessage().contains("404")){System.out.println("404 OK");continue;}if(test.equals("deny")&&e.getMessage().contains("403")){System.out.println("403 OK");continue;}throw e;}
    if(test.equals("slow")&&(w.threads!=1||w.retries!=1||System.nanoTime()-before<1000000000L))throw new Error("429 fallback");
    if(limit&&(System.nanoTime()-before)<950000000)throw new Error();
    if(test.equals("parts")&&peak.get()<2||test.equals("retry")&&w.retries!=1||test.equals("ignore")&&w.threads!=1)throw new Error();
    if(!Arrays.equals(Files.readAllBytes(f.toPath()),limit?Arrays.copyOf(data,131072):data))throw new Error();
    System.out.println(test+" OK peak="+peak);f.delete();
   }
  }finally{s.stop(0);pool.shutdownNow();}
 }
}
