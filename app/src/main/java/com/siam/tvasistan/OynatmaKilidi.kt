package com.siam.tvasistan

import org.json.JSONObject

/**
 * KORUMALI OYNATMA KİLİDİ — Prime/Netflix/TOD gibi uygulamalarda film oynarken ekran görüntüsü kopya koruması
 * nedeniyle SİYAH gelir. Model bunu "açılmadı" sanıp geri çıkıyor ve filmi yeniden açıyordu (11.12.2026, Prime'da
 * Blade Runner döngüsü). Siyah ekran + öndeki uygulama korumalı akış uygulaması = video oynuyor: görev bitti sinyali.
 * Sinyalden sonra aynı model turunda (kullanıcı yeni bir şey söyleyene kadar, en çok [SURE_MS]) geri çıkma ve
 * yeniden arama/açma engellenir. Android'siz, birim testli.
 */
class OynatmaKilidi {

    companion object {
        const val SURE_MS = 90_000L

        /** Oynatırken ekran görüntüsü siyah gelen (DRM) akış uygulamaları. YouTube BİLEREK yok (görüntüsü alınabiliyor). */
        private val KORUMALI = listOf(
            "amazon", "primevideo", "netflix", "disney", "todtv", "digiturk", "exxen", "blutv", "gain", "hbo", "max",
            "tabii", "tivibu", "dsmart", "beinconnect", "ssport", "mubi", "appletv",
        )

        fun korumaliAkis(paket: String?): Boolean {
            val p = paket?.lowercase() ?: return false
            return KORUMALI.any { p.contains(it) }
        }

        /** Oynayan videoyu bozan/yeniden başlatan araçlar. */
        private val YENIDEN_ACAN = setOf("abonelikte_ara", "akilli_ara", "icerik_ara", "film_ac", "uygulama_ac", "ekranda_gorev", "gorev_yap", "sayfada_oynat")

        const val TAMAM_MESAJI = "VİDEO OYNUYOR: akış uygulaması önde ve görüntü kopya korumalı olduğu için ekran SİYAH görünüyor; " +
            "bu, oynatıcının açık olduğunu gösterir. GÖREV TAMAMLANDI: geri ÇIKMA, başka tuşa BASMA, yeniden ARAMA/AÇMA. " +
            "Kullanıcıya kısaca 'Açtım, oynuyor' de."
    }

    @Volatile private var ani = 0L
    @Volatile private var paket: String? = null

    /** Korumalı video oynuyor (siyah ekran + akış uygulaması önde) görüldü. */
    fun kur(zaman: Long, p: String?) { ani = zaman; paket = p }

    /** Kullanıcı yeni bir şey söyledi / yeni komut: kilit kalkar. */
    fun sifirla() { ani = 0L; paket = null }

    /** Çağrı oynayan videoyu bozacaksa modele dönülecek hata metni; değilse null. */
    fun engel(ad: String, args: JSONObject, zaman: Long, aktifPaket: String?): String? {
        if (ani == 0L || zaman - ani > SURE_MS || aktifPaket == null || aktifPaket != paket) return null
        val geri = ad == "tus" && args.optString("tus") in setOf("geri", "ana_ekran")
        if (!geri && ad !in YENIDEN_ACAN) return null
        return "ENGELLENDİ: video zaten oynuyor (korumalı akış, siyah ekran). Görev tamamlandı; '$ad' oynatmayı bozar. " +
            "Kullanıcıya 'Açtım, oynuyor' de. Kullanıcı açıkça başka bir şey isterse o zaman yap."
    }
}
