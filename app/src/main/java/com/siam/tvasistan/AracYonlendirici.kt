package com.siam.tvasistan

import org.json.JSONArray
import org.json.JSONObject

/**
 * ARAÇ YÖNLENDİRİCİ (Android'siz, birim testli).
 *
 * Sesli model 53 araç ve çok uzun bir talimatla yanlış araç seçiyordu (11.12.2026 teşhisi). Modele artık az sayıda ÜST ARAÇ
 * gösterilir (AracTanimi.bildirimler); her üst araç burada eski (iç) araca çevrilir, Araclar.calistir eski adlarla çalışmaya
 * devam eder. Böylece hızlı yol, tekrar koruması, söz denetçisi, oynatma kilidi gibi eski adlara bağlı her şey değişmez.
 *
 * İÇERİK yönlendirmesi (eskiden talimattaki uzun "hangi araç" kuralları) burada KODLA yapılır: platform söylendiyse o
 * platform, söylenmediyse ŞU AN AÇIK uygulama (YouTube / tarayıcı), o da yoksa türe göre (film → film_ac).
 *
 * Eski araç adları da aynen geçer (hızlı yol ve yazılı komutun eski kayıtları için).
 */
object AracYonlendirici {

    /** İçerik yönlendirmesinin bilmesi gereken tek şey: önde hangi tür uygulama var. */
    enum class Baglam { YOUTUBE, TARAYICI, DIGER }

    class Cagri(val ad: String, val args: JSONObject)

    /** Modele gösterilen üst araçlar (AracTanimi.bildirimler ile aynı küme; SozlesmeTest denetler). */
    val UST_ARACLAR = setOf(
        "uygulama", "icerik", "gorev", "ekran", "tarayici", "imlec", "kanal", "ses", "medya", "tv", "kutu", "bilgi", "hafiza", "sohbet",
    )

    /** Üst araç + islem → iç araç ve sabit argümanlar. Değerler yalnız TEST ve belge içindir; çeviri [cevir]'dedir. */
    val ISLEMLER: Map<String, List<String>> = mapOf(
        "uygulama" to listOf("ac", "kapat", "listele"),
        "ekran" to listOf("oku", "bak", "tikla", "yaz", "arama_temizle", "tus", "kaydir", "numaralari_goster", "numaraya_tikla"),
        "tarayici" to listOf("google_ara", "adres_ac", "sonuclari_listele", "sonucu_ac", "sonraki_sonuc", "onceki_sonuc",
            "secili_sonucu_ac", "sayfada_oynat", "video_oynat", "tam_ekran", "buyut", "kucult"),
        "kanal" to listOf("ac", "sonraki", "onceki", "kaydet", "sil", "listeyi_goster", "listeyi_gizle", "tv_listesi", "canli_tv"),
        "tv" to listOf("kaynak_degistir", "kaynaklari_listele", "kapat", "uyku_kur", "uyku_iptal", "uyku_durum", "durum", "guncelle", "ayarlar"),
        "kutu" to listOf("kisayol_calistir", "kayit_baslat", "kaydet", "sil", "listele", "giris_ayarla"),
        "bilgi" to listOf("mac", "arastir", "doviz", "hava", "saat", "film_oner", "film_bilgi"),
        "hafiza" to listOf("hatirla", "unut", "listele", "youtube_profili", "prime_profili", "tvplus_profili"),
        "sohbet" to listOf("kapat", "saka_ac", "saka_kapat"),
    )

    /** Yalnız verilen anahtarları kopyalar (boş/yok olanlar atlanır). */
    private fun al(a: JSONObject, vararg anahtarlar: String): JSONObject {
        val j = JSONObject()
        for (k in anahtarlar) if (a.has(k) && !a.isNull(k)) j.put(k, a.get(k))
        return j
    }

    private fun c(ad: String, args: JSONObject = JSONObject()) = Cagri(ad, args)

