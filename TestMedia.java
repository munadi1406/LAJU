package id.munadi.laju;
import java.io.*;
import java.net.*;
class TestMedia {
 public static void main(String[] args)throws Exception{
  File root=new File(args[0]);
  URL.setURLStreamHandlerFactory(name->name.equals("https")?new URLStreamHandler(){
   protected URLConnection openConnection(URL u){return new HttpURLConnection(u){
    File f=new File(root,new File(u.getPath()).getName());
    public boolean usingProxy(){return false;}
    public void connect(){}
    public void disconnect(){}
    public int getResponseCode(){return 200;}
    public InputStream getInputStream()throws IOException{return new FileInputStream(f);}
    public long getContentLengthLong(){return f.length();}
   };}
  }:null);
  Fast.fetch("https://example.org/test.m3u8",new File(root,"merged.ts"),"",new Fast.Watch(){
   public boolean running(){return true;}
   public void mode(int n,int r){}
   public void progress(long n,long t,String tag){}
  },4,0);
 }
}
