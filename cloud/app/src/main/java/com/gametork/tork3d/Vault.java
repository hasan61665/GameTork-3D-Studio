package com.gametork.tork3d;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;
final class Vault {
 private final SharedPreferences p;
 Vault(Context c){p=c.getSharedPreferences("credentials",0);}
 private SecretKey key()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias("tork_cloud_aes")){KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder("tork_cloud_aes",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());g.generateKey();}
  return (SecretKey)ks.getKey("tork_cloud_aes",null);
 }
 void save(String id,String secret,String region)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());byte[] data=c.doFinal(TcSign.bytes(new JSONObject().put("id",id).put("key",secret).put("region",region).toString()));
  if(!p.edit().putString("iv",Base64.encodeToString(c.getIV(),2)).putString("data",Base64.encodeToString(data,2)).commit())throw new Exception("Anahtar kaydedilemedi");
 }
 Tencent read()throws Exception{
  String data=p.getString("data","");if(data.isEmpty())return null;Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(p.getString("iv",""),2)));
  JSONObject j=new JSONObject(new String(c.doFinal(Base64.decode(data,2)),java.nio.charset.StandardCharsets.UTF_8));return new Tencent(j.getString("id"),j.getString("key"),j.getString("region"));
 }
 void clear(){p.edit().clear().apply();}
}
