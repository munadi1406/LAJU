package id.munadi.laju;
import java.io.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
/** Authenticated framed vault format; a per-file data key is wrapped by Android Keystore. */
final class VaultFormat {
 static final int MAGIC=0x4c4a5631, CHUNK=65536;
 static final SecureRandom RANDOM=new SecureRandom();
 interface Wrap {byte[] apply(byte[] input,byte[] iv)throws Exception;}
 static byte[] crypt(int mode,byte[] key,byte[] nonce,byte[] plain,byte[] aad)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,nonce));c.updateAAD(aad);return c.doFinal(plain);
 }
 static byte[] nonce(byte[] base,int index){
  byte[] b=Arrays.copyOf(base,12);for(int i=0;i<4;i++)b[8+i]=(byte)(index>>>(24-i*8));return b;
 }
 static byte[] aad(int count,int length){return java.nio.ByteBuffer.allocate(8).putInt(count).putInt(length).array();}
 static int readChunk(InputStream in,byte[] b)throws IOException{
  int total=0;while(total<b.length){int n=in.read(b,total,b.length-total);if(n<0)break;if(n==0)continue;total+=n;}return total;
 }
 static void encrypt(InputStream raw,OutputStream dest,Wrap wrap,byte[] wrapIv)throws Exception{
  byte[] key=new byte[32],base=new byte[8];RANDOM.nextBytes(key);RANDOM.nextBytes(base);
  try{
   byte[] wrapped=wrap.apply(key,wrapIv);
   if(wrapIv.length!=12||wrapped.length!=48)throw new IOException("Invalid key record");
   DataOutputStream out=new DataOutputStream(dest);
   out.writeInt(MAGIC);out.write(wrapIv);out.write(wrapped);out.write(base);
   byte[] b=new byte[CHUNK];int count=0,n;
   while((n=readChunk(raw,b))!=0){
    if(count==Integer.MAX_VALUE)throw new IOException("File too large");
    out.writeInt(n);out.write(crypt(Cipher.ENCRYPT_MODE,key,nonce(base,count),Arrays.copyOf(b,n),aad(count,n)));count++;
   }
   out.writeInt(0);out.write(crypt(Cipher.ENCRYPT_MODE,key,nonce(base,count),new byte[0],aad(count,0)));out.flush();
  }finally{Arrays.fill(key,(byte)0);}
 }
 static void decrypt(InputStream raw,OutputStream dest,Wrap unwrap)throws Exception{
  DataInputStream in=new DataInputStream(raw);
  if(in.readInt()!=MAGIC)throw new IOException("Invalid vault");
  byte[] iv=new byte[12],wrapped=new byte[48],base=new byte[8];in.readFully(iv);in.readFully(wrapped);in.readFully(base);
  byte[] key=unwrap.apply(wrapped,iv);
  try{
   if(key.length!=32)throw new IOException("Invalid key");
   for(int count=0;;count++){
    int length=in.readInt();if(length<0||length>CHUNK)throw new IOException("Invalid vault frame");
    byte[] data=new byte[length+16];in.readFully(data);
    byte[] plain=crypt(Cipher.DECRYPT_MODE,key,nonce(base,count),data,aad(count,length));
    if(length==0){if(in.read()!=-1)throw new IOException("Extra data");break;}
    dest.write(plain);Arrays.fill(plain,(byte)0);
    if(count==Integer.MAX_VALUE)throw new IOException("Invalid vault size");
   }
  }finally{Arrays.fill(key,(byte)0);}
 }
}