    /** Bilinmeyen islem: iç araç yok → çağıran 'hata' döndürür. */
    const val GECERSIZ = "__gecersiz__"

    /**
     * Üst araç çağrısını iç araca çevirir. Üst araç değilse (eski ad) olduğu gibi döner. [baglam] yalnız "icerik" için,
     * gerektiğinde çağrılır.
     */
    fun cevir(ad: String, a: JSONObject, baglam: () -> Baglam): Cagri {
        val r = cevirIc(ad, a, baglam)
        if (r.ad != GECERSIZ) return r
        val islem = a.optString("islem")
        return Cagri(GECERSIZ, JSONObject().put("hata",
            (if (islem.isBlank()) "'$ad' için islem verilmedi." else "'$ad' için '$islem' diye bir islem yok.") +
                " Geçerli islem değerleri: ${ISLEMLER[ad].orEmpty().joinToString(", ")}."))
    }

    private fun cevirIc(ad: String, a: JSONObject, baglam: () -> Baglam): Cagri {
        val islem = a.optString("islem")
        return when (ad) {
            "uygulama" -> when (islem) {
                "ac" -> c("uygulama_ac", al(a, "ad"))
                "kapat" -> c("uygulama_kapat", al(a, "ad"))
                "listele" -> c("uygulamalari_listele")
                else -> c(GECERSIZ)
            }
            "icerik" -> icerik(a, baglam)
            "gorev" -> c("gorev_yap", al(a, "uygulama", "hedef"))
            "ekran" -> when (islem) {
                "oku" -> c("ekrani_oku")
                "bak" -> c("ekrana_bak", al(a, "ne_ariyorum"))
                "tikla" -> c("tikla", al(a, "metin", "onayli"))
                "yaz" -> c("yaz", al(a, "metin", "gonder"))
                "arama_temizle" -> c("arama_temizle")
                "tus" -> c("tus", al(a, "tus", "tekrar"))
                "kaydir" -> c("kaydir", al(a, "yon", "miktar"))
                "numaralari_goster" -> c("numaralari_goster")
                "numaraya_tikla" -> c("numaraya_tikla", al(a, "numara", "onayli"))
                else -> c(GECERSIZ)
            }
            "tarayici" -> when (islem) {
                "google_ara" -> c("web_ara", al(a, "sorgu"))
                "adres_ac" -> c("url_ac", al(a, "url"))
                "sonuclari_listele" -> c("arama_sonucu", JSONObject().put("islem", "listele"))
                "sonucu_ac" -> c("arama_sonucu", al(a, "sira").put("islem", "ac"))
                "sonraki_sonuc" -> c("arama_sonucu", JSONObject().put("islem", "sonraki"))
                "onceki_sonuc" -> c("arama_sonucu", JSONObject().put("islem", "onceki"))
                "secili_sonucu_ac" -> c("arama_sonucu", JSONObject().put("islem", "sec"))
                "sayfada_oynat" -> c("sayfada_oynat", al(a, "ne"))
                "video_oynat" -> c("video_oynat")
                "tam_ekran" -> c("video_tam_ekran")
                "buyut", "kucult" -> c("sayfa_boyutu", al(a, "miktar").put("islem", islem))
                else -> c(GECERSIZ)
            }
            "kanal" -> when (islem) {
                "ac" -> c("kanal_ac", al(a, "kanal"))
                "sonraki", "onceki" -> c("kanal_degistir", al(a, "adet").put("yon", islem))
                "kaydet" -> c("kanal_kaydet", al(a, "kanal", "numara"))
                "sil" -> c("kanal_kaydet", al(a, "kanal").put("sil", true))
                "listeyi_goster" -> c("kanal_listesi", JSONObject().put("islem", "goster"))
                "listeyi_gizle" -> c("kanal_listesi", JSONObject().put("islem", "gizle"))
                "tv_listesi" -> c("kanal_listesi", JSONObject().put("islem", "tv"))
                "canli_tv" -> c("canli_tv_ac")
                else -> c(GECERSIZ)
            }
            "tv" -> when (islem) {
                "kaynak_degistir" -> c("kaynak_degistir", al(a, "kaynak"))
                "kaynaklari_listele" -> c("kaynaklari_listele")
                "kapat" -> c("tv_kapat", JSONObject().put("onayli", a.optBoolean("onayli", false)))
                "uyku_kur" -> c("uyku_zamanlayicisi", al(a, "dakika").put("islem", "kur"))
                "uyku_iptal" -> c("uyku_zamanlayicisi", JSONObject().put("islem", "iptal"))
                "uyku_durum" -> c("uyku_zamanlayicisi", JSONObject().put("islem", "durum"))
                "durum" -> c("cihaz_durumu")
                "guncelle" -> c("guncelle")
                "ayarlar" -> c("ayarlari_ac", al(a, "sayfa", "uygulama"))
                else -> c(GECERSIZ)
            }
            "kutu" -> when (islem) {
                "kisayol_calistir" -> c("kutu_kisayol", al(a, "ad").put("islem", "calistir"))
                "kayit_baslat" -> c("kutu_kisayol", JSONObject().put("islem", "kayit_baslat"))
                "kaydet" -> c("kutu_kisayol", al(a, "ad", "tuslar").put("islem", "kaydet"))
                "sil" -> c("kutu_kisayol", al(a, "ad").put("islem", "sil"))
                "listele" -> c("kutu_kisayol", JSONObject().put("islem", "listele"))
                "giris_ayarla" -> c("kutu_ayarla", al(a, "giris"))
                else -> c(GECERSIZ)
            }
            "bilgi" -> when (islem) {
                "mac" -> c("mac_bilgisi", al(a, "takim", "kapsam", "sorgu"))
                "arastir" -> c("internette_arastir", al(a, "sorgu", "guncellik", "konu", "baglam"))
                "doviz" -> c("doviz_kuru", al(a, "birim"))
                "hava" -> c("hava_durumu", al(a, "sehir"))
                "saat" -> c("saat_tarih")
                "film_oner" -> c("film_oner", al(a, "film_turu", "donem", "yil_en_az", "yil_en_cok", "dizi", "platform", "haric", "sorgu"))
                "film_bilgi" -> c("film_bilgi", al(a, "ad", "yil"))
                else -> c(GECERSIZ)
            }
            "hafiza" -> when (islem) {
                "hatirla" -> c("hatirla", al(a, "bilgi", "kategori"))
                "unut" -> c("unut", al(a, "aranan"))
                "listele" -> c("hatirladiklarim")
                "youtube_profili" -> c("youtube_profili", al(a, "ad"))
                "prime_profili" -> c("prime_profili", al(a, "ad"))
                "tvplus_profili" -> c("tvplus_profili", al(a, "ad"))
                else -> c(GECERSIZ)
            }
            "sohbet" -> when (islem) {
                "kapat" -> c("oturumu_kapat")
                "saka_ac" -> c("saka_modu", JSONObject().put("acik", true))
                "saka_kapat" -> c("saka_modu", JSONObject().put("acik", false))
                else -> c(GECERSIZ)
            }
            // ses, medya, imlec ve eski adlar aynen geçer
            else -> c(ad, a)
        }
    }

