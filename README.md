# Oto Başlat – Android

Telefon yeniden başladığında, kullanıcının seçtiği uygulamaları sırayla otomatik açar.

## Özellikler
- Yüklü tüm uygulamaları ikonlarıyla listeler, arama yapılabilir
- İstenen uygulamalar işaretlenir; **seçim sırası = açılış sırası**
- Açılıştan sonra ilk bekleme süresi ve uygulamalar arası süre ayarlanabilir
- "Şimdi test et" düğmesi ile yeniden başlatmadan denenebilir
- İzin verilmemişse uygulama açılmaz, bunun yerine dokununca açan bir bildirim gösterilir
- Xiaomi, Huawei, Oppo, Vivo, Samsung vb. cihazların otomatik başlatma ekranına kısayol
- Harici kütüphane yok, Android 5.0 (API 21) – Android 14+ destekli

## APK nasıl derlenir

**Yol 1 – GitHub (bilgisayara bir şey kurmadan):**
1. GitHub'da yeni bir repo açın ve bu klasördeki her şeyi yükleyin (`.github` klasörü dahil).
2. **Actions** sekmesinde "APK Derle" işi otomatik çalışır (~3-5 dk).
3. Bittiğinde işin sayfasında **OtoBaslat-apk** dosyasını indirin, içindeki `app-release.apk`'yı telefona kurun.

**Yol 2 – Android Studio:** klasörü *Open* ile açın → *Build > Build APK(s)*.

## Telefonda ilk kurulum (önemli)
Uygulamayı açın ve sırayla:
1. **Diğer uygulamaların üzerinde gösterme** iznini verin – Android 10 ve sonrası bu izin olmadan arka plandan uygulama açılmasına izin vermez.
2. **Pil optimizasyonunu kapatın.**
3. **Otomatik başlatma** düğmesiyle cihazın kendi ayarına gidip "Oto Başlat"ı açık konuma getirin (Xiaomi/Huawei/Oppo/Vivo'da zorunlu).
4. Açılacak uygulamaları işaretleyin, **Şimdi test et** ile deneyin, sonra telefonu yeniden başlatın.

Not: Telefon şifreliyse, uygulamalar ekran kilidi ilk kez açıldıktan sonra başlar (Android bu sinyali o zaman gönderir).
