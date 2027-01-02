package com.siam.tvasistan

import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Telefon sayfasındaki YAZILI KOMUT: sesli oturum (Gemini Live) açılmadan görev yapar.
 * Akış: önce yerel hızlı yol (HizliKomut — kanal, ses, HDMI, medya; LLM yok), olmazsa metin tabanlı
 * Gemini (generateContent) aynı araç tanımlarıyla (AracTanimi) çağrılır ve araçlar TV'de çalıştırılır.
 * Ses hattına (Mikrofon, Oynatici, GeminiLive) DOKUNMAZ. Engelleyicidir: arka plan iş parçacığında çağrılmalı.
 */
class MetinKomut(
    private val anahtar: () -> String,
    private val talimat: () -> String,
    private val calistir: (String, JSONObject) -> JSONObject,
    /** Yazılı modda "ekrana_bak": o anki ekranın JPEG'i (ya da null + neden). Sesli yoldaki gibi görüntü modele gider. */
    private val ekran: () -> Pair<ByteArray?, String> = { null to "Ekran görüntüsü alınamadı." },
    /** Yazılı modda TV hoparlöründen Jülide'nin KENDİ sesiyle söyletme (sesli oturum üzerinden); sonuç JSON. */
    private val soyle: ((String) -> JSONObject)? = null,
    /** Modelin üst araç çağrısını iç araca çevirir (bkz. AracYonlendirici). Varsayılan: çevirmeden. */
    private val cevir: (String, JSONObject) -> AracYonlendirici.Cagri = { ad, a -> AracYonlendirici.Cagri(ad, a) },
) {
    /**
     * basari: true = son eylem aracı başarıyla çalıştı, false = başarısız ya da komut işlenemedi,
     * null = yalnız bilgi/cevap (eylem aracı çalışmadı).
     */
    class Sonuc(val mesaj: String, val araclar: List<SozDenetcisi.AracKaydi>, private val hata: Boolean = false) {
        val basari: Boolean? get() {
            if (hata) return false
            val eylemler = araclar.filter { it.ad !in SozDenetcisi.OKUMA_ARACLARI }
            return if (eylemler.isEmpty()) null else eylemler.last().basarili
        }
    }

    companion object {
        private const val ETIKET = "TvAsistan"
        // 07.12.2026 gerçek API denemesi: 3.6 Flash, 3.5 Flash-Lite, 2.5 Flash araç + görsel çalışıyor; 3.8 Flash 60 sn'de
        // cevap vermedi; 2.0 Flash 1 Haziran 2026'da kapatıldı.
        // 01.01.2027: gemini-2.5-flash çıkarıldı; 1 Aralık 2026'da kapandı, çağrıları zaten 3.5 Flash-Lite'a yönleniyor
        internal val MODELLER = listOf("gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-2.5-flash-lite") // davranış testi: 3.6 14/14, 3.5-lite 13/14
        private const val GECMIS_TUR = 5
        /**
         * Geçmiş ömrü (22.12.2026): saatler önceki yazılı komut "tekrar dene" gibi kısa takip komutlarında bağlam sayılıp
         * yeniden çalıştırılmasın (kullanıcı "tekrar dene" yazınca YouTube açıldı). 10 dakikadan eski turlar Gemini'ye gitmez.
         */
        internal const val GECMIS_OMRU_MS = 10 * 60_000L

        /** [zamanlar] eskiden yeniye tur zamanları; baştan kaç tur [omurMs]'den eski (atılacak). */
        internal fun eskiTurSayisi(zamanlar: List<Long>, simdi: Long, omurMs: Long = GECMIS_OMRU_MS): Int =
            zamanlar.indexOfFirst { simdi - it <= omurMs }.let { if (it < 0) zamanlar.size else it }
        /** Yalnız yazılı modda: sesli Jülide zaten konuşur, ona bu araç verilmez. */
        private val SESLI_SOYLE: JSONObject = JSONObject()
            .put("name", "sesli_soyle")
            .put("description", "Verilen metni TV HOPARLÖRÜNDEN Jülide'nin kendi sesiyle AYNEN söyler (yazılı komutta cevaplar yalnız telefonda görünür). " +
                "'Hoparlörden söyle/tekrarla/oku', 'TV'de duyur', şaka modunda tekrarlanacak söz gibi isteklerde kullan.")
            .put("parameters", JSONObject().put("type", "OBJECT")
                .put("properties", JSONObject().put("metin", JSONObject().put("type", "STRING").put("description", "Söylenecek metin, kullanıcının verdiği gibi")))
                .put("required", JSONArray().put("metin")))
        private const val EN_COK_TUR = 8
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private const val EK_TALIMAT = "\n\nYAZILI KOMUT MODU: Kullanıcı telefondan YAZIYLA komut veriyor; sesli konuşma yok. " +
            "Görevi araçlarla yap; sonra ne yaptığını 1-2 kısa Türkçe cümleyle yaz. Araç başarısız olduysa ya da doğrulanmadıysa " +
            "'yaptım/açtım' DEME, ne olduğunu dürüstçe yaz. Belirsizse kısa bir soru sor. Ekranı görmen gerekirse ekran(islem=bak) çağır: " +
            "görüntü araç sonucunun yanında sana gelir. Geçmişteki [Yapılanlar: ...] notları önceki komutlarda gerçekten yapılanlardır. " +
            "SENİN YAZDIĞIN CEVAP HOPARLÖRDEN ÇIKMAZ, yalnız telefonda görünür. Kullanıcı bir şeyi TV'de/hoparlörden SESLİ söylemeni, " +
            "tekrarlamanı, okumanı, duyurmanı isterse (şaka modunda tekrarlanacak söz dahil) → sesli_soyle(metin) çağır; metin kullanıcının " +
            "verdiği söz AYNEN olsun."
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(75, TimeUnit.SECONDS)
        .build()
    /** Henüz araç çalışmadıysa ve sağlıklı yedek model varsa: takılan modeli 60 sn yerine 15 sn bekle. */
    private val httpKisa = http.newBuilder().readTimeout(15, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS).build()

    private val modelSirasi = ModelSirasi.ORTAK
    /** Aynı aracı aynı argümanla döngüye sokmayı engeller (sesli yoldaki korumanın aynısı, ayrı sayaç). */
    private val koruma = AracKorumasi()
    /** Son birkaç yazılı komut/cevap (takip komutları için kısa bağlam). */
    private val gecmis = ArrayDeque<JSONObject>()
    /** Her tur (kullanıcı + model çifti) için eklenme zamanı (elapsedRealtime); gecmis ile aynı sırada. */
    private val gecmisZamani = ArrayDeque<Long>()

    /** Süresi dolan turları baştan atar (her tur gecmis'te 2 kayıt). */
    private fun eskiGecmisiAt() {
        val n = eskiTurSayisi(gecmisZamani, android.os.SystemClock.elapsedRealtime())
        if (n == 0) return
        repeat(n) { gecmisZamani.removeFirst(); repeat(2) { if (gecmis.isNotEmpty()) gecmis.removeFirst() } }
        Log.i(ETIKET, "TANI yazılı geçmiş: $n eski tur atıldı (>${GECMIS_OMRU_MS / 60_000} dk), kalan=${gecmisZamani.size}")
    }

    private class KotaHatasi(m: String) : IOException(m)
    private class ModelYok(m: String) : IOException(m)

    /** Son yurut() çağrısındaki model isteği sayısı (yalnız ölçüm için; bkz. GorevOlcumu). Aynı iş parçacığında okunur. */
    var sonModelTuru = 0
        private set

    @Synchronized
    /** [hizliYol] = false: yerel hızlı yol atlanır (söz denetçisi düzeltme turunda mesajdaki kelimeler TV komutu sanılmasın). */
    fun yurut(metin: String, hizliYol: Boolean = true, ara: (String) -> Unit): Sonuc {
        sonModelTuru = 0
        val kayitlar = mutableListOf<SozDenetcisi.AracKaydi>()
        koruma.sifirla()
        // 1) Yerel hızlı yol: modeli beklemeden
        var hizliNot = ""
        (if (hizliYol) HizliKomut.coz(metin) else null)?.let { k ->
            val r = try { calistir(k.arac, k.args) } catch (e: Exception) { JSONObject().put("hata", e.message ?: "hata") }
            val hata = r.optString("hata").takeIf { it.isNotEmpty() }
            kayitlar += SozDenetcisi.AracKaydi(k.arac, hata == null, hata)
            if (hata == null) {
                val m = r.optString("sonuc").ifBlank { r.optString("mesaj") }.ifBlank { "Yapıldı (${k.arac})." }
                gecmiseEkle(metin, m, listOf("${k.arac}: ${m.take(120)}"))
                return Sonuc("✓ $m", kayitlar)
            }
            // Sesli yoldaki gibi: yerel deneme başarısızsa iş Gemini'ye devredilir (başka yolla denesin)
            Log.i(ETIKET, "Yazılı komut: hızlı yol başarısız (${k.arac}: $hata) → Gemini")
            ara("Hızlı yol olmadı, Gemini deniyor…")
            hizliNot = if (k.arac == "kanal_ac")
                // Kanal isteği başka platforma kaymasın (24.12.2026: "A Haber'i aç" → tarayıcı/Prime/TV+ deneniyordu)
                "\n[Not: Kanal açılamadı: ${hata.take(150)}. Bu bir canlı TV kanalı: tarayıcı/YouTube/Prime/TV+ DENEME; kullanıcıya yalnız kaçıncı kanalda olduğunu sor.]"
            else "\n[Not: Yerel hızlı deneme '${k.arac}' BAŞARISIZ oldu: ${hata.take(150)}. Aynı şeyi aynı biçimde tekrarlama; başka yol dene.]"
        }
        // 2) Metin Gemini + araçlar
        val k = anahtar().trim()
        if (k.isEmpty()) return Sonuc("Gemini anahtarı TV'de kayıtlı değil.", kayitlar, hata = true)
        val sira = modelSirasi.sirala(MODELLER)
        var sonHata = ""
        for (model in sira) {
            try {
                val ozetler = mutableListOf<String>()
                val cevap = modelleYurut(model, k, metin + hizliNot, kayitlar, ozetler, modelSirasi.yedekVar(sira, model), ara)
                gecmiseEkle(metin, cevap, ozetler)
                return Sonuc(cevap, kayitlar)
            } catch (e: KotaHatasi) {
                modelSirasi.kota(model)
                sonHata = "kota doldu"
                Log.w(ETIKET, "Yazılı komut: $model kota doldu, sıradaki model")
            } catch (e: ModelYok) {
                sonHata = e.message.orEmpty()
            } catch (e: Exception) {
                if (modelSirasi.hata(model, e)) Log.w(ETIKET, "TANI model: $model cevap vermedi (${e.message?.take(60)}), 10 dk listenin sonunda")
                // Araç çalıştıktan sonra model değiştirmek işi ikinci kez yaptırabilir: dur
                if (kayitlar.isNotEmpty()) return Sonuc("Komut kısmen işlendi; Gemini cevabı alınamadı (${e.message}).", kayitlar, hata = true)
                sonHata = e.message.orEmpty()
                Log.w(ETIKET, "Yazılı komut: $model hata: $sonHata")
            }
        }
        return Sonuc(if (sonHata == "kota doldu") "Gemini kotası tüm metin modellerinde doldu; sonra tekrar deneyin."
            else "Gemini'ye ulaşılamadı: ${sonHata.take(140)}", kayitlar, hata = true)
    }

    /** Kısa hafıza: komut + cevap + o komutta GERÇEKTEN yapılanların özeti (takip komutları için; sesli oturumdaki bağlam gibi). */
    private fun gecmiseEkle(komut: String, cevap: String, ozetler: List<String>) {
        val not = if (ozetler.isEmpty()) "" else "\n[Yapılanlar: ${ozetler.takeLast(6).joinToString(" | ")}]"
        gecmis += JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", komut)))
        gecmis += JSONObject().put("role", "model").put("parts", JSONArray().put(JSONObject().put("text", (cevap + not).take(1200))))
        gecmisZamani += android.os.SystemClock.elapsedRealtime()
        while (gecmisZamani.size > GECMIS_TUR) { gecmisZamani.removeFirst(); repeat(2) { if (gecmis.isNotEmpty()) gecmis.removeFirst() } }
    }

    /** Model başına düşünme ayarı: 3.x "low" (hızlı), 2.5 Flash-Lite düşünmesiz; diğerleri varsayılan. */
    private fun uretimAyari(model: String): JSONObject? = when {
        model.startsWith("gemini-3") -> JSONObject().put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
        model == "gemini-2.5-flash-lite" -> JSONObject().put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
        else -> null
    }

    private fun modelleYurut(model: String, k: String, metin: String, kayitlar: MutableList<SozDenetcisi.AracKaydi>,
                             ozetler: MutableList<String>, yedekVar: Boolean, ara: (String) -> Unit): String {
        val icerik = JSONArray()
        eskiGecmisiAt()
        gecmis.forEach { icerik.put(it) }
        icerik.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", metin))))
        val govdeSabit = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", talimat() + EK_TALIMAT))))
            .put("tools", JSONArray().put(JSONObject().put("functionDeclarations", AracTanimi.bildirimler().apply {
                if (soyle != null) put(SESLI_SOYLE)
            })))
            .apply { uretimAyari(model)?.let { put("generationConfig", it) } }
        repeat(EN_COK_TUR) {
            val govde = JSONObject(govdeSabit.toString()).put("contents", icerik)
            sonModelTuru++
            // Araç çalıştıktan sonra zaman aşımı işi yarıda bırakır: kısa bekleme yalnız hiç araç çalışmadıysa
            val j = istek(if (yedekVar && kayitlar.isEmpty()) httpKisa else http, model, k, govde)
            modelSirasi.basarili(model)
            val aday = j.optJSONArray("candidates")?.optJSONObject(0)
            val modelIcerik = aday?.optJSONObject("content") ?: throw IOException("boş cevap (${aday?.optString("finishReason") ?: "aday yok"})")
            val parcalar = modelIcerik.optJSONArray("parts") ?: JSONArray()
            val cagrilar = (0 until parcalar.length()).mapNotNull { parcalar.optJSONObject(it)?.optJSONObject("functionCall") }
            if (cagrilar.isEmpty()) {
                val yazi = (0 until parcalar.length()).joinToString("") { i ->
                    parcalar.optJSONObject(i)?.takeIf { !it.optBoolean("thought") }?.optString("text").orEmpty()
                }.trim()
                return yazi.ifBlank { if (kayitlar.isNotEmpty()) "İşlem tamamlandı." else "Cevap alınamadı." }
            }
            icerik.put(JSONObject().put("role", "model").put("parts", parcalar))
            val yanitlar = JSONArray()
            val gorseller = JSONArray()
            for (c in cagrilar) {
                val modelAdi = c.optString("name")
                val ic = cevir(modelAdi, c.optJSONObject("args") ?: JSONObject())
                val ad = ic.ad
                val args = ic.args
                ara("Çalışıyor: ${ad.replace('_', ' ')}…")
                val r = if (ad == AracYonlendirici.GECERSIZ) args else try {
                    koruma.denetle(ad, args) ?: when {
                        ad == "ekrana_bak" -> ekranaBak(args, gorseller)
                        ad == "sesli_soyle" && soyle != null -> soyle.invoke(args.optString("metin"))
                        else -> calistir(ad, args)
                    }
                } catch (e: Exception) { JSONObject().put("hata", e.message ?: "hata") }
                if (!r.optBoolean("engellendi")) koruma.kaydet(ad, args, r)
                val hata = r.optString("hata").takeIf { it.isNotEmpty() }
                kayitlar += SozDenetcisi.AracKaydi(ad, hata == null, hata)
                ozetler += "$ad: " + (hata?.let { "HATA ${it.take(100)}" } ?: r.optString("sonuc").ifBlank { r.optString("mesaj") }.ifBlank { "ok" }.take(140))
                Log.i(ETIKET, "Yazılı komut aracı: $ad ${if (hata == null) "ok" else "hata: $hata"}")
                yanitlar.put(JSONObject().put("functionResponse", JSONObject().put("name", modelAdi).put("response", AracYonlendirici.sonucuCevir(r))))
            }
            // Ekran görüntüsü araç sonucunun YANINDA aynı mesajda gider (07.12.2026'da 3.6/3.5-lite/2.5 ile denendi)
            for (i in 0 until gorseller.length()) yanitlar.put(gorseller.get(i))
            icerik.put(JSONObject().put("role", "user").put("parts", yanitlar))
        }
        return "İşlem çok uzun sürdü; son durumu TV ekranından kontrol edin."
    }

    /** Yazılı modda ekrana bakma: görüntü bir sonraki model mesajına eklenir (sesli yolda canlı oturuma gider). */
    private fun ekranaBak(args: JSONObject, gorseller: JSONArray): JSONObject {
        val (jpeg, bilgi) = ekran()
        if (jpeg == null) return JSONObject().put("hata", bilgi)
        gorseller.put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg")
            .put("data", android.util.Base64.encodeToString(jpeg, android.util.Base64.NO_WRAP))))
        val ne = args.optString("ne_ariyorum")
        return JSONObject().put("sonuc", "Ekran görüntüsü ($bilgi) bu mesajın EKİNDE. Ona bakarak devam et" +
            (if (ne.isNotBlank()) "; '$ne' nerede, hangi öğe ODAKTA (genelde beyaz çerçeveli/büyütülmüş)?" else ".") +
            " Sonra yön tuşlarıyla (tus) odağı hedefe taşı ve tamam'a bas. Görüntüde OLMAYAN bir şeyi uydurma.")
    }

    private fun istek(istemci: OkHttpClient, model: String, k: String, govde: JSONObject): JSONObject {
        val r = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .header("x-goog-api-key", k)
            .post(govde.toString().toRequestBody(JSON))
            .build()
        istemci.newCall(r).execute().use { y ->
            val metin = y.body?.string().orEmpty()
            if (y.isSuccessful) return JSONObject(metin)
            val mesaj = try { JSONObject(metin).optJSONObject("error")?.optString("message").orEmpty() } catch (_: Exception) { "" }
            if (y.code == 429 || mesaj.contains("quota", true) || mesaj.contains("exhausted", true)) throw KotaHatasi(mesaj)
            if (y.code == 404) throw ModelYok("$model bulunamadı")
            if (mesaj.contains("API key", true)) throw IOException("Gemini anahtarı geçersiz.")
            throw IOException("HTTP ${y.code} ${mesaj.take(120)}")
        }
    }
}
