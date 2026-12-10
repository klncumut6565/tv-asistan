package com.siam.tvasistan.arastirma

import java.io.IOException

/**
 * SEÇİCİ YENİDEN DENEME — YALNIZ yan etkisiz ağ OKUMALARI için (JustWatch, YouTube arama sayfası).
 * Kanal/ses/tuş gibi TV eylemleri bununla ASLA sarılmaz (tekrar = iki kez zaplama).
 * Yalnız geçici hatalarda dener: bağlantı/zaman aşımı (IOException) ya da mesajında HTTP 429/5xx geçen hata.
 * Kaynak fikir: LangGraph RetryPolicy (initial_interval, backoff_factor, retry_on), Kotlin'de en küçük karşılığı.
 */
object AgYeniden {

    /** Geçici (yeniden denemeye değer) hata mı? HTTP 4xx (429 hariç) kalıcıdır. */
    fun geciciMi(e: Throwable): Boolean {
        if (e !is IOException) return false
        // Güvenlik/yönlendirme reddi kalıcıdır (WebAlici: "Güvensiz adres", "…engellendi", "…yönlendirme")
        if (Regex("(?i)güvensiz|engellendi|yönlendirme").containsMatchIn(e.message.orEmpty())) return false
        val kod = Regex("HTTP (\\d{3})").find(e.message.orEmpty())?.groupValues?.get(1)?.toIntOrNull() ?: return true
        return kod == 429 || kod >= 500
    }

    /** [islem]'i en çok [deneme] kez çalıştırır; denemeler arası [ilkMs], [ilkMs]×2… bekler. Kalıcı hatayı hemen fırlatır. */
    fun <T> dene(deneme: Int = 2, ilkMs: Long = 500, bekle: (Long) -> Unit = { Thread.sleep(it) }, islem: () -> T): T {
        var son: Throwable? = null
        var ms = ilkMs
        repeat(deneme.coerceIn(1, 3)) { i ->
            try { return islem() } catch (e: Throwable) {
                son = e
                if (!geciciMi(e) || i == deneme - 1) throw e
                bekle(ms); ms *= 2
            }
        }
        throw son ?: IllegalStateException("deneme yok")
    }
}
