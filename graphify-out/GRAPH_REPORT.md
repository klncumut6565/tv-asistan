# Graph Report - tv-asistan  (2026-12-27)

## Corpus Check
- 166 files · ~147,636 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 14 file(s) not represented in the graph (top: .xml 5, (none) 4, .bat 2)

## Summary
- 2433 nodes · 6144 edges · 125 communities (70 shown, 55 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 261 edges (avg confidence: 0.88)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `75e44c43`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- KaynakTest
- GeminiLive
- TelefonKoprusu
- .degerlendir
- .bul
- Araclar
- UygulamaNotlariTest
- MainActivity
- Cihaz.kt
- Adb
- PrimeKart
- .bitmap
- AsistanServisi
- Panel
- Oynatici
- .getir
- lg.js
- paket.js
- GorselGezgin.kt
- .profilHizliSec
- 6. Öneri ayrıntıları: yöntem, izin, uyumluluk
- test
- jobs
- Kasa.kt
- .ayristir
- Araclar.kt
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
- BaglantiSecici
- .normal
- SozlesmeTest
- EkranBirlestir
- arastirma.js
- CleanYourTV → Jülide (tv-asistan) Entegrasyon Raporu
- AsistanAsistan.kt
- Oturum
- GoogleGezgini
- app.js
- ModelSirasi
- Test
- .ayristir
- MetinKomut
- CihazTepkisi
- OynatmaKilidi
- GeminiLive.kt
- DinlemeKapisiTest.kt
- .kanalAc
- MikrofonServisi.kt
- YouTubeSeciciTest
- DusukSes
- KonusmaTesti
- steps
- TvPlusKlavye
- with
- Kaynak
- .getir
- SesKapisi
- EkranGoruntusu.kt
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
- AracYonlendirici
- Uyandirma
- AracYonlendiriciTest
- FilmYonlendirmeTest
- UzakSessizlikTest.kt
- .bildirimler
- .arastir
- Guncelleme.kt
- .reddet
- KanalRakamKilidi
- Mod
- GezginOdakTest
- IcerikDurumu
- Test
- TvPlusAdiTest.kt
- UzakSesTest.kt
- Baglam
- KanitDuzeyi
- Durum
- env
- model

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
- `Görsel gezgin düzeltmeleri (odak, basış, bekleme)` --references--> `GezginOdakTest`  [INFERRED]
  docs/OTURUM_OZETI_2026-12-11.md → app/src/test/java/com/siam/tvasistan/GezginOdakTest.kt
- `Araç sayısı azaltıldı (53 → 14 üst araç) ve talimat kısaldı` --references--> `AracYonlendirici`  [INFERRED]
  docs/OTURUM_OZETI_2026-12-11.md → app/src/main/java/com/siam/tvasistan/AracYonlendirici.kt
- `Çalışma akışı (her değişiklikte)` --references--> `Araclar`  [INFERRED]
  AGENTS.md → app/src/main/java/com/siam/tvasistan/Araclar.kt
- `F2 — `tv_kapat` / `uyku_zamanlayicisi` · P1` --references--> `Araclar`  [INFERRED]
  docs/CLEANYOURTV_ENTEGRASYON_RAPORU.md → app/src/main/java/com/siam/tvasistan/Araclar.kt

## Import Cycles
- None detected.

## Communities (125 total, 55 thin omitted)

### Community 3 - ".degerlendir"
Cohesion: 0.07
Nodes (12): GorevOlcumu, Kayit, iptalSozuMu(), SozDenetcisi, AracKaydi, Ihlal, TestKosucusu, Sonuc (+4 more)

### Community 4 - ".bul"
Cohesion: 0.11
Nodes (12): TvPlusFare, Kutu, OdakBulucu, Durum, BELIRSIZ, BULUNDU, DEGISMEDI, SAYFA_DEGISTI (+4 more)

### Community 6 - "Araclar"
Cohesion: 0.09
Nodes (4): Araclar, Numarali, OdakKaydi, Oge

### Community 8 - "MainActivity"
Cohesion: 0.07
Nodes (16): AnahtarKurulum, Karekod, MainActivity, Kategori, KUMANDA, SES, SISTEM, TV (+8 more)

### Community 9 - "Cihaz.kt"
Cohesion: 0.06
Nodes (15): Cihaz, Girisler, Giris, Kanallar, Kanal, AcilisAlici, ServisOnarim, background_color (+7 more)

### Community 10 - "Adb"
Cohesion: 0.08
Nodes (4): Adb, Hata, Mesaj, Uyku

### Community 11 - "PrimeKart"
Cohesion: 0.10
Nodes (11): primeKartlari(), KanalOcr, Satir, Yazi, PrimeKart, Kart, Kutu, Secim (+3 more)

### Community 12 - ".bitmap"
Cohesion: 0.09
Nodes (12): KartSonuc, ACILDI, OLMADI, UCRETLI, EkranGoruntusu, Sonuc, Ayni, Hata (+4 more)

### Community 13 - "AsistanServisi"
Cohesion: 0.12
Nodes (3): AsistanServisi, 2.1 Teknoloji ve mimari, F2 — `tv_kapat` / `uyku_zamanlayicisi` · P1

### Community 14 - "Panel"
Cohesion: 0.09
Nodes (6): Panel, KureKatmani, Halka, Kivilcim, Parcacik, NumaraKatmani

### Community 15 - "Oynatici"
Cohesion: 0.07
Nodes (12): Mikrofon, AudioRecordingCallback, Oynatici, pcmRms(), sesSeviyesi(), SessizCikis, Açık işler / sonraki adımlar, Cihaz gerçekleri (Toshiba 50UA3D63DT) (+4 more)

### Community 18 - "lg.js"
Cohesion: 0.11
Nodes (33): ac(), adresAc(), baglan(), baslat(), bildirim(), enter(), giris(), girisDegistir() (+25 more)

### Community 19 - "paket.js"
Cohesion: 0.14
Nodes (32): at(), b(), ce(), constructor(), decrypt(), destroy(), digest(), digestInto() (+24 more)

### Community 20 - "GorselGezgin.kt"
Cohesion: 0.09
Nodes (33): Kalıcı kurallar (tekrarlanan hatalardan), aciklama(), Dogrulama, dogrulanamadiSonucu(), Eylem, Bekle, Kaydir, OgeTikla (+25 more)

### Community 21 - ".profilHizliSec"
Cohesion: 0.14
Nodes (7): ProfilHizliSonuc, EKRAN_YOK, OLMADI, SECILDI, ProfilHizli, Yazi, ProfilHizliTest

### Community 22 - "6. Öneri ayrıntıları: yöntem, izin, uyumluluk"
Cohesion: 0.12
Nodes (11): 6. Öneri ayrıntıları: yöntem, izin, uyumluluk, F10 — TV'nin bir kerelik temizliği · P3, F11 / F12, F1 — `cihaz_durumu` aracı · P1, F3 — Servis kendini onarma (`ServisOnarim`, YENİ) · P1, F4 — Vestel korumalı paketler ve canlı TV ipucu · P1 (cihaz doğrulamasından sonra), F5 — Ayar sayfalarını açma · P1, F6 — HDMI / kaynak değiştirme · P2 (+3 more)

### Community 23 - "test"
Cohesion: 0.17
Nodes (12): test, vakalar, on, workflow_dispatch, default, description, options, type (+4 more)

### Community 24 - "jobs"
Cohesion: 0.40
Nodes (5): runs-on, jobs, derle, kontrol, runs-on

### Community 26 - ".ayristir"
Cohesion: 0.19
Nodes (10): FilmKaynagi, Film, Fragman, Karar, Abonelik, Izlenemez, TvPlus, Ucretsiz (+2 more)

### Community 28 - "Araclar.kt"
Cohesion: 0.12
Nodes (5): GestureResultCallback, Imlec, Mod, EL, FARE

### Community 29 - "FutbolApi"
Cohesion: 0.11
Nodes (7): FutbolApi, Kayit, Kontrol, Mac, Olay, Sira, FutbolApiTest

### Community 33 - "pages.yml"
Cohesion: 0.08
Nodes (25): concurrency, cancel-in-progress, group, name, url, jobs, yayinla, name (+17 more)

### Community 34 - "Uzak"
Cohesion: 0.32
Nodes (5): Ayarlar, Uzak, Model, Yapilandirma, 2.2 Sesli komut akışı

### Community 35 - "with"
Cohesion: 0.09
Nodes (22): jobs, yansit, name, on, push, workflow_dispatch, permissions, contents (+14 more)

### Community 36 - "with"
Cohesion: 0.09
Nodes (22): jobs, paketle, name, on, push, workflow_dispatch, runs-on, steps (+14 more)

### Community 37 - ".geldi"
Cohesion: 0.30
Nodes (3): AracIzleme, Cagri, AracIzlemeTest

### Community 38 - "Bellek"
Cohesion: 0.20
Nodes (7): Bellek, Kayit, Sonuc, Eklendi, Reddedildi, Tazelendi, BellekTest

### Community 39 - "HizliKomutTest"
Cohesion: 0.06
Nodes (14): AGENTS.md — tv-asistan (Jülide), Proje özeti, Push ve rapor, Regresyon kontrol listesi, Test komutları, Çalışma akışı (her değişiklikte), HizliKomut, Komut (+6 more)

### Community 40 - "BaglantiSecici"
Cohesion: 0.10
Nodes (8): Runnable, BaglantiSecici, Baglanti, CerceveView, BaglantiYonu, Kutu, KanalListesiPenceresi, BaglantiYonuTest

### Community 41 - ".normal"
Cohesion: 0.12
Nodes (5): SistemPaketleri, Uygulamalar, Uyg, 2.3 Mevcut araçlar (yeniden önerilmeyecek), Mevcut dosyalar (depoda var)

### Community 43 - "EkranBirlestir"
Cohesion: 0.16
Nodes (8): EkranBirlestir, Karar, AGAC_VE_OCR, SADECE_AGAC, SADECE_OCR, Kutu, Yazi, EkranBirlestirTest

### Community 44 - "arastirma.js"
Cohesion: 0.23
Nodes (18): alanAdi(), anaMetin(), arastir(), benzerlik(), birimBul(), ddg(), doviz(), erisimTesti() (+10 more)

### Community 45 - "CleanYourTV → Jülide (tv-asistan) Entegrasyon Raporu"
Cohesion: 0.08
Nodes (24): 10. Değiştirilmesi gerekebilecek dosyalar, 1. Yönetici özeti, 2.4 Olmayan yetenekler (doğrulandı), 2. Mevcut TV Asistanının doğrulanmış yetenekleri, 3.1 Toshiba / Vestel saha notları (`examples/toshiba-cosmos-android-tv/debloat.txt`), 3.2 Aşama 0 — Toshiba 50UA3D63DT doğrulama sonuçları (27.10.2026, ADB), 3. CleanYourTV'nin önemli dosyaları ve işlevleri, 4. Mimari ve teknoloji karşılaştırması (+16 more)

### Community 46 - "AsistanAsistan.kt"
Cohesion: 0.19
Nodes (4): AsistanAsistan, AsistanOturum, AsistanOturumServisi, AsistanTanima

### Community 47 - "Oturum"
Cohesion: 0.20
Nodes (8): ayarlar(), b64ToPcm(), baglam(), cal(), Oturum, sesDogrula(), sustur(), tercihliSes()

### Community 48 - "GoogleGezgini"
Cohesion: 0.15
Nodes (3): GoogleGezgini, Sonuc, GoogleGezginiTest

### Community 49 - "app.js"
Cohesion: 0.30
Nodes (14): anahtarDurumu(), anahtarKurulumu(), b64(), b64Coz(), baslat(), bitir(), durum(), gunluk() (+6 more)

### Community 51 - "Test"
Cohesion: 0.22
Nodes (3): GezginHakemTest, GezginIptalTest, GezginOgeTest

### Community 54 - ".ayristir"
Cohesion: 0.31
Nodes (3): GeminiArama, Sonuc, GeminiAramaTest

### Community 55 - "MetinKomut"
Cohesion: 0.11
Nodes (8): AracKorumasi, MetinKomut, KotaHatasi, ModelYok, Sonuc, AracKorumasiSonucTest, AracKorumasiTest, MetinKomutGecmisTest

### Community 56 - "CihazTepkisi"
Cohesion: 0.33
Nodes (3): CihazTepkisi, Kayit, CihazTepkisiTest

### Community 58 - "GeminiLive.kt"
Cohesion: 0.18
Nodes (4): WebSocketListener, KaliciHata, KotaHatasi, kotaMi()

### Community 62 - "YouTubeSeciciTest"
Cohesion: 0.08
Nodes (9): AgYeniden, YouTubeBulucu, Video, YouTubeSecici, Aday, ProfilKarari, AgYenidenTest, YouTubeBulucuTest (+1 more)

### Community 63 - "DusukSes"
Cohesion: 0.17
Nodes (9): DusukSes, DusukSesTest, Açık işler, Dokunulmaması gerekenler, Kararlar ve notlar, Oturum Özeti — 2026-12-19, Tamamlananlar (commit), TV'de doğrulanacaklar (+1 more)

### Community 65 - "steps"
Cohesion: 0.18
Nodes (11): steps, GEMINI_TEST_ANAHTARI, GEMINI_TEST_MODELI, GEMINI_TEST_VAKALAR, RAPOR, SINIF, env, if (+3 more)

### Community 67 - "with"
Cohesion: 0.18
Nodes (14): steps, steps, name, run, shell, uses, with, distribution (+6 more)

### Community 68 - "Kaynak"
Cohesion: 0.12
Nodes (9): Aday, Degerlendirilmis, Kaynak, KaynakTuru, BELIRSIZ, BIRINCIL, GUVENILIR_IKINCIL, SOSYAL (+1 more)

### Community 70 - ".getir"
Cohesion: 0.22
Nodes (4): ResmiVeri, WebAlici, EngelHatasi, Yanit

### Community 71 - "SesKapisi"
Cohesion: 0.08
Nodes (20): DOKUNULMAZLAR (açık istek olmadan değişmez), DinlemeKapisi, Yol, GEMINI, YEREL, MikrofonBaslatici, SesKapisi, Açık işler (+12 more)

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
Cohesion: 0.23
Nodes (7): AramaSaglayici, BingRss, ddgAyristir(), DuckDuckGo, enc(), rssAyristir(), Vikipedi

### Community 106 - ".bildirimler"
Cohesion: 0.47
Nodes (3): AracTanimi, P, Araç sayısı azaltıldı (53 → 14 üst araç) ve talimat kısaldı

### Community 107 - ".arastir"
Cohesion: 0.21
Nodes (3): Arastirmaci, Kayit, ArastirmaciAnahtarTest

### Community 111 - "Mod"
Cohesion: 0.22
Nodes (9): Mod, BAGLANIYOR, BEKLIYOR, BILGI, DINLIYOR, HATA, ISLEM, KONUSUYOR (+1 more)

### Community 113 - "IcerikDurumu"
Cohesion: 0.33
Nodes (6): IcerikDurumu, ALINDI, ALINMADI, BASARISIZ, ENGELLI, KISMI

### Community 119 - "Baglam"
Cohesion: 0.50
Nodes (4): Baglam, DIGER, TARAYICI, YOUTUBE

### Community 120 - "KanitDuzeyi"
Cohesion: 0.50
Nodes (4): KanitDuzeyi, GUCLU, ORTA, YETERSIZ

### Community 121 - "Durum"
Cohesion: 0.50
Nodes (4): Durum, BAGLANIYOR, BOSTA, DINLIYOR

### Community 123 - "env"
Cohesion: 0.50
Nodes (4): IMZA_DOSYASI, IMZA_KEYSTORE_B64, IMZA_SIFRE, env

### Community 124 - "model"
Cohesion: 0.50
Nodes (4): model, default, description, required

## Knowledge Gaps
- **63 isolated node(s):** `YOUTUBE`, `TARAYICI`, `DIGER`, `ACILDI`, `UCRETLI` (+58 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 417 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **55 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Araclar` connect `Araclar` to `.degerlendir`, `.bul`, `JSONObject`, `UygulamaNotlariTest`, `Adb`, `.bitmap`, `AsistanServisi`, `Oynatici`, `.profilHizliSec`, `Araclar.kt`, `Test`, `Uzak`, `Bellek`, `HizliKomutTest`, `BaglantiSecici`, `.normal`, `EkranBirlestir`, `.tvPlusIzgarayaYaz`, `OynatmaKilidi`, `.kanalAc`, `Baglam`, `.sonucuAc`, `.primeAra`, `KanalRakamKilidi`?**
  _High betweenness centrality (0.267) - this node is a cross-community bridge._
- **Are the 13 inferred relationships involving `Araclar` (e.g. with `Çalışma akışı (her değişiklikte)` and `Adb`) actually correct?**
  _`Araclar` has 13 INFERRED edges - model-reasoned connections that need verification._
- **What connects `YOUTUBE`, `TARAYICI`, `DIGER` to the rest of the system?**
  _63 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `GeminiLive` be split into smaller, more focused modules?**
  _Cohesion score 0.14130434782608695 - nodes in this community are weakly interconnected._
- **Why does `AsistanServisi` connect `AsistanServisi` to `GeminiLive`, `TelefonKoprusu`, `.degerlendir`, `JSONObject`, `Araclar`, `Adb`, `.bitmap`, `Panel`, `Oynatici`, `6. Öneri ayrıntıları: yöntem, izin, uyumluluk`, `AsistanServisi.kt`, `Uzak`, `HizliKomutTest`, `.normal`, `MetinKomut`, `CihazTepkisi`, `Guncelleme`, `Uyandirma`, `Durum`, `.gorselGonder`?**
  _High betweenness centrality (0.182) - this node is a cross-community bridge._
- **Are the 6 inferred relationships involving `AsistanServisi` (e.g. with `AracKorumasi` and `CihazTepkisi`) actually correct?**
  _`AsistanServisi` has 6 INFERRED edges - model-reasoned connections that need verification._
- **Should `TelefonKoprusu` be split into smaller, more focused modules?**
  _Cohesion score 0.12615384615384614 - nodes in this community are weakly interconnected._