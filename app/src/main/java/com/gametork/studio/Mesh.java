package com.gametork.studio;
import java.util.*;
final class Mesh {
 float[] xyz, colors; int[] triangles;
 Mesh(float[] v,int[] t){xyz=v;triangles=t;}
 static Mesh extract(float[] density,int n,float iso){
  final int[][] tet={{0,5,1,6},{0,1,2,6},{0,2,3,6},{0,3,7,6},{0,7,4,6},{0,4,5,6}};final int[][] offsets={{0,0,0},{1,0,0},{1,1,0},{0,1,0},{0,0,1},{1,0,1},{1,1,1},{0,1,1}};
  ArrayList<Float> verts=new ArrayList<>();ArrayList<Integer> tris=new ArrayList<>();HashMap<Long,Integer> edges=new HashMap<>();int[] ids=new int[8];
  for(int z=0;z<n-1;z++){if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();for(int y=0;y<n-1;y++)for(int x=0;x<n-1;x++){
   int count=0;for(int j=0;j<8;j++){int[] o=offsets[j];ids[j]=((z+o[2])*n+y+o[1])*n+x+o[0];if(density[ids[j]]>=iso)count++;}if(count==0||count==8)continue;
   for(int[] t:tet){int[] in=new int[4],out=new int[4];int a=0,b=0;for(int c:t){int id=ids[c];if(density[id]>=iso)in[a++]=id;else out[b++]=id;}if(a==0||a==4)continue;
    if(a==1||a==3){boolean inv=a==3;int[] s=inv?out:in,o=inv?in:out;int p=edge(s[0],o[0],density,n,iso,verts,edges),q=edge(s[0],o[1],density,n,iso,verts,edges),r=edge(s[0],o[2],density,n,iso,verts,edges);face(p,q,r,in[0],n,verts,tris);}
    else{int p=edge(in[0],out[0],density,n,iso,verts,edges),q=edge(in[0],out[1],density,n,iso,verts,edges),r=edge(in[1],out[0],density,n,iso,verts,edges),s=edge(in[1],out[1],density,n,iso,verts,edges);face(p,q,r,in[0],n,verts,tris);face(q,s,r,in[1],n,verts,tris);}
   }
  }}float[] v=new float[verts.size()];for(int i=0;i<v.length;i++)v[i]=verts.get(i);int[] t=new int[tris.size()];for(int i=0;i<t.length;i++)t[i]=tris.get(i);return new Mesh(v,t);
 }
 static float coord(int id,int axis,int n){int p=axis==0?id%n:axis==1?(id/n)%n:id/(n*n);return -0.87f+1.74f*p/(n-1);}
 static int edge(int a,int b,float[] d,int n,float iso,ArrayList<Float> v,HashMap<Long,Integer> map){long key=((long)Math.min(a,b)<<32)|(Math.max(a,b)&0xffffffffL);Integer old=map.get(key);if(old!=null)return old;float t=(iso-d[a])/(d[b]-d[a]);int i=v.size()/3;for(int k=0;k<3;k++)v.add(coord(a,k,n)+(coord(b,k,n)-coord(a,k,n))*t);map.put(key,i);return i;}
 static void face(int a,int b,int c,int inside,int n,ArrayList<Float> v,ArrayList<Integer> f){if(a==b||b==c||a==c)return;float ax=v.get(a*3),ay=v.get(a*3+1),az=v.get(a*3+2);float ux=v.get(b*3)-ax,uy=v.get(b*3+1)-ay,uz=v.get(b*3+2)-az;float vx=v.get(c*3)-ax,vy=v.get(c*3+1)-ay,vz=v.get(c*3+2)-az;float dot=(uy*vz-uz*vy)*(coord(inside,0,n)-ax)+(uz*vx-ux*vz)*(coord(inside,1,n)-ay)+(ux*vy-uy*vx)*(coord(inside,2,n)-az);f.add(a);f.add(dot>0?c:b);f.add(dot>0?b:c);}
 float[] normals(){float[] norm=new float[xyz.length];for(int i=0;i<triangles.length;i+=3){int a=triangles[i]*3,b=triangles[i+1]*3,c=triangles[i+2]*3;float ux=xyz[b]-xyz[a],uy=xyz[b+1]-xyz[a+1],uz=xyz[b+2]-xyz[a+2],vx=xyz[c]-xyz[a],vy=xyz[c+1]-xyz[a+1],vz=xyz[c+2]-xyz[a+2];float x=uy*vz-uz*vy,y=uz*vx-ux*vz,z=ux*vy-uy*vx;for(int j:new int[]{a,b,c}){norm[j]+=x;norm[j+1]+=y;norm[j+2]+=z;}}for(int i=0;i<norm.length;i+=3){float len=(float)Math.sqrt(norm[i]*norm[i]+norm[i+1]*norm[i+1]+norm[i+2]*norm[i+2]);if(len>0){norm[i]/=len;norm[i+1]/=len;norm[i+2]/=len;}}return norm;}
}