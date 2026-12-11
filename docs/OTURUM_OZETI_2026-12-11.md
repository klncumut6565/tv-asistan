# Oturum Özeti — 2026-12-11

Kapsam: 8–11 Aralık. Bilgi soruları, TV kapatma, ajan mimarisi araştırması ve uygulanan iyileştirmeler.

## Tamamlananlar (commit)
- `bcf2216` v0.1.177: bilgi araştırmasında önce Gemini 2.5 Flash + Google araması (ücretsiz katman, günde 500), olmazsa eski Bing/DuckDuckGo yolu.
- `a33e634`, `122a1d3` v0.1.178: sesli yolda yerleşik Google Araması kapatıldı (`YERLESIK_ARAMA=false`; ücretsiz katmanda Live modellerde yok); bilgi soruları `internette_arastir` aracına gider.
- `cae7600` v0.1.179: `Arastirmaci.arastir` içinde önbellek anahtarı API anahtarını gölgeliyordu; Google'a yanlış anahtar gidiyordu. Düzeltildi, test eklendi.
- `46f89d4` v0.1.180: TV kapatma doğrulamalı. Kilit eyleminden 2,5 sn sonra ekran hâlâ açıksa ADB 223, sonra 26.
- **Push onayı bekleyenler** (CI derleme ve testler GEÇTİ, `03a36dd` kontrol koşusu):
  - `a60311e`: söz denetçisi, **denemeden ret** ("erişemiyorum / teknik sorun" deyip araç çağırmamak).
  - `921a891`: **`TANI gorev`** ölçüm satırı (yalnız log).
  - `8b357a2`: **sonuca duyarlı tekrar koruması** (yalnız bilgi araçları; yan etkili araçlarda eski kural).
  - `22336fd`, `900ab27`: uzun ekran görevini **"dur / vazgeç / iptal"** ile durdurma (sesli ve telefon komut kutusu).
  - `cdd5c38`: **cihaz tepkisi**. Eylemden sonraki Toast ve uyarı penceresi yazıları araç sonucuna ekleniyor; erişilebilirlik olaylarına `typeNotificationStateChanged` eklendi.
  - `571b14b`: **seçici yeniden deneme** (JustWatch, YouTube arama sayfası; yalnız geçici ağ hatası).
- Rapor: `TV_ASISTANI_AGENT_ARASTIRMASI_SONUCU.md` kullanıcıya gönderildi (repoya konmadı). İçerik: 9 projenin kaynak kod incelemesi ve 18 fikirlik Android kataloğu.

## Kararlar
- Ajan çerçevesi (LangGraph, CrewAI, ADK Java…) ve çoklu ajan EKLENMEZ. Fikirler Kotlin'de en küçük haliyle yeniden yazılır.
- Jarvis AGPL: kod alınmaz. your-friend Apache-2.0: desen alınır, kod kopyalanmaz.
- F6 (argüman denetimi) ayrıca uygulanmadı: mevcut kod zaten sınırlıyor (tus 1–10, kaydır 1–5, https-only URL, boş metin/kanal).
- F8 (yazılı yolda daraltılmış araç listesi) ERTELENDİ: yanlış sınıflandırma gereken aracı gizler. Önce `TANI gorev` ölçümü yanlış araç seçimini göstermeli.
- Bilgi sorularında ücretli model yok: kota dolunca eski ücretsiz yol çalışır.

## Açık işler
1. Yukarıdaki 7 commit için push onayı, ardından TV'de doğrulama.
2. Ölçüm: brifteki 9 komut × 10 tekrar, `adb logcat | grep "TANI gorev"` → CSV (medyan, p95, başarı, denetim ihlali).
3. Ölçüme göre P2: F8, F9 (ModelRetry), F12 (film/YouTube aşama kaydı), F13–F14 (risk düzeyi, tek tip onay), F15 (yazılı yol tamamlanma denetimi), F17 (günlük brifing).
4. Geçici dallar `tani-justwatch`, `tarayici-sonuc-acma` kullanıcı tarafından silinecek. `tarayici-sonuc-acma` CI derleme kontrolü için kullanılıyor.