    private val TARAYICI_SOZU = Regex("tarayici|internet|google|web|chrome|browser|yandex|opera|firefox")

    /**
     * İÇERİK: eskiden modelin talimattan seçtiği 7 araç (akilli_ara, youtube_oynat, youtube_ara, film_ac, spotify_ara,
     * abonelikte_ara, web_ara) arasındaki seçim. Kurallar eski talimatla aynıdır:
     *  - fragman istendiyse film_ac(fragman)
     *  - platform söylendiyse: YouTube → youtube_oynat (yalnız arama istendiyse youtube_ara); Spotify → spotify_ara;
     *    tarayıcı/Google → akilli_ara(platform=tarayıcı); diğerleri (Prime, TOD…) → akilli_ara(platform) (abonelik denetimi orada)
     *  - söylenmediyse ve YouTube önde → youtube_oynat / youtube_ara; tarayıcı önde → akilli_ara (açık tarayıcıda)
     *  - söylenmediyse ve tür film → film_ac (nerede yasal yayında, aboneliğe göre aç, doğrula)
     *  - kalan her şey → akilli_ara (açık uygulamaya ya da türe göre karar verir; belirsizse soru_sor döner)
     */
    private fun icerik(a: JSONObject, baglam: () -> Baglam): Cagri {
        val sorgu = a.optString("sorgu").trim()
        val platform = a.optString("platform").trim()
        val tur = a.optString("tur").trim()
        val np = Uygulamalar.normal(platform)
        val sadeceAra = a.optBoolean("sadece_ara", false)
        fun youtube() = if (sadeceAra) c("youtube_ara", JSONObject().put("sorgu", sorgu))
            else c("youtube_oynat", JSONObject().put("sorgu", sorgu).apply { if (a.has("sira")) put("sira", a.optInt("sira", 1)) })
        fun akilli(p: String) = c("akilli_ara", JSONObject().put("sorgu", sorgu).apply {
            if (p.isNotBlank()) put("platform", p)
            if (tur.isNotBlank()) put("tur", tur)
        })
        if (a.optBoolean("fragman", false)) return c("film_ac", JSONObject().put("ad", sorgu).put("fragman", true))
        if (np.isNotBlank()) return when {
            np.contains("youtube") || np == "yt" -> youtube()
            np.contains("spotify") || np.contains("spotfy") ->
                c("spotify_ara", JSONObject().put("sorgu", sorgu).apply { if (a.has("hemen_cal")) put("hemen_cal", a.optBoolean("hemen_cal")) })
            TARAYICI_SOZU.containsMatchIn(np) -> akilli("tarayıcı")
            else -> akilli(platform)
        }
        return when (baglam()) {
            Baglam.YOUTUBE -> youtube()
            Baglam.TARAYICI -> akilli("")
            Baglam.DIGER -> if (tur == "film") c("film_ac", JSONObject().put("ad", sorgu)) else akilli("")
        }
    }

