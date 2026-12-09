package com.gametork.tork3d;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
public final class TcSign {
 public static final String HOST="hunyuan.intl.tencentcloudapi.com", TYPE="application/json; charset=utf-8";
 static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return s.toString();}
 static String hash(String s)throws Exception{return hex(MessageDigest.getInstance("SHA-256").digest(bytes(s)));}
 static byte[] hmac(byte[] k,String s)throws Exception{Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(k,"HmacSHA256"));return m.doFinal(bytes(s));}
 public static String auth(String id,String key,String body,long time)throws Exception{
  String date=DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC).format(Instant.ofEpochSecond(time));
  String scope=date+"/hunyuan/tc3_request";
  String canonical="POST\n/\n\ncontent-type:"+TYPE+"\nhost:"+HOST+"\n\ncontent-type;host\n"+hash(body);
  String sign="TC3-HMAC-SHA256\n"+time+"\n"+scope+"\n"+hash(canonical);
  byte[] k=hmac(hmac(hmac(bytes("TC3"+key),date),"hunyuan"),"tc3_request");
  return "TC3-HMAC-SHA256 Credential="+id+"/"+scope+", SignedHeaders=content-type;host, Signature="+hex(hmac(k,sign));
 }
}
