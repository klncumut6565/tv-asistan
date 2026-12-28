# Graph Report - tv-asistan  (2026-12-28)

## Corpus Check
- 166 files · ~147,713 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 14 file(s) not represented in the graph (top: .xml 5, (none) 4, .bat 2)

## Summary
- 2435 nodes · 6149 edges · 127 communities (71 shown, 56 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 261 edges (avg confidence: 0.88)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `742451f1`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- KaynakTest
- GeminiLive
- TelefonKoprusu
- .degerlendir
- .bul
- .normal
- UygulamaNotlariTest
- MainActivity
- Cihaz.kt
- Adb
- PrimeKart
- .bitmap
- AsistanServisi
- Panel
- Oynatici
- Panel.kt
- .getir
- lg.js
- paket.js
- GorselGezgin.kt
- KanalListesiPenceresi.kt
- 6. Öneri ayrıntıları: yöntem, izin, uyumluluk
- test
- jobs
- Kasa
- .ayristir
- GestureResultCallback
- FutbolApi
- KutuKisayol
- Test
- pages.yml
- Uzak
- with
- with
- .geldi
- Bellek
- HizliKomutTest
- BaglantiSecici.kt
- Uygulamalar
- SozlesmeTest
- EkranBirlestir
- arastirma.js
- CleanYourTV → Jülide (tv-asistan) Entegrasyon Raporu
- AsistanAsistan.kt
- Oturum
- GoogleGezgini
- app.js
- Arastirmaci.kt
- Test
- KanalOcr
- .ayristir
- MetinKomut
- CihazTepkisi
- OynatmaKilidi
- Kutu
- DinlemeKapisiTest.kt
- .kanalAc
- DOKUNULMAZLAR (açık istek olmadan değişmez)
- YouTubeSeciciTest
- DusukSes
- KonusmaTesti
- steps
- TvPlusKlavye
- with
- Kaynak
- .getir
- Dokunulmaması gerekenler
- AsistanServisi.kt
- Baglam
- .suruyor
- .istendiMi
- Oturum Özeti — 27.10 → 01.11.2026
- with
- Oturum Özeti — 6–10 Kasım 2026
- Üçüncü Taraf Bildirimleri
- Jülide — LG webOS sürümü
- OcrSatir
- .coz
- TarayiciAdiTest.kt
- apk.yml
- araclar.js
- KonusmaTesti.kt
- tv-temizlik.sh
- vercel.json
- davranis.yml
- Guncelleme
- AramaSaglayicilari.kt
- KutuModuTest.kt
- Araclar
- AracYonlendirici
- Uyandirma
- AracYonlendiriciTest
- FilmYonlendirmeTest
- Mikrofon
- UzakSessizlikTest.kt
- .bildirimler
- ArastirmaciAnahtarTest.kt
- Guncelleme.kt
- .reddet
- KanalRakamKilidi
- Mod
- Oturum Özeti — 2026-12-11
- Degerlendirilmis
- SessizCikis
- KanalHafizasiTest
- TvPlusAdiTest.kt
- TV Asistan
- Baglam
- .bildirimler
- Durum
- Mimari
- env
- model
- TakeScreenshotCallback

## God Nodes (most connected - your core abstractions)
1. `Araclar` - 200 edges
2. `AsistanServisi` - 93 edges
3. `FutbolApi` - 40 edges
4. `MainActivity` - 35 edges
5. `Adb` - 29 edges
6. `GeminiLive` - 25 edges
7. `GoogleGezgini` - 24 edges
8. `KaynakTest` - 24 edges
9. `istek()` - 24 edges
10. `Oynatici` - 23 edges

## Surprising Connections (you probably didn't know these)
- `F8 — Uygulama kategorileri · P2` --references--> `Uyg`  [INFERRED]
  docs/CLEANYOURTV_ENTEGRASYON_RAPORU.md → app/src/main/java/com/siam/tvasistan/Uygulamalar.kt
- `Araç sayısı azaltıldı (53 → 14 üst araç) ve talimat kısaldı` --references--> `AracYonlendirici`  [INFERRED]
  docs/OTURUM_OZETI_2026-12-11.md → app/src/main/java/com/siam/tvasistan/AracYonlendirici.kt
- `Çalışma akışı (her değişiklikte)` --references--> `Araclar`  [INFERRED]
  AGENTS.md → app/src/main/java/com/siam/tvasistan/Araclar.kt
- `F2 — `tv_kapat` / `uyku_zamanlayicisi` · P1` --references--> `Araclar`  [INFERRED]
  docs/CLEANYOURTV_ENTEGRASYON_RAPORU.md → app/src/main/java/com/siam/tvasistan/Araclar.kt
- `Mimari` --references--> `Araclar`  [INFERRED]
  README.md → app/src/main/java/com/siam/tvasistan/Araclar.kt

## Import Cycles
- None detected.

## Communities (127 total, 56 thin omitted)

### Community 1 - "GeminiLive"
Cohesion: 0.09
Nodes (6): GeminiLive, Dinleyici, WebSocketListener, KaliciHata, KotaHatasi, kotaMi()

### Community 2 - "TelefonKoprusu"
Cohesion: 0.10
Nodes (4): AnahtarKurulum, Ayarlar, TelefonKoprusu, WebSocketListener

### Community 3 - ".degerlendir"
Cohesion: 0.07
Nodes (12): GorevOlcumu, Kayit, iptalSozuMu(), SozDenetcisi, AracKaydi, Ihlal, TestKosucusu, Sonuc (+4 more)

### Community 4 - ".bul"
Cohesion: 0.17
Nodes (9): OdakBulucu, Durum, BELIRSIZ, BULUNDU, DEGISMEDI, SAYFA_DEGISTI, Kutu, Sonuc (+1 more)

### Community 8 - "MainActivity"
Cohesion: 0.07
Nodes (15): Karekod, MainActivity, Kategori, KUMANDA, SES, SISTEM, TV, UYGULAMALAR (+7 more)

### Community 9 - "Cihaz.kt"
Cohesion: 0.05
Nodes (15): Cihaz, Girisler, Giris, Kanallar, Kanal, AcilisAlici, ServisOnarim, background_color (+7 more)

### Community 10 - "Adb"
Cohesion: 0.08
Nodes (4): Adb, Hata, Mesaj, Uyku

### Community 11 - "PrimeKart"
Cohesion: 0.08
Nodes (10): primeKartlari(), PrimeKart, Kart, Kutu, Secim, Yazi, ProfilHizli, Yazi (+2 more)

### Community 12 - ".bitmap"
Cohesion: 0.07
Nodes (17): KartSonuc, ACILDI, OLMADI, UCRETLI, OdakKaydi, ProfilHizliSonuc, EKRAN_YOK, OLMADI (+9 more)

### Community 14 - "Panel"
Cohesion: 0.09
Nodes (6): Panel, KureKatmani, Halka, Kivilcim, Parcacik, NumaraKatmani

### Community 16 - "Panel.kt"
Cohesion: 0.06
Nodes (4): Imlec, Mod, EL, FARE

### Community 18 - "lg.js"
Cohesion: 0.11
Nodes (33): ac(), adresAc(), baglan(), baslat(), bildirim(), enter(), giris(), girisDegistir() (+25 more)

### Community 19 - "paket.js"
Cohesion: 0.14
Nodes (32): at(), b(), ce(), constructor(), decrypt(), destroy(), digest(), digestInto() (+24 more)

### Community 20 - "GorselGezgin.kt"
Cohesion: 0.09
Nodes (33): Kalıcı kurallar (tekrarlanan hatalardan), aciklama(), Dogrulama, dogrulanamadiSonucu(), Eylem, Bekle, Kaydir, OgeTikla (+25 more)

### Community 22 - "6. Öneri ayrıntıları: yöntem, izin, uyumluluk"
Cohesion: 0.11
Nodes (12): 6. Öneri ayrıntıları: yöntem, izin, uyumluluk, F10 — TV'nin bir kerelik temizliği · P3, F11 / F12, F1 — `cihaz_durumu` aracı · P1, F2 — `tv_kapat` / `uyku_zamanlayicisi` · P1, F3 — Servis kendini onarma (`ServisOnarim`, YENİ) · P1, F4 — Vestel korumalı paketler ve canlı TV ipucu · P1 (cihaz doğrulamasından sonra), F5 — Ayar sayfalarını açma · P1 (+4 more)

### Community 23 - "test"
Cohesion: 0.17
Nodes (12): test, vakalar, on, workflow_dispatch, default, description, options, type (+4 more)

### Community 24 - "jobs"
Cohesion: 0.40
Nodes (5): runs-on, jobs, derle, kontrol, runs-on

### Community 26 - ".ayristir"
Cohesion: 0.19
Nodes (10): FilmKaynagi, Film, Fragman, Karar, Abonelik, Izlenemez, TvPlus, Ucretsiz (+2 more)

### Community 29 - "FutbolApi"
Cohesion: 0.11
Nodes (7): FutbolApi, Kayit, Kontrol, Mac, Olay, Sira, FutbolApiTest

### Community 33 - "pages.yml"
Cohesion: 0.08
Nodes (25): concurrency, cancel-in-progress, group, name, url, jobs, yayinla, name (+17 more)

### Community 34 - "Uzak"
Cohesion: 0.16
Nodes (6): Uzak, Model, Yapilandirma, SesTercihiTest, UzakSesTest, 2.2 Sesli komut akışı

### Community 35 - "with"
Cohesion: 0.09
Nodes (22): jobs, yansit, name, on, push, workflow_dispatch, permissions, contents (+14 more)

### Community 36 - "with"
Cohesion: 0.09
Nodes (22): jobs, paketle, name, on, push, workflow_dispatch, runs-on, steps (+14 more)

### Community 37 - ".geldi"
Cohesion: 0.10
Nodes (12): AracIzleme, Cagri, ModelSirasi, AracIzlemeTest, ModelSirasiTest, Açık işler, Dokunulmaması gerekenler, Kararlar ve notlar (+4 more)

### Community 38 - "Bellek"
Cohesion: 0.20
Nodes (7): Bellek, Kayit, Sonuc, Eklendi, Reddedildi, Tazelendi, BellekTest

### Community 39 - "HizliKomutTest"
Cohesion: 0.07
Nodes (13): AGENTS.md — tv-asistan (Jülide), Proje özeti, Push ve rapor, Regresyon kontrol listesi, Test komutları, Çalışma akışı (her değişiklikte), HizliKomut, Komut (+5 more)

### Community 40 - "BaglantiSecici.kt"
Cohesion: 0.12
Nodes (6): BaglantiSecici, Baglanti, CerceveView, BaglantiYonu, Kutu, BaglantiYonuTest

### Community 41 - "Uygulamalar"
Cohesion: 0.14
Nodes (5): SistemPaketleri, Uygulamalar, Uyg, 2.3 Mevcut araçlar (yeniden önerilmeyecek), Mevcut dosyalar (depoda var)

### Community 43 - "EkranBirlestir"
Cohesion: 0.16
Nodes (8): EkranBirlestir, Karar, AGAC_VE_OCR, SADECE_AGAC, SADECE_OCR, Kutu, Yazi, EkranBirlestirTest

### Community 44 - "arastirma.js"
Cohesion: 0.23
Nodes (18): alanAdi(), anaMetin(), arastir(), benzerlik(), birimBul(), ddg(), doviz(), erisimTesti() (+10 more)

### Community 45 - "CleanYourTV → Jülide (tv-asistan) Entegrasyon Raporu"
Cohesion: 0.12
Nodes (15): 10. Değiştirilmesi gerekebilecek dosyalar, 1. Yönetici özeti, 3.1 Toshiba / Vestel saha notları (`examples/toshiba-cosmos-android-tv/debloat.txt`), 3.2 Aşama 0 — Toshiba 50UA3D63DT doğrulama sonuçları (27.10.2026, ADB), 3. CleanYourTV'nin önemli dosyaları ve işlevleri, 4. Mimari ve teknoloji karşılaştırması, 5. Entegre edilebilir özellikler tablosu, 7.1 Lisans (gerçek dosyaya göre) (+7 more)

### Community 46 - "AsistanAsistan.kt"
Cohesion: 0.19
Nodes (4): AsistanAsistan, AsistanOturum, AsistanOturumServisi, AsistanTanima

### Community 47 - "Oturum"
Cohesion: 0.20
Nodes (8): ayarlar(), b64ToPcm(), baglam(), cal(), Oturum, sesDogrula(), sustur(), tercihliSes()

### Community 48 - "GoogleGezgini"
Cohesion: 0.16
Nodes (3): GoogleGezgini, Sonuc, GoogleGezginiTest

### Community 49 - "app.js"
Cohesion: 0.30
Nodes (14): anahtarDurumu(), anahtarKurulumu(), b64(), b64Coz(), baslat(), bitir(), durum(), gunluk() (+6 more)

### Community 51 - "Test"
Cohesion: 0.22
Nodes (3): GezginHakemTest, GezginIptalTest, GezginOgeTest

### Community 52 - "KanalOcr"
Cohesion: 0.29
Nodes (4): KanalOcr, Satir, Yazi, KanalOcrTest

### Community 54 - ".ayristir"
Cohesion: 0.31
Nodes (3): GeminiArama, Sonuc, GeminiAramaTest

### Community 55 - "MetinKomut"
Cohesion: 0.11
Nodes (8): AracKorumasi, MetinKomut, KotaHatasi, ModelYok, Sonuc, AracKorumasiSonucTest, AracKorumasiTest, MetinKomutGecmisTest

### Community 56 - "CihazTepkisi"
Cohesion: 0.26
Nodes (3): CihazTepkisi, Kayit, CihazTepkisiTest

### Community 58 - "Kutu"
Cohesion: 0.37
Nodes (3): TvPlusFare, Kutu, TvPlusFareTest

### Community 62 - "YouTubeSeciciTest"
Cohesion: 0.08
Nodes (9): AgYeniden, YouTubeBulucu, Video, YouTubeSecici, Aday, ProfilKarari, AgYenidenTest, YouTubeBulucuTest (+1 more)

### Community 65 - "steps"
Cohesion: 0.18
Nodes (11): steps, GEMINI_TEST_ANAHTARI, GEMINI_TEST_MODELI, GEMINI_TEST_VAKALAR, RAPOR, SINIF, env, if (+3 more)

### Community 67 - "with"
Cohesion: 0.18
Nodes (14): steps, steps, name, run, shell, uses, with, distribution (+6 more)

### Community 68 - "Kaynak"
Cohesion: 0.19
Nodes (3): Arastirmaci, Kayit, Kaynak

### Community 70 - ".getir"
Cohesion: 0.33
Nodes (3): WebAlici, EngelHatasi, Yanit

### Community 71 - "Dokunulmaması gerekenler"
Cohesion: 0.15
Nodes (10): DinlemeKapisi, Yol, GEMINI, YEREL, Açık işler, Dokunulmaması gerekenler, Kararlar, Oturum Özeti — 2026-12-07 (+2 more)

### Community 73 - "Baglam"
Cohesion: 0.33
Nodes (6): Baglam, ABONELIK, DIGER, SPOTIFY, TARAYICI, YOUTUBE

### Community 76 - "Oturum Özeti — 27.10 → 01.11.2026"
Cohesion: 0.33
Nodes (5): Açık işler / sonraki adımlar, Kararlar, Oturum Özeti — 27.10 → 01.11.2026, Tamamlananlar (Android / Toshiba 50UA3D63DT, son sürüm v0.1.86), webOS (PEAQ PTV32WH-3026A, webOS 23) — webos/ klasörü, Android'den bağımsız

### Community 77 - "with"
Cohesion: 0.33
Nodes (6): with, distribution, if-no-files-found, java-version, name, path

### Community 78 - "Oturum Özeti — 6–10 Kasım 2026"
Cohesion: 0.40
Nodes (4): Açık işler / TV'de doğrulanacaklar, Kararlar, Oturum Özeti — 6–10 Kasım 2026, Tamamlananlar (hepsi main'de, CI yeşil)