## TV'de doğrulanacaklar
- "Bugün hangi maçlar var?": `TANI arama: Gemini+Google CEVAP`, `TANI gorev … tur=bilgi sonuc=tamam`.
- "Erişemedim" cevabı gelirse `TANI söz denetimi` ve ardından aracın çağrılması.
- YouTube/film görevi sürerken "dur": `TANI gezgin: kullanıcı DURDURDU`, görev bırakılır, "açtım" denmez.
  - Not: "Dur…" ile başlayan başka bir söz ("durum ne") görev sürerken söylenirse ilk parçada görevi durdurabilir (bilinen sınır).
- Giriş isteyen bir uygulama açılınca `TANI cihaz tepkisi` satırı ve doğru cevap.
- TV kapatma: `TANI uyutma` satırları.

## Dokunulmaması gerekenler
- Ses hattı: `Mikrofon`, `MikrofonServisi`, `MikrofonBaslatici`, `Oynatici`, `SesKapisi`, `DinlemeKapisi`, `GeminiLive` ses akışı, `Panel.kt`.
- `@Synchronized` gibi bir işaretin altına yeni alan eklenirken işaret fonksiyondan ayrılmamalı. Bu oturumda iki kez oldu (`MetinKomut`, `GorselGezgin`); CI yakaladı.
- Gradle konteynerde indirilemiyor: derleme/test kontrolü `tarayici-sonuc-acma` dalına `kontrol-dal.yml` ile push edilerek yapılıyor.

## Genel ajan — 1. aşama (11.12.2026 öğleden önce, push onayı bekliyor)
- Yeni araç `gorev_yap(uygulama, hedef)`: uygulamayı açar, görsel gezgin ekrana bakarak bitirir (20 adım). Özel yol yoksa ya da başarısızsa model BİR kez bunu çağırır (talimat: GENEL GÖREV).
- Gezgin talimatına genel kurallar: ekran klavyesinde tamam yok, yazılı öneri satırı kart değil, profil ekranı (tercih / tek profil / yoksa sor), dizi bölüm düğmeleri.
- Güvenlik: model `hedef_yazi` verir; tamam ya da tıklama Kirala/Satın al/Abone ol/Ödeme/Kaldır/Sil vb. ise basılmaz (`TANI gezgin güvenlik`).
- Resimli uygulama: erişilebilirlikte 12'den az yazı varsa numaralı liste verilmez (`TANI genel görev` satırı yazı sayısını gösterir).
- DEĞİŞMEDİ: ses hattı, Panel.kt, hızlı yol, film_ac, Prime/YouTube özel yolları.
- TV'de doğrulanacak: Prime'da film, TOD'da film, hiç denenmemiş bir uygulamada görev; `adb logcat | grep "TANI genel görev\|TANI gezgin"`.
- 2. aşama (uygulama notları) kullanıcı istediğinde.

## Genel ajan — 2. aşama (uygulama notları)

- Yeni `UygulamaNotlari.kt`: genel görevde (gorev_yap / ekranda_gorev) hakemin DOĞRULADIĞI başarılı yolun kısa eylem dizisi
  uygulama (paket) başına TV'de saklanır (SharedPreferences `julide_uygulama_notlari`). Uygulama başına en çok 3 yol, en çok
  30 uygulama, en eski düşer. Amazon için elle yazılmış sabit ipucu (klavye solda, kartlar sağda).
- `GorselGezgin.yurut(..., notlu = true)`: notlar görev başında bir kez okunur, istemde "yalnız İPUCU, ekran farklıysa EKRANA uy"
  diye verilir. `Sonuc.eylemler` yalnız hakem onaylı başarıda dolar; `kisaEylem` ekran yazısı taşımaz.
- Güvenlik: ekrandaki yazılar (gözlem, öğe adları) saklanmaz; yalnız eylem türleri ve kullanıcının hedef cümlesi (80 karakter).
- Prime ve YouTube özel yolları notlu çalışmaz, değişmedi. Test: `UygulamaNotlariTest`.
- TV'de doğrulanmadı.

## Görsel gezgin düzeltmeleri (odak, basış, bekleme)

