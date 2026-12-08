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
