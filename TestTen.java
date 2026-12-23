package id.munadi.laju;
import java.io.*;
import java.util.*;
import java.net.*;
import java.nio.file.*;
class TestTen {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static String list="#EXTM3U\n#EXTINF:5,\na.ts\n#EXTINF:2,\nb.ts\n#EXT-X-ENDLIST\n";
 static byte[] media(int n){
  byte[] bytes=new byte[188*100];new Random(n).nextBytes(bytes);
  for(int i=0;i<bytes.length;i+=188)bytes[i]=0x47;return bytes;
 }
 static class Mock extends HttpURLConnection {
  Mock(URL url){super(url);}
  public void disconnect(){}
  public void connect(){}
  public boolean usingProxy(){return false;}
  public int getResponseCode(){return 200;}
  public long getContentLengthLong(){return -1;}
  public InputStream getInputStream(){
   return new ByteArrayInputStream(url.getPath().endsWith("m3u8")?list.getBytes():media(url.getPath().endsWith("a.ts")?1:2));
  }
 }
 public static void main(String[] args)throws Exception{
  URL.setURLStreamHandlerFactory(name->name.equals("https")?new URLStreamHandler(){
   protected URLConnection openConnection(URL u){return new Mock(u);}
  }:null);
  URL base=new URL("https://demo.example/films/media.m3u8");
  check(Streams.parse(base,list).parts.get(0).equals("https://demo.example/films/a.ts"));
  check(Streams.parse(base,"#EXTM3U\n#EXT-X-STREAM-INF:RESOLUTION=1280x720\nv.m3u8").options.size()==1);
  for(String input:new String[]{list.replace("#EXT-X-ENDLIST",""),list.replace("a.ts","#EXT-X-KEY:METHOD=AES-128\na.ts"),list.replace("a.ts","http://example.org/a.ts"),list.replace("a.ts","#EXT-X-MAP:URI=init.mp4\na.ts")}){
   try{Streams.parse(base,input);throw new AssertionError();}catch(IOException ok){}
  }
  File f=File.createTempFile("hls","ts");
  Fast.fetch(base.toString(),f,"",new Fast.Watch(){
   public boolean running(){return true;}
   public void mode(int n,int r){}
   public void progress(long n,long t,String tag){}
  },4,0);
  ByteArrayOutputStream expected=new ByteArrayOutputStream();expected.write(media(1));expected.write(media(2));
  check(Arrays.equals(expected.toByteArray(),Files.readAllBytes(f.toPath())));f.delete();
  check(Fast.chunk(1024000,16,512000)<Fast.BLOCK);
  if(args.length>0){
   AdList.domains=AdList.parse(new FileInputStream(args[0]));
   check(AdList.domains.size()>500&&AdList.block("sub."+AdList.domains.iterator().next())&&!AdList.block("example.org"));
   System.out.println("AdAway: "+AdList.domains.size());
  }
  System.out.println("HLS TS, exclusions, variants, adaptive chunk OK");
 }
}
