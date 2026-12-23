package id.munadi.laju;
import android.os.*;
import android.webkit.*;
public class PrivateBrowser extends Browser {
 static boolean initialized;
 public void onCreate(Bundle state){
  if(!initialized){WebView.setDataDirectorySuffix("privatelaju");initialized=true;}
  super.onCreate(state);
  web.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
  web.getSettings().setSaveFormData(false);
  CookieManager.getInstance().setAcceptCookie(false);
  web.clearCache(true);WebStorage.getInstance().deleteAllData();
 }
 protected void onDestroy(){
  web.clearHistory();web.clearCache(true);WebStorage.getInstance().deleteAllData();
  super.onDestroy();
 }
}
