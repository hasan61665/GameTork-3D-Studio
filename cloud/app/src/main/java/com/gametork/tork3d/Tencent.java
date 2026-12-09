package com.gametork.tork3d;
import org.json.*;
import java.net.*;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
public final class Tencent {
 final String id,key,region;
 Tencent(String i,String k,String r){id=i;key=k;region=r;}
 static class ApiError extends IOException { final String code; ApiError(String c,String m){super(c+": "+m);code=c;} }
 JSONObject call(String action,JSONObject args)throws Exception{
  String body=args.toString();long time=System.currentTimeMillis()/1000;
  HttpsURLConnection c=(HttpsURLConnection)new URL("https://"+TcSign.HOST+"/").openConnection();
  try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(20000);c.setReadTimeout(180000);c.setRequestMethod("POST");c.setDoOutput(true);
   c.setRequestProperty("Content-Type",TcSign.TYPE);c.setRequestProperty("X-TC-Action",action);c.setRequestProperty("X-TC-Version","2023-09-01");c.setRequestProperty("X-TC-Region",region);c.setRequestProperty("X-TC-Timestamp",Long.toString(time));c.setRequestProperty("Authorization",TcSign.auth(id,key,body,time));
   byte[] data=TcSign.bytes(body);c.setFixedLengthStreamingMode(data.length);try(OutputStream out=c.getOutputStream()){out.write(data);}
   int status=c.getResponseCode();InputStream in=status>=400?c.getErrorStream():c.getInputStream();if(in==null)throw new IOException("HTTP "+status);
   ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream stream=in){byte[] b=new byte[8192];int n;while((n=stream.read(b))!=-1){if(out.size()+n>2*1024*1024)throw new IOException("Yanıt çok büyük");out.write(b,0,n);}}
   JSONObject response=new JSONObject(out.toString("UTF-8")).getJSONObject("Response");
   JSONObject error=response.optJSONObject("Error");if(error!=null)throw new ApiError(error.optString("Code"),error.optString("Message"));
   if(status>=400)throw new IOException("HTTP "+status);return response;
  }finally{c.disconnect();}
 }
}