    /**
     * İç araç sonuçları modele eski araç adlarını önerir ("youtube_oynat'ı sira=2 ile tekrar çağır"); model artık yalnız üst
     * araçları görür. Sonuçtaki YAZI değerlerinde eski adlar üst araç biçimine çevrilir (anahtarlar değişmez).
     * "yaz", "ses", "medya", "imlec" Türkçe sözcük ya da aynı adla kaldığı için çevrilmez.
     */
    val ESKI_YENI: Map<String, String> = mapOf(
        "uygulama_ac" to "uygulama(islem=ac)", "uygulama_kapat" to "uygulama(islem=kapat)", "uygulamalari_listele" to "uygulama(islem=listele)",
        "akilli_ara" to "icerik", "youtube_oynat" to "icerik", "film_ac" to "icerik", "abonelikte_ara" to "icerik", "icerik_ara" to "icerik",
        "youtube_ara" to "icerik(sadece_ara=true)", "spotify_ara" to "icerik(platform=Spotify)",
        "gorev_yap" to "gorev", "ekranda_gorev" to "gorev",
        "ekrani_oku" to "ekran(islem=oku)", "ekrana_bak" to "ekran(islem=bak)", "tikla" to "ekran(islem=tikla)", "tus" to "ekran(islem=tus)",
        "kaydir" to "ekran(islem=kaydir)", "numaralari_goster" to "ekran(islem=numaralari_goster)", "numaraya_tikla" to "ekran(islem=numaraya_tikla)",
        "web_ara" to "tarayici(islem=google_ara)", "url_ac" to "tarayici(islem=adres_ac)", "arama_sonucu" to "tarayici(islem=sonucu_ac)",
        "sayfada_oynat" to "tarayici(islem=sayfada_oynat)", "video_oynat" to "tarayici(islem=video_oynat)",
        "video_tam_ekran" to "tarayici(islem=tam_ekran)", "sayfa_boyutu" to "tarayici(islem=buyut/kucult)",
        "kanal_ac" to "kanal(islem=ac)", "kanal_degistir" to "kanal(islem=sonraki/onceki)", "kanal_kaydet" to "kanal(islem=kaydet)",
        "kanal_listesi" to "kanal(islem=listeyi_goster)", "canli_tv_ac" to "kanal(islem=canli_tv)",
        "kaynak_degistir" to "tv(islem=kaynak_degistir)", "kaynaklari_listele" to "tv(islem=kaynaklari_listele)", "tv_kapat" to "tv(islem=kapat)",
        "uyku_zamanlayicisi" to "tv(islem=uyku_kur)", "cihaz_durumu" to "tv(islem=durum)", "guncelle" to "tv(islem=guncelle)",
        "ayarlari_ac" to "tv(islem=ayarlar)",
        "kutu_kisayol" to "kutu(islem=kisayol_calistir)", "kutu_ayarla" to "kutu(islem=giris_ayarla)",
        "internette_arastir" to "bilgi(islem=arastir)", "mac_bilgisi" to "bilgi(islem=mac)", "doviz_kuru" to "bilgi(islem=doviz)", "hava_durumu" to "bilgi(islem=hava)",
        "saat_tarih" to "bilgi(islem=saat)", "film_oner" to "bilgi(islem=film_oner)", "film_bilgi" to "bilgi(islem=film_bilgi)",
        "hatirla" to "hafiza(islem=hatirla)", "unut" to "hafiza(islem=unut)", "hatirladiklarim" to "hafiza(islem=listele)",
        "youtube_profili" to "hafiza(islem=youtube_profili)",
        "prime_profili" to "hafiza(islem=prime_profili)",
        "tvplus_profili" to "hafiza(islem=tvplus_profili)",
        "oturumu_kapat" to "sohbet(islem=kapat)", "saka_modu" to "sohbet(islem=saka_ac/saka_kapat)",
    )

