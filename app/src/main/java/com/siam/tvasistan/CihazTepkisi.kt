package com.siam.tvasistan

/**
 * CİHAZ TEPKİSİ — bir eylemden (tıklama, uygulama açma, oynatma…) hemen sonra TV'nin gösterdiği kısa bildirim (toast)
 * ve uyarı/iletişim penceresi yazıları. Araç sonucuna `cihaz_tepkisi` olarak eklenir; böylece model ek ekran görüntüsü
 * almadan "Giriş yapmanız gerekiyor", "Bu içerik bölgenizde yok", "İnternet bağlantısı yok" gibi tepkileri öğrenir ve
 * yanlışlıkla "açtım" demez. Android'siz, birim testli.
 * Kaynak fikir: your-friend ToolExecutor.ResultDecorator (Apache-2.0), Kotlin'de yeniden yazıldı.
 */
class CihazTepkisi(private val kapasite: Int = 12) {

    private class Kayit(val zaman: Long, val metin: String)

    private val kayitlar = ArrayDeque<Kayit>()

    /** Erişilebilirlik olayından gelen yazı ([zaman] = SystemClock.elapsedRealtime). Boş/çok kısa yazılar atlanır. */
    @Synchronized
    fun ekle(zaman: Long, tur: String, metin: String) {
        val m = metin.replace(Regex("\\s+"), " ").trim()
        if (m.length < 3) return
        kayitlar.addLast(Kayit(zaman, "$tur: ${m.take(120)}"))
        while (kayitlar.size > kapasite) kayitlar.removeFirst()
    }

    /** [baslangic] anından sonra gelen tepkiler (en çok 3, tekrarsız, eski → yeni). */
    @Synchronized
    fun sonrasi(baslangic: Long): List<String> =
        kayitlar.filter { it.zaman >= baslangic }.map { it.metin }.distinct().takeLast(3)

    companion object {
        /** Sonuca tepki eklenecek eylem araçları. */
        val EYLEM_ARACLARI = setOf(
            "tikla", "numaraya_tikla", "uygulama_ac", "url_ac", "video_oynat", "medya", "kanal_ac",
            "youtube_oynat", "film_ac", "sayfada_oynat", "ekranda_gorev", "gorev_yap", "abonelikte_ara", "akilli_ara", "icerik_ara",
        )

        /** Kısa araçlar: tepki gelsin diye sonuç dönmeden en az bu kadar beklenir (uzun araçlar zaten saniyeler sürer). */
        val KISA_ARACLAR = setOf("tikla", "numaraya_tikla", "uygulama_ac", "url_ac")
        const val BEKLEME_MS = 700L

        /** Olay sınıf adı bir uyarı/iletişim penceresi mi (Toast ayrı olay türüyle gelir). */
        fun pencereUyarisiMi(sinif: String?): Boolean =
            sinif != null && (sinif.contains("Dialog", ignoreCase = true) || sinif.contains("Alert", ignoreCase = true))
    }
}
