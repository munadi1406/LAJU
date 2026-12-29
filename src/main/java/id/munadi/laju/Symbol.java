package id.munadi.laju;
import android.graphics.*;
import android.view.*;
import android.content.*;
class Symbol extends View {
 final int id;
 final Paint p=new Paint(3);
 Symbol(Context a,int i,int color){super(a);id=i;p.setColor(color);p.setStrokeWidth(1.9f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);}
 void lines(Canvas c,float... v){Path path=new Path();path.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)path.lineTo(v[i],v[i+1]);c.drawPath(path,p);}
 void rect(Canvas c,int x,int y,int w,int h){c.drawRoundRect(x,y,w,h,2,2,p);}
 protected void onDraw(Canvas c){
  c.scale(getWidth()/24f,getHeight()/24f);
  switch(id){
   case 0:lines(c,3,10,12,3,21,10,21,21,15,21,15,15,9,15,9,21,3,21,3,10);break;
   case 1:c.drawCircle(12,12,9,p);c.drawOval(8,3,16,21,p);lines(c,3,12,21,12);break;
   case 2:lines(c,12,3,12,16);lines(c,6,10,12,16,18,10);lines(c,3,17,3,21,21,21,21,17);break;
   case 3:lines(c,3,10,3,7,20,7,16,3);lines(c,21,14,21,17,4,17,8,21);break;
   case 4:lines(c,2,5,10,5,13,8,22,8,22,20,2,20,2,5);break;
   case 5:rect(c,5,10,19,21);c.drawArc(8,3,16,16,180,180,false,p);lines(c,12,14,12,16);break;
   case 6:lines(c,4,4,10,10,10,5);lines(c,10,10,5,10);lines(c,20,20,14,14,14,19);lines(c,14,14,19,14);break;
   case 7:rect(c,3,4,21,20);p.setStyle(Paint.Style.FILL);lines(c,10,8,16,12,10,16,10,8);break;
   case 8:lines(c,9,17,9,6,20,3,20,14);c.drawOval(3,15,9,20,p);c.drawOval(14,12,20,17,p);break;
   case 9:rect(c,3,3,21,21);lines(c,4,18,11,11,15,15,18,12,21,15);c.drawCircle(16,7,1.4f,p);break;
   case 10:rect(c,5,2,19,22);lines(c,9,8,15,8);lines(c,9,12,15,12);lines(c,9,16,12,16);break;
   case 11:lines(c,3,8,12,3,21,8,12,13,3,8);lines(c,3,13,12,18,21,13);lines(c,3,17,12,22,21,17);break;
   case 12:p.setStyle(Paint.Style.FILL);for(int y=3;y<=12;y+=9)lines(c,2,y,12,y+6,22,y,22,y+5,12,y+11,2,y+5,2,y);break;
   case 13:lines(c,9,12,6,12,2,16,2,19,5,22,8,22,12,18,12,15);lines(c,15,12,18,12,22,8,22,5,19,2,16,2,12,6,12,9);lines(c,8,16,16,8);break;
   case 14:lines(c,3,12,21,12);lines(c,12,3,12,21);break;
   case 16:c.drawCircle(10,10,7,p);lines(c,15,15,21,21);break;
   case 17:for(int y=5;y<20;y+=7)c.drawCircle(12,y,1,p);break;
   case 18:case 19:if(id==19)c.rotate(180,12,12);lines(c,20,12,4,12);lines(c,11,5,4,12,11,19);break;
   case 20:c.drawArc(4,4,20,20,-40,305,false,p);lines(c,20,3,20,9,14,9);break;
   case 21:lines(c,12,2,21,6,20,15,17,19,12,22,7,19,4,15,3,6,12,2);lines(c,8,12,11,15,16,9);break;
   case 22:lines(c,5,5,19,19);lines(c,5,19,19,5);break;
   case 23:lines(c,2,11,22,11);lines(c,5,11,8,4,12,5,16,4,19,11);c.drawCircle(7,17,3,p);c.drawCircle(17,17,3,p);lines(c,10,17,14,17);break;
   case 24:c.drawArc(3,3,21,21,185,321,false,p);lines(c,2,4,3,11,9,10);lines(c,12,7,12,12,16,14);break;
   case 25:rect(c,9,2,15,14);c.drawArc(5,4,19,18,0,180,false,p);lines(c,12,18,12,22);break;
   case 26:lines(c,5,3,19,3,19,21,12,16,5,21,5,3);break;
   case 27:c.drawCircle(5,12,2.5f,p);c.drawCircle(18,5,2.5f,p);c.drawCircle(18,19,2.5f,p);lines(c,7,11,16,6);lines(c,7,13,16,18);break;
   case 28:rect(c,2,4,22,17);lines(c,12,17,12,21);lines(c,7,21,17,21);break;
   case 29:rect(c,8,8,21,21);lines(c,5,16,3,16,3,3,16,3,16,5);break;
   case 30:lines(c,12,2,21,6,20,15,17,19,12,22,7,19,4,15,3,6,12,2);lines(c,4,3,20,21);break;
   default:c.drawCircle(12,12,4,p);c.drawCircle(12,12,8,p);for(int i=0;i<8;i++){lines(c,12,2,12,4);c.rotate(45,12,12);}
  }
 }
}
