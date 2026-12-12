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

## Ekran Görüntüleri

| Namaz Vakitleri | Kur'an-ı Kerim | Kelime Vurgulu Okuma |
| :---: | :---: | :---: |
| <img src="screenshots/01_namaz_vakitleri.jpg" width="240" alt="Namaz Vakitleri" /> | <img src="screenshots/02_kuran_listesi.jpg" width="240" alt="Kur'an-ı Kerim" /> | <img src="screenshots/03_kuran_okuma.jpg" width="240" alt="Kelime Vurgulu Okuma" /> |

| Kıble Pusulası | Yıllık & Ramazan İmsakiyesi | Yakındaki Camiler & Rota |
| :---: | :---: | :---: |
| <img src="screenshots/04_kible_pusulasi.png" width="240" alt="Kıble Pusulası" /> | <img src="screenshots/05_imsakiye.jpg" width="240" alt="İmsakiye" /> | <img src="screenshots/06_yakindaki_camiler.jpg" width="240" alt="Yakındaki Camiler" /> |

| Dini Bilgiler (1) | Dini Bilgiler (2) | Dini Günler ve Geceler |
| :---: | :---: | :---: |
| <img src="screenshots/07_dini_bilgiler_1.png" width="240" alt="Dini Bilgiler 1" /> | <img src="screenshots/08_dini_bilgiler_2.png" width="240" alt="Dini Bilgiler 2" /> | <img src="screenshots/09_dini_gunler.jpg" width="240" alt="Dini Günler" /> |

| Sesli Esma-ül Hüsna | Miladi – Hicri Takvim | İslami Kütüphane |
| :---: | :---: | :---: |
| <img src="screenshots/10_esmaul_husna.jpg" width="240" alt="Esma-ül Hüsna" /> | <img src="screenshots/11_hicri_takvim.jpg" width="240" alt="Hicri Takvim" /> | <img src="screenshots/12_kutuphane.jpg" width="240" alt="Kütüphane" /> |

| Dualar Rehberi | Zikirmatik | Ayarlar & Sistem İzinleri |
| :---: | :---: | :---: |
| <img src="screenshots/13_dualar.jpg" width="240" alt="Dualar" /> | <img src="screenshots/14_zikirmatik.jpg" width="240" alt="Zikirmatik" /> | <img src="screenshots/15_ayarlar_izinler.jpg" width="240" alt="Ayarlar" /> |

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
