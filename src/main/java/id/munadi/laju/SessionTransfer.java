package id.munadi.laju;
import java.io.*;
import java.util.function.*;
/** A single authenticated Gecko response; never saves request credentials and never re-fetches. */
final class SessionTransfer {
 static long contentLength(String value,String encoding){
  if(encoding!=null&&!encoding.equalsIgnoreCase("identity"))return -1;
  try{long n=Long.parseLong(value);return n>=0?n:-1;}catch(Exception e){return -1;}
 }
 static void copy(InputStream in,OutputStream out,long expected,BooleanSupplier running,LongConsumer progress,Fast.Gate gate)throws IOException{
  long n=0;byte[] b=new byte[65536];
  Transfer.Observer watch=new Transfer.Observer(){public boolean running(){return running.getAsBoolean();}public void progress(long a,long t,String tag){}};
  while(running.getAsBoolean()){
   int k=in.read(b);if(k<0)break;if(k==0)continue;
   gate.take(k,watch);if(!running.getAsBoolean())throw new InterruptedIOException();
   if(expected>=0&&n+k>expected)throw new IOException("Ukuran respons tidak cocok");
   out.write(b,0,k);n+=k;progress.accept(n);
  }
  if(!running.getAsBoolean())throw new InterruptedIOException();
  if(expected>=0&&n!=expected)throw new EOFException("Respons tidak lengkap");
 }
}
