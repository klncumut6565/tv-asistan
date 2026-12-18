# Graph Report - tv-asistan  (2026-12-18)

## Corpus Check
- 135 files · ~122,869 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 14 file(s) not represented in the graph (top: .xml 5, (none) 4, .bat 2)

## Summary
- 2024 nodes · 4886 edges · 107 communities (59 shown, 48 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 215 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `c4497e87`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- KaynakTest
- GeminiLive
- TelefonKoprusu
- .degerlendir
- .bul
- .ogeler
- .istemMetni
- MainActivity
- Cihaz.kt
- Adb
- SesKapisi
- EkranGoruntusu.kt
- AsistanServisi
- Panel
- Oynatici
- KanalListesiPenceresi.kt
- .getir
- lg.js
- paket.js
- GorselGezgin.kt
- 6. Öneri ayrıntıları: yöntem, izin, uyumluluk
- model
- steps
- .ayristir
- Panel.kt
- FutbolApi
- log
- KutuKisayol
- Test
- pages.yml
- Uzak
- with
- with
- Mod
- Bellek
- HizliKomutTest
- BaglantiSecici
- Uygulamalar
- AracYonlendirici
- .canliTvPaketi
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
- GeminiLive.kt
- DinlemeKapisiTest
- .normal
- MikrofonServisi.kt
- YouTubeSeciciTest
- KanalHafizasiTest
- SessizCikis
- steps
- with
- Degerlendirilmis
- YaziTanima.kt
- .getir
- Oturum Özeti — 2026-12-11
- MikrofonBaslatici
- Baglam
- .suruyor
- .istendiMi
- Oturum Özeti — 27.10 → 01.11.2026
- with
- Oturum Özeti — 6–10 Kasım 2026
- Üçüncü Taraf Bildirimleri
- Jülide — LG webOS sürümü
- GestureResultCallback
- on
- TarayiciAdiTest.kt
- apk.yml
- araclar.js
- DOKUNULMAZLAR (açık istek olmadan değişmez)
- tv-temizlik.sh
- vercel.json
- davranis.yml
- Guncelleme
- AramaSaglayicilari.kt
- KutuModuTest.kt
- Araclar
- Kaynak
- Uyandirma
- Mimari
- Dokunulmaması gerekenler
- Mikrofon
- UzakSessizlikTest.kt
- .arastir

## God Nodes (most connected - your core abstractions)
1. `Araclar` - 160 edges
2. `AsistanServisi` - 91 edges
3. `MainActivity` - 35 edges
4. `FutbolApi` - 29 edges
5. `Adb` - 26 edges
6. `GoogleGezgini` - 24 edges
7. `KaynakTest` - 24 edges
8. `istek()` - 24 edges
9. `GeminiLive` - 23 edges
10. `Bellek` - 21 edges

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

## Communities (107 total, 48 thin omitted)

### Community 2 - "TelefonKoprusu"
Cohesion: 0.13
Nodes (4): AnahtarKurulum, Ayarlar, TelefonKoprusu, WebSocketListener

### Community 3 - ".degerlendir"
Cohesion: 0.08
Nodes (10): Runnable, GorevOlcumu, iptalSozuMu(), KanalListesiPenceresi, SozDenetcisi, AracKaydi, Ihlal, GorevOlcumuTest (+2 more)

### Community 4 - ".bul"
Cohesion: 0.17
Nodes (9): OdakBulucu, Durum, BELIRSIZ, BULUNDU, DEGISMEDI, SAYFA_DEGISTI, Kutu, Sonuc (+1 more)

### Community 8 - "MainActivity"
Cohesion: 0.09
Nodes (14): MainActivity, Kategori, KUMANDA, SES, SISTEM, TV, UYGULAMALAR, YAPAY_ZEKA (+6 more)

### Community 9 - "Cihaz.kt"
Cohesion: 0.08
Nodes (11): Cihaz, AcilisAlici, ServisOnarim, background_color, display, icons, lang, name (+3 more)

### Community 10 - "Adb"
Cohesion: 0.09
Nodes (4): Adb, Hata, Mesaj, Uyku

### Community 12 - "EkranGoruntusu.kt"
Cohesion: 0.11
Nodes (9): EkranGoruntusu, Sonuc, Ayni, Hata, Siyah, Yeni, TakeScreenshotCallback, noktaBul() (+1 more)

### Community 13 - "AsistanServisi"
Cohesion: 0.08
Nodes (7): AsistanServisi, Durum, BAGLANIYOR, BOSTA, DINLIYOR, F2 — `tv_kapat` / `uyku_zamanlayicisi` · P1, F3 — Servis kendini onarma (`ServisOnarim`, YENİ) · P1

### Community 14 - "Panel"
Cohesion: 0.07
Nodes (15): Panel, KureKatmani, Halka, Kivilcim, Parcacik, Mod, BAGLANIYOR, BEKLIYOR (+7 more)

### Community 18 - "lg.js"
Cohesion: 0.11
Nodes (33): ac(), adresAc(), baglan(), baslat(), bildirim(), enter(), giris(), girisDegistir() (+25 more)

### Community 19 - "paket.js"
Cohesion: 0.14
Nodes (32): at(), b(), ce(), constructor(), decrypt(), destroy(), digest(), digestInto() (+24 more)

### Community 20 - "GorselGezgin.kt"
Cohesion: 0.09
Nodes (31): Kalıcı kurallar (tekrarlanan hatalardan), aciklama(), Dogrulama, dogrulanamadiSonucu(), Eylem, Bekle, Kaydir, OgeTikla (+23 more)

### Community 22 - "6. Öneri ayrıntıları: yöntem, izin, uyumluluk"
Cohesion: 0.15
Nodes (10): 6. Öneri ayrıntıları: yöntem, izin, uyumluluk, F10 — TV'nin bir kerelik temizliği · P3, F11 / F12, F1 — `cihaz_durumu` aracı · P1, F4 — Vestel korumalı paketler ve canlı TV ipucu · P1 (cihaz doğrulamasından sonra), F5 — Ayar sayfalarını açma · P1, F6 — HDMI / kaynak değiştirme · P2, F7 — GuardRevival (süreç diriltme) · P2 (+2 more)

### Community 23 - "model"
Cohesion: 0.18
Nodes (11): model, vakalar, default, description, required, on, workflow_dispatch, default (+3 more)

### Community 24 - "steps"
Cohesion: 0.16
Nodes (15): runs-on, steps, IMZA_DOSYASI, IMZA_KEYSTORE_B64, IMZA_SIFRE, jobs, derle, kontrol (+7 more)

### Community 26 - ".ayristir"
Cohesion: 0.19
Nodes (10): FilmKaynagi, Film, Fragman, Karar, Abonelik, Izlenemez, TvPlus, Ucretsiz (+2 more)

### Community 29 - "FutbolApi"
Cohesion: 0.12
Nodes (6): FutbolApi, Kayit, Kontrol, Mac, Olay, FutbolApiTest

### Community 33 - "pages.yml"
Cohesion: 0.08
Nodes (25): concurrency, cancel-in-progress, group, name, url, jobs, yayinla, name (+17 more)

### Community 34 - "Uzak"
Cohesion: 0.17
Nodes (6): Uzak, Model, Yapilandirma, SesTercihiTest, UzakSesTest, 2.2 Sesli komut akışı

### Community 35 - "with"
Cohesion: 0.09
Nodes (22): jobs, yansit, name, on, push, workflow_dispatch, permissions, contents (+14 more)

### Community 36 - "with"
Cohesion: 0.09
Nodes (22): jobs, paketle, name, on, push, workflow_dispatch, runs-on, steps (+14 more)

### Community 37 - "Mod"
Cohesion: 0.67
Nodes (3): Mod, EL, FARE

### Community 38 - "Bellek"
Cohesion: 0.20
Nodes (7): Bellek, Kayit, Sonuc, Eklendi, Reddedildi, Tazelendi, BellekTest

### Community 39 - "HizliKomutTest"
Cohesion: 0.07
Nodes (13): AGENTS.md — tv-asistan (Jülide), Proje özeti, Push ve rapor, Regresyon kontrol listesi, Test komutları, Çalışma akışı (her değişiklikte), HizliKomut, Komut (+5 more)

### Community 40 - "BaglantiSecici"
Cohesion: 0.13
Nodes (6): BaglantiSecici, Baglanti, CerceveView, BaglantiYonu, Kutu, BaglantiYonuTest

### Community 41 - "Uygulamalar"
Cohesion: 0.17
Nodes (5): SistemPaketleri, Uygulamalar, Uyg, 2.3 Mevcut araçlar (yeniden önerilmeyecek), Mevcut dosyalar (depoda var)

### Community 42 - "AracYonlendirici"
Cohesion: 0.06
Nodes (15): AracTanimi, P, AracYonlendirici, Baglam, DIGER, TARAYICI, YOUTUBE, Cagri (+7 more)

### Community 43 - ".canliTvPaketi"
Cohesion: 0.18
Nodes (4): Girisler, Giris, Kanallar, Kanal

### Community 44 - "arastirma.js"
Cohesion: 0.23
Nodes (18): alanAdi(), anaMetin(), arastir(), benzerlik(), birimBul(), ddg(), doviz(), erisimTesti() (+10 more)

### Community 45 - "CleanYourTV → Jülide (tv-asistan) Entegrasyon Raporu"
Cohesion: 0.08
Nodes (24): 10. Değiştirilmesi gerekebilecek dosyalar, 1. Yönetici özeti, 2.4 Olmayan yetenekler (doğrulandı), 2. Mevcut TV Asistanının doğrulanmış yetenekleri, 3.1 Toshiba / Vestel saha notları (`examples/toshiba-cosmos-android-tv/debloat.txt`), 3.2 Aşama 0 — Toshiba 50UA3D63DT doğrulama sonuçları (27.10.2026, ADB), 3. CleanYourTV'nin önemli dosyaları ve işlevleri, 4. Mimari ve teknoloji karşılaştırması (+16 more)

### Community 46 - "AsistanAsistan.kt"
Cohesion: 0.18
Nodes (5): AsistanAsistan, AsistanOturum, AsistanOturumServisi, AsistanTanima, 2.1 Teknoloji ve mimari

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

### Community 54 - ".ayristir"
Cohesion: 0.31
Nodes (3): GeminiArama, Sonuc, GeminiAramaTest

### Community 55 - "AracKorumasi"
Cohesion: 0.14
Nodes (7): AracKorumasi, MetinKomut, KotaHatasi, ModelYok, Sonuc, AracKorumasiSonucTest, AracKorumasiTest

### Community 56 - "CihazTepkisi"
Cohesion: 0.33
Nodes (3): CihazTepkisi, Kayit, CihazTepkisiTest

### Community 58 - "GeminiLive.kt"
Cohesion: 0.28
Nodes (4): WebSocketListener, KaliciHata, KotaHatasi, kotaMi()

### Community 62 - "YouTubeSeciciTest"
Cohesion: 0.10
Nodes (9): AgYeniden, YouTubeBulucu, Video, YouTubeSecici, Aday, ProfilKarari, AgYenidenTest, YouTubeBulucuTest (+1 more)

### Community 64 - "SessizCikis"
Cohesion: 0.20
Nodes (6): SessizCikis, Açık işler / sonraki adımlar, Cihaz gerçekleri (Toshiba 50UA3D63DT), MİKROFON — kesin teşhis, Oturum Özeti — 26/27.10.2026, Tamamlanan işler

### Community 65 - "steps"
Cohesion: 0.22
Nodes (9): steps, GEMINI_TEST_ANAHTARI, GEMINI_TEST_MODELI, GEMINI_TEST_VAKALAR, env, if, name, run (+1 more)

### Community 67 - "with"
Cohesion: 0.25
Nodes (8): with, distribution, files, java-version, make_latest, name, path, tag_name

### Community 68 - "Degerlendirilmis"
Cohesion: 0.10
Nodes (18): Aday, Degerlendirilmis, IcerikDurumu, ALINDI, ALINMADI, BASARISIZ, ENGELLI, KISMI (+10 more)

### Community 70 - ".getir"
Cohesion: 0.21
Nodes (4): ResmiVeri, WebAlici, EngelHatasi, Yanit

### Community 71 - "Oturum Özeti — 2026-12-11"
Cohesion: 0.17
Nodes (8): GezginOdakTest, Açık işler, Genel ajan — 1. aşama (11.12.2026 öğleden önce, push onayı bekliyor), Görsel gezgin düzeltmeleri (odak, basış, bekleme), Kararlar, Oturum Özeti — 2026-12-11, Tamamlananlar (commit), TV'de doğrulanacaklar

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

### Community 86 - "DOKUNULMAZLAR (açık istek olmadan değişmez)"
Cohesion: 0.29
Nodes (6): DOKUNULMAZLAR (açık istek olmadan değişmez), DinlemeKapisi, Yol, GEMINI, YEREL, Dokunulmaması gerekenler

### Community 94 - "davranis.yml"
Cohesion: 0.33
Nodes (5): runs-on, timeout-minutes, jobs, davranis, name

### Community 96 - "AramaSaglayicilari.kt"
Cohesion: 0.28
Nodes (7): AramaSaglayici, BingRss, ddgAyristir(), DuckDuckGo, enc(), rssAyristir(), Vikipedi

### Community 103 - "Dokunulmaması gerekenler"
Cohesion: 0.33
Nodes (5): Açık işler, Dokunulmaması gerekenler, Kararlar, Oturum Özeti — 2026-12-07, TV'de doğrulanacaklar

### Community 107 - ".arastir"
Cohesion: 0.26
Nodes (3): Arastirmaci, Kayit, ArastirmaciAnahtarTest

## Knowledge Gaps
- **54 isolated node(s):** `YOUTUBE`, `TARAYICI`, `DIGER`, `YOUTUBE`, `SPOTIFY` (+49 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 386 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **48 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Araclar` connect `Araclar` to `TelefonKoprusu`, `.degerlendir`, `JSONObject`, `.ogeler`, `.istemMetni`, `Adb`, `EkranGoruntusu.kt`, `AsistanServisi`, `.ekranImzasi`, `Panel.kt`, `Bellek`, `HizliKomutTest`, `BaglantiSecici`, `Uygulamalar`, `.gorevYap`, `OynatmaKilidi`, `.normal`, `YaziTanima.kt`, `Baglam`, `Mimari`?**
  _High betweenness centrality (0.225) - this node is a cross-community bridge._
- **Are the 12 inferred relationships involving `Araclar` (e.g. with `Çalışma akışı (her değişiklikte)` and `Adb`) actually correct?**
  _`Araclar` has 12 INFERRED edges - model-reasoned connections that need verification._
- **What connects `YOUTUBE`, `TARAYICI`, `DIGER` to the rest of the system?**
  _54 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `GeminiLive` be split into smaller, more focused modules?**
  _Cohesion score 0.08067226890756303 - nodes in this community are weakly interconnected._
- **Why does `AsistanServisi` connect `AsistanServisi` to `GeminiLive`, `TelefonKoprusu`, `.degerlendir`, `JSONObject`, `Adb`, `Panel`, `Oynatici`, `6. Öneri ayrıntıları: yöntem, izin, uyumluluk`, `AsistanServisi.kt`, `Uzak`, `HizliKomutTest`, `Uygulamalar`, `AsistanAsistan.kt`, `.gorevYap`, `AracKorumasi`, `CihazTepkisi`, `.normal`, `SessizCikis`, `Guncelleme`, `Araclar`, `Uyandirma`, `Mimari`, `Mikrofon`?**
  _High betweenness centrality (0.182) - this node is a cross-community bridge._
- **Are the 6 inferred relationships involving `AsistanServisi` (e.g. with `AracKorumasi` and `CihazTepkisi`) actually correct?**
  _`AsistanServisi` has 6 INFERRED edges - model-reasoned connections that need verification._
- **Should `TelefonKoprusu` be split into smaller, more focused modules?**
  _Cohesion score 0.12873563218390804 - nodes in this community are weakly interconnected._