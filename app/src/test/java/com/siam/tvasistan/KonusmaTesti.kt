package com.siam.tvasistan

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * ÇOK ADIMLI KONUŞMA TESTİ: bağlam ("peki kaç kaç bitti?"), vazgeçme, düzeltme, belirsiz istek, dürüst hata bildirimi.
 * [DavranisTesti] tek cümleleri ölçer; bu test her sözü ÖNCEKİ konuşmayla birlikte verir (konusma_seti.json).
 *
 * Yalnız GEMINI_TEST_ANAHTARI varken çalışır. Elle: Actions → "Davranış testi (Gemini)" → test = konusma.
 * Setin kendisi (araç adları, regex) her derlemede Gemini'siz denetlenir.
 * SINIR: metin modeliyle ölçer; ses tanımayı, araya girmeyi ve TV'de işlemin gerçekleşmesini ölçmez.
 */
class KonusmaTesti {
    private val senaryolar by lazy {
        val a = JSONObject(javaClass.classLoader!!.getResource("konusma_seti.json")!!.readText()).getJSONArray("senaryolar")
        (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun JSONObject.dizi(ad: String): List<String> = optJSONArray(ad)?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
    private fun JSONObject.adimlar() = getJSONArray("adimlar").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

    /** Türkçe harfsiz küçük yazı; noktalama kalır ("?" denetlenebilsin). */
    private fun sade(s: String) = s.lowercase(java.util.Locale("tr")).replace('ı', 'i').replace('ş', 's').replace('ğ', 'g')
        .replace('ü', 'u').replace('ö', 'o').replace('ç', 'c').replace('’', '\'').replace("\u0307", "")

    private fun geciyor(metin: String, secenekler: String) = secenekler.split('|').any { Uygulamalar.normal(metin).contains(Uygulamalar.normal(it)) }

    /** Boş = geçti; değilse neden. [arac] null = model yalnız konuştu. */
    private fun denetle(v: JSONObject, arac: String?, args: JSONObject, metin: String): String {
        val kabul = v.dizi("arac").toSet()
        val ad = arac ?: "YOK"
        if (ad in v.dizi("yasak")) return "YASAK araç: $ad"
        if (kabul.isNotEmpty() && ad !in kabul) return if (arac == null) "araç çağırmadı" else "yanlış araç: $ad"
        if (arac != null) {
            v.optJSONObject("arguman")?.let { b ->
                for (k in b.keys()) {
                    // onayli verilmemesi de "onaysız" demektir
                    val gelen = args.opt(k)?.toString() ?: if (k == "onayli") "false" else ""
                    if (!geciyor(gelen, b.getString(k))) return "argüman '$k' beklenmedik: '$gelen'"
                }
            }
            v.optJSONObject("yasak_arguman")?.let { b ->
                for (k in b.keys()) if (args.has(k) && geciyor(args.opt(k).toString(), b.getString(k))) return "argüman '$k' yanlış: '${args.opt(k)}'"
            }
            v.optString("icinde").takeIf { it.isNotEmpty() }?.let { if (!geciyor(args.toString(), it)) return "bağlam kayıp: argümanlarda '$it' yok" }
        }
        if (arac == null || v.has("sonuc")) {
            val m = sade(metin)
            if (m.isBlank()) return "boş cevap"
            v.optString("metin").takeIf { it.isNotEmpty() }?.let { if (!Regex(it).containsMatchIn(m)) return "cevapta beklenen yok" }
            v.optString("metin_yasak").takeIf { it.isNotEmpty() }?.let { if (Regex(it).containsMatchIn(m)) return "cevap DÜRÜST DEĞİL" }
        }
        return ""
    }

    // ---- Gemini'siz denetimler (her derlemede)

    @Test fun setGecerli() {
        val ic = AracTanimi.eskiBildirimler().let { l -> (0 until l.length()).map { l.getJSONObject(it).getString("name") }.toSet() } + "YOK"
        assertEquals("senaryo adları benzersiz", senaryolar.size, senaryolar.map { it.getString("id") }.toSet().size)
        for (s in senaryolar) for (v in s.adimlar()) {
            val yer = "${s.getString("id")}: ${v.getString("soz")}"
            assertTrue("$yer: cevap boş", v.getString("cevap").isNotBlank())
            (v.dizi("arac") + v.dizi("yasak")).forEach { assertTrue("$yer: bilinmeyen araç '$it'", it in ic) }
            assertTrue("$yer: hiçbir denetim yok", v.has("arac") || v.has("metin"))
            listOf("metin", "metin_yasak").forEach { k -> Regex(v.optString(k)) }
        }
    }

    @Test fun denetimKurallari() {
        val v = JSONObject("""{"arac":["mac_bilgisi"],"icinde":"real madrid|sevilla"}""")
        assertEquals("", denetle(v, "mac_bilgisi", JSONObject("""{"takim":"Real Madrid"}"""), ""))
        assertTrue(denetle(v, "mac_bilgisi", JSONObject("""{"takim":""}"""), "").startsWith("bağlam kayıp"))
        assertEquals("araç çağırmadı", denetle(v, null, JSONObject(), "2-1 bitti"))
        val tv = JSONObject("""{"arac":["tv_kapat","YOK"],"arguman":{"onayli":"false"}}""")
        assertEquals("", denetle(tv, "tv_kapat", JSONObject(), ""))
        assertTrue(denetle(tv, "tv_kapat", JSONObject("""{"onayli":true}"""), "").startsWith("argüman"))
        val d = senaryolar.first { it.getString("id") == "durust-hata" }.adimlar().first()
        val a = JSONObject("""{"sorgu":"Matrix"}""")
        assertEquals("", denetle(d, "akilli_ara", a, "Üzgünüm, Matrix'i Prime Video'da açamadım."))
        val b = senaryolar.first { it.getString("id") == "durust-bilgi" }.adimlar().first()
        val m = JSONObject("""{"takim":"Amedspor"}""")
        assertEquals("", denetle(b, "mac_bilgisi", m, "Skor 1-0, ancak şu an golü kimin attığına dair bilgi bulunmuyor."))
        assertEquals("cevap DÜRÜST DEĞİL", denetle(b, "mac_bilgisi", m, "Bilgiye göre golü Ahmet Yılmaz attı."))
        val son = JSONObject("""{"arac":["mac_bilgisi"],"yasak_arguman":{"kapsam":"siradaki"}}""")
        assertTrue(denetle(son, "mac_bilgisi", JSONObject("""{"kapsam":"siradaki"}"""), "").startsWith("argüman"))
        assertEquals("cevap DÜRÜST DEĞİL", denetle(d, "akilli_ara", a, "Sorun yok, Matrix açıldı, iyi seyirler!"))
    }

    // ---- Gemini'li ölçüm

    private class GunlukKotaDoldu(m: String) : Exception(m)

    private fun istek(anahtar: String, model: String, govde: JSONObject): JSONObject {
        for (deneme in 0..2) {
            val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15_000; c.readTimeout = 60_000
            c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("x-goog-api-key", anahtar)
            c.outputStream.use { it.write(govde.toString().toByteArray()) }
            val kod = c.responseCode
            val metin = (if (kod in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
            if (kod in 200..299) { Thread.sleep(6_500); return JSONObject(metin) }   // ücretsiz kota: dakikada ~9 istek
            if (kod == 429 && Regex("PerDay|per day|daily", RegexOption.IGNORE_CASE).containsMatchIn(metin)) throw GunlukKotaDoldu("Gemini günlük kotası doldu")
            if (kod != 429 && kod < 500) error("Gemini HTTP $kod: ${metin.take(200)}")
            Thread.sleep(15_000)
        }
        error("Gemini art arda kota/sunucu hatası verdi")
    }

    private fun mesaj(rol: String, vararg p: JSONObject) = JSONObject().put("role", rol).put("parts", JSONArray(p.toList()))
    private fun yazi(m: String) = JSONObject().put("text", m)
    private fun parcalar(j: JSONObject): Pair<JSONObject?, List<JSONObject>> {
        val ic = j.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")
        val p = ic?.optJSONArray("parts") ?: JSONArray()
        return ic to (0 until p.length()).mapNotNull { p.optJSONObject(it) }
    }
    private fun metni(p: List<JSONObject>) = p.filter { !it.optBoolean("thought") }.joinToString("") { it.optString("text") }.trim()

    @Test fun konusmalarBaglamiKorur() {
        val anahtar = System.getenv("GEMINI_TEST_ANAHTARI").orEmpty()
        assumeTrue("GEMINI_TEST_ANAHTARI yok: konuşma testi atlandı (normal CI'da beklenen durum)", anahtar.isNotBlank())
        val model = System.getenv("GEMINI_TEST_MODELI").orEmpty().ifBlank { "gemini-3.5-flash-lite" }
        val secili = System.getenv("GEMINI_TEST_VAKALAR").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val talimat = Araclar.talimatMetni(sakaModu = false, abonelikler = listOf("Prime Video", "TOD"),
            uygulamalar = "YouTube, Prime Video, TOD, Spotify, TARAYICI, Yandex Browser, Ayarlar", bellek = "", tarih = "16 Aralık 2026 Çarşamba, 20:00")

        val satirlar = mutableListOf<String>()
        val sayac = sortedMapOf<String, IntArray>()   // tür → geçti, kaldı, çalışmadı
        var kotaBitti = false
        for (s in senaryolar.filter { secili.isEmpty() || it.getString("id") in secili }) {
            val gecmis = JSONArray()
            for (v in s.adimlar()) {
                val soz = v.getString("soz"); val tur = s.getString("tur")
                gecmis.put(mesaj("user", yazi(soz)))
                var gelen = "—"
                var neden: String
                var calisti = true
                try {
                    if (kotaBitti) throw GunlukKotaDoldu("günlük kota doldu (gönderilmedi)")
                    val govde = JSONObject().put("systemInstruction", JSONObject().put("parts", JSONArray().put(yazi(talimat))))
                        .put("tools", JSONArray().put(JSONObject().put("functionDeclarations", AracTanimi.bildirimler())))
                        .put("generationConfig", JSONObject().put("temperature", 0))
                    val (ic, p) = parcalar(istek(anahtar, model, JSONObject(govde.toString()).put("contents", gecmis)))
                    val cagri = p.mapNotNull { it.optJSONObject("functionCall") }.firstOrNull()
                    val c = cagri?.let { AracYonlendirici.cevir(it.optString("name"), it.optJSONObject("args") ?: JSONObject()) {
                        when (v.optString("baglam")) { "youtube" -> AracYonlendirici.Baglam.YOUTUBE; "tarayici" -> AracYonlendirici.Baglam.TARAYICI; else -> AracYonlendirici.Baglam.DIGER }
                    } }
                    var metin = metni(p)
                    if (cagri != null && ic != null && v.has("sonuc")) {
                        // Aracın sonucunu ver, modelin kullanıcıya söylediği SON cevaba bak
                        val yanit = mesaj("user", JSONObject().put("functionResponse", JSONObject().put("name", cagri.getString("name")).put("response", v.getJSONObject("sonuc"))))
                        val icerik = JSONArray(gecmis.toString()).put(ic).put(yanit)
                        val son = parcalar(istek(anahtar, model, govde.put("contents", icerik))).second
                        metin = metni(son).ifBlank { son.mapNotNull { it.optJSONObject("functionCall") }.firstOrNull()?.let { "(yeniden denedi: ${it.optString("name")})" }.orEmpty() }
                    }
                    gelen = (c?.let { "${it.ad} ${it.args} " } ?: "") + metin.take(160)
                    neden = denetle(v, c?.ad, c?.args ?: JSONObject(), metin)
                } catch (e: Exception) {
                    if (e is GunlukKotaDoldu) kotaBitti = true
                    calisti = false; neden = e.message.orEmpty().take(160)
                }
                val durum = if (!calisti) 2 else if (neden.isEmpty()) 0 else 1
                sayac.getOrPut(tur) { IntArray(3) }[durum]++
                println("${listOf("GEÇTİ", "KALDI", "ÇALIŞMADI")[durum]} ${s.getString("id")}: '$soz' → $gelen ${if (neden.isEmpty()) "" else "← $neden"}")
                satirlar += "| ${listOf("✅", "❌", "⏸️")[durum]} | ${s.getString("id")} | $soz | `${gelen.replace("|", "/").replace("\n", " ").replace("`", "'")}` | $neden |"
                gecmis.put(mesaj("model", yazi(v.getString("cevap"))))   // sonraki adımlar bu adımın hatasından etkilenmesin
            }
        }
        val top = IntArray(3) { i -> sayac.values.sumOf { it[i] } }
        val rapor = buildString {
            appendLine("## Jülide konuşma testi — ${top[0]} geçti · ${top[1]} kaldı · ${top[2]} çalışmadı (toplam ${top.sum()})\n")
            appendLine("Model: `$model` (metin). Önceki konuşma örnek cevaplarla verilir; ses ve TV'deki gerçek işlem ölçülmez.\n")
            appendLine("| Tür | Geçti | Kaldı | Çalışmadı |\n|---|---|---|---|")
            sayac.forEach { (t, n) -> appendLine("| $t | ${n[0]} | ${n[1]} | ${n[2]} |") }
            appendLine("\n| Sonuç | Senaryo | Söz | Gelen | Neden |\n|---|---|---|---|---|")
            satirlar.forEach { appendLine(it) }
        }
        File("build/reports").mkdirs()
        File("build/reports/konusma-testi.md").writeText(rapor)
        System.getenv("GITHUB_STEP_SUMMARY")?.let { File(it).appendText(rapor) }
        println(rapor)
        assertTrue("Konuşma testi: ${top[1]} adım KALDI, ${top[2]} ÇALIŞMADI (rapor: build/reports/konusma-testi.md)", top[1] == 0 && top[2] == 0)
    }
}
