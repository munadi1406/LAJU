package id.munadi.laju;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
class TestEighteen {
 static int first;
 static class Watch implements Fast.Watch{
  boolean active=true,stop;
  public void mode(int c,int r){}
  public boolean running(){return active;}
  public void progress(long n,long t,String s){if(stop&&n>18800)active=false;}
 }
 public static void main(String[] args)throws Exception{
  Window win=new Window(16);
  win.start=0;
  for(int i=0;i<4;i++)win.sample(1000000,500000000L);
  if(win.target!=6)throw new AssertionError();
  for(int i=0;i<6;i++)win.sample(1000,1000000000L);
  if(win.target!=3)throw new AssertionError();
  URL.setURLStreamHandlerFactory(name->name.equals("https")?new URLStreamHandler(){
   protected URLConnection openConnection(URL u){return new TestTen.Mock(u){
    public InputStream getInputStream(){if(u.getPath().endsWith("a.ts"))first++;return super.getInputStream();}
   };}
  }:null);
  File f=File.createTempFile("laju",".ts");Watch w=new Watch();w.stop=true;
  String link="https://example.org/test.m3u8";
  Fast.fetch(link,f,"",w,4,0);
  if(!Streams.mark(f).isFile()||w.active)throw new AssertionError();
  Fast.fetch(link,f,"",new Watch(),4,0);
  ByteArrayOutputStream all=new ByteArrayOutputStream();all.write(TestTen.media(1));all.write(TestTen.media(2));
  if(first!=1||!Arrays.equals(all.toByteArray(),Files.readAllBytes(f.toPath())))throw new AssertionError();
  Streams.mark(f).delete();f.delete();
  System.out.println("HLS resume and dynamic window OK");
 }
}
