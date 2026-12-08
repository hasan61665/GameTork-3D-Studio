package com.gametork.studio;
import java.util.*;
/** Real xatlas charts, packed into one texture; UVs remain per input corner. */
final class UvAtlas {
 final int size,pad,chartCount; final float[] uv; final boolean[] boundary;
 static {System.loadLibrary("tork_xatlas");}
 private static native float[] unwrap(float[] vertices,int[] triangles,int size);
 static native void requestCancel();
 UvAtlas(int s,int p,int c,float[] u,boolean[] b){size=s;pad=p;chartCount=c;uv=u;boundary=b;}
 static void check(){if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();}
 static long edge(int a,int b){return ((long)Math.min(a,b)<<32)|(Math.max(a,b)&0xffffffffL);}
 static UvAtlas build(Mesh m,int size){
  check();int n=m.triangles.length;
  if(n==0||n%3!=0||size<512||size>4096)throw new IllegalArgumentException("Geçersiz UV girdisi.");
  float[] result=unwrap(m.xyz,m.triangles,size);check();
  if(result==null||result.length!=2+3*n)throw new IllegalStateException("xatlas geçerli UV oluşturamadı.");
  int chartCount=(int)result[0],pad=(int)result[1];
  if(chartCount<1||pad<0)throw new IllegalStateException("Geçersiz atlas.");
  float[] uv=new float[2*n];int[] ids=new int[n];boolean[] boundary=new boolean[n];Arrays.fill(boundary,true);
  for(int i=0;i<n;i++){float u=result[2+i*3],v=result[3+i*3];if(!Float.isFinite(u)||!Float.isFinite(v)||u<0||u>1||v<0||v>1)throw new IllegalStateException("UV koordinatı atlas dışında.");uv[2*i]=u;uv[2*i+1]=v;ids[i]=(int)result[4+i*3];}
  // A shared edge within a chart has the same pair of output vertex indices.
  // At a real seam xatlas duplicates vertices, so both sides remain white.
  HashMap<Long,Integer> first=new HashMap<>();for(int i=0;i<n;i++){if((i&4095)==0)check();int j=i/3*3+(i+1)%3;long key=edge(ids[i],ids[j]);Integer old=first.putIfAbsent(key,i);if(old!=null){boundary[old]=false;boundary[i]=false;}}
  return new UvAtlas(size,pad,chartCount,uv,boundary);
 }
}