package id.munadi.laju;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.media.*;
import android.net.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import java.io.*;
import java.util.*;
public class Player extends Activity{
 VideoView video;MediaPlayer mp;FrameLayout root;LinearLayout controls,top,bottom;
 TextView play,clock,caption,tip;SeekBar seek;ProgressBar wait;
 SharedPreferences prefs,positions;String source,url,key;
 Handler h=new Handler(Looper.getMainLooper());boolean ready,drag,locked,holding,playing=true,wasPlaying,privatePlayback;
 int saved,speed,fit,offset,subSize=1;float zoom=1;
 final float[] rates={.25f,.5f,.75f,1,1.25f,1.5f,1.75f,2,2.5f,3};
 List<Captions.Cue> cues=Collections.emptyList();boolean external;
 final LinkedHashMap<String,String> variants=new LinkedHashMap<>();
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(String name,int size){TextView v=new TextView(this);v.setTextColor(-1);v.setTextSize(size);v.setText(name);v.setGravity(17);v.setMinHeight(dp(44));v.setPadding(dp(6),0,dp(6),0);return v;}
 TextView btn(LinearLayout parent,String name,Runnable task){TextView v=label(name,15);v.setMinWidth(dp(44));v.setOnClickListener(x->{show();task.run();});parent.addView(v);return v;}
 LinearLayout bar(int gravity){LinearLayout l=new LinearLayout(this);l.setGravity(17);l.setBackgroundColor(0x99000000);root.addView(l,new FrameLayout.LayoutParams(-1,-2,gravity));return l;}
 void toast(String s){Toast.makeText(this,s,0).show();}
 final Runnable hide=()->visible(false);
 void visible(boolean on){int n=on?0:8;top.setVisibility(n);bottom.setVisibility(n);controls.setVisibility(on&&!locked?0:8);}
 void show(){if(isInPictureInPictureMode())return;visible(true);h.removeCallbacks(hide);if(playing&&!drag)h.postDelayed(hide,3000);}
 String duration(int ms){int t=Math.max(0,ms/1000);return String.format(Locale.ROOT,"%d:%02d",t/60,t%60);}
 final Runnable tick=new Runnable(){public void run(){
  if(ready&&!drag){int t=video.getCurrentPosition(),end=video.getDuration();seek.setEnabled(end>0);seek.setMax(Math.max(1,end));seek.setProgress(t);seek.setSecondaryProgress((int)(end*video.getBufferPercentage()/100L));clock.setText(duration(t)+" / "+(end>0?duration(end):"Live"));
   play.setText(video.isPlaying()?"Ⅱ":"▶");if(external)caption.setText(Captions.at(cues,t-offset));
  }h.postDelayed(this,220);
 }};
 public void onCreate(Bundle state){
  super.onCreate(state);prefs=getSharedPreferences("prefs",0);positions=getSharedPreferences("play24",0);
  privatePlayback=getIntent().getBooleanExtra("privatePlayback",false);if(privatePlayback)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  source=getIntent().getDataString();if(source==null||!(Smart.valid(source)||source.startsWith("content://"))){finish();return;}
  speed=prefs.getInt("speed24",3);subSize=prefs.getInt("font24",1);key=java.util.UUID.nameUUIDFromBytes(source.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
  root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);setContentView(root);
  getWindow().getDecorView().setSystemUiVisibility(5894);
  video=new VideoView(this);root.addView(video,new FrameLayout.LayoutParams(-1,-1,17));
  wait=new ProgressBar(this);root.addView(wait,new FrameLayout.LayoutParams(-2,-2,17));
  caption=label("",16+subSize*4);caption.setShadowLayer(5,1,2,Color.BLACK);FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-1,-2,81);cp.bottomMargin=dp(64);root.addView(caption,cp);
  tip=label("",18);tip.setShadowLayer(4,1,1,Color.BLACK);root.addView(tip,new FrameLayout.LayoutParams(-2,-2,17));
  View touch=new View(this);root.addView(touch,-1,-1);gestures(touch);
  top=bar(48);btn(top,"←",this::finish).setTextSize(25);TextView name=label(Uri.parse(source).getLastPathSegment(),14);name.setSingleLine();name.setEllipsize(android.text.TextUtils.TruncateAt.END);top.addView(name,new LinearLayout.LayoutParams(0,-2,1));
  if(Smart.valid(source))btn(top,"↓",()->{setResult(RESULT_OK,new Intent().putExtra("url",url));finish();}).setTextSize(24);
  btn(top,"CC",this::subtitles);btn(top,"⚙",this::menu).setTextSize(23);
  controls=bar(17);controls.setBackgroundColor(0);((FrameLayout.LayoutParams)controls.getLayoutParams()).width=-2;
  btn(controls,"−10",()->jump(-10000));play=btn(controls,"▶",()->{if(!ready)return;if(video.isPlaying()){video.pause();playing=false;}else{video.start();playing=true;rate(rates[speed]);}show();});play.setTextSize(30);play.setMinWidth(dp(76));btn(controls,"+10",()->jump(10000));
  bottom=bar(80);bottom.setOrientation(1);seek=new SeekBar(this);bottom.addView(seek,-1,dp(36));LinearLayout row=new LinearLayout(this);bottom.addView(row,-1,-2);
  clock=label("0:00",12);row.addView(clock,new LinearLayout.LayoutParams(0,-2,1));btn(row,"Laju ×",this::speeds);btn(row,"Kualitas",this::quality);
  btn(row,"⛶",()->setRequestedOrientation(getResources().getConfiguration().orientation==2?ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)).setTextSize(22);
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){if(user)clock.setText(duration(p));}public void onStartTrackingTouch(SeekBar s){drag=true;h.removeCallbacks(hide);}public void onStopTrackingTouch(SeekBar s){if(ready)video.seekTo(s.getProgress());drag=false;show();}});
  video.setOnPreparedListener(m->{mp=m;ready=true;wait.setVisibility(8);if(saved>0&&saved<m.getDuration())video.seekTo(saved);if(playing){video.start();rate(rates[speed]);}show();});
  video.setOnInfoListener((m,what,extra)->{if(what==701)wait.setVisibility(0);if(what==702)wait.setVisibility(8);return false;});
  video.setOnCompletionListener(m->{playing=false;if(!privatePlayback)positions.edit().remove(key).apply();show();});
  video.setOnErrorListener((m,x,y)->{ready=false;wait.setVisibility(8);toast("Media tidak dapat diputar. Periksa format atau tautan.");visible(true);return true;});
  variants.put(source,"Otomatis");load(source,state!=null?state.getInt("position"):!privatePlayback&&prefs.getBoolean("resume24",true)?positions.getInt(key,0):0);tick.run();
  if(Streams.playlist(source))new Thread(()->{try{Map<String,String> v=Streams.read(source).options;runOnUiThread(()->{if(!isDestroyed())variants.putAll(v);});}catch(Exception ignored){}}).start();
 }
 void load(String target,int pos){url=target;saved=pos;ready=false;mp=null;wait.setVisibility(0);video.setVideoURI(Uri.parse(url));}
 void jump(int delta){if(ready&&video.getDuration()>0)video.seekTo(Math.max(0,Math.min(video.getDuration(),video.getCurrentPosition()+delta)));}
 void rate(float value){if(!ready||!playing)return;try{mp.setPlaybackParams(mp.getPlaybackParams().setSpeed(value).setPitch(1));}catch(Exception e){toast("Kecepatan tidak didukung");}}
 interface Pick{void select(int i);}
 void choose(String title,String[] labels,Pick pick){if(isFinishing()||isInPictureInPictureMode())return;AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setItems(labels,(x,i)->pick.select(i)).show();d.getWindow().setGravity(Gravity.BOTTOM);}
 void speeds(){String[] items=new String[rates.length];for(int i=0;i<items.length;i++)items[i]=rates[i]+"×"+(i==speed?"  ✓":"");choose("Kecepatan",items,i->{speed=i;rate(rates[i]);});}
 void quality(){if(variants.size()<2){toast(Streams.playlist(source)?"Belum ada varian lain yang terdeteksi":"Sumber hanya menyediakan satu kualitas");return;}String[] urls=variants.keySet().toArray(new String[0]);choose("Kualitas",variants.values().toArray(new String[0]),i->{if(!urls[i].equals(url))load(urls[i],ready?video.getCurrentPosition():0);});}
 void menu(){choose("Pemutar",new String[]{"Kecepatan • "+rates[speed]+"×","Kualitas video","Subtitle","Bahasa audio","Ukuran video","Jendela kecil (PiP)","Kunci layar"},i->{
  if(i==0)speeds();if(i==1)quality();if(i==2)subtitles();if(i==3)tracks(true,false);
  if(i==4)choose("Ukuran video",new String[]{"Pas","Isi layar","Regangkan","Ukuran asli"},j->{fit=j;resize();});
  if(i==5)try{if(!getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)||!enterPictureInPictureMode(new PictureInPictureParams.Builder().build()))toast("PiP tidak tersedia");}catch(Exception e){toast("PiP tidak diizinkan");}
  if(i==6){locked=true;visible(false);toast("Tekan lama untuk membuka kunci");}
 });}
 void resize(){if(!ready||video.getWidth()==0||video.getHeight()==0)return;float x=root.getWidth()/(float)video.getWidth(),y=root.getHeight()/(float)video.getHeight();video.setScaleX(fit==0?1:fit==1?Math.max(x,y):fit==2?x:mp.getVideoWidth()/(float)video.getWidth());video.setScaleY(fit==0?1:fit==1?Math.max(x,y):fit==2?y:mp.getVideoHeight()/(float)video.getHeight());}
 void subtitles(){choose("Subtitle",new String[]{"Nonaktif","Pilih subtitle internal","Buka file SRT, VTT, ASS atau SSA","Ukuran teks eksternal","Geser waktu eksternal • "+offset+" ms","Warna teks eksternal","Posisi teks eksternal"},i->{
  if(i==0){external=false;caption.setText("");tracks(false,true);}
  if(i==1)tracks(false,false);
  if(i==2)try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),81);}catch(Exception e){toast("Pemilih file tidak tersedia");}
  if(i==3)choose("Ukuran",new String[]{"Kecil","Sedang","Besar"},j->caption.setTextSize(16+j*4));
  if(i==4)choose("Sinkronisasi",new String[]{"Lebih awal 0,5 detik","Reset","Lebih lambat 0,5 detik"},j->offset=j==1?0:offset+(j-1)*500);
  if(i==5)choose("Warna",new String[]{"Putih","Kuning","Biru muda"},j->caption.setTextColor(new int[]{-1,Color.YELLOW,0xffa3eaff}[j]));
  if(i==6)choose("Posisi",new String[]{"Bawah","Lebih tinggi","Atas"},j->{FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)caption.getLayoutParams();p.gravity=j==2?49:81;p.bottomMargin=dp(j==1?120:44);p.topMargin=dp(50);caption.setLayoutParams(p);});
 });}
 void tracks(boolean audio,boolean off){
  if(!ready)return;MediaPlayer m=mp;
  try{
   List<String> labels=new ArrayList<>();List<Integer> indices=new ArrayList<>();MediaPlayer.TrackInfo[] info=m.getTrackInfo();
   for(int i=0;i<info.length;i++){int type=info[i].getTrackType();if(audio?type==2:type==3||type==4){
    if(off){if(m.getSelectedTrack(type)==i)m.deselectTrack(i);continue;}
    indices.add(i);labels.add((audio?"Audio ":"Subtitle ")+indices.size()+" • "+info[i].getLanguage());
   }}
   if(off)return;if(indices.isEmpty()){toast("Tidak ada trek yang didukung");return;}
   choose(audio?"Audio":"Subtitle internal",labels.toArray(new String[0]),i->{try{if(m!=mp)return;if(!audio){external=false;caption.setText("");m.setOnTimedTextListener((player,line)->{if(!external&&player==mp)caption.setText(line==null?"":line.getText());});}m.selectTrack(indices.get(i));}catch(Exception e){toast("Trek tidak didukung");}});
  }catch(Exception e){if(!off)toast("Trek tidak terbaca");}
 }
 protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;new Thread(()->{try(InputStream in=getContentResolver().openInputStream(data.getData())){List<Captions.Cue> lines=Captions.read(in);runOnUiThread(()->{if(isDestroyed())return;tracks(false,true);external=true;cues=lines;offset=0;toast("Subtitle dimuat");});}catch(Exception e){runOnUiThread(()->toast("Gunakan subtitle teks UTF-8"));}}).start();}
 void gestures(View surface){
  AudioManager audio=getSystemService(AudioManager.class);boolean[] pinch={false};int[] seekTo={-1};
  ScaleGestureDetector scale=new ScaleGestureDetector(this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){public boolean onScale(ScaleGestureDetector d){if(!locked){zoom=Math.max(1,Math.min(4,zoom*d.getScaleFactor()));video.setScaleX(zoom);video.setScaleY(zoom);}return true;}});
  GestureDetector g=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
   int start,vol;float light;
   public boolean onDown(MotionEvent e){start=ready?video.getCurrentPosition():0;vol=audio.getStreamVolume(3);light=getWindow().getAttributes().screenBrightness;if(light<0)light=.5f;return true;}
   public boolean onSingleTapConfirmed(MotionEvent e){if(locked)toast("Tekan lama untuk membuka kunci");else if(top.getVisibility()==0)visible(false);else show();return true;}
   public boolean onDoubleTap(MotionEvent e){if(!locked&&prefs.getBoolean("gesture24",true))jump(e.getX()<surface.getWidth()/2?-10000:10000);return true;}
   public void onLongPress(MotionEvent e){if(locked){locked=false;show();return;}if(ready&&playing&&prefs.getBoolean("gesture24",true)){holding=true;rate(2);tip.setText("2×");}}
   public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){
    if(a==null||locked||pinch[0]||!ready||!prefs.getBoolean("gesture24",true))return false;
    float x=b.getX()-a.getX(),y=a.getY()-b.getY(),f=y/surface.getHeight();
    if(Math.abs(x)>Math.abs(y)&&video.getDuration()>0){seekTo[0]=Math.max(0,Math.min(video.getDuration(),start+(int)(x*120000/surface.getWidth())));tip.setText(duration(seekTo[0]));}
    else if(a.getX()<surface.getWidth()/2){WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=Math.min(1,Math.max(.02f,light+f));getWindow().setAttributes(p);tip.setText("Cahaya "+Math.round(p.screenBrightness*100)+"%");}
    else{int max=audio.getStreamMaxVolume(3),v=Math.max(0,Math.min(max,vol+Math.round(f*max)));try{audio.setStreamVolume(3,v,0);}catch(SecurityException ignored){}tip.setText("Volume "+v+"/"+max);}return true;
   }
  });
  surface.setOnTouchListener((v,e)->{if(e.getActionMasked()==0)pinch[0]=false;if(e.getPointerCount()>1)pinch[0]=true;if(prefs.getBoolean("gesture24",true))scale.onTouchEvent(e);g.onTouchEvent(e);if(e.getActionMasked()==1||e.getActionMasked()==3){if(holding){rate(rates[speed]);holding=false;}if(!pinch[0]&&seekTo[0]>=0&&ready&&e.getActionMasked()==1)video.seekTo(seekTo[0]);seekTo[0]=-1;tip.setText("");}return true;});
 }
 public void onPictureInPictureModeChanged(boolean pip,android.content.res.Configuration c){super.onPictureInPictureModeChanged(pip,c);if(pip)visible(false);else show();}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);video.post(this::resize);}
 protected void onSaveInstanceState(Bundle s){super.onSaveInstanceState(s);s.putInt("position",ready?video.getCurrentPosition():saved);}
 protected void onPause(){if(ready){saved=video.getCurrentPosition();if(!privatePlayback&&prefs.getBoolean("resume24",true)&&video.getDuration()-saved>3000)positions.edit().putInt(key,saved).apply();if(!isInPictureInPictureMode()){wasPlaying=playing;video.pause();}}super.onPause();}
 protected void onResume(){super.onResume();if(ready&&wasPlaying){video.start();rate(rates[speed]);wasPlaying=false;}}
 protected void onDestroy(){h.removeCallbacksAndMessages(null);video.stopPlayback();super.onDestroy();}
}
