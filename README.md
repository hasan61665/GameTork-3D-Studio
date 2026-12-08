# GameTork 3D Studio — Android v0.2
Türkçe, dikey ekran, fotoğraftan 3D model üretimi. Android 9+, ARM64.
## Kullanım
Ayarlar > Seçili modeli kur. İlk model indirmesi internet gerektirir. Daha sonra fotoğrafı sohbet ekranından gönderin. TripoSR çıkarımı cihazda çalışır; görsel sunucuya gönderilmez.
INT8 433 MB, FP16 839 MB, FP32 1675 MB encoder seçenekleri ve FP32 decoder. Önceden optimize edilmiş ONNX modelleri kullanılır; depolama boyutu RAM tüketimi değildir. FP16 CPU uyumluluğu cihazdan cihaza değişebilir.
UV doku 512/1024/2048/4096. ZIP paketi model.fbx, texture.png, texture_uv.png (beyaz çizgili), uv_layout.png içerir. UV atlas ve FBX yazıcı yerel kod. Genel amaçlı sohbet modeli değildir.
## Derleme
Actions > Android APK > Artifacts > GameTork3D-debug. JDK 17, SDK 35, Gradle 8.9. Model ağırlıkları APK içine gömülmez.
Gerçek TripoSR çıkarımı ve FBX ithalatı fiziksel cihazda henüz doğrulanmadı.
## Kaynaklar
- https://github.com/VAST-AI-Research/TripoSR (MIT)
- https://huggingface.co/alegauss/modelado-models (ONNX ağırlıkları)
- https://github.com/microsoft/onnxruntime (MIT)

## v0.3 kalite güncellemesi
U2NetP arka plan kaldırma (rembg), alfa sınırlarına göre ortalama, 128/192/256 örnekleme, klasik marching cubes (PyMCubes BSD-3-Clause), küçük parçaları temizleme, Taubin yumuşatma, indeksli FBX UV, OBJ ve köşe renkli GLB karşılaştırması. Eski kullanıcılar opak fotoğraflar için Ayarlar > Seçili modeli kur üzerinden maske modelini indirir. Yüksek çözünürlük deneysel; gerçek cihaz performansı ve fotoğraf karşılaştırması doğrulanmamıştır. GLB renkli ancak UV dokulu değildir. TripoSR tek fotoğraftan arka yüzleri tahmin eder.

## v0.4 — xatlas UV
Native xatlas (MIT, pinned commit f700c7790aaa030e794b52ba7791a05c085faf0c; https://github.com/jpcy/xatlas) replaces the previous 128-face planar islands. It parametrizes connected surfaces, merges charts according to distortion, and packs them in one atlas with padding. White UV lines are drawn only on seams; clean PNG and FBX/OBJ coordinates stay aligned. The selected texture remains square (512–4096). Triangle count and actual chart count are shown in chat. Native host regression checks a planar grid of 1800 triangles produces one chart with no internal seams; Android CI builds and packages ARM64 JNI. xatlas is geometric, not semantic car-part segmentation: it does not guarantee named body panels or repair TripoSR geometry. Phone performance and real photo quality need on-device validation. The original TripoSR weights and user files are unchanged.

## v0.5
New exports are self-contained textured GLB files, no external PNG or ZIP. Existing exports preserved. SF3D experimental model downloads separately from jc-builds/sf3d-ios at 7dcf47aad6ab5f7ed5d100dfa18da671ae1649b0 with pinned-revision LFS SHA verification. Uses the port's 384x384 triplane and albedo decoder; not the original full PBR/offset pipeline. CPU/FP16 compatibility, RAM and quality unverified on Android. Stability AI Community License, Powered by Stability AI, Copyright Stability AI Ltd. Commercial use subject to registration and annual revenue conditions. TripoSR remains selectable.