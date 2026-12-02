# Ezan Vakti (Android)

Modern, reklamsız ve çevrimdışı çalışma destekli **Namaz Vakitleri, Sesli Kur'an-ı Kerim, Kıble Pusulası ve İslami Rehber** Android uygulaması. Jetpack Compose ve Material 3 ile geliştirilmiştir; **Türkçe** ve **Almanca (Deutsch)** dil desteğine sahiptir.

---

## Öne Çıkan Özellikler

* **Çift Sunuculu Diyanet Uyumlu Namaz Vakitleri & Yıllık İmsakiye:** Otomatik GPS konum takibi, tek adımda hızlı şehir/ilçe arama, haritadan konum seçimi veya hiyerarşik liste seçimi ile **1 yıllık çevrimdışı (offline)** namaz vakitleri, ay seçicili İmsakiye, özel **Ramazan İmsakiyesi** sekmesi ve geri sayım sayacı.
* **Ezan & Vakit Alarmları:** Vaktinde veya vakitten önce hatırlatma bildirimleri, farklı makam seçenekleri (Sabâ, Rast, Hicaz, Segâh, Uşşak), uygulama içi tek dokunuşla veya ses tuşuyla kolay susturma.
* **Sabit Bildirim Paneli & Ana Ekran Widget'ı:** Bildirim çekmecesinde ve ana ekranda anlık vakit takibi.
* **Kelime Vurgulu Sesli Kur'an-ı Kerim:** Sure ve Cüz bazlı okuma, çoklu hafız seçeneği, kelime bazlı senkronize sesli takip, meal/okunuş yazı boyutu ayarları ve çevrimdışı (offline) ses indirme / SAF klasör geri yükleme desteği.
* **Hassas Kıble Pusulası:** Manyetik sapma (declination) düzeltmeli canlı sensör pusulası ve GPS kapalıyken seçili ilçenin gerçek koordinatlarıyla yedek hesaplama.
* **Yakınımdaki Camiler, Mescitler & Rota Çizimi:** Önbellekli OpenStreetMap, çoklu Overpass ve OSRM altyapısıyla çevredeki cami ve mescitleri (kat bilgisi dahil) harita üzerinde görme, yaya/araç rotası çizme ve tek tuşla Google Haritalar kısayolu.
* **Dini Bilgiler & Araçlar:**
  * Sesli **Esma-ül Hüsna** (99 İsim ve anlamları)
  * **Zikirmatik** (Tur takibi, ses/titreşim geri bildirimi ve özel zikir ekleme)
  * Kategorili **Dualar** rehberi ve paylaşım
  * **Miladi – Hicri Takvim** dönüştürücü ve ay evresi görünümü
  * **Dini Günler ve Geceler** takvimi
  * Uygulama içi PDF okuyuculu **İslami Kütüphane**

---

## Teknoloji Yığını (Tech Stack)

* **Dil & UI:** Kotlin, Jetpack Compose, Material 3
* **Mimari:** MVVM + Clean Architecture (Repository & UseCase katmanları)
* **Bağımlılık Enjeksiyonu:** Dagger Hilt
* **Yerel Veri:** Room Database, Jetpack DataStore (Preferences), WorkManager
* **Ağ:** Retrofit 2, OkHttp, Kotlinx Serialization
* **Medya:** AndroidX Media3 (ExoPlayer & MediaSessionService)
* **Harita & Konum:** OSMDroid (OpenStreetMap), Google Play Services Location

---

## Kurulum ve Derleme

1. Depoyu klonlayın:
   ```bash
   git clone https://github.com/YamanHarami/EzanVakti.git
   cd EzanVakti
   ```
2. Projeyi **Android Studio** (JDK 17 veya JDK 21 yapılandırmasıyla) ile açın.
3. Komut satırından Debug APK derlemek ve birim testlerini çalıştırmak için:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   *(Not: Telif hakları nedeniyle harici ezan MP3 ses dosyaları depoya dahil edilmemiştir; varsayılan olarak sistem alarm/bildirim sesi kullanılır. Özel ezan MP3 dosyaları yerel olarak `app/src/main/res/raw/` dizinine eklenebilir.)*

---

## Lisans ve Telif Bilgilendirmesi

* Uygulamanın kaynak kodları [MIT Lisansı](LICENSE) altında lisanslanmıştır.
* Uygulama içinde yer alan ezan ses kayıtları, Kur'an tilavetleri ve dış bağlantılar üzerinden erişilen PDF eserlerin telif ve kullanım hakları ilgili okuyuculara, müelliflere ve yayınevlerine aittir. Harita verileri © OpenStreetMap katkıda bulunanlarına aittir.

**Geliştirici & Tasarım:** Celal Osmanbaş
