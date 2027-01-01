package com.siam.tvasistan

import org.json.JSONArray
import org.json.JSONObject

/**
 * Gemini'ye bildirilen araç tanımları. Android'e bağlı DEĞİL: hem uygulama hem davranış testi (JVM) aynı tanımları kullanır.
 */
object AracTanimi {

    internal class P(val ad: String, val tip: String, val aciklama: String, val secenekler: List<String>? = null)

    internal fun fn(ad: String, aciklama: String, parametreler: List<P> = emptyList(), zorunlu: List<String> = emptyList()): JSONObject {
        val j = JSONObject().put("name", ad).put("description", aciklama)
        if (parametreler.isNotEmpty()) {
            val ozellikler = JSONObject()
            for (p in parametreler) {
                val o = JSONObject().put("type", p.tip).put("description", p.aciklama)
                p.secenekler?.let { o.put("enum", JSONArray(it)) }
                ozellikler.put(p.ad, o)
            }
            val sema = JSONObject().put("type", "OBJECT").put("properties", ozellikler)
            if (zorunlu.isNotEmpty()) sema.put("required", JSONArray(zorunlu))
            j.put("parameters", sema)
        }
        return j
    }

    /**
     * Modele gösterilen ÜST ARAÇLAR (14 adet). Eskiden 53 araç ve çok uzun talimat vardı, model sık yanlış araç seçiyordu
     * (11.12.2026). Her üst araç AracYonlendirici ile aşağıdaki eski (iç) araçlara çevrilir; iç araçların ayrıntılı
     * açıklamaları [eskiBildirimler]'de belge olarak durur.
     */
    fun bildirimler(): JSONArray = JSONArray()
        .put(fn("uygulama", "TV uygulamaları. ac: adı verilen uygulamayı açar ('TV+' = TV'deki TV+ uygulaması; HDMI'deki TV+ KUTUSU için tv kaynak_degistir); kapat: uygulamayı kapatır (ad boşsa ekrandaki); listele: kurulu uygulamalar.",
            listOf(P("islem", "STRING", "ac, kapat, listele", listOf("ac", "kapat", "listele")),
                P("ad", "STRING", "Uygulama adı, kullanıcının söylediği gibi")), listOf("islem")))
        .put(fn("icerik", "Film, dizi, şarkı, video AÇ/İZLE/DİNLE/ARA isteklerinin HEPSİ. Hangi uygulamada açılacağını Jülide kendisi seçer: platform söylendiyse o platform; söylenmediyse ŞU AN AÇIK uygulama (YouTube açıksa YouTube'da oynatır, tarayıcı açıksa orada arar); o da yoksa filmi yasal yayında olduğu abonelik/ücretsiz platformda açar, diğer türlerde gerekirse 'soru_sor' döndürür (o zaman hiçbir şey açılmamıştır, kullanıcıya platformu sor ve platform ile tekrar çağır).",
            listOf(
                P("sorgu", "STRING", "Aranacak şey, kullanıcının söylediği gibi (kelime ekleme/çıkarma)"),
                P("platform", "STRING", "YALNIZ kullanıcı açıkça söylediyse: YouTube, Spotify, tarayıcı, Prime Video, TOD... Söylemediyse BOŞ bırak."),
                P("tur", "STRING", "film, dizi, muzik, video ya da diger", listOf("film", "dizi", "muzik", "video", "diger")),
                P("sira", "INTEGER", "YouTube'da kaçıncı sonuç açılsın ('ikincisini aç' → 2)"),
                P("sadece_ara", "BOOLEAN", "true: YouTube'da yalnız arama sonuçlarını göster, video başlatma"),
                P("fragman", "BOOLEAN", "true: filmin yerine resmî fragmanını aç (kullanıcı isterse ya da onaylarsa)"),
                P("hemen_cal", "BOOLEAN", "Spotify'da: kullanıcı 'herhangi biri / fark etmez' dediyse true, en iyi eşleşmeyi çalar")
            ), listOf("sorgu")))
        .put(fn("gorev", "GENEL GÖREV: bir uygulamada birkaç adım gereken iş (profil seçimi, menüde bir yere girme, ekrandaki bir öğeyi bulup açma). Uygulamayı açar, ekran görüntüsünü yapay zekaya göstererek adım adım ilerler ve sonucu ekranda doğrular. Film/dizi/video AÇMAK için BUNU DEĞİL icerik(sorgu, platform) kullan; yalnız icerik başarısız olduysa (ödeme, giriş, profil sorusu, kullanıcı durdurması dışında) bir kez bununla dene. Abonelik dışı ücretli platformda KULLANMA. Satın al/kirala/abone ol/ödeme/kaldır düğmelerine basmaz. 'profil seçimi gerekiyor' dönerse kullanıcıya sor, hafiza(youtube_profili ya da prime_profili) ile kaydet, tekrar çağır. Sonuç 'basarili' değilse açtım deme.",
            listOf(P("hedef", "STRING", "Ulaşılacak sonuç, tek cümle (ör. 'İzleme listesini aç', 'Ayarlar'da Wi-Fi'ye gir')"),
                P("uygulama", "STRING", "Açılacak uygulama (ör. 'Ayarlar'); uygulama zaten açıksa boş")), listOf("hedef")))
        .put(fn("ekran", "Ekranla doğrudan işlem. oku: ekrandaki yazılar/düğmeler ve açık uygulama (önce bunu kullan); bak: ekranın görüntüsünü sana gösterir (yalnız oku yetmezse, kota harcar); tikla: yazısı verilen öğeye tıklar; yaz: yazı alanına yazar; arama_temizle: arama kutusundaki yazıyı siler ('arama kutusunu temizle', 'yazıyı sil'; TV+ klavyesinde de çalışır, başka hiçbir silme düğmesine basmaz); tus: kumanda tuşu (yön tuşunda odak bilgisi döner); kaydir: sayfayı kaydırır; numaralari_goster: tıklanabilir öğelere numara koyar (kullanıcı bir yeri işaret ederse ya da tikla bulamazsa); numaraya_tikla.",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("oku", "bak", "tikla", "yaz", "arama_temizle", "tus", "kaydir", "numaralari_goster", "numaraya_tikla")),
                P("metin", "STRING", "tikla: öğenin ekrandaki yazısı; yaz: yazılacak metin"),
                P("onayli", "BOOLEAN", "tikla/numaraya_tikla: hassas öğe (satın alma, silme, kurulum, izin) için kullanıcı SESLİ 'evet' dedikten sonra true"),
                P("gonder", "BOOLEAN", "yaz: true ise yazdıktan sonra Enter"),
                P("tus", "STRING", "tus: basılacak tuş", listOf("yukari", "asagi", "sol", "sag", "tamam", "geri", "ana_ekran", "son_uygulamalar")),
                P("tekrar", "INTEGER", "tus: kaç kez (varsayılan 1)"),
                P("yon", "STRING", "kaydir: yön", listOf("asagi", "yukari", "sol", "sag")),
                P("miktar", "INTEGER", "kaydir: 1 = biraz, 3 = epey, 5 = çok"),
                P("numara", "INTEGER", "numaraya_tikla: rozetteki numara"),
                P("ne_ariyorum", "STRING", "bak: ekranda ne aradığın")
            ), listOf("islem")))
        .put(fn("tarayici", "TV tarayıcısı. google_ara: Google sonuç sayfasını açar (yalnız kullanıcı tarayıcıda/ekranda görmek isterse); adres_ac: web adresi açar; sonuclari_listele / sonucu_ac (sira) / sonraki_sonuc / onceki_sonuc / secili_sonucu_ac: açık Google sonuç sayfasında (bu sayfada ekran tikla KULLANMA); sayfada_oynat: açık sayfadaki videoyu/filmi bulup başlatır ve film mi fragman mı reklam mı doğrular; video_oynat: sayfadaki videonun oynat düğmesine basar; tam_ekran; buyut/kucult: sayfayı yakınlaştırır/uzaklaştırır.",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("google_ara", "adres_ac", "sonuclari_listele", "sonucu_ac", "sonraki_sonuc", "onceki_sonuc",
                    "secili_sonucu_ac", "sayfada_oynat", "video_oynat", "tam_ekran", "buyut", "kucult")),
                P("sorgu", "STRING", "google_ara: aranacak metin, kullanıcının söylediği gibi"),
                P("url", "STRING", "adres_ac: tam adres"),
                P("sira", "INTEGER", "sonucu_ac: kaçıncı sonuç (1 = ilk; reklamlar sayılmaz)"),
                P("ne", "STRING", "sayfada_oynat: oynatılacak içerik (boşsa sayfadaki ana video)"),
                P("miktar", "INTEGER", "buyut/kucult: 1-3")
            ), listOf("islem")))
        .put(fn("imlec", "Ekranda sesle yönetilen İMLEÇ (tarayıcıda link/düğme/video tıklamak için). Mod otomatik seçilir: linkler algılanabiliyorsa EL işareti, değilse FARE oku. islem: goster, gizle, tasi (yon+miktar), git (x,y yüzde), oge (bir yazının üstüne götür), tikla, cift_tikla.",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("goster", "gizle", "tasi", "git", "oge", "tikla", "cift_tikla")),
                P("yon", "STRING", "tasi için yön", listOf("sag", "sol", "yukari", "asagi")),
                P("miktar", "INTEGER", "tasi için adım (1 = biraz, 3 = orta, 6 = çok)"),
                P("x", "NUMBER", "git için yatay konum yüzdesi (0 sol, 50 orta, 100 sağ)"),
                P("y", "NUMBER", "git için dikey konum yüzdesi (0 üst, 50 orta, 100 alt)"),
                P("metin", "STRING", "oge için ekrandaki yazı (link/düğme adı)"),
                P("mod", "STRING", "İsteğe bağlı: kullanıcı açıkça isterse fare ya da el", listOf("fare", "el"))
            ), listOf("islem")))
        .put(fn("kanal", "Canlı yayın TV kanalları (ATV, Show TV, TRT 1, Kanal D...; TV+ kutusu açıkken kutunun kanalları). ac: kanal adı/numarası açar; sonraki/onceki: kanal değiştirir; kaydet: kanalın numarasını KALICI kaydeder ('4. kanalda Show TV var' → HEMEN kaydet); sil: kaydı siler; listeyi_goster / listeyi_gizle: Jülide'nin kayıtlı kanal listesi; tv_listesi: TV'nin kendi kanal listesi; canli_tv: bir uygulamanın içindeyken TV'nin kendi canlı yayınına dön ('televizyonu aç', 'canlı TV'ye geç'). Kanallar TV'nin KENDİ yayınında açılır; TV+ kutusuna yalnız kullanıcı 'kutu'/'TV+' derse.",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("ac", "sonraki", "onceki", "kaydet", "sil", "listeyi_goster", "listeyi_gizle", "tv_listesi", "canli_tv")),
                P("kanal", "STRING", "Kanal adı ya da numarası, kullanıcının söylediği gibi"),
                P("numara", "INTEGER", "kaydet: kanal numarası"),
                P("adet", "INTEGER", "sonraki/onceki: kaç kanal (varsayılan 1)")
            ), listOf("islem")))
        .put(fn("ses", "TV ses seviyesini değiştirir.",
            listOf(
                P("islem", "STRING", "Yapılacak işlem. Kullanıcı 'sesi 17 yap' gibi bir SAYI söylerse 'seviye' kullan (TV'nin gösterdiği kademe); 'yüzde 30' derse 'ayarla'.", listOf("artir", "azalt", "sessiz", "sesi_ac", "ayarla", "seviye")),
                P("seviye", "INTEGER", "'seviye' için TV ses kademesi; 'ayarla' için 0-100 arası yüzde; artir/azalt için adım sayısı")
            ), listOf("islem")))
        .put(fn("medya", "Oynatılan videoyu/müziği kontrol eder.",
            listOf(P("islem", "STRING", "Medya komutu", listOf("oynat", "duraklat", "oynat_duraklat", "durdur", "ileri_sar", "geri_sar", "sonraki", "onceki"))),
            listOf("islem")))
        .put(fn("tv", "Televizyonun kendisi. kaynak_degistir: HDMI girişi, 'TV+' (Turkcell kutusu) ya da 'TV' (anten/uydu); kaynaklari_listele; kapat: TELEVİZYONU kapatır, İKİ ADIMLI (önce onayli=false, kullanıcı SESLİ evet derse onayli=true; sayfa/uygulama kapatmak bu DEĞİL); uyku_kur (dakika) / uyku_iptal / uyku_durum: kapanma zamanlayıcısı; durum: internet, sürüm, bellek, ses; guncelle: Jülide'nin yeni sürümünü kurar; ayarlar: bir ayar sayfası açar.",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("kaynak_degistir", "kaynaklari_listele", "kapat", "uyku_kur", "uyku_iptal", "uyku_durum", "durum", "guncelle", "ayarlar")),
                P("kaynak", "STRING", "kaynak_degistir: 'HDMI 1'...'HDMI 4', 'TV+', 'TV' ya da girişin adı (ör. 'PlayStation')"),
                P("onayli", "BOOLEAN", "kapat: kullanıcı 'Televizyonu kapatayım mı?' sorusuna SESLİ evet dediyse true; ilk çağrıda false"),
                P("dakika", "INTEGER", "uyku_kur: kaç dakika sonra (1-${Uyku.EN_COK_DAKIKA}); 'yarım saat' = 30, 'bir saat' = 60"),
                P("sayfa", "STRING", "ayarlar: açılacak sayfa", Cihaz.SAYFALAR.keys.toList() + "uygulama_bilgisi"),
                P("uygulama", "STRING", "ayarlar: yalnız sayfa=uygulama_bilgisi için uygulamanın adı")
            ), listOf("islem")))
        .put(fn("kutu", "TV+ (Turkcell) kutusu (kutunun ekranı GÖRÜLEMEZ). kisayol_calistir: kayıtlı tuş dizisini uygular ('kutuda YouTube'u aç'); kayit_baslat: kullanıcı tarif ederken tuşları kaydetmeye başla; kaydet: kaydı (ya da verilen tuslar dizisini) adla sakla; sil; listele; giris_ayarla: kutunun bağlı olduğu HDMI girişini kaydeder ('yok' kaldırır).",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("kisayol_calistir", "kayit_baslat", "kaydet", "sil", "listele", "giris_ayarla")),
                P("ad", "STRING", "Kısayol adı, ör. 'YouTube', 'fizy'"),
                P("tuslar", "STRING", "kaydet: isteğe bağlı 'geri*3, sol*5, yukari*3, sag, tamam' biçiminde dizi"),
                P("giris", "STRING", "giris_ayarla: 'HDMI 1'...'HDMI 4' ya da 'yok'")
            ), listOf("islem")))
        .put(fn("bilgi", "Sesle cevaplanan BİLGİ soruları (tarayıcı açmaz). mac: FUTBOL — canlı skor, kaç kaç, dakika, golü kim attı, kartlar, VAR, bugünkü maçlar, takımın sıradaki maçı, SÜPER LİG PUAN DURUMU ve FİKSTÜRÜ (API-Football resmî verisi; yoksa kendisi internete bakar); arastir: diğer genel/güncel her bilgi (başka liglerin puan durumu, haber, kişi, olay, bilim, tarif, ürün, mevzuat), kaynakları okuyup kanıt düzeyiyle kanıt paketi döndürür; doviz: TCMB kuru; hava: şehrin havası ve 3 günlük tahmin; saat: şu anki saat, tarih, gün (ASLA tahmin etme, her soruda çağır); film_oner: film/dizi ÖNERİSİ ('film öner', 'ne izlesem', 'son yılların beğenilen bilim kurgu filmleri') — hiçbir şey açmaz; film_bilgi: bir film/dizinin KONUSU ('konusu ne', 'ikincisini anlat').",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("mac", "arastir", "doviz", "hava", "saat", "film_oner", "film_bilgi")),
                P("sorgu", "STRING", "arastir / film_oner: kullanıcının sorusu doğal haliyle; takip sorusunda önceki konuyu ekle"),
                P("film_turu", "STRING", "film_oner: tür, ör. 'bilim kurgu', 'romantik komedi'; söylenmediyse boş"),
                P("donem", "STRING", "film_oner: son_yillar ('son birkaç yıl'), yeni, klasik, hepsi", listOf("son_yillar", "yeni", "klasik", "hepsi")),
                P("yil_en_az", "INTEGER", "film_oner: yalnız kullanıcı açık yıl söylediyse"),
                P("yil_en_cok", "INTEGER", "film_oner: yalnız kullanıcı açık yıl söylediyse"),
                P("dizi", "BOOLEAN", "film_oner: dizi isteniyorsa true"),
                P("platform", "STRING", "film_oner: yalnız kullanıcı söylediyse (Prime Video, TOD, TV+...)"),
                P("haric", "STRING", "film_oner: 'başka öner' denince daha önce söylediğin adlar, virgülle"),
                P("ad", "STRING", "film_bilgi: film/dizi adı ('ikincisi' denirse önerdiğin ikinci yapımın adı)"),
                P("yil", "INTEGER", "film_bilgi: biliniyorsa yapım yılı"),
                P("guncellik", "STRING", "arastir: anlik (canlı/bugün), yakin (son günler), kalici (değişmeyen bilgi)", listOf("anlik", "yakin", "kalici")),
                P("konu", "STRING", "arastir: konu sınıfı", listOf("genel", "spor", "haber", "ekonomi", "bilim", "saglik", "hukuk", "teknoloji", "urun", "kultur")),
                P("baglam", "STRING", "arastir: takip sorusuysa önceki konuşmadan kısa bağlam"),
                P("birim", "STRING", "doviz: istenen birim(ler), ör. 'dolar', 'euro ve sterlin'; boşsa dolar ve euro"),
                P("sehir", "STRING", "hava: şehir/ilçe; boşsa son kullanılan şehir"),
                P("takim", "STRING", "mac: takım(lar), kullanıcının söylediği gibi (ör. 'Amedspor - Çorum FK', 'Galatasaray'); liste soruluyorsa boş"),
                P("kapsam", "STRING", "mac: canli (şu an / kaç kaç / dakika / golcü), bugun (bugünkü maçlar), siradaki (takımın GELECEK maçı), son (takımın oynanıp BİTMİŞ son maçı: 'en son kimle oynadı', 'son maçı kaç kaç bitti', 'o maçta golleri kim attı'), puan_durumu (Süper Lig puan tablosu / 'Galatasaray kaçıncı'), fikstur (Süper Lig önümüzdeki 7 günün maçları), sonuclar (Süper Lig son 7 günün sonuçları)", listOf("canli", "bugun", "siradaki", "son", "puan_durumu", "fikstur", "sonuclar"))
            ), listOf("islem")))
        .put(fn("hafiza", "Kalıcı bellek. hatirla: YALNIZ kullanıcı 'bunu hatırla / unutma / kaydet' derse ya da sen sorup EVET derse (kendiliğinden kayıt YOK; şifre, kimlik/kart no, sağlık bilgisi kaydedilmez); unut: kayıt siler ('hepsi' için önce emin misin diye sor); listele: kayıtlı bilgiler; youtube_profili / prime_profili / tvplus_profili: o uygulamanın 'Kim izliyor?' ekranında seçilecek profili kaydeder, hepsi AYRIDIR ('Prime profilim İbrahim' → prime_profili; 'TV+'ta Çocuk profilini kullan' → tvplus_profili, TV+ varsayılanı Admin; boş ad tercihi siler).",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("hatirla", "unut", "listele", "youtube_profili", "prime_profili", "tvplus_profili")),
                P("bilgi", "STRING", "hatirla: kısa, kendi başına anlaşılır cümle"),
                P("kategori", "STRING", "hatirla: tercih, kisi, cihaz, rutin ya da diger", listOf("tercih", "kisi", "cihaz", "rutin", "diger")),
                P("aranan", "STRING", "unut: silinecek kaydın içinde geçen kelime(ler) ya da 'hepsi'"),
                P("ad", "STRING", "youtube_profili / prime_profili / tvplus_profili: profil adı, ekranda göründüğü gibi")
            ), listOf("islem")))
        .put(fn("sohbet", "Sohbetin kendisi. Normal sohbet için bu aracı ÇAĞIRMA; saka_ac YALNIZ kullanıcı açıkça 'şaka modunu aç', 'söylediklerimi tekrarla' ya da 'dediklerimi tekrar et' derse. kapat: sohbeti bitirir ve Jülide'yi kapatır (YALNIZ kullanıcı açıkça 'sohbeti kapat', 'Jülide kapan', 'görüşürüz' derse); saka_ac: ŞAKA modu (kullanıcının sözlerini aynen tekrar et); saka_kapat: normal moda dön.",
            listOf(P("islem", "STRING", "Ne yapılacak", listOf("kapat", "saka_ac", "saka_kapat"))), listOf("islem")))

    /** Eski (iç) araç tanımları: Araclar.calistir bunlarla çalışır. Modele GÖSTERİLMEZ (bkz. [bildirimler]). */
    fun eskiBildirimler(): JSONArray = JSONArray()
        .put(fn("uygulama_ac", "TV'de kurulu bir uygulamayı adıyla açar (ör. YouTube, Netflix, tarayıcı, Ayarlar).",
            listOf(P("ad", "STRING", "Uygulamanın adı, kullanıcının söylediği gibi")), listOf("ad")))
        .put(fn("uygulama_kapat", "Açık olan bir uygulamayı kapatır. Ad verilmezse şu an ekrandaki uygulamayı kapatır.",
            listOf(P("ad", "STRING", "Kapatılacak uygulamanın adı; boş bırakılırsa ekrandaki uygulama"))))
        .put(fn("uygulamalari_listele", "TV'de kurulu tüm uygulamaların adlarını döndürür."))
        .put(fn("akilli_ara", "Kullanıcı bir film/dizi/şarkı/video/herhangi bir şeyi AÇ/İZLE/DİNLE/ARA dediğinde HER ZAMAN BUNU kullan. Platform söylenmemişse ŞU AN AÇIK uygulamada arar (YouTube açıksa YouTube'da, Prime/TOD açıksa orada, tarayıcı açıksa tarayıcıda). Açık uygulama uygun değilse ve birden çok seçenek varsa HİÇBİR ŞEY AÇMAZ, 'soru_sor' döndürür: o zaman kullanıcıya hangi platformdan açacağını sor. Platform söylenmişse ('tarayıcıdan', 'Prime'da', 'Spotify'dan') oradan arar; YouTube'da/YouTube açıkken aç/oynat/çal isteği için BUNU DEĞİL youtube_oynat kullan (bu araç YouTube'da yalnız arar); tarayıcıda arayınca sonuç listesini döndürür (kullanıcıya oku, hangisini açacağını sor). İstisna: platform söylenmeden adı belli bir FİLM istenirse film_ac kullan (YouTube/tarayıcı açık değilken; açıkken orada ara).",
            listOf(
                P("sorgu", "STRING", "Aranacak şey, ör. 'Cehennem Melekleri' ya da 'Yıldız Tilbe Delikanlım'"),
                P("platform", "STRING", "YALNIZCA kullanıcı açıkça söylediyse: tarayıcı, YouTube, Prime Video, TOD... Söylemediyse BOŞ bırak."),
                P("tur", "STRING", "film, dizi, muzik, video ya da diger", listOf("film", "dizi", "muzik", "video", "diger"))
            ), listOf("sorgu")))
        .put(fn("mac_bilgisi", "FUTBOL MAÇ VERİSİ (API-Football): canlı skor, dakika, golcüler, kartlar, VAR; bugünkü maçlar; takımın sıradaki ve bitmiş son maçı; Süper Lig puan durumu ve fikstürü. API yoksa internet aramasına düşer.",
            listOf(
                P("takim", "STRING", "Takım(lar), ör. 'Amedspor - Çorum FK'; liste için boş"),
                P("kapsam", "STRING", "canli / bugun / siradaki (gelecek maç) / son (bitmiş son maç) / puan_durumu / fikstur / sonuclar (Süper Lig)", listOf("canli", "bugun", "siradaki", "son", "puan_durumu", "fikstur", "sonuclar")),
                P("sorgu", "STRING", "Kullanıcının sorusu doğal haliyle (yedek internet araması için)")
            )))
        .put(fn("film_oner", "FİLM/DİZİ ÖNERİSİ: türe, döneme ve platforma göre beğenilen yapımlar (JustWatch + IMDb puanı; olmazsa internet araması). Hiçbir şey açmaz.",
            listOf(
                P("film_turu", "STRING", "Tür; söylenmediyse boş"),
                P("donem", "STRING", "son_yillar / yeni / klasik / hepsi", listOf("son_yillar", "yeni", "klasik", "hepsi")),
                P("yil_en_az", "INTEGER", "Açık yıl söylendiyse"), P("yil_en_cok", "INTEGER", "Açık yıl söylendiyse"),
                P("dizi", "BOOLEAN", "Dizi isteniyorsa true"), P("platform", "STRING", "Kullanıcı söylediyse"),
                P("haric", "STRING", "Daha önce önerilenler, virgülle"), P("sorgu", "STRING", "Kullanıcının sorusu (yedek internet araması için)")
            )))
        .put(fn("film_bilgi", "Bir film/dizinin kısa konusu, yılı, puanı ve nerede izlendiği (JustWatch; olmazsa internet araması). Hiçbir şey açmaz.",
            listOf(P("ad", "STRING", "Film/dizi adı"), P("yil", "INTEGER", "Biliniyorsa yapım yılı")), listOf("ad")))
        .put(fn("saka_modu", "ŞAKA (TEKRARLAMA) MODU: açıkken Jülide kullanıcının söylediğini kelimesi kelimesine, hiçbir şey eklemeden tekrar eder. 'Söylediklerimi tekrarla', 'dediklerimi tekrar et', 'şaka modunu aç' → acik=true. 'Şaka modunu kapat', 'tekrarlamayı bırak', 'normal moda dön' → acik=false.",
            listOf(P("acik", "BOOLEAN", "true: modu aç, false: kapat")), listOf("acik")))
        .put(fn("internette_arastir", "İNTERNET ARAŞTIRMASI (ücretsiz): genel ya da güncel BİLGİ sorularında kullan (bugünkü maçlar, skor, puan durumu, haber, kişi, olay, bilim, tarih, tarif, ürün, mevzuat...). Tarayıcı AÇMAZ. Birden çok kaynağı bulur, en güvenilirlerin sayfasını okur, kopyaları ayıklar ve kanıt düzeyiyle (güçlü/orta/yetersiz) kaynaklı bir kanıt paketi döndürür. Döviz için doviz_kuru, hava için hava_durumu daha nettir.",
            listOf(
                P("sorgu", "STRING", "Kullanıcının sorusu doğal haliyle (ör. 'bugün hangi maçlar var', 'Galatasaray'ın bir sonraki maçı ne zaman'). Takip sorusunda önceki konuyu ekle."),
                P("guncellik", "STRING", "anlik: canlı/bugün (skor, bugünkü maçlar); yakin: son günler/haftalar; kalici: değişmeyen bilgi", listOf("anlik", "yakin", "kalici")),
                P("konu", "STRING", "Konu sınıfı", listOf("genel", "spor", "haber", "ekonomi", "bilim", "saglik", "hukuk", "teknoloji", "urun", "kultur")),
                P("baglam", "STRING", "Takip sorusuysa önceki konuşmadan kısa bağlam (ör. 'Galatasaray'); yoksa boş")
            ), listOf("sorgu", "guncellik")))
        .put(fn("doviz_kuru", "Döviz kurunu TCMB'nin resmî gösterge kurlarından verir (dolar, euro, sterlin, frank, riyal...). 'Dolar kaç TL' gibi sorularda internette_arastir yerine BUNU kullan.",
            listOf(P("birim", "STRING", "İstenen birim(ler), ör. 'dolar', 'euro ve sterlin'; boşsa dolar ve euro")))) 
        .put(fn("hava_durumu", "Bir şehrin şu anki havasını ve 3 günlük tahminini verir (Open-Meteo). Şehir söylenmezse son kullanılan şehir; o da yoksa kullanıcıya şehri sor.",
            listOf(P("sehir", "STRING", "Şehir/ilçe adı, ör. 'Çorlu', 'İstanbul'"))))
        .put(fn("imlec", "Ekranda sesle yönetilen İMLEÇ (tarayıcıda link/düğme/video tıklamak için). Mod otomatik seçilir: sayfadaki linkler algılanabiliyorsa EL işareti, algılanamıyorsa FARE oku. islem: goster, gizle, tasi (yon+miktar), git (x,y yüzde), oge (bir yazının üstüne götür), tikla, cift_tikla.",
            listOf(
                P("islem", "STRING", "Ne yapılacak", listOf("goster", "gizle", "tasi", "git", "oge", "tikla", "cift_tikla")),
                P("yon", "STRING", "tasi için yön", listOf("sag", "sol", "yukari", "asagi")),
                P("miktar", "INTEGER", "tasi için adım (1 = biraz, 3 = orta, 6 = çok)"),
                P("x", "NUMBER", "git için yatay konum yüzdesi (0 sol, 50 orta, 100 sağ)"),
                P("y", "NUMBER", "git için dikey konum yüzdesi (0 üst, 50 orta, 100 alt)"),
                P("metin", "STRING", "oge için ekrandaki yazı (link/düğme adı)"),
                P("mod", "STRING", "İsteğe bağlı: kullanıcı açıkça isterse fare ya da el", listOf("fare", "el"))
            ), listOf("islem")))
        .put(fn("sayfa_boyutu", "Tarayıcıda SAYFAYI yakınlaştırır/uzaklaştırır (iki parmak hareketi). 'Sayfayı büyüt / küçült / yazılar küçük' gibi isteklerde.",
            listOf(
                P("islem", "STRING", "buyut ya da kucult", listOf("buyut", "kucult")),
                P("miktar", "INTEGER", "1-3 (biraz = 1, çok = 3)")
            ), listOf("islem")))
        .put(fn("video_tam_ekran", "Sayfadaki videoyu TAM EKRAN yapar: önce tam ekran düğmesini arar, yoksa videoya dokunup kontrolleri açar, olmazsa videoya çift tıklar."))
        .put(fn("video_oynat", "Sayfadaki videoyu BAŞLATIR: ortadaki oynat (▶) düğmesine imleçle tıklar; düğme algılanamazsa video alanının ortasına tıklar."))
        .put(fn("spotify_ara", "SPOTIFY'da şarkı/sanatçı/albüm arar (kullanıcının Spotify ÜYELİĞİ var). Sonuçları açar; sonra ekrani_oku ile listeye bakıp istenen şarkıya tikla. Kullanıcı 'herhangi biri / fark etmez' derse hemen_cal=true ile en iyi eşleşmeyi doğrudan çalar.",
            listOf(
                P("sorgu", "STRING", "Şarkı, sanatçı ya da ikisi, ör. 'Ahmet Kaya' ya da 'Ahmet Kaya Kendine İyi Bak'"),
                P("hemen_cal", "BOOLEAN", "true: listeyi göstermeden en iyi eşleşmeyi çal (kullanıcı belirli şarkı istemediyse ve 'herhangi biri' dediyse)")
            ), listOf("sorgu")))
        .put(fn("abonelikte_ara", "Filmi/diziyi kullanıcının ABONE olduğu uygulamada arar: uygulamayı açar, arama kutusuna adı yazar. Prime Video'da doğru sonucu ekrana bakarak KENDİSİ seçip oynatır ve doğrular (sonra tus/ekrana_bak ile tekrar arama YAPMA). Diğer uygulamalarda sonra ekrani_oku ile sonucu bulup tikla, ardından Oynat/İzle'ye tikla.",
            listOf(
                P("ad", "STRING", "Film veya dizi adı"),
                P("uygulama", "STRING", "Abonelik uygulaması (boşsa ilk abonelik)")
            ), listOf("ad")))
        .put(fn("icerik_ara", "TV'nin genel içerik araması (tüm uygulamalar). Film/dizi için KULLANMA; abonelikte_ara kullan.",
            listOf(P("sorgu", "STRING", "Aranacak film/dizi/kişi adı")), listOf("sorgu")))
        .put(fn("tvplus_profili", "TV+ 'Kim izliyor?' ekranında hangi profilin seçileceğini kaydeder (varsayılan Admin; Prime/YouTube'dan ayrı). Boş ad: Admin'e döner.",
            listOf(P("ad", "STRING", "Profil adı, ekranda göründüğü gibi")), listOf("ad")))
        .put(fn("prime_profili", "Prime Video 'Kim izliyor?' ekranında hangi profilin seçileceğini kaydeder (YouTube'dan ayrı). Boş ad: kayıtlı tercihi siler.",
            listOf(P("ad", "STRING", "Profil adı, ekranda göründüğü gibi")), listOf("ad")))
        .put(fn("youtube_profili", "YouTube açılırken çıkan 'Kim izliyor?' ekranında hangi profilin seçileceğini kaydeder ('YouTube'da Umut profilini kullan', 'YouTube profilim Ayşe'). Boş ad: kayıtlı tercihi siler (YouTube'da ilk kişisel hesap seçilir). youtube_oynat 'hangi profil?' diye sorulmasını isterse kullanıcının cevabını bununla kaydet ve youtube_oynat'ı tekrar çağır.",
            listOf(P("ad", "STRING", "Profil adı, ekranda göründüğü gibi")), listOf("ad")))
        .put(fn("youtube_oynat", "YouTube'da istenen videoyu/şarkıyı DOĞRUDAN BAŞLATIR (arama sonuçlarını isteğe uygunluğa göre puanlar, en uygununu açar; uygun yoksa ekranda arayıp seçer). 'YouTube'da X'i aç/oynat/çal/izle', 'Tarkan'ın şarkısını aç' gibi isteklerde BUNU kullan. Sonuçtaki diğer videolar listesini (uygunluk sırasıyla) da döndürür; kullanıcı 'ikincisini aç' derse sira=2 ile tekrar çağır.",
            listOf(
                P("sorgu", "STRING", "Ne aranacak, ör. 'Yıldız Tilbe Delikanlım', 'Ahmet Kaya şarkıları'"),
                P("sira", "INTEGER", "Kaçıncı sonuç açılsın (1 = ilk; kullanıcı 'ikincisi/başka bir tane' derse 2, 3...)")
            ), listOf("sorgu")))
        .put(fn("youtube_ara", "YouTube uygulamasında yalnızca ARAMA SONUÇLARINI gösterir (video başlatmaz). Kullanıcı 'YouTube'da ara / sonuçları göster' derse kullan; video açmak için youtube_oynat.",
            listOf(P("sorgu", "STRING", "Aranacak metin")), listOf("sorgu")))
        .put(fn("web_ara", "Tarayıcıda Google araması açar.",
            listOf(P("sorgu", "STRING", "Aranacak metin")), listOf("sorgu")))
        .put(fn("url_ac", "Bir web adresini tarayıcıda açar.",
            listOf(P("url", "STRING", "Tam adres, ör. https://www.siam.com.tr")), listOf("url")))
        .put(fn("film_ac", "FİLM AÇAR (tek görev, baştan sona): filmin Türkiye'de nerede YASAL olarak yayında olduğunu bulur (JustWatch), kullanıcının aboneliğindeki uygulamayı ya da ücretsiz yasal platformu seçer, açar, filmin kendisini (fragmanı değil) başlatır ve ekrana bakarak gerçekten FİLM mi, FRAGMAN mı, reklam mı oynadığını doğrular. Film yasal yayında değilse bunu ve fragman olup olmadığını söyler. YALNIZ platform söylenmemiş film isteklerinde ('Sürpriz Baba'yı aç') ya da 'nerede yayında / hangi aboneliğimde var' sorularında kullan. Kullanıcı tarayıcı/Google/YouTube/Prime/TOD gibi bir platform söylediyse KULLANMA. YouTube ya da tarayıcı açıkken platformsuz film isteğinde de KULLANMA (açık uygulamada ara).",
            listOf(P("ad", "STRING", "Filmin adı (Türkçe ya da özgün adı)"),
                P("fragman", "BOOLEAN", "true: filmin yerine resmî FRAGMANINI aç (kullanıcı fragman isterse ya da onaylarsa)")), listOf("ad")))
        .put(fn("sayfada_oynat", "TARAYICIDA AÇIK SAYFADAKİ videoyu/filmi başlatır: ekrana bakarak oynatıcıyı ve gerçek Oynat/İzle düğmesini bulur (reklam kapatma, üyelik ve ödeme düğmelerine basmaz), başlatır ve yapay zekayla FİLM mi, FRAGMAN mı, REKLAM mı oynadığını doğrular. Kullanıcı açtığı sayfada 'oynat/filmi başlat/izle' derse kullan.",
            listOf(P("ne", "STRING", "Oynatılacak içerik, ör. 'Sürpriz Baba filmi' (boşsa sayfadaki ana video)")), emptyList()))
        .put(fn("gorev_yap", "GENEL GÖREV (her uygulamada, daha önce görülmemiş olanlarda da): verilen uygulamayı açar, sonra TV ekranının görüntüsünü yapay zekaya göstererek adım adım ilerler (profil seçimi, arama, doğru kartı/öğeyi bulma, OK, oynatma) ve hedefin gerçekleştiğini ekranda doğrular (en çok 20 adım). Bu iş için özel araç yoksa ya da özel araç başarısız olduysa kullan. Kirala/satın al/abone ol/ödeme, kaldırma ve devre dışı bırakma düğmelerine basmaz. Birden çok profil varsa rastgele seçmez, 'profil seçimi gerekiyor' döner. Sonuç 'basarili' değilse açtım deme.",
            listOf(P("uygulama", "STRING", "Açılacak uygulamanın adı (ör. 'Prime Video', 'TOD', 'tabii'); uygulama zaten açıksa boş"),
                P("hedef", "STRING", "Ulaşılacak sonuç, açık ve tek cümle (ör. 'Blade Runner filmini bul ve oynat')")), listOf("hedef")))
        .put(fn("ekranda_gorev", "EKRANA BAKARAK GÖREVİ KENDİ YAPAR: TV ekranının görüntüsünü yapay zekayla inceler, odaktaki öğeyi ve hedefi bulur, hangi yön tuşuna kaç kez basılacağını ya da sayfada nereye tıklanacağını belirleyip uygular, ekranı yeniden görüp hedefe varana kadar devam eder (en çok 12 adım). Uygun uygulama/sayfa AÇIKKEN kullan: ör. YouTube/Prime/TOD'da hedef='Yüzüklerin Efendisi'ni bul ve oynat', menüde hedef='Ayarlar'a gir'. Google sonuçlarından site SEÇMEK için kullanma (arama_sonucu; site kullanıcıya sorulur); açık sayfada video başlatmak için sayfada_oynat. Satın alma/kiralama/ödeme/kaldırma onaylarına basmaz. Sonuç 'basarili' değilse açtım deme.",
            listOf(P("hedef", "STRING", "Ekranda ulaşılacak sonuç, açık ve tek cümle (ör. 'Susuz Yaz filmini açıp oynat')")), listOf("hedef")))
        .put(fn("ekrana_bak", "Ekranın KÜÇÜK bir görüntüsünü sana gönderir; sen ekranı GÖRÜRSÜN. Yalnızca ekrani_oku boş/yetersiz döndüğünde kullan (Prime Video, TOD, Netflix gibi ekranı resim olarak çizen uygulamalar). Kota harcar: gereksiz yere ve arka arkaya çağırma; yön tuşlarıyla birkaç adım ilerledikten sonra tekrar bak.",
            listOf(P("ne_ariyorum", "STRING", "Ekranda ne aradığın, ör. 'Yüzüklerin Efendisi kapağı', 'Oynat düğmesi'"))))
        .put(fn("ekrani_oku", "Şu an ekranda görünen yazıları/düğmeleri ve açık uygulamayı döndürür. Bir şeye tıklamadan önce kullan. Ekranı resim olarak çizen uygulamalarda (Prime Video, TOD) yazıları TV'de yerel yazı tanımayla, konumlarıyla okur (kota harcamaz); [odakta] = seçili öğe."))
        .put(fn("tikla", "Ekranda yazısı verilen öğeye tıklar (ör. 'Ara', 'Oynat', bir film adı).",
            listOf(
                P("metin", "STRING", "Öğenin ekrandaki yazısı"),
                P("onayli", "BOOLEAN", "Satın alma/silme/kurulum/izin gibi hassas öğeler için: kullanıcı SESLİ olarak 'evet' dedikten sonra true")
            ), listOf("metin")))
        .put(fn("arama_temizle", "Arama kutusundaki yazıyı siler: Android yazı alanında metni boşaltır, TV+ klavyesinde yalnız çöp tuşuna basar (OCR ile doğrular). Başka hiçbir silme düğmesine basmaz.", emptyList()))
        .put(fn("yaz", "Odaktaki veya ekrandaki ilk yazı alanına metin yazar.",
            listOf(
                P("metin", "STRING", "Yazılacak metin"),
                P("gonder", "BOOLEAN", "true ise yazdıktan sonra ara/onayla (Enter)")
            ), listOf("metin")))
        .put(fn("tus", "Kumanda tuşu gibi davranır. Ekranı resim olarak çizen uygulamalarda yön tuşundan sonra ODAK bilgisini (seçili öğenin yeri ve üzerindeki yazı) ya da 'görünür değişiklik olmadı' bilgisini döndürür.",
            listOf(
                P("tus", "STRING", "Basılacak tuş", listOf("yukari", "asagi", "sol", "sag", "tamam", "geri", "ana_ekran", "son_uygulamalar")),
                P("tekrar", "INTEGER", "Kaç kez basılacağı (varsayılan 1, en çok 10)")
            ), listOf("tus")))
        .put(fn("kaydir", "Sayfayı/listeyi kaydırır. Önce listeyi kaydırmayı, olmazsa ekranda kaydırma hareketini, o da olmazsa yön tuşlarını dener.",
            listOf(
                P("yon", "STRING", "Kaydırma yönü", listOf("asagi", "yukari", "sol", "sag")),
                P("miktar", "INTEGER", "Kaç adım (1 = biraz, 3 = epey, 5 = çok). Varsayılan 1")
            ), listOf("yon")))
        .put(fn("arama_sonucu", "TARAYICIDAKİ GOOGLE SONUÇ SAYFASI için: sonuçları sırayla listeler, istenen sıradaki sonucu AÇAR, sonuçlar arasında ileri/geri seçim yapar (seçili sonuç el işaretiyle gösterilir). 'İkinci sonucu aç', 'üçüncüye gir', 'ilk sonuç', 'ilk seçeneğe tıkla', 'birinci siteyi aç', 'sonraki sonuç', 'bunu aç' gibi isteklerde tikla YERİNE bunu kullan. Tarayıcı sonuç yapısını vermezse sonucu ekran görüntüsünden bulup açar.",
            listOf(
                P("islem", "STRING", "listele: sonuçları sırayla döndür; ac: 'sira' numaralı sonucu aç; sonraki/onceki: seçimi bir sonuç kaydır; sec: seçili sonucu aç", listOf("listele", "ac", "sonraki", "onceki", "sec")),
                P("sira", "INTEGER", "Yalnız 'ac' için: kaçıncı sonuç (1 = ilk sonuç; reklamlar sayılmaz)")
            ), listOf("islem")))
        .put(fn("kanal_ac", "Canlı yayında bir TV kanalını açar (ör. ATV, Show TV, TRT 1, Kanal D) ya da kanal numarasına geçer ('7').",
            listOf(P("kanal", "STRING", "Kanal adı veya numarası, kullanıcının söylediği gibi")), listOf("kanal")))
        .put(fn("hatirla", "Kullanıcının AÇIKÇA hatırlamanı istediği bir bilgiyi KALICI olarak kaydeder (sonraki sohbetlerde de bilinir). YALNIZ kullanıcı 'bunu hatırla', 'unutma', 'aklında tut', 'kaydet' derse ya da sen 'Bunu hatırlayayım mı?' diye sorup EVET derse kullan. Kendiliğinden kayıt YAPMA. Şifre, kimlik/kart numarası, sağlık bilgisi kaydedilmez.",
            listOf(
                P("bilgi", "STRING", "Kaydedilecek bilgi, kısa ve kendi başına anlaşılır bir cümle (ör. 'Umut maçları TRT Spor'dan izlemeyi sever')"),
                P("kategori", "STRING", "tercih, kisi, cihaz, rutin ya da diger", listOf("tercih", "kisi", "cihaz", "rutin", "diger"))
            ), listOf("bilgi")))
        .put(fn("unut", "Kullanıcı 'bunu unut', '... bilgisini sil', 'hatırladıklarını sil' derse kaydedilmiş bilgiyi siler. 'hepsi' tüm kayıtları siler (önce kullanıcıya emin olup olmadığını sor).",
            listOf(P("aranan", "STRING", "Silinecek kaydın içinde geçen kelime(ler) ya da 'hepsi'")), listOf("aranan")))
        .put(fn("hatirladiklarim", "Kullanıcı 'beni hakkımda ne hatırlıyorsun', 'neleri kaydettin' derse kalıcı bellekteki kayıtları döndürür.", listOf(), listOf()))
        .put(fn("canli_tv_ac", "TV'nin KENDİ canlı yayınına (anten/uydu) geçer; bir uygulamanın içindeyken 'televizyonu aç', 'canlı TV'ye geç'.", emptyList()))
        .put(fn("kanal_listesi", "Kanal listesini EKRANDA gösterir. goster: Jülide'nin öğrendiği (kaydedilen) kanalları numaralarıyla ekrana yazar ve listeyi döndürür; gizle: listeyi kapatır; tv: TV'nin kendi kanal listesini açar (canlı yayın + Tamam).",
            listOf(P("islem", "STRING", "goster (varsayılan), gizle ya da tv", listOf("goster", "gizle", "tv"))), listOf("islem")))
        .put(fn("kanal_kaydet", "Bir kanal adının kanal numarasını KALICI olarak hatırlar (ör. ATV = 4). 'Birinci kanalda TRT 1 var', '4. kanalda Show TV var', 'ATV 4. kanalda' gibi sözlerde HEMEN kullan; sonra 'Show TV'yi aç' denince o numara açılır. sil=true ile kaydı siler.",
            listOf(
                P("kanal", "STRING", "Kanal adı"),
                P("numara", "INTEGER", "Kanal numarası"),
                P("sil", "BOOLEAN", "true: bu kanal kaydını sil")
            ), listOf("kanal")))
        .put(fn("kanal_degistir", "Canlı yayında sonraki/önceki kanala geçer. Canlı TV açık değilse önce açar.",
            listOf(
                P("yon", "STRING", "Yön", listOf("sonraki", "onceki")),
                P("adet", "INTEGER", "Kaç kanal (varsayılan 1, en çok 10)")
            ), listOf("yon")))
        .put(fn("numaralari_goster", "Ekrandaki TÜM tıklanabilir öğelerin (simgeler dahil) üstüne numara rozeti koyar ve 'numara: ad' listesini döndürür. Kullanıcı bir yeri işaret ederse ('şuraya', 'şuna', 'bu düğmeye') ya da tikla yazıyla bulamazsa kullan."))
        .put(fn("numaraya_tikla", "numaralari_goster ile gösterilen numaralı öğeye tıklar.",
            listOf(
                P("numara", "INTEGER", "Rozetteki numara"),
                P("onayli", "BOOLEAN", "Hassas öğe için kullanıcı SESLİ 'evet' dedikten sonra true")
            ), listOf("numara")))
        .put(fn("ses", "TV ses seviyesini değiştirir.",
            listOf(
                P("islem", "STRING", "Yapılacak işlem. Kullanıcı 'sesi 17 yap' gibi bir SAYI söylerse 'seviye' kullan (TV'nin gösterdiği kademe); 'yüzde 30' derse 'ayarla'.", listOf("artir", "azalt", "sessiz", "sesi_ac", "ayarla", "seviye")),
                P("seviye", "INTEGER", "'seviye' için TV ses kademesi; 'ayarla' için 0-100 arası yüzde; artir/azalt için adım sayısı")
            ), listOf("islem")))
        .put(fn("medya", "Oynatılan videoyu/müziği kontrol eder.",
            listOf(P("islem", "STRING", "Medya komutu", listOf("oynat", "duraklat", "oynat_duraklat", "durdur", "ileri_sar", "geri_sar", "sonraki", "onceki"))),
            listOf("islem")))
        .put(fn("oturumu_kapat", "Sohbeti tamamen bitirir ve Jülide'yi kapatır. YALNIZCA kullanıcı açıkça 'sohbeti kapat', 'Jülide kapan', 'seni kapat', 'görüşürüz' dediğinde çağır."))
        .put(fn("guncelle", "Jülide'nin (bu uygulamanın) yeni sürümü var mı denetler; varsa indirip kurulum ekranını açar."))
        .put(fn("cihaz_durumu", "TV'nin bağlantı ve cihaz durumunu döndürür: internet/ağ tipi, model ve Android sürümü, Jülide sürümü, boş bellek, ses seviyesi, ADB (hata ayıklama) açık mı."))
        .put(fn("ayarlari_ac", "TV'nin bir ayar sayfasını açar. Bir uygulamanın durdurma/devre dışı bırakma/önbellek sayfası için sayfa=uygulama_bilgisi ve uygulama adı ver.",
            listOf(
                P("sayfa", "STRING", "Açılacak ayar sayfası", Cihaz.SAYFALAR.keys.toList() + "uygulama_bilgisi"),
                P("uygulama", "STRING", "Yalnızca sayfa=uygulama_bilgisi için: uygulamanın adı")
            ), listOf("sayfa")))
        .put(fn("tv_kapat", "TELEVİZYONUN KENDİSİNİ kapatır (bekleme/uyku). İKİ ADIMLIDIR: önce onayli=false ile çağır (TV kapanmaz, kullanıcıya sorman istenir), kullanıcı SESLİ 'evet/kapat/onaylıyorum' derse onayli=true ile tekrar çağır. Uygulama kapatmak için uygulama_kapat, sohbeti bitirmek için oturumu_kapat kullan.",
            listOf(P("onayli", "BOOLEAN", "Kullanıcı 'Televizyonu kapatayım mı?' sorusuna SESLİ olarak evet dediyse true; ilk çağrıda false"))))
        .put(fn("uyku_zamanlayicisi", "Belirli bir süre sonra TV'yi kapatan zamanlayıcıyı kurar, iptal eder veya kalan süreyi söyler.",
            listOf(
                P("islem", "STRING", "Yapılacak işlem", listOf("kur", "iptal", "durum")),
                P("dakika", "INTEGER", "Yalnızca 'kur' için: kaç dakika sonra kapansın (1-${Uyku.EN_COK_DAKIKA}). 'Bir saat' = 60, 'yarım saat' = 30")
            ), listOf("islem")))
        .put(fn("kaynak_degistir", "TV'nin giriş kaynağını değiştirir: HDMI girişleri (ör. 'HDMI 1', 'HDMI 2', 'HDMI 3' ya da kullanıcının verdiği ad, ör. 'PlayStation') veya 'TV' (anten/uydu canlı yayını).",
            listOf(P("kaynak", "STRING", "Giriş adı: 'HDMI 1', 'HDMI 2', 'HDMI 3', 'TV' ya da girişin adı")), listOf("kaynak")))
        .put(fn("kutu_kisayol", "TV+ kutusunda (ekranı GÖRÜLEMEZ) bir uygulamayı/menüyü açmak için kayıtlı tuş dizisi kısayolları. calistir: kayıtlı kısayolu uygula ('kutuda YouTube'u aç'); kayit_baslat: kullanıcı adım adım tarif ederken tuşları kaydetmeye başla; kaydet: kaydı (ya da verilen 'tuslar' dizisini) bir adla sakla; sil; listele.",
            listOf(
                P("islem", "STRING", "calistir, kayit_baslat, kaydet, sil, listele", listOf("calistir", "kayit_baslat", "kaydet", "sil", "listele")),
                P("ad", "STRING", "Kısayol adı, ör. 'YouTube', 'TV+ canlı yayın', 'fizy'"),
                P("tuslar", "STRING", "İsteğe bağlı, yalnız kaydet için: 'geri*3, sol*5, yukari*3, sag, tamam' biçiminde dizi")
            ), listOf("islem")))
        .put(fn("kutu_ayarla", "TV+ (Turkcell) yayın kutusunun bağlı olduğu HDMI girişini kaydeder. Kullanıcı 'TV+ kutusu HDMI 2'de' derse kullan; 'yok' kaydı kaldırır.",
            listOf(P("giris", "STRING", "'HDMI 1'…'HDMI 4' ya da 'yok'")), listOf("giris")))
        .put(fn("kaynaklari_listele", "TV'deki giriş kaynaklarını (HDMI) adlarıyla listeler."))
        .put(fn("saat_tarih", "TV'nin saatine göre ŞU ANKİ saati, tarihi ve günü döndürür. Saat, tarih, gün, ay, yıl sorulduğunda HER ZAMAN bunu çağır; asla tahmin etme."))
}
