package com.gametork.studio;
public class AtlasTest {
 public static void main(String[] args){
  int n=30;float[] p=new float[3*(n+1)*(n+1)];int[] t=new int[n*n*6];int k=0;
  for(int y=0;y<=n;y++)for(int x=0;x<=n;x++){int v=3*(y*(n+1)+x);p[v]=x/(float)n;p[v+1]=y/(float)n;p[v+2]=0;}
  for(int y=0;y<n;y++)for(int x=0;x<n;x++){int a=y*(n+1)+x,b=a+1,c=a+n+1,d=c+1;t[k++]=a;t[k++]=b;t[k++]=d;t[k++]=a;t[k++]=d;t[k++]=c;}
  UvAtlas a=UvAtlas.build(new Mesh(p,t),1024);int seam=0;for(boolean b:a.boundary)if(b)seam++;
  if(a.chartCount!=1)throw new AssertionError("Planar 1800-face sheet should be one chart, got "+a.chartCount);
  if(seam!=4*n)throw new AssertionError("Internal triangulation became seams: "+seam);
  for(float u:a.uv)if(!Float.isFinite(u)||u<0||u>1)throw new AssertionError("UV bounds");
  System.out.println("xatlas regression: 1800 triangles, "+a.chartCount+" chart, "+seam+" boundary edges");
 }
}