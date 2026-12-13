# Universal Video Downloader

![Build APK](https://github.com/bxy28x/universal-video-downloader/actions/workflows/build.yml/badge.svg)

Android için basit bir video indirici. Sayfayı uygulama içindeki tarayıcıda açar, Chrome'un Network sekmesi gibi sayfanın yaptığı istekleri izler ve bulduğu `.mp4`, `.webm`, `.m3u8` bağlantılarını listeler. Listeden dokunarak indirirsin. Dosyalar **İndirilenler** klasörüne kaydedilir.

## Kullanım
1. Uygulamayı aç, sayfa bağlantısını yapıştır ve **Git**'e dokun.
2. Gerekirse videoyu oynat.
3. Alttaki listede bulunan bağlantılara dokun, indirme başlar.

## APK'yı indirme
- **Releases:** https://github.com/bxy28x/universal-video-downloader/releases
- Ya da **Actions** sekmesinde son çalıştırmanın altındaki **universal-video-downloader-apk** dosyasını indir.
- Kurarken "bilinmeyen kaynaklardan yükleme" izni gerekir (APK debug imzalıdır).

## Kendin derleme
GitHub'a her `main` push'unda otomatik derlenir. Yeni bir sürüm yayınlamak için:

```bash
git tag v1.0
git push origin v1.0
```

Yerelde derlemek için JDK 17, Android SDK ve Gradle 8.9 gerekir:

```bash
gradle assembleDebug
```

APK `app/build/outputs/apk/debug/app-debug.apk` yoluna çıkar.

## Sınırlar
- DRM korumalı ve AES şifreli HLS akışları desteklenmez.
- DASH (`.mpd`) desteklenmez.
- HLS çıktısı `.ts` (fMP4 ise `.mp4`) olarak kaydedilir.
- Yalnızca indirme hakkın olan içerikler için kullan.
