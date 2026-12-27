package id.munadi.laju;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import com.sun.net.httpserver.*;
import javax.crypto.Cipher;
class TestAuditRepair implements Fast.Watch{
 long total;int retry;public boolean running(){return true;}
 public void progress(long n,long t,String tag){total=t;}
 public void mode(int count,int r){retry=Math.max(retry,r);}
 static void ok(boolean condition){if(!condition)throw new AssertionError();}
 static void send(HttpExchange x,int c,byte[] b)throws IOException{
  try{x.sendResponseHeaders(c,b==null?-1:b.length);if(b!=null)x.getResponseBody().write(b);}finally{x.close();}
 }
 static void vault()throws Exception{
  byte[] data=new byte[200003],key=new byte[32],iv=new byte[12];new java.security.SecureRandom().nextBytes(data);new java.security.SecureRandom().nextBytes(key);
  VaultFormat.Wrap wrap=(b,v)->VaultFormat.crypt(Cipher.ENCRYPT_MODE,key,v,b,new byte[0]),unwrap=(b,v)->VaultFormat.crypt(Cipher.DECRYPT_MODE,key,v,b,new byte[0]);
  ByteArrayOutputStream out=new ByteArrayOutputStream();VaultFormat.encrypt(new ByteArrayInputStream(data),out,wrap,iv);
  byte[] encoded=out.toByteArray();ByteArrayOutputStream plain=new ByteArrayOutputStream();
  VaultFormat.decrypt(new ByteArrayInputStream(encoded),plain,unwrap);ok(Arrays.equals(data,plain.toByteArray()));
  byte[] corrupt=encoded.clone();corrupt[100]^=1;
  for(byte[] bad:new byte[][]{corrupt,Arrays.copyOf(encoded,encoded.length-1),Arrays.copyOf(encoded,encoded.length+1)}){
   boolean rejected=false;try{VaultFormat.decrypt(new ByteArrayInputStream(bad),new ByteArrayOutputStream(),unwrap);}catch(Exception e){rejected=true;}ok(rejected);
  }
  System.out.println("Vault: round-trip, tampering, truncation, trailing bytes OK");
 }
 public static void main(String[] args)throws Exception{
  byte[] session={1,2,3};ByteArrayOutputStream target=new ByteArrayOutputStream();
  SessionTransfer.copy(new ByteArrayInputStream(session),target,3,()->true,n->{},new Fast.Gate(0));
  ok(Arrays.equals(session,target.toByteArray()));boolean incomplete=false;
  try{SessionTransfer.copy(new ByteArrayInputStream(session),new ByteArrayOutputStream(),4,()->true,n->{},new Fast.Gate(0));}catch(EOFException e){incomplete=true;}ok(incomplete);
  ok(SessionTransfer.contentLength("12","gzip")==-1&&SessionTransfer.contentLength("12","identity")==12);
  vault();ok(SafeNames.limit("a".repeat(80)+".pdf",65).endsWith(".pdf"));ok(SafeNames.limit("a".repeat(80)+".pdf",65).length()==65);
  byte[] ts=new byte[188*3];for(int i=0;i<ts.length;i+=188)ts[i]=0x47;
  AtomicInteger a=new AtomicInteger(),b=new AtomicInteger();
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/list.m3u8",x->send(x,200,("#EXTM3U\n#EXTINF:1,\nhttps://example.org/a.ts\n#EXTINF:1,\nhttps://example.org/b.ts\n#EXT-X-ENDLIST\n").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  server.createContext("/a.ts",x->{if(a.getAndIncrement()==0)send(x,503,null);else send(x,200,ts);});
  server.createContext("/b.ts",x->{if(b.getAndIncrement()==0){x.getResponseHeaders().set("Retry-After","1");send(x,429,null);}else send(x,200,ts);});
  server.createContext("/complete",x->{x.getResponseHeaders().set("ETag","\"same\"");x.getResponseHeaders().set("Content-Range","bytes */"+ts.length);send(x,416,null);});
  server.start();
  File folder=Files.createTempDirectory("laju-audit").toFile(),stream=new File(folder,"stream"),done=new File(folder,"done");
  Fast.route.set(url->(HttpURLConnection)new URL("http://127.0.0.1:"+server.getAddress().getPort()+url.getPath()).openConnection());
  try{
   TestAuditRepair w=new TestAuditRepair();Streams.download("https://example.org/list.m3u8",stream,w,0);
   ok(stream.length()==ts.length*2&&a.get()==2&&b.get()==2&&w.retry==1);
   byte[] expected=new byte[ts.length*2];System.arraycopy(ts,0,expected,0,ts.length);System.arraycopy(ts,0,expected,ts.length,ts.length);
   ok(Arrays.equals(expected,Files.readAllBytes(stream.toPath())));
   Files.write(done.toPath(),ts);Transfer.fetch("https://example.org/complete",done,"\"same\"",w);ok(w.total==ts.length);
   boolean rejected=false;try{Transfer.fetch("https://example.org/complete",done,"\"different\"",w);}catch(Fast.Stop e){rejected=true;}ok(rejected);
   System.out.println("HLS 503/429 retry and HTTP 416 validator OK");
  }finally{Fast.route.remove();server.stop(0);for(File f:folder.listFiles())f.delete();folder.delete();}
 }
}
