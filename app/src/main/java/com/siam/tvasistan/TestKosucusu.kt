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
            // Aday: yalnız katalogda canlı ses (bidi) görünen; Jülide'yle bağlantı/ses/araç çağrısı DENENMEDİ
            val aday = canli.filter { it !in istenen && (it.contains("live") || it.contains("audio")) }.sorted().take(5)
            val durum = if (istenen.isNotEmpty() && istenen.all { it in canli }) BASARILI else UYARI
            return durum to (satirlar.joinToString("; ").ifEmpty { "Model zinciri bilinmiyor" } +
                if (aday.isEmpty()) "" else ". Yeni aday (yalnız katalogda; Jülide'yle denenmedi, otomatik değiştirilmez): ${aday.joinToString(", ")}")
        }

        /** Son görevlerin özeti: sayı, ortanca süre, hata ve denetim ihlali. */
        fun gorevOzeti(l: List<GorevOlcumu.Kayit>): Pair<String, String> {
            if (l.isEmpty()) return ATLANDI to "Jülide açıldığından beri görev yok."
            val sureler = l.map { it.sureMs }.sorted()
            val ortanca = sureler[sureler.size / 2]
            val hata = l.count { it.sonuc == "hata" }; val ihlal = l.count { it.sonuc == "denetim_ihlali" }
            return (if (hata + ihlal > 0) UYARI else BASARILI) to
                "Son ${l.size} görev (süre ve araç hatası; cevap doğruluğu ölçülmez): ortanca ${ortanca} ms, en uzun ${sureler.last()} ms, hata $hata, doğrulanmamış başarı iddiası $ihlal"
        }

        /**
         * Ekran görüntüsü hata mesajı → durum kodu (EkranGoruntusu mesajlarıyla eşleşir). Boş/bilinmeyen → goruntu_alinamadi.
         */
        fun goruntuHataTuru(mesaj: String?): String {
            val m = mesaj.orEmpty().lowercase(java.util.Locale("tr", "TR"))
            return when {
                "izni yok" in m || "izin" in m -> "izin_yok"
                "korumalı" in m -> "guvenli_ekran"
                "zaman aşımı" in m -> "zaman_asimi"
                "desteklemiyor" in m -> "desteklenmiyor"
                else -> "goruntu_alinamadi"
            }
        }

        /** Ekran/OCR test durumu → rapor seviyesi ve okunur açıklama. */
        fun ocrSeviyesi(durum: String): Pair<String, String> = when (durum) {
            "tamam" -> BASARILI to "OCR başarılı"
            "ocr_bos" -> UYARI to "OCR metin bulamadı (ekran boş olabilir)"
            "goruntu_siyah" -> UYARI to "Görüntü simsiyah (korumalı video ya da boş ekran)"
            "guvenli_ekran" -> UYARI to "Korumalı pencere: görüntü alınamaz"
            "izin_yok" -> BASARISIZ to "Ekran görüntüsü izni yok (erişilebilirliği kapatıp açın)"
            "zaman_asimi" -> BASARISIZ to "Ekran görüntüsü zaman aşımı"
            "ocr_hata" -> BASARISIZ to "OCR (ML Kit) hata verdi"
            "desteklenmiyor" -> BASARISIZ to "Android sürümü ekran görüntüsünü desteklemiyor"
            else -> BASARISIZ to "Ekran görüntüsü alınamadı"
        }

        /** Kesilme satırının kimliği: rapor "tamamlandı" sayılmaz. */
        const val KESILDI = "kesildi"

        /**
         * Rapor özeti. Boş liste ya da kesilme satırı varsa durum="kesildi" (26.12.2026 incelemesi: çöken test
         * "0 başarılı, 0 hatalı" gibi görünüp başarılı sanılabiliyordu).
         */
        fun ozet(l: List<Sonuc>): JSONObject = JSONObject()
            .put("basarili", l.count { it.durum == BASARILI }).put("uyari", l.count { it.durum == UYARI })
            .put("basarisiz", l.count { it.durum == BASARISIZ }).put("atlandi", l.count { it.durum == ATLANDI })
            .put("toplam", l.size)
            .put("durum", if (l.isEmpty() || l.any { it.kimlik == KESILDI }) KESILDI else "tamamlandi")

        /** Beklenmeyen hata satırı: hangi testten sonra kesildiği yazılır. */
        fun kesilme(sonTest: String, e: Throwable): Sonuc =
            Sonuc(KESILDI, "Test kesildi", BASARISIZ, 0, "Beklenmeyen hata (${sonTest.ifBlank { "başlangıç" }} sırasında): " +
                "${e.javaClass.simpleName}${e.message?.let { ": " + it.take(120) } ?: ""}. Bu rapor EKSİK.")
    }

    private val http by lazy { OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build() }

    /** Çalışmakta olan testin kimliği (kesilme satırında "hangi testte" bilgisi için). */
    @Volatile private var sonTest = ""

    private fun olc(kimlik: String, ad: String, blok: () -> Pair<String, String>): Sonuc {
        sonTest = kimlik
        val t = SystemClock.elapsedRealtime()
        // Throwable: ML Kit gibi kütüphanelerin Error'ları da (NoClassDefFoundError, OOM) testi düşürmesin, satır olsun
        val (durum, m) = try { blok() } catch (e: Throwable) { BASARISIZ to "${e.javaClass.simpleName}: ${e.message ?: ""}".take(200) }
        return Sonuc(kimlik, ad, durum, SystemClock.elapsedRealtime() - t, m)
    }

    /** Testleri sırayla çalıştırır; her sonuç [her] ile hemen bildirilir. Zaten çalışıyorsa null. */
    fun calistir(her: (Sonuc) -> Unit): List<Sonuc>? {
        if (!calisiyor.compareAndSet(false, true)) return null
        val l = mutableListOf<Sonuc>()
        fun ekle(r: Sonuc) { l += r; Log.i(ETIKET, "TANI sistem testi: ${r.kimlik} ${r.durum} ${r.sureMs} ms — ${r.ayrinti.take(120)}"); her(r) }
        sonTest = ""
        try {
            // Komut TV'ye ulaştı (web → TV); gidiş-dönüş süresini telefon ölçer ve kendi satırında gösterir
            ekle(Sonuc("kopru", "Web ↔ TV bağlantısı", BASARILI, 0, "Test komutu TV'ye ulaştı"))
            ekle(olc("surum", "Jülide sürümü") {
                val yeni = Guncelleme.denetle()
                if (yeni == null) BASARILI to "Güncel: ${BuildConfig.VERSION_NAME}" else UYARI to "TV'de ${BuildConfig.VERSION_NAME}, yeni sürüm var: ${yeni.ad}"
            })
            ekle(olc("uzak_ayar", "Uzak ayarlar (TV'deki kopya)") {
                val y = Uzak.kayitli(ayar)
                if (y == null) UYARI to "Kayıtlı uzak ayar yok (yerleşik varsayılanlar kullanılıyor)" else BASARILI to "Kayıtlı; model zinciri: ${y.modeller.joinToString(" → ") { it.ad }}"
            })
            ekle(olc("uzak_sunucu", "Uzak ayar sunucusu") {
                val (kod, gecerli) = try { Uzak.sunucuDene() } catch (e: java.io.IOException) {
                    return@olc UYARI to "Sunucuya ulaşılamadı (${e.javaClass.simpleName}); TV'deki kopya kullanılır"
                }
                when {
                    gecerli -> BASARILI to "GitHub'daki ayar dosyası erişilebilir ve geçerli"
                    kod == 200 -> BASARISIZ to "Dosya alındı ama geçersiz JSON (TV kayıtlı kopyayla devam eder)"
                    else -> UYARI to "Sunucu HTTP $kod; TV'deki kopya kullanılır"
                }
            })
            val ekranAcik = s.getSystemService(android.os.PowerManager::class.java)?.isInteractive != false
            ekle(olc("ekran_servis", "Ekran ve servis") {
                if (ekranAcik) BASARILI to "Ekran açık; erişilebilirlik servisi çalışıyor; durum=${s.durum}; açık uygulama=${s.aktifPaket ?: "?"}"
                else UYARI to "Ekran kapalı (bekleme): ekran testleri atlanacak"
            })
            ekle(olc("adb", "ADB kabuk erişimi (tuşlar ayrıca denenmez)") {
                val c = a.adb.yoklama()
                if (c.contains("julide")) BASARILI to "Bağlı" else UYARI to "Beklenmeyen cevap: ${c.take(60)}"
            })
            if (ekranAcik) {
                ekle(olc("ekran_ocr", "Ekran görüntüsü + OCR") {
                    val j = a.testEkranOcr()
                    val (seviye, aciklama) = ocrSeviyesi(j.optString("durum"))
                    seviye to ("$aciklama · görüntü=${j.optLong("goruntu_ms")} ms" +
                        (if (j.has("ocr_ms")) " OCR=${j.optLong("ocr_ms")} ms satır=${j.optInt("satir")}" else "") +
                        (j.optString("hata").takeIf { it.isNotBlank() }?.let { " · neden: $it" } ?: ""))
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
            ekle(olc("kanal_arama", "Kanal arama sağlayıcısı (kanal açılmaz)") {
                val j = a.testKanalArama()
                val m = "'atv' → ${j.optInt("satir")} sonuç, ${j.optLong("ms")} ms; öğrenilmiş kanal adresi: ${j.optInt("onbellek")}"
                (if (j.optInt("satir") > 0) BASARILI else UYARI) to m
            })
            ekle(olc("gemini", "Gemini anahtarı ve modeller") {
                val anahtar = ayar.geminiAnahtari
                if (anahtar.isBlank()) return@olc BASARISIZ to "Gemini anahtarı kurulmamış"
                // Oturum kayıtlı uzak ayarla açılır, yoksa yerleşik varsayılanla (AsistanServisi) — test de aynı zinciri denetler
                val kayitli = Uzak.kayitli(ayar)
                val zincir = (kayitli ?: Uzak.VARSAYILAN).modeller.map { it.ad }
                val kaynak = if (kayitli != null) "kayıtlı ayar" else "yerleşik varsayılan"
                val modeller = JSONArray()
                var sayfaAnahtari = ""
                var sayfa = 0
                do {
                    val adres = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000" +
                        (if (sayfaAnahtari.isNotEmpty()) "&pageToken=" + java.net.URLEncoder.encode(sayfaAnahtari, "UTF-8") else "")
                    val j = http.newCall(Request.Builder().url(adres).header("x-goog-api-key", anahtar).build()).execute().use { r ->
                        when {
                            r.code == 400 || r.code == 401 || r.code == 403 -> return@olc BASARISIZ to "Anahtar reddedildi (HTTP ${r.code})"
                            !r.isSuccessful -> return@olc UYARI to "Model listesi alınamadı (HTTP ${r.code})"
                            else -> JSONObject(r.body?.string().orEmpty())
                        }
                    }
                    j.optJSONArray("models")?.let { d -> for (i in 0 until d.length()) modeller.put(d.opt(i)) }
                    sayfaAnahtari = j.optString("nextPageToken")
                    sayfa++
                } while (sayfaAnahtari.isNotEmpty() && sayfa < 5)
                val (d, m) = modelDenetimi(JSONObject().put("models", modeller), zincir)
                d to "Zincir ($kaynak): $m. Listede görünmesi canlı bağlantıyı kanıtlamaz."
            })
            ekle(olc("futbol", "API-Football") {
                val anahtar = ayar.futbolAnahtari
                if (anahtar.isBlank()) return@olc ATLANDI to "Anahtar kurulmamış (maç soruları internet aramasıyla)"
                // /status günlük kotadan düşmez; anahtarın gerçekten çalıştığını gösterir
                val j = FutbolApi.durum(anahtar) ?: return@olc UYARI to "API'ye ulaşılamadı (ağ); anahtar doğrulanamadı"
                FutbolApi.hatalar(j)?.let { return@olc BASARISIZ to "API anahtarı reddetti ya da sınır doldu: ${it.take(120)}" }
                BASARILI to (FutbolApi.durumOzeti(j) ?: "Anahtar geçerli")
            })
            ekle(olc("gorevler", "Görev performans özeti") { gorevOzeti(GorevOlcumu.sonKayitlar()) })
        } catch (e: Throwable) {
            // Buraya yalnız test dışı hata düşer (ör. sonucu telefona gönderirken): o ana kadarki sonuçlar korunur
            Log.w(ETIKET, "TANI sistem testi kesildi: $sonTest", e)
            val k = kesilme(sonTest, e)
            l += k
            try { her(k) } catch (_: Throwable) {}
        } finally { calisiyor.set(false) }
        return l
    }
}
