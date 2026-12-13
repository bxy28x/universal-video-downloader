# Universal Video Downloader

![Build APK](https://github.com/bxy28x/universal-video-downloader/actions/workflows/build.yml/badge.svg)

Android için modern ve basit bir video indirici. Arkada **yt-dlp** ve **FFmpeg** çalışır; YouTube dahil binlerce siteyi destekler.

## Özellikler
- Açılış ekranı ve logo, koyu modern arayüz
- Link yapıştır → kalite seç (En iyi, 1080p, 720p, 480p, MP3) → indir
- Başka uygulamadan **Paylaş → Universal Video Downloader** ile link gönderme
- Video + ses otomatik birleştirilir (mp4)
- **Tarayıcıyla bul:** yt-dlp'nin bulamadığı sitelerde sayfayı açıp ağ isteklerinden `.mp4` / `.m3u8` yakalar
- **Motoru güncelle:** Bir site bozulursa yt-dlp'yi uygulama içinden güncelle
- Dosyalar `İndirilenler/UniversalVideoDownloader` klasörüne kaydedilir

## APK'yı indirme
- **Releases:** https://github.com/bxy28x/universal-video-downloader/releases
- Ya da **Actions** sekmesinde son çalıştırmadaki **universal-video-downloader-apk** dosyası.
- Kurarken "bilinmeyen kaynaklardan yükleme" izni gerekir (APK debug imzalıdır).

## Derleme
`main`'e her push'ta GitHub Actions APK üretir. Sürüm yayınlamak için:

```bash
git tag v1.2
git push origin v1.2
```

Yerelde: JDK 17 + Android SDK + Gradle 8.9 ile `gradle assembleDebug`.

## Notlar
- DRM korumalı içerikler (Netflix, Disney+ vb.) desteklenmez.
- YouTube sık değişir; çalışmazsa önce **Motoru güncelle**'ye dokun.
- APK ilk açılışta motoru kurar, birkaç saniye sürebilir. Boyut yaklaşık 100 MB'dır.
- Yalnızca indirme hakkın olan içerikler için kullan; sitelerin kullanım şartlarına uy.
