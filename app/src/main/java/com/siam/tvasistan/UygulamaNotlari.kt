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
 *
 * 24.12.2026 (ruflo "verified-outcome learning loop" fikrinden): DOĞRULANMIŞ başarısızlıklar da uyarı olarak saklanır
 * (yalnız [OGRENILIR] türleri: nesnel ölçülen; modelin "olmuyor" demesi, doğrulanamadı, iptal, ağ/kota, güvenlik ASLA).
 * Notlar 30 günden eskiyse ya da uygulama sürümü değiştiyse (menü değişmiş olabilir) kullanılmaz.
 */
class UygulamaNotlari(private val oku: () -> String, private val yaz: (String) -> Unit) {

    companion object {
        const val EN_COK_YOL = 3
        const val EN_COK_UYGULAMA = 30
        const val EN_COK_EYLEM = 20
        const val EN_COK_UYARI = 2
        const val OMUR_MS = 30L * 24 * 3600 * 1000

        /** Öğrenilebilir başarısızlık türleri (GorselGezgin.Sonuc.basarisizlikTuru): yalnız nesnel ölçülenler. */
        val OGRENILIR = mapOf(
            "ekran_degismedi" to "ekran 3 adım değişmedi",
            "hakem_reddetti" to "son kontrol hedefe ulaşılmadığını gördü",
            "adim_siniri" to "adım sınırı doldu, hedefe varılamadı",
        )

        /** Elle yazılmış, kanıtlı ipuçları (paket parçası → ipucu). Yalnız gözlemle doğrulananlar. */
        private val SABIT = listOf(
            "amazon" to "Arama ekranında ekran klavyesi SOLDA, sonuç kartları SAĞDA; klavyeden SAĞ tuşuyla çıkılır. " +
                "Kartlar resimdir; yazılı öneri satırları kart değildir (11.12.2026 gözlemi).",
        )

        fun sabitIpucu(paket: String?): String? {
            val p = paket?.lowercase() ?: return null
            return SABIT.firstOrNull { p.contains(it.first) }?.second
        }

        /** Korumalı video oynuyorsa (siyah ekran) gezginin "başarısız" sonucu yanıltıcıdır: uyarı yazılmaz; başarı her zaman yazılır. */
        fun notYazilirMi(basarili: Boolean, korumaliOynuyor: Boolean) = basarili || !korumaliOynuyor

        /** Hedef cümlesi tek satır, kısa. */
        internal fun temizHedef(h: String) = h.replace(Regex("\\s+"), " ").trim().take(80)
    }

    private fun yukle(): JSONObject = try { JSONObject(oku().ifBlank { "{}" }) } catch (_: Exception) { JSONObject() }

    /** Doğrulanmış başarılı yolu kaydeder (boş eylem listesi kaydedilmez). */
    @Synchronized
    fun kaydet(paket: String?, hedef: String, eylemler: List<String>, zaman: Long, surum: String = "") {
        if (paket.isNullOrBlank() || eylemler.isEmpty()) return
        val tum = yukle()
        val kayit = bayatlariAt(surumuUydur(tum.optJSONObject(paket) ?: JSONObject(), surum), zaman)
        val eski = kayit.optJSONArray("yollar") ?: JSONArray()
        val yeniYol = JSONObject().put("hedef", temizHedef(hedef)).put("eylemler", dizi(eylemler)).put("zaman", zaman)
        // Aynı hedef artık başarılı: o hedefin başarısızlık uyarısı düşer
        kayit.optJSONArray("uyarilar")?.let { u ->
            kayit.put("uyarilar", JSONArray((0 until u.length()).mapNotNull { u.optJSONObject(it) }.filter { it.optString("hedef") != temizHedef(hedef) }))
        }
        val yollar = JSONArray().put(yeniYol)
        for (i in 0 until eski.length()) {
            if (yollar.length() >= EN_COK_YOL) break
            eski.optJSONObject(i)?.takeIf { it.optString("eylemler") != yeniYol.optString("eylemler") || it.optString("hedef") != yeniYol.optString("hedef") }
                ?.let { yollar.put(it) }
        }
        tum.put(paket, kayit.put("zaman", zaman).put("yollar", yollar))
        enEskileriAt(tum)
        yaz(tum.toString())
    }

    private fun dizi(eylemler: List<String>) = eylemler.take(EN_COK_EYLEM).joinToString(" › ") { it.take(30) }

    /** Sürüm değiştiyse (uygulama güncellendi) eski yollar ve uyarılar atılır; yeni sürüm yazılır. */
    private fun surumuUydur(kayit: JSONObject, surum: String): JSONObject {
        if (surum.isBlank()) return kayit
        val eskiSurum = kayit.optString("surum")
        if (eskiSurum.isNotEmpty() && eskiSurum != surum) { kayit.remove("yollar"); kayit.remove("uyarilar") }
        return kayit.put("surum", surum)
    }

