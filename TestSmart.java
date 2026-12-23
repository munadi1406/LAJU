package id.munadi.laju;
import java.net.*;
import java.io.*;
class TestSmart {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static class Mock extends HttpURLConnection{
  Mock(URL url){super(url);}
  public void disconnect(){}
  public boolean usingProxy(){return false;}
  public void connect(){}
  public int getResponseCode(){return url.getPath().equals("/short")?302:url.getPath().equals("/video")?200:206;}
  public String getContentType(){return getResponseCode()==200?"text/html":"application/pdf";}
  public String getHeaderField(String k){
   switch(k){
    case "Location":return "/report";
    case "Content-Disposition":return "attachment; filename*=UTF-8''File%20uji.pdf";
    case "Content-Range":return "bytes 0-0/6543210";
    case "ETag":return "\"123\"";
   }
   return null;
  }
  public InputStream getInputStream(){return new ByteArrayInputStream(("<video><source src='/a.mp4' label='720p'><source src='b.mp4' height='1080'></video>").getBytes());}
 }
 public static void main(String[] args)throws Exception{
  check(Shield.navigation("video.example","random.example",true)==1);
  check(Shield.navigation("video.example","ads.doubleclick.net",true)==2);
  check(Shield.navigation("video.example","video.example",true)==0);
  check(Shield.navigation("video.example","video.example.bad.org",true)==1);
  check(Shield.navigation("video.example","random.example",false)==0);
  check(Shield.block("ADS.Doubleclick.net.",false,true));
  check(!Shield.block("notdoubleclick.net",false,true));
  check(!Shield.block("ads.doubleclick.net",true,true));
  check(!Shield.block("ads.doubleclick.net",false,false));
  check(!Shield.block("doubleclick.net.example.org",false,true));
  check(!Smart.valid("http://test.com/")&&!Smart.valid("https://user@test.com/"));
  URL.setURLStreamHandlerFactory(proto->proto.equals("https")?new URLStreamHandler(){
   protected URLConnection openConnection(URL url){return new Mock(url);}
  }:null);
  Smart f=Smart.inspect("https://example.org/short");
  check(f.url.endsWith("/report")&&f.size==6543210&&f.multi&&f.name.equals("File uji.pdf"));
  Smart v=Smart.inspect("https://example.org/video");
  check(v.choices.size()==2&&v.choices.get("https://example.org/b.mp4").startsWith("1080p"));
  System.out.println("Shield, redirect, file metadata, video choices OK");
 }
}
