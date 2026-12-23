package id.munadi.laju;
import android.view.*;
import android.graphics.*;
import android.animation.*;

final class Intro extends View {
 final Bitmap logo;
 final Paint art=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final Paint name=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
 final Paint credit=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
 final Rect bounds=new Rect();
 final RectF target=new RectF();
 final float dp;
 float elapsed;
 ValueAnimator animation;

 Intro(Main a){
  super(a);dp=getResources().getDisplayMetrics().density;
  setBackgroundColor(a.canvas);setClickable(true);setContentDescription("Laju by Axelia");
  name.setColor(a.body);name.setTypeface(a.strong);
  credit.setColor(a.grey);credit.setTypeface(a.regular);
  Bitmap src=BitmapFactory.decodeResource(getResources(),getResources().getIdentifier("axelia_mark","drawable",a.getPackageName()));
  // The launcher artwork has a large opaque safety margin. Keep the original colour gradient.
  int w=src.getWidth(),h=src.getHeight(),l=w,t=h,r=0,b=0;
  int[] pixels=new int[w*h];src.getPixels(pixels,0,w,0,0,w,h);
  for(int i=0;i<pixels.length;i++){
   int c=pixels[i],x=i%w,y=i/w;
   int contrast=Math.max(0,Math.max(247-Color.red(c),248-Color.green(c)));
   if(contrast<24||Color.alpha(c)==0){pixels[i]=0;continue;}
   l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);
   if(contrast<160)pixels[i]=(c&0xffffff)|(Math.round(contrast*255f/160)<<24);
  }
  logo=r>l&&b>t?Bitmap.createBitmap(pixels,t*w+l,w,r-l+1,b-t+1,Bitmap.Config.ARGB_8888):src;
 }
 static float fade(float f){float v=Math.max(0,Math.min(1,f));return v*v*(3-2*v);}
 void line(Canvas canvas,String s,Paint p,float y,float size,float opacity){
  p.setTextSize(size);p.setAlpha(Math.round(255*opacity));
  p.getTextBounds(s,0,s.length(),bounds);
  canvas.drawText(s,-bounds.exactCenterX(),y-bounds.top,p);
 }
 protected void onDraw(Canvas c){
  super.onDraw(c);
  float unit=Math.min(dp,Math.min(getWidth()/360f,getHeight()/390f));
  float appear=fade(elapsed/680f);
  c.save();c.translate(getWidth()*.5f,getHeight()*.5f);c.scale(unit,unit);
  float half=84*(.83f+.17f*appear);
  float height=half*logo.getHeight()/logo.getWidth();
  target.set(-half,-52-height,half,-52+height);
  art.setAlpha(Math.round(255*appear));c.drawBitmap(logo,null,target,art);
  float title=fade((elapsed-370)/400),sub=fade((elapsed-550)/380);
  line(c,"Laju",name,34+7*(1-title),42,title);
  line(c,"by Axelia",credit,87+5*(1-sub),19,sub);
  c.restore();
 }
 static void show(Main a){
  if(!ValueAnimator.areAnimatorsEnabled()||!a.prefs.getBoolean("intro",true))return;
  Intro layer=new Intro(a);
  a.addContentView(layer,new ViewGroup.LayoutParams(-1,-1));
  layer.postOnAnimation(()->{
   if(!layer.isAttachedToWindow())return;
   ValueAnimator anim=layer.animation=ValueAnimator.ofFloat(0,1800);
   anim.setInterpolator(new android.view.animation.LinearInterpolator());anim.setDuration(1800);
   anim.addUpdateListener(v->{layer.elapsed=(Float)v.getAnimatedValue();layer.setAlpha(1-fade((layer.elapsed-1480)/320));layer.invalidate();});
   anim.addListener(new AnimatorListenerAdapter(){public void onAnimationEnd(Animator v){
    if(layer.getParent() instanceof ViewGroup)((ViewGroup)layer.getParent()).removeView(layer);
   }});
   anim.start();
  });
 }
 protected void onDetachedFromWindow(){
  super.onDetachedFromWindow();
  if(animation!=null){animation.removeAllListeners();animation.cancel();}
 }
}
