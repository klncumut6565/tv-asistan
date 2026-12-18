package com.siam.tvasistan

import org.json.JSONObject

/**
 * TANI (yalnız ölçüm; davranışı DEĞİŞTİRMEZ, Android'siz, birim testli): Gemini araç çağrılarının yaşam döngüsü.
 *
 * Soru: araç sürerken söze girilirse ("interrupted") ne oluyor? gemini-3.8-live'da toolCallCancellation'ın hiç gelmediği,
 * modelin aynı çağrıyı yeni kimlikle tekrarladığı bildirildi (discuss.ai.google.dev 186229 ve 196216). TV'de olup olmadığı
 * buradaki satırlarla görülür. Her fonksiyon log satırı döner; null = yazılacak bir şey yok.
 * Argümanlar loga YAZILMAZ (kullanıcı sözü içerebilir), yalnız tekrarı tanımak için karşılaştırılır.
 */
class AracIzleme(private val simdi: () -> Long) {

    private class Cagri(val ad: String, val imza: String, val gelis: Long) {
        var durum = "sırada"
        var kesinti = 0L   // sürerken ilk kesintinin anı (0 = kesilmedi)
    }

    companion object {
        /** Kesilen çağrının aynısı bu süre içinde yeniden gelirse "kesinti sonrası tekrar" sayılır. */
        const val TEKRAR_MS = 30_000L
        private const val EN_COK = 32
    }

    private val suren = LinkedHashMap<String, Cagri>()
    /** imza → kesinti anı */
    private val kesilen = LinkedHashMap<String, Long>()

    @Synchronized
    fun geldi(id: String, ad: String, args: JSONObject): String? {
        val t = simdi()
        val imza = ad + AracKorumasi.normal(args)
        suren[id] = Cagri(ad, imza, t)
        buda(suren)
        val k = kesilen[imza] ?: return null
        if (t - k > TEKRAR_MS) { kesilen.remove(imza); return null }
        return "KESİNTİ SONRASI TEKRAR: $ad yeni kimlikle yine geldi, kesintiden ${t - k} ms sonra"
    }

    @Synchronized
    fun basladi(id: String) { suren[id]?.durum = "çalışıyor" }

    @Synchronized
    fun bitti(id: String) { suren[id]?.durum = "bitti, cevap bekliyor" }

    /** Sunucu "interrupted" dedi: cevabı henüz gönderilmemiş çağrılar. */
    @Synchronized
    fun kesildi(): String? {
        if (suren.isEmpty()) return null
        val t = simdi()
        for (c in suren.values) {
            if (c.kesinti == 0L) c.kesinti = t
            kesilen[c.imza] = t
        }
        buda(kesilen)
        return "kesinti geldi, süren araç: " + suren.values.joinToString { "${it.ad} (${it.durum}, ${t - it.gelis} ms)" }
    }

    /** Sunucu toolCallCancellation gönderdi. */
    @Synchronized
    fun iptal(kimlikler: List<String>): String =
        "İPTAL MESAJI geldi: " + kimlikler.joinToString { id -> suren[id]?.let { "${it.ad} (${it.durum})" } ?: "bilinmeyen/bitmiş çağrı" }

    /** Araç cevabı gönderildi; çağrı kesintiye uğramışsa geç cevap satırı döner. */
    @Synchronized
    fun gonderildi(id: String): String? {
        val c = suren.remove(id) ?: return null
        if (c.kesinti == 0L) return null
        val t = simdi()
        return "GEÇ CEVAP: ${c.ad} sonucu kesintiden ${t - c.kesinti} ms sonra hazır oldu (araç toplam ${t - c.gelis} ms)"
    }

    private fun <V> buda(m: LinkedHashMap<String, V>) {
        while (m.size > EN_COK) m.remove(m.keys.first())
    }
}
