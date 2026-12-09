package com.gametork.tork3d;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.Locale;

public class MainActivity extends Activity {
 final int BG=0xff171717,CARD=0xff292929,FG=0xffeeeeee,MUTED=0xffb3b3b3,ACC=0xffb9e5d6;
 final Handler h=new Handler(Looper.getMainLooper());
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 Vault vault; Tencent api; SharedPreferences p;
 LinearLayout feed,results; ScrollView scroll; TextView status,connection,filename; Button send,add,settings,refresh; ImageView selected;
 Uri image; Bitmap thumb; boolean busy=false,active=false,destroyed=false;
 String job="",jobRegion="",jobOwner="",glb="",fbx="",preview="",mode="rapid"; String state="";
 CheckBox pbr,pro;
 final Runnable pollTask=()->poll();
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable rounded(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(2),1);return t;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 Button button(String s,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(FG);b.setBackground(rounded(CARD,18));b.setMinHeight(dp(46));b.setPadding(dp(12),dp(8),dp(12),dp(8));b.setOnClickListener(v->action.run());return b;}
 void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 void rowButton(LinearLayout l,Button b){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(4),0,dp(4),0);l.addView(b,lp);}
 void message(String s,boolean user){TextView t=text(s,16,FG);t.setPadding(dp(14),dp(12),dp(14),dp(12));t.setBackground(rounded(user?0xff343434:CARD,18));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.gravity=user?Gravity.END:Gravity.START;lp.setMargins(0,dp(8),0,dp(8));feed.addView(t,Math.max(0,feed.getChildCount()-1),lp);bottom();}
 void bottom(){if(scroll!=null)scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);vault=new Vault(this);p=getSharedPreferences("jobs_v12",0);
  try{api=vault.read();}catch(Exception e){api=null;}
  job=p.getString("job","");jobRegion=p.getString("region","");jobOwner=p.getString("owner","");glb=p.getString("glb","");fbx=p.getString("fbx","");preview=p.getString("preview","");state=p.getString("state","");mode=p.getString("mode","rapid");
  LinearLayout root=column();root.setBackgroundColor(BG);setContentView(root);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(16),dp(12),dp(12),dp(12));
  LinearLayout title=column();TextView name=text("Tork 3D Studio",21,FG);name.setTypeface(null,1);title.addView(name);connection=text("",12,MUTED);title.addView(connection);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));settings=button("API ayarları",()->settings());top.addView(settings);root.addView(top);
  View line=new View(this);line.setBackgroundColor(0xff343434);root.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
  scroll=new ScrollView(this);scroll.setFillViewport(true);feed=column();feed.setPadding(dp(16),dp(16),dp(16),dp(16));scroll.addView(feed);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  TextView welcome=text("Ne oluşturalım?",26,FG);welcome.setTypeface(null,1);feed.addView(welcome);gap(feed,8);feed.addView(text("Bir görsel gönder. Hunyuan3D modeli oluştursun; GLB ve FBX olarak indir.",16,MUTED));gap(feed,18);
  results=column();feed.addView(results);
  status=text("",14,MUTED);results.addView(status);gap(results,8);
  LinearLayout footer=column();footer.setPadding(dp(12),dp(8),dp(12),dp(12));footer.setBackgroundColor(BG);
  LinearLayout picked=new LinearLayout(this);picked.setGravity(Gravity.CENTER_VERTICAL);selected=new ImageView(this);selected.setScaleType(ImageView.ScaleType.CENTER_CROP);picked.addView(selected,new LinearLayout.LayoutParams(dp(52),dp(52)));filename=text("Görsel seçilmedi",14,MUTED);filename.setPadding(dp(10),0,0,0);picked.addView(filename,new LinearLayout.LayoutParams(0,-2,1));picked.addView(button("×",()->{image=null;selected.setImageDrawable(null);filename.setText("Görsel seçilmedi");sync();}));footer.addView(picked);
  LinearLayout opts=new LinearLayout(this);pbr=new CheckBox(this);pbr.setText("PBR doku");pbr.setTextColor(FG);pbr.setChecked(true);opts.addView(pbr);pro=new CheckBox(this);pro.setText("Pro kalite");pro.setTextColor(FG);opts.addView(pro);footer.addView(opts);
  LinearLayout compose=new LinearLayout(this);compose.setPadding(dp(5),dp(5),dp(5),dp(5));compose.setGravity(Gravity.CENTER_VERTICAL);compose.setBackground(rounded(CARD,24));add=button("+ Görsel",()->pick());compose.addView(add);send=button("3D oluştur  ↑",()->confirm());send.setBackground(rounded(ACC,20));send.setTextColor(BG);compose.addView(send,new LinearLayout.LayoutParams(0,dp(48),1));footer.addView(compose);gap(footer,5);TextView foot=text("Tencent kredileri geçerlidir · Ek sunucu gerekmez",12,MUTED);foot.setGravity(Gravity.CENTER);footer.addView(foot);root.addView(footer);
  showResult();sync();
 }
 void sync(){connection.setText(api==null?"Hunyuan3D · API anahtarı gerekli":"Hunyuan3D · Anahtar kayıtlı · "+api.region);send.setEnabled(!busy&&image!=null&&api!=null&&!pending());send.setAlpha(send.isEnabled()?1f:.45f);add.setEnabled(!busy);settings.setEnabled(!busy);pbr.setEnabled(!busy);pro.setEnabled(!busy);}
 boolean pending(){return !job.isEmpty()&&!state.equals("DONE")&&!state.equals("FAIL");}
 boolean sameJob(){return api!=null&&api.region.equals(jobRegion)&&api.id.equals(jobOwner);}
 void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,11);}catch(Exception e){toast("Galeri açılamadı");}}
 @Override protected void onActivityResult(int req,int res,Intent d){super.onActivityResult(req,res,d);if(req!=11||res!=RESULT_OK||d==null||d.getData()==null)return;image=d.getData();try{thumb=getContentResolver().loadThumbnail(image,new android.util.Size(200,200),null);selected.setImageBitmap(thumb);}catch(Exception e){selected.setImageDrawable(null);}String n="Seçilen görsel";try(android.database.Cursor c=getContentResolver().query(image,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())n=c.getString(0);}catch(Exception ignored){}filename.setText(n);sync();}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void settings(){
  if(busy)return;LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),0);EditText id=new EditText(this),key=new EditText(this);id.setSingleLine(true);id.setHint("SecretId");id.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);key.setSingleLine(true);key.setHint("SecretKey");key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);id.setTextColor(FG);key.setTextColor(FG);box.addView(id);box.addView(key);
  if(api!=null){id.setText(api.id);key.setHint("Kayıtlı anahtar (değiştirmek için yaz)");}
  String[] regions={"eu-frankfurt","ap-singapore","na-siliconvalley"};Spinner sp=new Spinner(this);ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,regions);sp.setAdapter(ad);if(api!=null)for(int i=0;i<regions.length;i++)if(regions[i].equals(api.region))sp.setSelection(i);box.addView(text("API bölgesi",13,MUTED));box.addView(sp);
  box.addView(text("Kişisel kullanım. Anahtarlar Android Keystore ile şifrelenir; üretim Tencent hesabından ücret/kredi düşürebilir.",13,MUTED));
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Tencent API ayarları").setView(box).setPositiveButton("Kaydet",null).setNeutralButton("Anahtarları sil",(a,b)->{vault.clear();api=null;sync();}).setNegativeButton("İptal",null).create();
  d.show();d.getButton(-1).setOnClickListener(v->{String i=id.getText().toString().trim(),k=key.getText().toString().trim();if(k.isEmpty()&&api!=null&&i.equals(api.id))k=api.key;if(!i.matches("[A-Za-z0-9]{10,100}")||!k.matches("[A-Za-z0-9+/=_-]{10,150}")){key.setError("SecretId ve SecretKey ayrı ayrı gerekli");return;}try{vault.save(i,k,regions[sp.getSelectedItemPosition()]);api=vault.read();d.dismiss();sync();test();}catch(Exception e){toast("Anahtar güvenli kaydedilemedi");}});
 }
 void test(){if(api==null||busy)return;Tencent a=api;busy=true;sync();status.setText("Tencent bağlantısı kontrol ediliyor…");worker.execute(()->{String msg;try{JSONObject r=a.call("QueryHunyuanTo3DRapidJob",new JSONObject().put("JobId",sameJob()?job:"0"));msg="Tencent sorgusu başarılı.";}catch(Tencent.ApiError e){String c=e.code;msg=c.startsWith("AuthFailure")||c.startsWith("UnauthorizedOperation")?"Yetki/anahtar hatası: "+c:"Tencent test yanıtı: "+c+" (örnek görev bulunmayabilir; üretim yapılmadı).";}catch(Exception e){msg="Bağlantı testi başarısız: "+safe(e);}String m=msg;ui(()->{busy=false;sync();status.setText(m);if(pending()&&sameJob())schedule();});});}
 String safe(Exception e){if(e instanceof Tencent.ApiError)return ((Tencent.ApiError)e).code;return e.getClass().getSimpleName();}
 void ui(Runnable r){h.post(()->{if(!destroyed)r.run();});}
 void confirm(){if(api==null){settings();return;}if(image==null||busy||pending())return;new AlertDialog.Builder(this).setTitle("3D üretimi başlat").setMessage("Görsel Tencent'e gönderilecek. Bu işlem hesabındaki kredileri kullanabilir. Devam edilsin mi?").setPositiveButton("Oluştur",(d,i)->submit()).setNegativeButton("İptal",null).show();}
 byte[] imageBytes(Uri u)throws Exception{
  android.graphics.ImageDecoder.Source source=android.graphics.ImageDecoder.createSource(getContentResolver(),u);
  Bitmap b=android.graphics.ImageDecoder.decodeBitmap(source,(decoder,info,s)->{int w=info.getSize().getWidth(),hh=info.getSize().getHeight();float f=Math.min(1f,1536f/Math.max(w,hh));decoder.setTargetSize(Math.max(1,Math.round(w*f)),Math.max(1,Math.round(hh*f)));decoder.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);});
  try{if(b.getWidth()<128||b.getHeight()<128)throw new IOException("Görsel en az 128x128 olmalı");ByteArrayOutputStream o=new ByteArrayOutputStream();b.compress(b.hasAlpha()?Bitmap.CompressFormat.PNG:Bitmap.CompressFormat.JPEG,90,o);if(o.size()>5*1024*1024){o.reset();b.compress(Bitmap.CompressFormat.WEBP_LOSSY,88,o);}if(o.size()>5*1024*1024)throw new IOException("Görsel çok büyük");return o.toByteArray();}finally{b.recycle();}
 }
 void submit(){if(busy||api==null||image==null)return;Uri u=image;Tencent a=api;boolean material=pbr.isChecked(),professional=pro.isChecked();String chosen=professional?"pro":"rapid";busy=true;sync();message("Görsel: "+filename.getText(),true);if(thumb!=null){ImageView im=new ImageView(this);im.setImageBitmap(thumb);im.setScaleType(ImageView.ScaleType.FIT_CENTER);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(144),dp(144));lp.gravity=Gravity.END;feed.addView(im,feed.getChildCount()-1,lp);}status.setText("Görsel yükleniyor…");
  worker.execute(()->{try{JSONObject args=new JSONObject().put("ImageBase64",Base64.encodeToString(imageBytes(u),2)).put("EnablePBR",material);if(!professional)args.put("ResultFormat","GLB");else args.put("Model","3.0").put("GenerateType","Normal");JSONObject r=a.call(professional?"SubmitHunyuanTo3DProJob":"SubmitHunyuanTo3DRapidJob",args);String j=r.getString("JobId");ui(()->{job=j;jobRegion=a.region;jobOwner=a.id;mode=chosen;state="WAIT";glb=fbx=preview="";saveJob();busy=false;image=null;selected.setImageDrawable(null);filename.setText("Görsel seçilmedi");showResult();sync();schedule();});}catch(Exception e){ui(()->{busy=false;sync();status.setText("Gönderim başarısız: "+safe(e)+". Ağ kesildiyse yeniden üretmeden önce Tencent konsolundaki işleri kontrol et.");});}});
 }
 void saveJob(){p.edit().putString("job",job).putString("region",jobRegion).putString("owner",jobOwner).putString("state",state).putString("mode",mode).putString("glb",glb).putString("fbx",fbx).putString("preview",preview).apply();}
 void schedule(){h.removeCallbacks(pollTask);if(active&&pending()&&sameJob())h.postDelayed(pollTask,5000);}
 void poll(){if(busy||!sameJob()||job.isEmpty()){schedule();return;}Tencent a=api;String j=job,m=mode;busy=true;sync();
  worker.execute(()->{try{JSONObject r=a.call(m.equals("pro")?"QueryHunyuanTo3DProJob":"QueryHunyuanTo3DRapidJob",new JSONObject().put("JobId",j));String s=r.optString("Status","UNKNOWN");JSONArray arr=r.optJSONArray("ResultFile3Ds");String g="",f="",pv="";if(arr!=null)for(int i=0;i<arr.length();i++){JSONObject x=arr.optJSONObject(i);if(x==null)continue;String type=x.optString("Type").toUpperCase(Locale.ROOT),url=x.optString("Url");if(!https(url))continue;if(type.equals("GLB")||(!type.equals("FBX")&&Uri.parse(url).getPath()!=null&&Uri.parse(url).getPath().toLowerCase(Locale.ROOT).endsWith(".glb")))g=url;if(type.equals("FBX"))f=url;if(https(x.optString("PreviewImageUrl")))pv=x.optString("PreviewImageUrl");}
   final String gg=g,ff=f,pp=pv;ui(()->{state=s;if(!gg.isEmpty())glb=gg;if(!ff.isEmpty())fbx=ff;if(!pp.isEmpty())preview=pp;saveJob();busy=false;showResult();if(s.equals("FAIL"))status.setText("Üretim başarısız: "+r.optString("ErrorCode")+" "+r.optString("ErrorMessage"));sync();schedule();});}catch(Exception e){ui(()->{busy=false;sync();status.setText("Sorgu hatası: "+safe(e)+". Görev korunuyor; yeniden sorgulanacak.");schedule();});}});
 }
 static boolean https(String s){try{Uri u=Uri.parse(s);return "https".equals(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 void showResult(){results.removeAllViews();status=text(job.isEmpty()?"Başlamak için API anahtarlarını kaydet ve görsel seç.":state.equals("WAIT")?"Sırada bekliyor…":state.equals("RUN")?"Tencent modeli oluşturuyor…":state.equals("DONE")?"Model hazır. Dosyaları bağlantılar geçerliyken indir.":state.equals("FAIL")?"Üretim başarısız.": "Görev durumu: "+state,15,MUTED);results.addView(status);if(!job.isEmpty()){gap(results,6);results.addView(text("Görev: "+job,12,MUTED));if(!sameJob())results.addView(text("Bu görevin orijinal API hesabı ve bölgesi gerekli.",13,MUTED));else results.addView(button("Durumu yenile",()->poll()));if(!glb.isEmpty())results.addView(button("GLB indir",()->download(glb,"glb")));if(!fbx.isEmpty())results.addView(button("FBX indir",()->download(fbx,"fbx")));else if(!glb.isEmpty()&&state.equals("DONE"))results.addView(button("FBX'e dönüştür",()->convertConfirm()));if(!preview.isEmpty())results.addView(button("Model görselini aç",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(preview)));}catch(Exception e){toast("Önizleme açılamadı");}}));if(state.equals("DONE")&&glb.isEmpty())results.addView(text("Tencent GLB bağlantısı döndürmedi. Hızlı modda GLB seçilerek üretilebilir.",13,MUTED));if(pending())results.addView(button("Takibi bırak",()->{if(busy){toast("Sorgu sürüyor");return;}new AlertDialog.Builder(this).setMessage("Bu işlem Tencent görevini iptal etmez. Takip kaydı silinir ve ücret iade edilmez.").setPositiveButton("Takibi bırak",(d,i)->{job="";state="";saveJob();showResult();sync();}).setNegativeButton("İptal",null).show();}));}bottom();}
 void convertConfirm(){if(!sameJob()||busy){toast("Orijinal API hesabı gerekli veya işlem sürüyor");return;}new AlertDialog.Builder(this).setMessage("Tencent format dönüşümü ek kredi kullanabilir. FBX oluşturulsun mu?").setPositiveButton("Dönüştür",(d,i)->convert()).setNegativeButton("İptal",null).show();}
 void convert(){if(busy||!sameJob()||glb.isEmpty())return;Tencent a=api;String source=glb;busy=true;sync();status.setText("FBX dönüştürülüyor…");worker.execute(()->{try{String url=a.call("Convert3DFormat",new JSONObject().put("File3D",source).put("Format","FBX")).getString("ResultFile3D");if(!https(url))throw new IOException("Geçersiz sonuç");ui(()->{fbx=url;saveJob();busy=false;showResult();sync();});}catch(Exception e){ui(()->{busy=false;sync();status.setText("FBX dönüşüm hatası: "+safe(e)+". GLB dosyası kullanılabilir.");});}});}
 void download(String url,String ext){if(!https(url))return;try{String path=Uri.parse(url).getPath();String actual=path!=null&&path.toLowerCase(Locale.ROOT).endsWith(".zip")?"zip":ext;String name="Tork-"+job+"."+actual;DownloadManager.Request r=new DownloadManager.Request(Uri.parse(url));r.setTitle(name);r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,name);((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(r);toast("İndirme başladı: "+name);}catch(Exception e){toast("İndirme başlatılamadı");}}
 @Override protected void onStart(){super.onStart();active=true;schedule();}
 @Override protected void onStop(){active=false;h.removeCallbacks(pollTask);super.onStop();}
 @Override protected void onDestroy(){destroyed=true;h.removeCallbacksAndMessages(null);worker.shutdown();super.onDestroy();}
}
