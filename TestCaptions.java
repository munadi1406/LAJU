package id.munadi.laju;
import java.io.*;
import java.util.*;
class TestCaptions{
 public static void main(String[] args)throws Exception{
  for(String input:new String[]{"1\n00:00:01,250 --> 00:00:03,100\n<i>Halo</i>","WEBVTT\n\n00:01.250 --> 00:03.100 align:start\nHalo","Dialogue: 0,0:00:01.25,0:00:03.10,Default,,0,0,0,,{\\b1}Halo","Dialogue: Marked=0,0:00:01.25,0:00:03.10,Default,,0,0,0,,Halo"}){
   List<Captions.Cue> cues=Captions.read(new ByteArrayInputStream(input.getBytes("UTF-8")));
   if(!Captions.at(cues,1249).isEmpty()||!Captions.at(cues,1250).equals("Halo")||!Captions.at(cues,3100).isEmpty())throw new Error();
  }
  System.out.println("SRT VTT ASS SSA OK");
 }
}
