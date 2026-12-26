package com.siam.tvasistan

import android.os.SystemClock
import android.util.Log
import com.siam.tvasistan.arastirma.FutbolApi
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * JÜLİDE SİSTEM TESTİ — 1. AŞAMA (26.12.2026): telefon sayfasındaki "Sistem testi" düğmesiyle, YALNIZ OKUYAN kontroller.
 * Tuşa basmaz, kanal değiştirmez, uygulama açmaz, Gemini kotası harcamaz (model LİSTESİ ücretsiz). Sabit test listesi
 * dışında hiçbir şey çalıştırmaz; dışarıdan araç adı kabul etmez. Rapora anahtar, komut içeriği, ekran görüntüsü YAZILMAZ.
 * Atlanan test başarılı sayılmaz. Süreler raporlanır; keyfî süre eşiğiyle "başarısız" denmez (önce TV'de ölçülecek).
 */
class TestKosucusu(private val s: AsistanServisi, private val a: Araclar, private val ayar: Ayarlar) {

    data class Sonuc(val kimlik: String, val ad: String, val durum: String, val sureMs: Long, val ayrinti: String) {
        fun json(): JSONObject = JSONObject().put("k", kimlik).put("ad", ad).put("durum", durum).put("ms", sureMs).put("m", ayrinti.take(300))
    }

    companion object {
        const val BASARILI = "basarili"
        const val UYARI = "uyari"
        const val BASARISIZ = "basarisiz"
        const val ATLANDI = "atlandi"
        private const val ETIKET = "TvAsistan"
        private val calisiyor = AtomicBoolean(false)

        /**
         * Gemini model listesi cevabı ↔ Jülide'nin model zinciri. Canlı ses için "bidiGenerateContent" gerekir.
         * Listede görünmeyen model BAŞARISIZ değil UYARI (bazı canlı modeller listede çıkmayabilir; bağlantı testi gerekir).
         * Yeni aday: canlı ses destekli, zincirde olmayan "live"/"audio" modelleri (yalnız bilgi; model DEĞİŞTİRİLMEZ).
         */
        fun modelDenetimi(cevap: JSONObject, zincir: List<String>): Pair<String, String> {
            val dizi = cevap.optJSONArray("models") ?: JSONArray()
            val adlar = mutableSetOf<String>(); val canli = mutableSetOf<String>()
            for (i in 0 until dizi.length()) {
                val m = dizi.optJSONObject(i) ?: continue
                val ad = m.optString("name").removePrefix("models/")
                if (ad.isEmpty()) continue
                adlar += ad
                val y = m.optJSONArray("supportedGenerationMethods")
                if (y != null && (0 until y.length()).any { y.optString(it) == "bidiGenerateContent" }) canli += ad
            }
            if (adlar.isEmpty()) return UYARI to "Model listesi boş geldi."
            val istenen = zincir.map { it.removePrefix("models/") }.filter { it.isNotBlank() }
            val satirlar = istenen.map { m ->
                when (m) { in canli -> "$m: canlı ses destekli ✓"; in adlar -> "$m: listede ama canlı ses (bidi) görünmüyor"; else -> "$m: listede görünmüyor" }
            }
            val aday = canli.filter { it !in istenen && (it.contains("live") || it.contains("audio")) }.sorted().take(5)
            val durum = if (istenen.isNotEmpty() && istenen.all { it in canli }) BASARILI else UYARI
            return durum to (satirlar.joinToString("; ").ifEmpty { "Model zinciri bilinmiyor" } +
                if (aday.isEmpty()) "" else ". Yeni aday (otomatik değiştirilmez): ${aday.joinToString(", ")}")
        }

        /** Son görevlerin özeti: sayı, ortanca süre, hata ve denetim ihlali. */
        fun gorevOzeti(l: List<GorevOlcumu.Kayit>): Pair<String, String> {
            if (l.isEmpty()) return ATLANDI to "Jülide açıldığından beri görev yok."
            val sureler = l.map { it.sureMs }.sorted()
            val ortanca = sureler[sureler.size / 2]
            val hata = l.count { it.sonuc == "hata" }; val ihlal = l.count { it.sonuc == "denetim_ihlali" }
            return (if (hata + ihlal > 0) UYARI else BASARILI) to
                "Son ${l.size} görev: ortanca ${ortanca} ms, en uzun ${sureler.last()} ms, hata $hata, doğrulanmamış başarı iddiası $ihlal"
        }

        fun ozet(l: List<Sonuc>): JSONObject = JSONObject()
            .put("basarili", l.count { it.durum == BASARILI }).put("uyari", l.count { it.durum == UYARI })
            .put("basarisiz", l.count { it.durum == BASARISIZ }).put("atlandi", l.count { it.durum == ATLANDI })
    }

    private val http by lazy { OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build() }

    private fun olc(kimlik: String, ad: String, blok: () -> Pair<String, String>): Sonuc {
        val t = SystemClock.elapsedRealtime()
        val (durum, m) = try { blok() } catch (e: Exception) { BASARISIZ to (e.message ?: e.javaClass.simpleName) }
        return Sonuc(kimlik, ad, durum, SystemClock.elapsedRealtime() - t, m)
    }

    /** Testleri sırayla çalıştırır; her sonuç [her] ile hemen bildirilir. Zaten çalışıyorsa null. */
    fun calistir(her: (Sonuc) -> Unit): List<Sonuc>? {
        if (!calisiyor.compareAndSet(false, true)) return null
        val l = mutableListOf<Sonuc>()
        fun ekle(r: Sonuc) { l += r; Log.i(ETIKET, "TANI sistem testi: ${r.kimlik} ${r.durum} ${r.sureMs} ms — ${r.ayrinti.take(120)}"); her(r) }
        try {
            ekle(olc("surum", "Jülide sürümü") {
                val yeni = Guncelleme.denetle()
                if (yeni == null) BASARILI to "Güncel: ${BuildConfig.VERSION_NAME}" else UYARI to "TV'de ${BuildConfig.VERSION_NAME}, yeni sürüm var: ${yeni.ad}"
            })
            ekle(olc("uzak_ayar", "Uzak ayarlar") {
                val y = Uzak.kayitli(ayar)
                if (y == null) UYARI to "Kayıtlı uzak ayar yok (varsayılanlar kullanılıyor)" else BASARILI to "Kayıtlı; model zinciri: ${y.modeller.joinToString(" → ") { it.ad }}"
            })
            val ekranAcik = s.getSystemService(android.os.PowerManager::class.java)?.isInteractive != false
            ekle(olc("ekran_servis", "Ekran ve servis") {
                if (ekranAcik) BASARILI to "Ekran açık; erişilebilirlik servisi çalışıyor; durum=${s.durum}; açık uygulama=${s.aktifPaket ?: "?"}"
                else UYARI to "Ekran kapalı (bekleme): ekran testleri atlanacak"
            })
            ekle(olc("adb", "ADB bağlantısı (tuş ve kanallar)") {
                val c = a.adb.yoklama()
                if (c.contains("julide")) BASARILI to "Bağlı" else UYARI to "Beklenmeyen cevap: ${c.take(60)}"
            })
            if (ekranAcik) {
                ekle(olc("ekran_ocr", "Ekran görüntüsü + OCR") {
                    val j = a.testEkranOcr()
                    val m = "durum=${j.optString("durum")} görüntü=${j.optLong("goruntu_ms")} ms" +
                        (if (j.has("ocr_ms")) " OCR=${j.optLong("ocr_ms")} ms satır=${j.optInt("satir")}" else "")
                    when (j.optString("durum")) {
                        "tamam" -> BASARILI to m
                        "ocr_bos", "goruntu_siyah" -> UYARI to "$m (ekran boş ya da korumalı olabilir)"
                        else -> BASARISIZ to m
                    }
                })
                ekle(olc("agac", "Erişilebilirlik ağacı") {
                    val j = a.testAgac()
                    val m = "${j.optInt("oge")} öğe, ekranın %${j.optInt("kapsama")}'i; uygulama=${j.optString("paket")}"
                    (if (j.optInt("oge") > 0) BASARILI else UYARI) to m
                })
            } else {
                ekle(Sonuc("ekran_ocr", "Ekran görüntüsü + OCR", ATLANDI, 0, "Ekran kapalı"))
                ekle(Sonuc("agac", "Erişilebilirlik ağacı", ATLANDI, 0, "Ekran kapalı"))
            }
            ekle(olc("kanal_arama", "Kanal araması (TV)") {
                val j = a.testKanalArama()
                val m = "'atv' → ${j.optInt("satir")} sonuç, ${j.optLong("ms")} ms; öğrenilmiş kanal adresi: ${j.optInt("onbellek")}"
                (if (j.optInt("satir") > 0) BASARILI else UYARI) to m
            })
            ekle(olc("gemini", "Gemini anahtarı ve modeller") {
                val anahtar = ayar.geminiAnahtari
                if (anahtar.isBlank()) return@olc BASARISIZ to "Gemini anahtarı kurulmamış"
                val zincir = Uzak.kayitli(ayar)?.modeller?.map { it.ad }.orEmpty()
                http.newCall(Request.Builder().url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000")
                    .header("x-goog-api-key", anahtar).build()).execute().use { r ->
                    when {
                        r.code == 400 || r.code == 401 || r.code == 403 -> BASARISIZ to "Anahtar reddedildi (HTTP ${r.code})"
                        !r.isSuccessful -> UYARI to "Model listesi alınamadı (HTTP ${r.code})"
                        else -> modelDenetimi(JSONObject(r.body?.string().orEmpty()), zincir)
                    }
                }
            })
            ekle(olc("futbol", "API-Football") {
                if (ayar.futbolAnahtari.isBlank()) ATLANDI to "Anahtar kurulmamış (maç soruları internet aramasıyla)"
                else BASARILI to "Anahtar kurulu; son bilinen kalan istek: ${FutbolApi.kalanIstek() ?: "henüz istek yok"}"
            })
            ekle(olc("gorevler", "Son görevler") { gorevOzeti(GorevOlcumu.sonKayitlar()) })
        } finally { calisiyor.set(false) }
        return l
    }
}
