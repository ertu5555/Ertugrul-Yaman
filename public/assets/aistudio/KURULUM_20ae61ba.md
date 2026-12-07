# HasWave Android (Kotlin) Kurulum Rehberi

1. Bilgisayarına **Android Studio** kur (ücretsiz).
2. Bu `HasWaveAndroid.zip` dosyasını bir klasöre çıkar.
3. Android Studio'da **File → Open** diyerek `HasWaveAndroid` klasörünü seç.
4. Sağ altta Gradle senkronizasyonu bittiğinde üst menüden:
   **Build → Build Bundle(s) / APK(s) → Build APK(s)** yoluna tıkla.
5. Oluşan `app/build/outputs/apk/debug/app-debug.apk` dosyasını telefonuna veya tabletine atıp kur.
6. Uygulamayı ilk açtığında:
   - **Ev İçi Adres:** `http://HA_IP_ADRESIN:8123`
   - **Uzaktan Adres:** `https://SENIN_ADRESIN.ui.nabu.casa`
   - **API Token:** Home Assistant profilinden aldığın Uzun Ömürlü Erişim Anahtarı
   yazıp **Kaydet ve Başlat**'a dokun. Evde Wi-Fi'dan yerel IP'ye, dışarıda otomatik Nabu Casa'ya bağlanır.
