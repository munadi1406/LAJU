package id.munadi.laju;
class Window {
 final int max;int target,received;
 long start=System.nanoTime(),bytes,previous;
 Window(int count){max=count;target=Math.min(4,count);}
 boolean sample(int n,long now){
  bytes+=n;received++;
  if(now-start<400000000L||received<target)return false;
  long rate=(long)(bytes*1e9/(now-start));
  int old=target;
  if(previous>0&&rate<previous*.7)target=Math.max(1,target/2);
  else if(previous==0||rate>previous*1.05)target=Math.min(max,target+2);
  previous=rate;start=now;bytes=received=0;return target!=old;
 }
}
