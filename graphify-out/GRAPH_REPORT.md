# Graph Report - tv-asistan  (2026-12-11)

## Corpus Check
- 131 files · ~117,255 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 14 file(s) not represented in the graph (top: .xml 5, (none) 4, .bat 2)

## Summary
- 1947 nodes · 4656 edges · 103 communities (58 shown, 45 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 212 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `43bb047c`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- KaynakTest
- GeminiLive
- TelefonKoprusu
- .degerlendir
- .bul
- Araclar
- .istemMetni
- MainActivity
- log
- Adb
- .oturumBaslat
- .yakala
- AsistanServisi
- Panel
- .oturumBaslat
- Karekod.kt
- .getir
- lg.js
- paket.js
- GorselGezgin.kt
- 6. Öneri ayrıntıları: yöntem, izin, uyumluluk
- model
- steps
- .ayristir
- .durum
- KutuKisayol
- Test
- pages.yml
- KanalListesiPenceresi
- Uyandirma.kt
- with
- Araclar.kt
- Bellek
- HizliYol
- BaglantiSecici
- .normal
- SozlesmeTest
- arastirma.js
- CleanYourTV → Jülide (tv-asistan) Entegrasyon Raporu
- AsistanAsistan.kt
- Oturum
- GoogleGezgini
- app.js
- Test
- .gorevYap
- .ayristir
- AracKorumasi
- CihazTepkisi
- OynatmaKilidi
- KanitDuzeyi
- DinlemeKapisiTest.kt
- .normal
- YouTubeSeciciTest
- KanalHafizasiTest
- Mod
- steps
- with
- Degerlendirilmis
- ArastirmaciAnahtarTest.kt
- .getir
- DOKUNULMAZLAR (açık istek olmadan değişmez)
- AsistanTanima
- Baglam
- .suruyor
- Oturum Özeti — 27.10 → 01.11.2026
- with
- Oturum Özeti — 6–10 Kasım 2026
- Üçüncü Taraf Bildirimleri
- Jülide — LG webOS sürümü
- GestureResultCallback
- on
- .tarayiciAdiMi
- apk.yml
- araclar.js
- tv-temizlik.sh
- vercel.json
- davranis.yml
- .onReceive
- AramaSaglayicilari.kt
- .hdmiAdi
- Kaynak
- Uyandirma
- Mikrofon
- Arastirmaci

## God Nodes (most connected - your core abstractions)
1. `Araclar` - 158 edges
2. `AsistanServisi` - 90 edges
3. `MainActivity` - 35 edges
4. `Adb` - 26 edges
5. `KaynakTest` - 24 edges
6. `GoogleGezgini` - 24 edges
7. `istek()` - 24 edges
8. `GeminiLive` - 23 edges
9. `Bellek` - 21 edges
10. `TvArayuz` - 21 edges

## Surprising Connections (you probably didn't know these)
- `F8 — Uygulama kategorileri · P2` --references--> `Uyg`  [INFERRED]
  docs/CLEANYOURTV_ENTEGRASYON_RAPORU.md → app/src/main/java/com/siam/tvasistan/Uygulamalar.kt
- `Çalışma akışı (her değişiklikte)` --references--> `Araclar`  [INFERRED]
  AGENTS.md → app/src/main/java/com/siam/tvasistan/Araclar.kt
- `F2 — `tv_kapat` / `uyku_zamanlayicisi` · P1` --references--> `Araclar`  [INFERRED]
  docs/CLEANYOURTV_ENTEGRASYON_RAPORU.md → app/src/main/java/com/siam/tvasistan/Araclar.kt
- `Mimari` --references--> `Araclar`  [INFERRED]
  README.md → app/src/main/java/com/siam/tvasistan/Araclar.kt
- `2.1 Teknoloji ve mimari` --references--> `AsistanServisi`  [INFERRED]
  docs/CLEANYOURTV_ENTEGRASYON_RAPORU.md → app/src/main/java/com/siam/tvasistan/AsistanServisi.kt

## Import Cycles
- None detected.

## Communities (103 total, 45 thin omitted)

### Community 1 - "GeminiLive"
Cohesion: 0.05
Nodes (16): DOKUNULMAZLAR (açık istek olmadan değişmez), GeminiLive, Dinleyici, WebSocketListener, KaliciHata, KotaHatasi, kotaMi(), Kasa (+8 more)

### Community 2 - "TelefonKoprusu"
Cohesion: 0.11
Nodes (3): AnahtarKurulum, TelefonKoprusu, WebSocketListener

### Community 3 - ".degerlendir"
Cohesion: 0.12
Nodes (8): GorevOlcumu, iptalSozuMu(), SozDenetcisi, AracKaydi, Ihlal, GorevOlcumuTest, SozDenetcisiRetTest, SozDenetcisiTest

### Community 4 - ".bul"
Cohesion: 0.17
Nodes (9): OdakBulucu, Durum, BELIRSIZ, BULUNDU, DEGISMEDI, SAYFA_DEGISTI, Kutu, Sonuc (+1 more)

### Community 6 - "Araclar"
Cohesion: 0.12
Nodes (4): Araclar, Numarali, OdakKaydi, Oge

### Community 7 - ".istemMetni"
Cohesion: 0.14
Nodes (4): UygulamaNotlari, YaziTanima, Satir, UygulamaNotlariTest

### Community 8 - "MainActivity"
Cohesion: 0.07
Nodes (14): MainActivity, Kategori, KUMANDA, SES, SISTEM, TV, UYGULAMALAR, YAPAY_ZEKA (+6 more)

### Community 9 - "log"
Cohesion: 0.06
Nodes (13): Cihaz, Girisler, Giris, AcilisAlici, ServisOnarim, background_color, display, icons (+5 more)

### Community 10 - "Adb"
Cohesion: 0.09
Nodes (4): Adb, Hata, Mesaj, Uyku

### Community 12 - ".yakala"
Cohesion: 0.11
Nodes (13): Sonuc, Ayni, Hata, Siyah, Yeni, TakeScreenshotCallback, Dogrulama, noktaBul() (+5 more)

### Community 13 - "AsistanServisi"
Cohesion: 0.08
Nodes (9): AsistanServisi, Durum, BAGLANIYOR, BOSTA, DINLIYOR, Guncelleme, Surum, F2 — `tv_kapat` / `uyku_zamanlayicisi` · P1 (+1 more)

### Community 14 - "Panel"
Cohesion: 0.10
Nodes (6): Panel, KureKatmani, Halka, Kivilcim, Parcacik, NumaraKatmani

### Community 15 - ".oturumBaslat"
Cohesion: 0.09
Nodes (8): Oynatici, sesSeviyesi(), SessizCikis, Açık işler / sonraki adımlar, Cihaz gerçekleri (Toshiba 50UA3D63DT), MİKROFON — kesin teşhis, Oturum Özeti — 26/27.10.2026, Tamamlanan işler

### Community 18 - "lg.js"
Cohesion: 0.11
Nodes (33): ac(), adresAc(), baglan(), baslat(), bildirim(), enter(), giris(), girisDegistir() (+25 more)

### Community 19 - "paket.js"
Cohesion: 0.14
Nodes (32): at(), b(), ce(), constructor(), decrypt(), destroy(), digest(), digestInto() (+24 more)

### Community 20 - "GorselGezgin.kt"
Cohesion: 0.12
Nodes (23): aciklama(), Eylem, Bekle, Kaydir, OgeTikla, Tikla, Tus, Yaz (+15 more)

### Community 22 - "6. Öneri ayrıntıları: yöntem, izin, uyumluluk"
Cohesion: 0.17
Nodes (9): 6. Öneri ayrıntıları: yöntem, izin, uyumluluk, F10 — TV'nin bir kerelik temizliği · P3, F11 / F12, F1 — `cihaz_durumu` aracı · P1, F5 — Ayar sayfalarını açma · P1, F6 — HDMI / kaynak değiştirme · P2, F7 — GuardRevival (süreç diriltme) · P2, F8 — Uygulama kategorileri · P2 (+1 more)

### Community 23 - "model"
Cohesion: 0.18
Nodes (11): model, vakalar, default, description, required, on, workflow_dispatch, default (+3 more)

### Community 24 - "steps"
Cohesion: 0.16
Nodes (15): runs-on, steps, IMZA_DOSYASI, IMZA_KEYSTORE_B64, IMZA_SIFRE, jobs, derle, kontrol (+7 more)

### Community 26 - ".ayristir"
Cohesion: 0.19
Nodes (10): FilmKaynagi, Film, Fragman, Karar, Abonelik, Izlenemez, TvPlus, Ucretsiz (+2 more)

### Community 33 - "pages.yml"
Cohesion: 0.08
Nodes (25): concurrency, cancel-in-progress, group, name, url, jobs, yayinla, name (+17 more)

### Community 35 - "Uyandirma.kt"
Cohesion: 0.09
Nodes (22): jobs, yansit, name, on, push, workflow_dispatch, permissions, contents (+14 more)

### Community 36 - "with"
Cohesion: 0.09
Nodes (22): jobs, paketle, name, on, push, workflow_dispatch, runs-on, steps (+14 more)

### Community 37 - "Araclar.kt"
Cohesion: 0.15
Nodes (4): Imlec, Mod, EL, FARE

### Community 38 - "Bellek"
Cohesion: 0.20
Nodes (7): Bellek, Kayit, Sonuc, Eklendi, Reddedildi, Tazelendi, BellekTest

### Community 39 - "HizliYol"
Cohesion: 0.10
Nodes (7): Çalışma akışı (her değişiklikte), HizliKomut, Komut, HizliYol, Kayit, KanalHafizasi, HizliKomutTest

### Community 40 - "BaglantiSecici"
Cohesion: 0.20
Nodes (6): BaglantiSecici, Baglanti, CerceveView, BaglantiYonu, Kutu, BaglantiYonuTest

### Community 41 - ".normal"
Cohesion: 0.13
Nodes (6): Ayarlar, SistemPaketleri, Uygulamalar, Uyg, 2.3 Mevcut araçlar (yeniden önerilmeyecek), Mevcut dosyalar (depoda var)

### Community 42 - "SozlesmeTest"
Cohesion: 0.06
Nodes (15): AracTanimi, P, AracYonlendirici, Baglam, DIGER, TARAYICI, YOUTUBE, Cagri (+7 more)

### Community 44 - "arastirma.js"
Cohesion: 0.23
Nodes (18): alanAdi(), anaMetin(), arastir(), benzerlik(), birimBul(), ddg(), doviz(), erisimTesti() (+10 more)

### Community 45 - "CleanYourTV → Jülide (tv-asistan) Entegrasyon Raporu"
Cohesion: 0.08
Nodes (24): 10. Değiştirilmesi gerekebilecek dosyalar, 1. Yönetici özeti, 2.4 Olmayan yetenekler (doğrulandı), 2. Mevcut TV Asistanının doğrulanmış yetenekleri, 3.1 Toshiba / Vestel saha notları (`examples/toshiba-cosmos-android-tv/debloat.txt`), 3.2 Aşama 0 — Toshiba 50UA3D63DT doğrulama sonuçları (27.10.2026, ADB), 3. CleanYourTV'nin önemli dosyaları ve işlevleri, 4. Mimari ve teknoloji karşılaştırması (+16 more)

### Community 46 - "AsistanAsistan.kt"
Cohesion: 0.27
Nodes (4): AsistanAsistan, AsistanOturum, AsistanOturumServisi, 2.1 Teknoloji ve mimari

### Community 47 - "Oturum"
Cohesion: 0.20
Nodes (8): ayarlar(), b64ToPcm(), baglam(), cal(), Oturum, sesDogrula(), sustur(), tercihliSes()

### Community 48 - "GoogleGezgini"
Cohesion: 0.13
Nodes (3): GoogleGezgini, Sonuc, GoogleGezginiTest

### Community 49 - "app.js"
Cohesion: 0.30
Nodes (14): anahtarDurumu(), anahtarKurulumu(), b64(), b64Coz(), baslat(), bitir(), durum(), gunluk() (+6 more)

### Community 51 - "Test"
Cohesion: 0.24
Nodes (3): GezginHakemTest, GezginIptalTest, GezginOgeTest

### Community 54 - ".ayristir"
Cohesion: 0.31
Nodes (3): GeminiArama, Sonuc, GeminiAramaTest

### Community 55 - "AracKorumasi"
Cohesion: 0.11
Nodes (13): AGENTS.md — tv-asistan (Jülide), Kalıcı kurallar (tekrarlanan hatalardan), Proje özeti, Push ve rapor, Regresyon kontrol listesi, Test komutları, AracKorumasi, MetinKomut (+5 more)

### Community 56 - "CihazTepkisi"
Cohesion: 0.33
Nodes (3): CihazTepkisi, Kayit, CihazTepkisiTest

### Community 58 - "KanitDuzeyi"
Cohesion: 0.50
Nodes (4): KanitDuzeyi, GUCLU, ORTA, YETERSIZ

### Community 60 - ".normal"
Cohesion: 0.14
Nodes (4): Kanallar, Kanal, KutuModu, F4 — Vestel korumalı paketler ve canlı TV ipucu · P1 (cihaz doğrulamasından sonra)

### Community 62 - "YouTubeSeciciTest"
Cohesion: 0.09
Nodes (9): AgYeniden, YouTubeBulucu, Video, YouTubeSecici, Aday, ProfilKarari, AgYenidenTest, YouTubeBulucuTest (+1 more)

### Community 64 - "Mod"
Cohesion: 0.22
Nodes (9): Mod, BAGLANIYOR, BEKLIYOR, BILGI, DINLIYOR, HATA, ISLEM, KONUSUYOR (+1 more)

### Community 65 - "steps"
Cohesion: 0.22
Nodes (9): steps, GEMINI_TEST_ANAHTARI, GEMINI_TEST_MODELI, GEMINI_TEST_VAKALAR, env, if, name, run (+1 more)

### Community 67 - "with"
Cohesion: 0.25
Nodes (8): with, distribution, files, java-version, make_latest, name, path, tag_name

### Community 68 - "Degerlendirilmis"
Cohesion: 0.13
Nodes (14): Aday, Degerlendirilmis, IcerikDurumu, ALINDI, ALINMADI, BASARISIZ, ENGELLI, KISMI (+6 more)

### Community 70 - ".getir"
Cohesion: 0.21
Nodes (4): ResmiVeri, WebAlici, EngelHatasi, Yanit

### Community 71 - "DOKUNULMAZLAR (açık istek olmadan değişmez)"
Cohesion: 0.05
Nodes (21): DinlemeKapisi, Yol, GEMINI, YEREL, MikrofonBaslatici, MikrofonServisi, GezginOdakTest, Açık işler (+13 more)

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

### Community 82 - "on"
Cohesion: 0.50
Nodes (4): on, push, workflow_dispatch, branches

### Community 84 - "apk.yml"
Cohesion: 0.32
Nodes (3): name, permissions, contents

### Community 94 - "davranis.yml"
Cohesion: 0.33
Nodes (5): runs-on, timeout-minutes, jobs, davranis, name

### Community 96 - "AramaSaglayicilari.kt"
Cohesion: 0.28
Nodes (7): AramaSaglayici, BingRss, ddgAyristir(), DuckDuckGo, enc(), rssAyristir(), Vikipedi

## Knowledge Gaps
- **54 isolated node(s):** `YOUTUBE`, `TARAYICI`, `DIGER`, `YOUTUBE`, `SPOTIFY` (+49 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 383 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **45 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Araclar` connect `Araclar` to `GeminiLive`, `.sonucuAc`, `KanalListesiPenceresi`, `JSONObject`, `Araclar.kt`, `HizliYol`, `Bellek`, `.normal`, `Adb`, `Baglam`, `.oturumBaslat`, `AsistanServisi`, `BaglantiSecici`, `.istemMetni`, `.gorevYap`, `OynatmaKilidi`, `.normal`, `.baslat`?**
  _High betweenness centrality (0.229) - this node is a cross-community bridge._
- **Are the 12 inferred relationships involving `Araclar` (e.g. with `Çalışma akışı (her değişiklikte)` and `Adb`) actually correct?**
  _`Araclar` has 12 INFERRED edges - model-reasoned connections that need verification._
- **What connects `YOUTUBE`, `TARAYICI`, `DIGER` to the rest of the system?**
  _54 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `GeminiLive` be split into smaller, more focused modules?**
  _Cohesion score 0.0547945205479452 - nodes in this community are weakly interconnected._
- **Why does `AsistanServisi` connect `AsistanServisi` to `GeminiLive`, `TelefonKoprusu`, `.degerlendir`, `Araclar`, `Adb`, `.oturumBaslat`, `Panel`, `.oturumBaslat`, `6. Öneri ayrıntıları: yöntem, izin, uyumluluk`, `AsistanServisi.kt`, `.durum`, `HizliYol`, `.normal`, `AsistanAsistan.kt`, `.gorevYap`, `AracKorumasi`, `CihazTepkisi`, `Uyandirma`, `Mikrofon`?**
  _High betweenness centrality (0.195) - this node is a cross-community bridge._
- **Are the 6 inferred relationships involving `AsistanServisi` (e.g. with `AracKorumasi` and `CihazTepkisi`) actually correct?**
  _`AsistanServisi` has 6 INFERRED edges - model-reasoned connections that need verification._
- **Should `TelefonKoprusu` be split into smaller, more focused modules?**
  _Cohesion score 0.10752688172043011 - nodes in this community are weakly interconnected._