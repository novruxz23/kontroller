# Pocket X360 — GitHub Actions ile APK + EXE

Telefonunu aynı Wi-Fi ağı üzerinden Windows PC'ye bağlayıp sanal Xbox 360 kontrolcüsü olarak kullanmanı sağlar.

Bu depo, GitHub Actions kullanarak iki dosyayı otomatik derler:

- **Android:** `app-debug.apk`
- **Windows:** `PocketX360.exe`

## GitHub'da nasıl derlenir?

1. ZIP dosyasını bilgisayarında bir klasöre çıkart.
2. Bu klasörün **içindeki tüm dosya ve klasörleri** GitHub deposunun ana dizinine yükle. Özellikle `.github/workflows/build.yml` dosyasının da yüklendiğinden emin ol. `.github` klasörü gizli görünüyorsa dosya gezgininde gizli öğeleri göster.
3. GitHub deposunda **Actions** sekmesine gir.
4. **Pocket X360 Builds** iş akışını açıp **Run workflow** düğmesine bas. `main` veya `master` dalına push yaptığında da otomatik çalışır.
5. İş akışı tamamlandığında sayfanın altındaki **Artifacts** bölümünden `PocketX360-Android-APK` ve `PocketX360-Windows-EXE` dosyalarını ayrı ayrı indir.

### Sürüm sayfasına otomatik APK ve EXE ekleme

Bir sürüm etiketi (tag) gönderdiğinde Actions iki uygulamayı derler ve ikisini GitHub Releases sayfasına ekler. Git komutları:

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub deposunda **Releases** bölümünden `app-debug.apk` ve `PocketX360.exe` dosyalarını indirebilirsin.

## Kullanım

1. Windows'ta `PocketX360.exe` dosyasını çalıştır.
2. Açılan konsoldaki PC IP adresini ve 6 haneli PIN'i not et.
3. Telefonunda Pocket X360 APK'sini kurup aç.
4. PC IP adresini ve port olarak `8765` gir.
5. Açılan kontrolcü ekranında PC'de gösterilen PIN'i yaz.
6. İki cihaz da aynı Wi-Fi ağına bağlı olmalı. Modemde istemci/AP izolasyonu kapalı olmalı.

Telefon ve PC aynı yerel ağda olmalıdır. Telefonda `localhost` yazma; `localhost` telefonun kendisini gösterir. PC'de görünen LAN IP adresini kullan.

## Kontroller ve özelleştirme

- A, B, X, Y ve D-pad
- Sol ve sağ analog
- LB, RB, LT, RT
- Start, Back, L3 ve R3
- Tuş boyutu, analog boyutu, tuş görünürlüğü ve analog ölü alanı ayarları
- PIN ile WebSocket eşleştirmesi
- Telefon bağlantısı kesilince basılı tuşları bırakma

## Önemli Windows sürücü notu

Windows'un sanal Xbox 360 kontrolcüsü görmesi için `vgamepad` ile uyumlu **ViGEmBus sürücüsü** gerekir. ViGEmBus'un orijinal projesi arşivlenmiş/emekliye ayrılmıştır. Sürücüyü yalnızca güvendiğin bir kaynaktan edinip kendi sorumluluğunda kur. Pocket X360 sürücüyü otomatik veya sessizce kurmaz. Sürücü yüklü değilse ağ bağlantısı ve telefon arayüzü çalışabilir ama Windows oyunları sanal kolu görmez.

## Derleme ayrıntıları

- Android işinde Java 17, Android SDK Platform 35 ve Gradle 8.9 kullanılır. Debug APK, Gradle tarafından otomatik debug anahtarıyla imzalanır ve Android telefona kurulabilir.
- Windows işi Windows GitHub runner üzerinde Python 3.11 ve PyInstaller ile tek dosya EXE üretir.
- GitHub Actions artefaktları 14 gün saklanır. Tag ile oluşturulan GitHub Release dosyaları release silinene kadar Releases bölümünde bulunur.
- Windows EXE, ViGEmBus sürücüsünü içermez; sürücü hedef PC'de ayrıca kurulu olmalıdır.

## Proje yapısı

```text
.github/workflows/build.yml     # APK + EXE GitHub Actions iş akışı
android-app/                    # Android uygulaması (Java + WebView)
index.html                      # Dokunmatik gamepad arayüzü
server.py                       # LAN sunucusu ve Xbox 360 sanal gamepad çıkışı
requirements.txt                # Python bağımlılıkları
build_windows.bat               # Windows'ta yerel EXE derleme
start.bat                       # Windows'ta Python ile çalıştırma
```

## Güvenlik

Bu uygulamayı yalnızca güvendiğin yerel ağda kullan. Modeminde port yönlendirme yapma ve sunucuyu doğrudan internete açma. Windows güvenlik duvarı izin sorarsa yalnızca kendi özel ağında izin ver.
"# kontroller" 