    /** Alt çizgili adlar her yerde; tek sözcüklü olanlar (tikla, tus, unut...) yalnız çağrı biçiminde ("tikla(") çevrilir. */
    private val ESKI_AD = Regex("\\b(?:(" + ESKI_YENI.keys.filter { '_' in it }.sortedByDescending { it.length }.joinToString("|") +
        ")\\b|(" + ESKI_YENI.keys.filter { '_' !in it }.joinToString("|") + ")(?=\\())")

    fun metniCevir(m: String): String = ESKI_AD.replace(m) { ESKI_YENI[it.value] ?: it.value }.replace(CIFT_PARANTEZ, "$1, ")

    /** "ekran(islem=tikla)(metin='Oynat')" gibi birleşmeleri "ekran(islem=tikla, metin='Oynat')" yapar. */
    private val CIFT_PARANTEZ = Regex("(\\([^()]*)\\)\\(")

    /** Sonuç nesnesindeki tüm yazı değerlerini çevirir (yerinde değil, kopya döner). */
    fun sonucuCevir(r: JSONObject): JSONObject {
        val y = JSONObject()
        for (k in r.keys()) y.put(k, degerCevir(r.opt(k)))
        return y
    }

    private fun degerCevir(v: Any?): Any? = when (v) {
        is String -> metniCevir(v)
        is JSONObject -> sonucuCevir(v)
        is JSONArray -> JSONArray().also { l -> for (i in 0 until v.length()) l.put(degerCevir(v.opt(i))) }
        else -> v
    }
}
