package id.munadi.laju;

import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import org.json.*;
import org.mozilla.geckoview.*;
import java.util.*;

/** Local-only built-in extension. No browsing URLs or statistics are persisted by the extension. */
final class GeckoShield {
 static final String ID="shield@laju.axelia";
 private final SharedPreferences store;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private WebExtension extension;
 private WebExtension.Port port;
 private boolean installing,failed,ready,privateAllowed;
 private int count,rules,revision,ack=-1;
 private long updated;
 private java.util.function.Consumer<String> updateResult;
 private Runnable listener,completion;
 GeckoShield(SharedPreferences prefs){store=prefs;}
 boolean enabled(){return store.getBoolean("shield26_enabled",true);}
 boolean strict(){return store.getBoolean("shield27_strict",true);}
 void setStrict(boolean value){store.edit().putBoolean("shield27_strict",value).apply();}
 boolean cosmetic(){return store.getBoolean("shield26_cosmetic",true);}
 Set<String> exceptions(){return new HashSet<>(store.getStringSet("shield26_exceptions",Collections.emptySet()));}
 boolean protects(String host){return enabled()&&!exceptions().contains(host);}
 WebExtension extension(){return extension;}
 int count(){return count;}
 int rules(){return rules;}
 boolean ready(boolean priv){return ready&&ack==revision&&(!priv||privateAllowed);}
 String lastUpdate(){return updated>0?android.text.format.DateFormat.format("dd MMM yyyy, HH:mm",updated).toString():"Daftar bawaan";}
 void refresh(java.util.function.Consumer<String> callback){
  if(port==null){callback.accept("Filter jaringan belum siap");return;}
  if(updateResult!=null){callback.accept("Pembaruan sedang berjalan");return;}
  updateResult=callback;
  try{port.postMessage(new JSONObject().put("type","update"));}catch(Exception e){updateResult=null;callback.accept("Pembaruan tidak dapat dimulai");return;}
  handler.postDelayed(()->{if(updateResult==callback){updateResult=null;callback.accept("Pembaruan belum selesai. Periksa koneksi.");}},26000);
 }
 String status(boolean priv){
  if(failed)return "Ekstensi belum tersedia; filter dasar tetap digunakan.";
  if(priv&&!privateAllowed)return "Ekstensi privat belum siap; filter dasar tetap digunakan.";
  return ready(priv)?"Filter jaringan siap • "+rules+" domain":"Filter jaringan sedang disiapkan";
 }
 void attach(Runnable callback){listener=callback;if(extension!=null)callback.run();}
 void detach(){listener=null;completion=null;updateResult=null;}
 void start(GeckoRuntime runtime){
  if(extension!=null||installing)return;
  installing=true;
  runtime.getWebExtensionController().ensureBuiltIn("resource://android/assets/laju-shield/",ID).accept(e->{
   installing=false;
   if(e==null){failed=true;return;}
   extension=e;failed=false;bind();
   privateAllowed=e.metaData!=null&&e.metaData.allowedInPrivateBrowsing;
   if(!privateAllowed)runtime.getWebExtensionController().setAllowedInPrivateBrowsing(e,true).accept(updated->{
    if(updated!=null){extension=updated;privateAllowed=updated.metaData!=null&&updated.metaData.allowedInPrivateBrowsing;bind();}
   },error->{privateAllowed=false;});
  },error->{installing=false;failed=true;});
 }
 private void bind(){
  extension.setMessageDelegate(new WebExtension.MessageDelegate(){
   @Override public void onConnect(WebExtension.Port p){
    if(p.sender.session!=null||p.sender.environmentType!=WebExtension.MessageSender.ENV_TYPE_EXTENSION||!ID.equals(p.sender.webExtension.id)){p.disconnect();return;}
    port=p;ready=false;ack=-1;
    p.setDelegate(new WebExtension.PortDelegate(){
     @Override public void onPortMessage(Object message,WebExtension.Port sender){
      if(sender!=port||!(message instanceof JSONObject))return;
      JSONObject o=(JSONObject)message;
      if("update".equals(o.optString("type"))){if(updateResult!=null){java.util.function.Consumer<String> callback=updateResult;updateResult=null;callback.accept(o.optBoolean("ok")?"Daftar diperbarui • "+o.optInt("rules")+" domain":o.optString("error","Pembaruan gagal"));}return;}
      if(!"status".equals(o.optString("type")))return;
      ready=o.optBoolean("ready");rules=Math.max(0,o.optInt("rules"));count=Math.max(0,o.optInt("count"));ack=o.optInt("revision",-1);updated=o.optLong("updated",0);
      if(ack==revision&&ready&&completion!=null){Runnable work=completion;completion=null;work.run();}
     }
     @Override public void onDisconnect(WebExtension.Port p){if(p==port){port=null;ready=false;ack=-1;}}
    });
    send();
   }
  },"lajuShield");
  if(listener!=null)listener.run();
 }
 private void send(){
  if(port==null)return;
  try{JSONObject o=new JSONObject().put("type","config").put("enabled",enabled()).put("cosmetic",cosmetic()).put("exceptions",new JSONArray(exceptions())).put("revision",revision);port.postMessage(o);}catch(Exception ignored){}
 }
 void reloadPreferences(){revision++;send();}
 void change(boolean enabled,boolean cosmetic,Set<String> exceptions,Runnable applied){
  store.edit().putBoolean("shield26_enabled",enabled).putBoolean("shield26_cosmetic",cosmetic).putStringSet("shield26_exceptions",new HashSet<>(exceptions)).apply();
  revision++;completion=applied;send();
  final int expected=revision;
  // If the extension is unavailable, allow the native protection change to take effect without promising network filtering.
  handler.postDelayed(()->{if(expected==revision&&completion!=null){Runnable work=completion;completion=null;work.run();}},2500);
 }
}
