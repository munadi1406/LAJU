package id.munadi.laju;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.os.*;
class RateGraph extends View {
 final float[] values=new float[31];
 final Paint paint=new Paint(1);
 final Path path=new Path();
 long last;
 RateGraph(Context c){super(c);setContentDescription("Kecepatan unduhan selama 30 detik terakhir");}
 void sample(long rate){
  long now=SystemClock.elapsedRealtime();
  if(now-last<950)return;
  int shift=(int)Math.min(31,Math.max(1,(now-last)/1000));
  System.arraycopy(values,shift,values,0,31-shift);
  java.util.Arrays.fill(values,31-shift,31,0);
  values[30]=rate;last=now;invalidate();
 }
 protected void onDraw(Canvas c){
  float h=getHeight()-8,w=getWidth(),max=1024;
  for(float f:values)max=Math.max(f,max);
  paint.setColor(0x334fc8a1);paint.setStrokeWidth(2);
  for(int i=0;i<4;i++)c.drawLine(0,4+i*h/3,w,4+i*h/3,paint);
  path.reset();
  for(int i=0;i<31;i++){
   float x=w*i/30,y=4+h*(1-values[i]/max);
   if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
  }
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);paint.setColor(0xffbaff59);c.drawPath(path,paint);
  path.lineTo(w,h+4);path.lineTo(0,h+4);path.close();
  paint.setStyle(Paint.Style.FILL);paint.setShader(new LinearGradient(0,0,0,h,0x88baff59,0x02baff59,Shader.TileMode.CLAMP));c.drawPath(path,paint);paint.setShader(null);
 }
}