### Community 79 - "Üçüncü Taraf Bildirimleri"
Cohesion: 0.40
Nodes (4): CleanYourTV, Vosk, ZXing (core), Üçüncü Taraf Bildirimleri

### Community 80 - "Jülide — LG webOS sürümü"
Cohesion: 0.40
Nodes (4): Bilinen sınırlar, Jülide — LG webOS sürümü, Kurulum (bir kez), Neler çalışır

### Community 81 - "OcrSatir"
Cohesion: 0.30
Nodes (7): adaySatiri(), OcrAday, ocrAdaylari(), ocrOlc(), OcrSatir, odakAdaydaMi(), GorselGezginOcrTest

### Community 82 - ".coz"
Cohesion: 0.28
Nodes (3): KanalArama, Sonuc, KanalAramaTest

### Community 84 - "apk.yml"
Cohesion: 0.20
Nodes (7): name, on, push, workflow_dispatch, permissions, contents, branches

### Community 86 - "KonusmaTesti.kt"
Cohesion: 0.22
Nodes (3): DavranisTesti, GunlukKotaDoldu, Sonuc

### Community 94 - "davranis.yml"
Cohesion: 0.33
Nodes (5): runs-on, timeout-minutes, jobs, davranis, name

### Community 96 - "AramaSaglayicilari.kt"
Cohesion: 0.28
Nodes (7): AramaSaglayici, BingRss, ddgAyristir(), DuckDuckGo, enc(), rssAyristir(), Vikipedi

