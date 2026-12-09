package com.gametork.tork3d;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Color;
import android.webkit.*;
import android.widget.*;
import android.view.*;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
 private WebView web;
 private ValueCallback<Uri[]> chooser;
 private String origin="";
 private boolean local=true;
 private static final int PICK=10;
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(Color.rgb(23,23,23));
  getWindow().setNavigationBarColor(Color.rgb(23,23,23));
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  web=new WebView(this);web.setBackgroundColor(Color.rgb(23,23,23));setContentView(web);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
  s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
    Uri u=r.getUrl();if(r.isForMainFrame()&&local&&"tork".equals(u.getScheme())&&"settings".equals(u.getHost())){settings();return true;}
    return r.isForMainFrame()&&!sameOrigin(u);
   }
   @Override public void onReceivedError(WebView v,WebResourceRequest req,WebResourceError err){if(req.isForMainFrame()&&!local){welcome();Toast.makeText(MainActivity.this,"Sunucuya ulaşılamadı. Adresi ve interneti kontrol edin.",Toast.LENGTH_LONG).show();}}
   @Override public void onReceivedHttpError(WebView v,WebResourceRequest req,WebResourceResponse err){if(req.isForMainFrame()&&!local){welcome();Toast.makeText(MainActivity.this,"Sunucu yanıtı: "+err.getStatusCode(),Toast.LENGTH_LONG).show();}}
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
    if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;
    Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");
    try{startActivityForResult(i,PICK);}catch(ActivityNotFoundException e){chooser.onReceiveValue(null);chooser=null;}return true;
   }
  });
  web.setDownloadListener((url,ua,disposition,mime,length)->{
   try{Uri u=Uri.parse(url);if(!sameOrigin(u))throw new IllegalArgumentException();
    String name=URLUtil.guessFileName(url,disposition,mime);DownloadManager.Request r=new DownloadManager.Request(u);
    String cookie=CookieManager.getInstance().getCookie(url);if(cookie!=null)r.addRequestHeader("Cookie",cookie);
    r.addRequestHeader("User-Agent",ua);r.setTitle(name);r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
    r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,name);
    ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(r);Toast.makeText(this,"İndirme başladı",Toast.LENGTH_SHORT).show();
   }catch(Exception e){Toast.makeText(this,"İndirme başlatılamadı",Toast.LENGTH_LONG).show();}
  });
  origin=getPreferences(MODE_PRIVATE).getString("server","");
  if(origin.isEmpty())welcome();else connect();
 }
 private boolean sameOrigin(Uri u){return "https".equals(u.getScheme())&&origin.equals("https://"+u.getEncodedAuthority());}
 private void connect(){local=false;web.loadUrl(origin+"/");}
 private void welcome(){local=true;try(java.io.InputStream in=getAssets().open("welcome.html")){
  String html=new String(in.readAllBytes(),StandardCharsets.UTF_8);
  web.loadDataWithBaseURL("https://tork.local/",html,"text/html","UTF-8",null);
 }catch(Exception e){new AlertDialog.Builder(this).setMessage("Arayüz dosyası yüklenemedi.").setPositiveButton("Sunucu ayarları",(d,i)->settings()).show();}}
 private void settings(){
  EditText field=new EditText(this);field.setSingleLine();field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);field.setHint("https://sunucu-adresi");field.setText(origin);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Tork sunucu bağlantısı").setMessage("Kurulmuş Tork sunucusunun HTTPS adresini girin. Tencent anahtarları sunucuda kalır.").setView(field).setPositiveButton("Bağlan",null).setNegativeButton("İptal",null).create();
  d.show();d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   Uri u=Uri.parse(field.getText().toString().trim());
   if(!"https".equals(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null||(u.getPath()!=null&&!u.getPath().isEmpty()&&!u.getPath().equals("/"))){field.setError("Geçerli HTTPS sunucu adresi gerekli");return;}
   origin="https://"+u.getEncodedAuthority();getPreferences(MODE_PRIVATE).edit().putString("server",origin).apply();d.dismiss();connect();
  });
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK&&chooser!=null){chooser.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);chooser=null;}}
 @Override public void onBackPressed(){new AlertDialog.Builder(this).setItems(new String[]{"Sunucu ayarları","Ana ekran","Uygulamayı kapat"},(d,i)->{if(i==0)settings();else if(i==1)welcome();else finish();}).setNegativeButton("İptal",null).show();}
 @Override protected void onDestroy(){if(chooser!=null){chooser.onReceiveValue(null);chooser=null;}if(web!=null)web.destroy();super.onDestroy();}
}
