package com.gametork.studio;
import ai.onnxruntime.*;import java.io.*;import java.net.*;import java.nio.*;import java.util.*;import org.json.*;
/** jc-builds SF3D ONNX port: FP16 weights, FP32 I/O, albedo-only decoder. */
final class Sf3d {
 static final String REV="7dcf47aad6ab5f7ed5d100dfa18da671ae1649b0";
 static final String BASE="https://huggingface.co/jc-builds/sf3d-ios";
 static final String[] NAMES={"sf3d_encoder.onnx","sf3d_encoder.onnx.data","sf3d_decoder.onnx"};
 static File dir(File root){return new File(root,"sf3d");}
 static boolean ready(File root){File d=dir(root);for(String n:NAMES)if(!new File(d,n).isFile()||new File(d,n).length()==0||!new File(d,n+".verified").isFile())return false;return true;}
 static void install(File root,Models.Status cb)throws Exception{
  File d=dir(root);d.mkdirs();if(ready(root))return;cb.update("Stable Fast 3D dosya bilgileri alınıyor…");
  HttpURLConnection c=(HttpURLConnection)new URL("https://huggingface.co/api/models/jc-builds/sf3d-ios/tree/"+REV).openConnection();c.setConnectTimeout(20000);c.setReadTimeout(30000);JSONArray a;try{if(c.getResponseCode()!=200)throw new IOException("Model bilgisi HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(b.size()+n>1048576)throw new IOException("Model bilgisi çok büyük.");b.write(buf,0,n);}a=new JSONArray(b.toString("UTF-8"));}}finally{c.disconnect();}
  for(String n:NAMES){JSONObject found=null;for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);if(n.equals(o.optString("path"))){found=o;break;}}if(found==null)throw new IOException("Model dosyası bulunamadı: "+n);JSONObject lfs=found.optJSONObject("lfs");if(lfs==null)throw new IOException("Model SHA-256 bilgisi eksik: "+n);String sha=lfs.getString("oid");long size=found.getLong("size");if(!sha.matches("[a-f0-9]{64}")||size<=0)throw new IOException("Model dosyası bilgisi geçersiz.");MaskFiles.install(d,new MaskFiles.Spec(n,BASE+"/resolve/"+REV+"/"+n,sha,size),cb::update);if(new File(d,n).length()!=size)throw new IOException("Model boyutu uyuşmadı: "+n);}
 }
 static void delete(File root){File d=dir(root);File[] fs=d.listFiles();if(fs!=null)for(File f:fs)f.delete();d.delete();}
 static float[] encode(File root,float[] prepared)throws Exception{
  File d=dir(root);try(OrtSession.SessionOptions o=Tripo.options();OrtSession s=Tripo.ENV.createSession(new File(d,NAMES[0]).getAbsolutePath(),o);OnnxTensor t=OnnxTensor.createTensor(Tripo.ENV,FloatBuffer.wrap(prepared),new long[]{1,3,512,512});OrtSession.Result r=s.run(Collections.singletonMap(s.getInputNames().iterator().next(),t))){return Tripo.read(r.get(0),3*40*384*384);}
 }
 static final int S=384,SS=S*S;
 static float sample(float[] p,int base,float u,float v){float x=Math.max(0,Math.min(S-1,u)),y=Math.max(0,Math.min(S-1,v));int x0=(int)x,y0=(int)y,x1=Math.min(S-1,x0+1),y1=Math.min(S-1,y0+1);float tx=x-x0,ty=y-y0;return (p[base+y0*S+x0]*(1-tx)+p[base+y0*S+x1]*tx)*(1-ty)+(p[base+y1*S+x0]*(1-tx)+p[base+y1*S+x1]*tx)*ty;}
 static float[] features(float[] p,float[] xyz,int n){float[] f=new float[n*120];for(int i=0;i<n;i++){float x=(xyz[i*3]/.87f+1)*(S-1)/2,y=(xyz[i*3+1]/.87f+1)*(S-1)/2,z=(xyz[i*3+2]/.87f+1)*(S-1)/2;for(int c=0;c<40;c++){f[i*120+c]=sample(p,c*SS,x,y);f[i*120+40+c]=sample(p,(40+c)*SS,x,z);f[i*120+80+c]=sample(p,(80+c)*SS,y,z);}}return f;}
 static float[] query(OrtSession dec,float[] plane,float[] pts,int n)throws Exception{Tripo.check();try(OnnxTensor t=OnnxTensor.createTensor(Tripo.ENV,FloatBuffer.wrap(features(plane,pts,n)),new long[]{1,n,120});OrtSession.Result r=dec.run(Collections.singletonMap(dec.getInputNames().iterator().next(),t))){return Tripo.read(r.get(0),n*4);}}
 static Mesh run(float[] prepared,File root,int n,int tex,File output,Models.Status cb)throws Exception{
  if(!ready(root))throw new IOException("Stable Fast 3D kurulu değil.");cb.update("Stable Fast 3D analiz ediyor (deneysel)…");float[] plane=encode(root,prepared);Tripo.check();float[] grid=new float[n*n*n];int batch=2048;
  try(OrtSession.SessionOptions o=Tripo.options();OrtSession dec=Tripo.ENV.createSession(new File(dir(root),NAMES[2]).getAbsolutePath(),o)){
   for(int i=0;i<grid.length;i+=batch){int len=Math.min(batch,grid.length-i);float[] pts=new float[len*3];for(int j=0;j<len;j++)for(int k=0;k<3;k++)pts[j*3+k]=Mesh.coord(i+j,k,n);float[] r=query(dec,plane,pts,len);for(int j=0;j<len;j++)grid[i+j]=r[j*4];if(i%(batch*8)==0||i+len==grid.length)cb.update("SF3D hacim: %"+((i+len)*100/grid.length));}
   cb.update("Yüzey oluşturuluyor…");Mesh mesh=Mesh.extract(grid,n,10f);mesh.clean();mesh.smooth(2);mesh.removeDegenerate();if(mesh.triangles.length==0)throw new IOException("SF3D yüzey oluşturamadı.");
   cb.update("UV ve gömülü doku hazırlanıyor…");UvAtlas a=UvAtlas.build(mesh,tex);mesh.uvCharts=a.chartCount;
   TextureBake.bake(mesh,a,(pts,len)->{float[] out=new float[len*3];for(int i=0;i<len;i+=batch){int count=Math.min(batch,len-i);float[] r=query(dec,plane,Arrays.copyOfRange(pts,i*3,(i+count)*3),count);for(int j=0;j<count;j++)System.arraycopy(r,j*4+1,out,(i+j)*3,3);}return out;},output,cb::update,false);
   Export3d.texturedGlb(new File(output,"model.glb"),mesh,a,new File(output,"texture.png"));return mesh;
  }
 }
}