package id.munadi.laju;
import java.util.*;
class TestMediaPolicy {
 public static void main(String[] args){
  Set<String> codecs=new HashSet<>(Arrays.asList(MediaPolicy.INPUT_CODECS.split(",")));
  for(String s:new String[]{"h264","hevc","vp8","vp9","av1","libdav1d","aac","mp3","flac","vorbis","opus","pcm_s16le"})if(!codecs.contains(s))throw new AssertionError(s);
  if(codecs.contains("libaom-av1")||codecs.contains("magicyuv")||codecs.contains("all")||codecs.contains("*"))throw new AssertionError("Unsafe decoder allowlist");
  System.out.println("MediaPolicy: decoder allowlist OK");
 }
}