    /**
     * Doğrulanmış başarısızlığı uyarı olarak kaydeder. [tur] [OGRENILIR] dışındaysa (doğrulanamadı, iptal, ağ, güvenlik,
     * modelin kendi "olmuyor"u) HİÇBİR ŞEY yazılmaz ve false döner. Aynı hedef + aynı dizi tekrar başarısızsa yeni kayıt
     * açılmaz, sayacı artar. Uygulama başına en çok [EN_COK_UYARI], en yenisi başta.
     */
    @Synchronized
    fun uyariKaydet(paket: String?, hedef: String, eylemler: List<String>, tur: String?, zaman: Long, surum: String = ""): Boolean {
        if (paket.isNullOrBlank() || eylemler.isEmpty() || tur == null || tur !in OGRENILIR) return false
        val tum = yukle()
        val kayit = bayatlariAt(surumuUydur(tum.optJSONObject(paket) ?: JSONObject(), surum), zaman)
        val h = temizHedef(hedef); val d = dizi(eylemler)
        val eski = kayit.optJSONArray("uyarilar") ?: JSONArray()
        val liste = (0 until eski.length()).mapNotNull { eski.optJSONObject(it) }
        val ayni = liste.firstOrNull { it.optString("hedef") == h && it.optString("eylemler") == d }
        val yeni = JSONObject().put("hedef", h).put("eylemler", d).put("tur", tur).put("zaman", zaman)
            .put("sayi", (ayni?.optInt("sayi", 1) ?: 0) + 1)
        val kalan = listOf(yeni) + liste.filter { it !== ayni }
        tum.put(paket, kayit.put("zaman", zaman).put("uyarilar", JSONArray(kalan.take(EN_COK_UYARI))))
        enEskileriAt(tum)
        yaz(tum.toString())
        return true
    }

    /** [OMUR_MS]'den eski yol ve uyarılar kayıttan silinir (zamanı olmayan eski kayıt uygulama zamanını kullanır). */
    private fun bayatlariAt(kayit: JSONObject, simdi: Long): JSONObject {
        val varsayilan = kayit.optLong("zaman", simdi)
        for (alan in listOf("yollar", "uyarilar")) {
            val a = kayit.optJSONArray(alan) ?: continue
            kayit.put(alan, JSONArray((0 until a.length()).mapNotNull { a.optJSONObject(it) }
                .filter { simdi - it.optLong("zaman", varsayilan) <= OMUR_MS }))
        }
        return kayit
    }

    private fun enEskileriAt(tum: JSONObject) {
        // En eski uygulamalar düşer
        while (tum.length() > EN_COK_UYGULAMA) {
            val enEski = tum.keys().asSequence().minByOrNull { tum.optJSONObject(it)?.optLong("zaman") ?: 0L } ?: break
            tum.remove(enEski)
        }
    }

    /** Görsel gezgin istemine eklenecek metin; notu yoksa boş. */
    @Synchronized
    /** [simdi] verilirse [OMUR_MS]'den eski kayıtlar, [surum] verilirse başka sürümde öğrenilenler kullanılmaz. */
    fun istemMetni(paket: String?, simdi: Long? = null, surum: String? = null): String {
        if (paket.isNullOrBlank()) return ""
        val satirlar = mutableListOf<String>()
        sabitIpucu(paket)?.let { satirlar += "- $it" }
        val kayit = yukle().optJSONObject(paket)
        val kayitSurum = kayit?.optString("surum").orEmpty()
        val gecerli = kayit != null && (surum.isNullOrBlank() || kayitSurum.isEmpty() || kayitSurum == surum)
        fun taze(o: JSONObject) = simdi == null || simdi - o.optLong("zaman", kayit?.optLong("zaman") ?: 0L) <= OMUR_MS
        val uyarilar = if (gecerli) kayit!!.optJSONArray("uyarilar") else null
        if (uyarilar != null) for (i in 0 until uyarilar.length()) {
            val u = uyarilar.optJSONObject(i)?.takeIf { taze(it) } ?: continue
            val kac = u.optInt("sayi", 1)
            satirlar += "- UYARI: geçen sefer '${u.optString("hedef")}' için şu yol İŞE YARAMADI" +
                " (${OGRENILIR[u.optString("tur")] ?: "başarısız"}${if (kac > 1) ", $kac kez" else ""}): ${u.optString("eylemler")}. " +
                "Aynısını tekrarlama, başka yol dene."
        }
        val yollar = if (gecerli) kayit!!.optJSONArray("yollar") else null
        if (yollar != null) for (i in 0 until yollar.length()) {
            val y = yollar.optJSONObject(i)?.takeIf { taze(it) } ?: continue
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