### Community 106 - ".bildirimler"
Cohesion: 0.47
Nodes (3): AracTanimi, P, Araç sayısı azaltıldı (53 → 14 üst araç) ve talimat kısaldı

### Community 111 - "Mod"
Cohesion: 0.22
Nodes (9): Mod, BAGLANIYOR, BEKLIYOR, BILGI, DINLIYOR, HATA, ISLEM, KONUSUYOR (+1 more)

### Community 112 - "Oturum Özeti — 2026-12-11"
Cohesion: 0.17
Nodes (8): GezginOdakTest, Açık işler, Genel ajan — 1. aşama (11.12.2026 öğleden önce, push onayı bekliyor), Görsel gezgin düzeltmeleri (odak, basış, bekleme), Kararlar, Oturum Özeti — 2026-12-11, Tamamlananlar (commit), TV'de doğrulanacaklar

### Community 113 - "Degerlendirilmis"
Cohesion: 0.11
Nodes (18): Aday, Degerlendirilmis, IcerikDurumu, ALINDI, ALINMADI, BASARISIZ, ENGELLI, KISMI (+10 more)

### Community 114 - "SessizCikis"
Cohesion: 0.20
Nodes (6): SessizCikis, Açık işler / sonraki adımlar, Cihaz gerçekleri (Toshiba 50UA3D63DT), MİKROFON — kesin teşhis, Oturum Özeti — 26/27.10.2026, Tamamlanan işler