- Odak: her yön tuşundan sonra önceki ve sonraki kare OdakBulucu ile karşılaştırılır; bulunan odak görüntüye YEŞİL çerçeveyle
  çizilir ve istemde "ODAK (yerel ölçüm)" satırı olarak verilir. Tuş görünür değişiklik yapmadıysa bu da söylenir. Hakem
  çerçevesiz görüntüye bakar. Log: `TANI gezgin odak`.
- Basış: modelin tek adımda yön tuşu tekrarı en çok 3 (eskiden 8); hedef uzaksa 3 basıp yeniden bakar.
- Prime klavyeden çıkış: körlemesine 7×SAĞ yerine SAĞ tek tek (en çok 7), her basıştan sonra odak ölçülür; odak ekranın sol
  yarısından çıkınca, değişiklik olmayınca ya da sayfa değişince durur. Log: `TANI prime: klavyeden çıkış`.
- Bekleme: sabit 1/1,8/2,5 sn yerine kısa taban bekleme + ekran DURULANA kadar (art arda iki kare neredeyse aynı, en çok 3 sn).
  Durulmuş kare bir sonraki adımda kullanılır (yeniden çekilmez).
- Test: `GezginOdakTest`. TV'de doğrulanmadı.

## Araç sayısı azaltıldı (53 → 14 üst araç) ve talimat kısaldı

Sorun: sesli model 53 araç ve ~22 KB talimatla sık yanlış araç seçiyordu (özellikle içerikte akilli_ara / youtube_oynat /
film_ac / abonelikte_ara / web_ara arasında).

- Modele artık 14 ÜST araç gösterilir (`AracTanimi.bildirimler`): uygulama, icerik, gorev, ekran, tarayici, imlec, kanal,
  ses, medya, tv, kutu, bilgi, hafiza, sohbet. Çoğunda `islem` alanı ne yapılacağını seçer.
- `AracYonlendirici` (Android'siz, testli) her üst aracı eski iç araca çevirir; `Araclar.calistir` ve eski adlara bağlı
  her şey (hızlı yol, tekrar koruması, söz denetçisi, oynatma kilidi, cihaz tepkisi, görev ölçümü) değişmedi.
  Eski tanımlar `AracTanimi.eskiBildirimler` olarak belge ve sözleşme testi için duruyor.
- İÇERİK seçimi talimattan KODA taşındı (`icerik`): fragman → film_ac(fragman); platform YouTube → youtube_oynat
  (sadece_ara → youtube_ara); Spotify → spotify_ara; tarayıcı/Google → akilli_ara(platform=tarayıcı); diğer platform →
  akilli_ara(platform); platform yoksa YouTube önde → youtube_oynat, tarayıcı önde → akilli_ara, tür film → film_ac,
  kalan → akilli_ara (belirsizse soru_sor).
- Çeviri girişte yapılır: `AsistanServisi.aracCagrisi` (sesli yol) ve `MetinKomut` (yazılı yol). Modele dönen sonuçtaki
  eski araç adları üst araç biçimine çevrilir (`sonucuCevir`), ör. "youtube_oynat'ı sira=2 ile" → "icerik'ı sira=2 ile".
- Talimat 22 KB'tan ~12,6 KB'a indi; dil, kimlik, üslup, şaka modu, abonelik/ücretli platform, doğrulama, güvenlik,
  araştırma kanıt kuralı, TV kapatma onayı, kanal/kutu, hızlı yol, sürekli sohbet, devre dışı bırakma, saat kuralları korundu.
- Artık modelden doğrudan ulaşılamayan iç araçlar: icerik_ara (kullanılmıyordu), abonelikte_ara (akilli_ara içinden
  çağrılır), ekranda_gorev (gorev_yap aynı işi yapar).
- Testler: SozlesmeTest (üst araç ↔ yönlendirici ↔ dağıtım, talimattaki islem değerleri, eski ad anılmıyor),
  AracYonlendiriciTest, FilmYonlendirmeTest ve GezginGenelTest yeni yapıya göre; DavranisTesti modelin üst araç çağrısını
  uygulamadaki gibi çevirip eski beklenen adlarla karşılaştırır (set değişmedi).
