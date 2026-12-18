package com.siam.tvasistan

import java.io.InterruptedIOException

/**
 * Metin/görsel Gemini modellerinin deneme sırası (Android'siz, birim testli). Yazılı komut (MetinKomut) ve ekran gezgini
 * (GorselGezgin) AYNI hafızayı ([ORTAK]) kullanır: birinin takıldığı modeli diğeri baştan beklemez.
 *
 * Neden (19.12.2026 yazılı komut ölçümü): gemini-3.6-flash art arda 60 sn zaman aşımı verdi; yalnız kota hatası
 * hatırlandığı için HER komut aynı modeli yeniden bekledi (basit komut ortancası 62 sn, yedek modelin işi 2-5 sn).
 *
 * Sıra: sağlıklı modeller (verilen sırayla) → yakında cevap vermeyenler → kotası dolanlar. Hiçbir model listeden çıkmaz.
 */
class ModelSirasi(private val simdi: () -> Long) {

    companion object {
        /** Zaman aşımı / 503 veren model bu süre listenin sonunda bekler. */
        const val TAKILMA_BEKLEME_MS = 10 * 60_000L
        const val KOTA_BEKLEME_MS = 3 * 3600_000L
        val ORTAK = ModelSirasi { System.currentTimeMillis() }

        /** Model cevap vermedi mi (zaman aşımı ya da 503)? İnternet yok, 400, anahtar hatası vb. SAYILMAZ. */
        fun takildiMi(e: Exception): Boolean = e is InterruptedIOException || e.message.orEmpty().startsWith("HTTP 503")
    }

    private val takilan = HashMap<String, Long>()   // model → bitiş anı
    private val kotaDolu = HashMap<String, Long>()

    private fun derece(m: String, t: Long) = when {
        (kotaDolu[m] ?: 0L) > t -> 2
        (takilan[m] ?: 0L) > t -> 1
        else -> 0
    }

    @Synchronized
    fun sirala(modeller: List<String>): List<String> { val t = simdi(); return modeller.sortedBy { derece(it, t) } }

    /** [sira] içinde [model]'den sonra denenecek SAĞLIKLI bir yedek var mı (varsa kısa beklenebilir). */
    @Synchronized
    fun yedekVar(sira: List<String>, model: String): Boolean {
        val t = simdi()
        return sira.drop(sira.indexOf(model) + 1).any { derece(it, t) == 0 }
    }

    @Synchronized
    fun kota(model: String) { kotaDolu[model] = simdi() + KOTA_BEKLEME_MS }

    /** Takılma hatasıysa modeli geçici olarak sona alır ve true döner. */
    @Synchronized
    fun hata(model: String, e: Exception): Boolean {
        if (!takildiMi(e)) return false
        takilan[model] = simdi() + TAKILMA_BEKLEME_MS
        return true
    }

    @Synchronized
    fun basarili(model: String) { takilan.remove(model) }
}