### Community 118 - "TV Asistan"
Cohesion: 0.29
Nodes (7): Bilinen sınırlar, Derleme, Güncellemeler, İlk ayar (TV'de), İlk testte kontrol edilecekler, TV Asistan, TV'ye kurulum

### Community 119 - "Baglam"
Cohesion: 0.50
Nodes (4): Baglam, DIGER, TARAYICI, YOUTUBE

### Community 120 - ".bildirimler"
Cohesion: 0.50
Nodes (3): 2.1 Teknoloji ve mimari, 2.4 Olmayan yetenekler (doğrulandı), 2. Mevcut TV Asistanının doğrulanmış yetenekleri

### Community 121 - "Durum"
Cohesion: 0.50
Nodes (4): Durum, BAGLANIYOR, BOSTA, DINLIYOR

### Community 122 - "Mimari"
Cohesion: 0.31
Nodes (3): pcmRms(), SesKapisi, Mimari

### Community 123 - "env"
Cohesion: 0.50
Nodes (4): IMZA_DOSYASI, IMZA_KEYSTORE_B64, IMZA_SIFRE, env

### Community 124 - "model"
Cohesion: 0.50
Nodes (4): model, default, description, required

## Knowledge Gaps
- **63 isolated node(s):** `YOUTUBE`, `TARAYICI`, `DIGER`, `ACILDI`, `UCRETLI` (+58 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 417 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Araclar` connect `Araclar` to `TelefonKoprusu`, `.degerlendir`, `JSONObject`, `.normal`, `UygulamaNotlariTest`, `Adb`, `PrimeKart`, `.bitmap`, `AsistanServisi`, `Panel.kt`, `KanalListesiPenceresi.kt`, `6. Öneri ayrıntıları: yöntem, izin, uyumluluk`, `Test`, `Bellek`, `HizliKomutTest`, `BaglantiSecici.kt`, `Uygulamalar`, `EkranBirlestir`, `OynatmaKilidi`, `.kanalAc`, `Baglam`, `KanalRakamKilidi`, `.bildirimler`, `Mimari`?**
  _High betweenness centrality (0.259) - this node is a cross-community bridge._
- **Are the 13 inferred relationships involving `Araclar` (e.g. with `Çalışma akışı (her değişiklikte)` and `Adb`) actually correct?**
  _`Araclar` has 13 INFERRED edges - model-reasoned connections that need verification._
- **What connects `YOUTUBE`, `TARAYICI`, `DIGER` to the rest of the system?**
  _63 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `GeminiLive` be split into smaller, more focused modules?**
  _Cohesion score 0.08826945412311266 - nodes in this community are weakly interconnected._
- **Why does `AsistanServisi` connect `AsistanServisi` to `GeminiLive`, `TelefonKoprusu`, `.degerlendir`, `JSONObject`, `Cihaz.kt`, `Adb`, `.bitmap`, `Panel`, `Oynatici`, `6. Öneri ayrıntıları: yöntem, izin, uyumluluk`, `.aracCagrisi`, `Uzak`, `HizliKomutTest`, `Uygulamalar`, `MetinKomut`, `CihazTepkisi`, `AsistanServisi.kt`, `Guncelleme`, `Araclar`, `Uyandirma`, `Mikrofon`, `SessizCikis`, `.bildirimler`, `Durum`, `Mimari`?**
  _High betweenness centrality (0.188) - this node is a cross-community bridge._
- **Are the 6 inferred relationships involving `AsistanServisi` (e.g. with `AracKorumasi` and `CihazTepkisi`) actually correct?**
  _`AsistanServisi` has 6 INFERRED edges - model-reasoned connections that need verification._
- **Should `TelefonKoprusu` be split into smaller, more focused modules?**
  _Cohesion score 0.10160427807486631 - nodes in this community are weakly interconnected._