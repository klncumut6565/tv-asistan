package com.siam.tvasistan

/**
 * AYNI KANAL NUMARASI ART ARDA GÖNDERİLMESİN (25.12.2026, TV logu): "ATV'yi aç" → Gemini kanal_ac(ATV) çağırdı, girdi dökümü
 * araç çağrısından SONRA geldiği için yerel hızlı yol da çalıştı → 363 yarım saniye arayla iki kez gönderildi, TV 63 ya da
 * 3'ü açtı. Aynı numara [PENCERE_MS] içinde ikinci kez gelirse gönderilmez. Kısa pencere: kullanıcı yanlış açılınca
 * tekrar söylerse (birkaç saniye sonra) yine gönderilir. Android'siz, birim testli.
 */
class KanalRakamKilidi(private val pencereMs: Long = PENCERE_MS) {
    companion object { const val PENCERE_MS = 3_000L }

    private var son: String? = null
    private var zaman = 0L

    /** [numara] şimdi gönderilebilir mi? Evetse gönderim kaydedilir. */
    @Synchronized
    fun izinVer(numara: String, simdi: Long): Boolean {
        if (numara == son && simdi - zaman in 0 until pencereMs) return false
        son = numara; zaman = simdi
        return true
    }
}
