#include <jni.h>
#include <xatlas.h>
#include <algorithm>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <memory>
#include <stdexcept>
#include <vector>
#include <mutex>
namespace {
std::atomic<bool> cancelled{false};
std::mutex unwrapMutex;
bool progress(xatlas::ProgressCategory,int,void*) {return !cancelled.load();}
void check(){if(cancelled.load())throw std::runtime_error("UV işlemi iptal edildi.");}
void fail(JNIEnv* e,const char* msg){if(!e->ExceptionCheck()){jclass c=e->FindClass("java/lang/IllegalStateException");if(c)e->ThrowNew(c,msg);}}
}
extern "C" JNIEXPORT void JNICALL Java_com_gametork_studio_UvAtlas_requestCancel(JNIEnv*,jclass){cancelled.store(true);}
extern "C" JNIEXPORT jfloatArray JNICALL Java_com_gametork_studio_UvAtlas_unwrap(JNIEnv* env,jclass,jfloatArray vertices,jintArray triangles,jint size){
 try{
  std::lock_guard<std::mutex> lock(unwrapMutex);cancelled.store(false);
  if(!vertices||!triangles||size<512||size>4096)throw std::runtime_error("Geçersiz UV girdisi.");
  const jsize nv=env->GetArrayLength(vertices),ni=env->GetArrayLength(triangles);
  if(nv<9||nv%3||ni<3||ni%3)throw std::runtime_error("Geçersiz üçgen ağı.");
  std::vector<float> pos(nv);std::vector<jint> raw(ni);env->GetFloatArrayRegion(vertices,0,nv,pos.data());env->GetIntArrayRegion(triangles,0,ni,raw.data());if(env->ExceptionCheck())return nullptr;
  std::vector<uint32_t> ind(ni);for(jsize i=0;i<ni;i++){if(raw[i]<0||raw[i]>=nv/3)throw std::runtime_error("Geçersiz yüzey indeksi.");ind[i]=static_cast<uint32_t>(raw[i]);}
  for(float f:pos)if(!std::isfinite(f))throw std::runtime_error("Geçersiz yüzey koordinatı.");
  std::unique_ptr<xatlas::Atlas,decltype(&xatlas::Destroy)> atlas(xatlas::Create(),xatlas::Destroy);
  if(!atlas)throw std::runtime_error("UV belleği ayrılamadı.");
  xatlas::SetProgressCallback(atlas.get(),progress,nullptr);
  xatlas::MeshDecl decl;decl.vertexPositionData=pos.data();decl.vertexCount=nv/3;decl.vertexPositionStride=3*sizeof(float);decl.indexData=ind.data();decl.indexCount=ni;decl.indexFormat=xatlas::IndexFormat::UInt32;
  const auto error=xatlas::AddMesh(atlas.get(),decl,1);if(error!=xatlas::AddMeshError::Success)throw std::runtime_error(xatlas::StringForEnum(error));
  xatlas::ChartOptions chart;chart.maxChartArea=0;chart.maxBoundaryLength=0;chart.maxCost=3.0f;chart.maxIterations=3;chart.normalDeviationWeight=2.0f;chart.straightnessWeight=4.0f;chart.fixWinding=true;
  xatlas::ComputeCharts(atlas.get(),chart);check();
  xatlas::PackOptions pack;pack.resolution=size;pack.texelsPerUnit=0;pack.padding=size>=2048?8:4;pack.bilinear=true;pack.blockAlign=false;pack.bruteForce=false;pack.rotateCharts=true;pack.rotateChartsToAxis=true;
  xatlas::PackCharts(atlas.get(),pack);check();
  // Keep one atlas: auto-density packing can yield a nonsquare atlas.
  // Reduce the density only if an upstream version produces multiple pages.
  for(int i=0;atlas->atlasCount>1&&i<8;i++){pack.texelsPerUnit=atlas->texelsPerUnit*0.7f;xatlas::PackCharts(atlas.get(),pack);check();}
  if(atlas->atlasCount!=1||atlas->meshCount!=1||!atlas->width||!atlas->height)throw std::runtime_error("Tek UV atlası oluşturulamadı. Doku boyutunu artırın.");
  const auto& mesh=atlas->meshes[0];if(mesh.indexCount!=static_cast<uint32_t>(ni)||!mesh.chartCount)throw std::runtime_error("UV yüzey sayısı uyuşmuyor.");
  const float scale=(size-2.0f)/static_cast<float>(std::max(atlas->width,atlas->height));const float ox=(size-atlas->width*scale)*0.5f,oy=(size-atlas->height*scale)*0.5f;
  const int pad=std::max(0,std::min(12,static_cast<int>(std::floor(pack.padding*scale))));
  std::vector<float> out(2+3*static_cast<size_t>(ni));out[0]=static_cast<float>(mesh.chartCount);out[1]=static_cast<float>(pad);
  for(jsize i=0;i<ni;i++){if((i&4095)==0)check();const auto ix=mesh.indexArray[i];if(ix>=mesh.vertexCount)throw std::runtime_error("Geçersiz xatlas indeksi.");const auto& v=mesh.vertexArray[ix];if(v.xref!=ind[i])throw std::runtime_error("UV ve model köşeleri uyuşmuyor.");if(v.atlasIndex!=0||v.chartIndex<0)throw std::runtime_error("Bazı üçgenler UV atlasına yerleştirilemedi.");const float u=(ox+v.uv[0]*scale)/size, y=(oy+v.uv[1]*scale)/size;if(!std::isfinite(u)||!std::isfinite(y)||u<0||u>1||y<0||y>1)throw std::runtime_error("Geçersiz UV koordinatı.");out[2+i*3]=u;out[3+i*3]=1.0f-y;out[4+i*3]=static_cast<float>(ix);}
  auto result=env->NewFloatArray(static_cast<jsize>(out.size()));if(result)env->SetFloatArrayRegion(result,0,static_cast<jsize>(out.size()),out.data());return result;
 }catch(const std::bad_alloc&){fail(env,"UV atlası için bellek yetersiz.");}catch(const std::exception& e){fail(env,e.what());}catch(...){fail(env,"xatlas bilinmeyen hata.");}return nullptr;
}