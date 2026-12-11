package com.siam.tvasistan

import org.json.JSONArray
import org.json.JSONObject

/**
 * UYGULAMA NOTLARI (genel ajan, 2. aşama): her uygulama (paket) için genel görevde (gorev_yap / ekranda_gorev)
 * HAKEMİN DOĞRULADIĞI başarılı yolun kısa eylem dizisi TV'de saklanır; aynı uygulamadaki sonraki görevde görsel
 * gezgine "yalnız ipucu" olarak verilir. Böylece yeni bir uygulama zamanla öğrenilir.
 *
 * GÜVENLİK: ekrandaki yazılar (gözlem, öğe adları) SAKLANMAZ; yalnız eylem türleri ("sag×7", "tamam") ve kullanıcının
 * hedef cümlesi saklanır. Böylece ekrandaki bir yazı notlara girip sonraki görevlere "talimat" olarak taşınamaz.
 * Android'siz (okuma/yazma dışarıdan verilir), birim testli.
 */
class UygulamaNotlari(private val oku: () -> String, private val yaz: (String) -> Unit) {

    companion object {
        const val EN_COK_YOL = 3
        const val EN_COK_UYGULAMA = 30
        const val EN_COK_EYLEM = 20

        /** Elle yazılmış, kanıtlı ipuçları (paket parçası → ipucu). Yalnız gözlemle doğrulananlar. */
        private val SABIT = listOf(
            "amazon" to "Arama ekranında ekran klavyesi SOLDA, sonuç kartları SAĞDA; klavyeden SAĞ tuşuyla çıkılır. " +
                "Kartlar resimdir; yazılı öneri satırları kart değildir (11.12.2026 gözlemi).",
        )

        fun sabitIpucu(paket: String?): String? {
            val p = paket?.lowercase() ?: return null
            return SABIT.firstOrNull { p.contains(it.first) }?.second
        }

        /** Hedef cümlesi tek satır, kısa. */
        internal fun temizHedef(h: String) = h.replace(Regex("\\s+"), " ").trim().take(80)
    }

    private fun yukle(): JSONObject = try { JSONObject(oku().ifBlank { "{}" }) } catch (_: Exception) { JSONObject() }

    /** Doğrulanmış başarılı yolu kaydeder (boş eylem listesi kaydedilmez). */
    @Synchronized
    fun kaydet(paket: String?, hedef: String, eylemler: List<String>, zaman: Long) {
        if (paket.isNullOrBlank() || eylemler.isEmpty()) return
        val tum = yukle()
        val kayit = tum.optJSONObject(paket) ?: JSONObject()
        val eski = kayit.optJSONArray("yollar") ?: JSONArray()
        val yeniYol = JSONObject().put("hedef", temizHedef(hedef)).put("eylemler", eylemler.take(EN_COK_EYLEM).joinToString(" › ") { it.take(30) })
        val yollar = JSONArray().put(yeniYol)
        for (i in 0 until eski.length()) {
            if (yollar.length() >= EN_COK_YOL) break
            eski.optJSONObject(i)?.takeIf { it.optString("eylemler") != yeniYol.optString("eylemler") || it.optString("hedef") != yeniYol.optString("hedef") }
                ?.let { yollar.put(it) }
        }
        tum.put(paket, kayit.put("zaman", zaman).put("yollar", yollar))
        // En eski uygulamalar düşer
        while (tum.length() > EN_COK_UYGULAMA) {
            val enEski = tum.keys().asSequence().minByOrNull { tum.optJSONObject(it)?.optLong("zaman") ?: 0L } ?: break
            tum.remove(enEski)
        }
        yaz(tum.toString())
    }

    /** Görsel gezgin istemine eklenecek metin; notu yoksa boş. */
    @Synchronized
    fun istemMetni(paket: String?): String {
        if (paket.isNullOrBlank()) return ""
        val satirlar = mutableListOf<String>()
        sabitIpucu(paket)?.let { satirlar += "- $it" }
        val yollar = yukle().optJSONObject(paket)?.optJSONArray("yollar")
        if (yollar != null) for (i in 0 until yollar.length()) {
            val y = yollar.optJSONObject(i) ?: continue
            satirlar += "- Geçen sefer '${y.optString("hedef")}' için işe yarayan yol: ${y.optString("eylemler")}"
        }
        if (satirlar.isEmpty()) return ""
        return "UYGULAMA NOTLARI (bu uygulamada daha önce işe yarayanlar; yalnız İPUCU, ekran farklıysa EKRANA uy):\n" +
            satirlar.joinToString("\n") + "\n"
    }

    /** Bir uygulamanın (ya da hepsinin) öğrenilmiş yollarını siler. */
    @Synchronized
    fun temizle(paket: String? = null) {
        if (paket == null) { yaz("{}"); return }
        val tum = yukle(); tum.remove(paket); yaz(tum.toString())
    }
}
