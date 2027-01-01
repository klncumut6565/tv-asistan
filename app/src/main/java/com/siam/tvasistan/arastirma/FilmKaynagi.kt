package com.siam.tvasistan.arastirma

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.Normalizer
import java.util.Locale

/**
 * FİLM NEREDE YASAL OLARAK İZLENİR? JustWatch (Türkiye) verisinden filmin tekliflerini (abonelik, ücretsiz,
 * kiralık, satın alma) ve resmî fragmanlarını (YouTube kimlikleri) okur; kullanıcının aboneliklerine göre
 * nereden açılacağına KARAR verir. Lisanssız sitelere asla yönlendirmez.
 * Not: JustWatch'ın herkese açık sorgu arayüzü resmî bir API değildir; değişirse yalnız bu dosya güncellenir.
 */
object FilmKaynagi {
    data class Teklif(val platform: String, val teknik: String, val tur: String, val adres: String)
    data class Fragman(val youtubeId: String, val ad: String)
    data class Film(
        val baslik: String, val orijinal: String, val yil: Int, val sureDk: Int, val tur: String,
        val teklifler: List<Teklif>, val fragmanlar: List<Fragman>,
    )

    sealed class Karar {
        /** Kullanıcının aboneliğindeki uygulamada aç. */
        data class Abonelik(val film: Film, val teklif: Teklif, val uygulama: String) : Karar()
        /** Ücretsiz/reklamlı yasal platformda (web adresi) aç. */
        data class Ucretsiz(val film: Film, val teklif: Teklif) : Karar()
        /** Kullanıcının TV+ aboneliğinde (HDMI'deki Turkcell kutusu; Jülide kutu ekranını göremez, kullanıcı açar). */
        data class TvPlus(val film: Film, val teklif: Teklif) : Karar()
        /** Film yasal olarak izlenebilir değil (ya da yalnız aboneliği olmayan/kiralık platformlarda): bilgi ver. */
        data class Izlenemez(val film: Film, val nerede: List<String>, val fragmanVar: Boolean) : Karar()
    }

    private const val ADRES = "https://apis.justwatch.com/graphql"
    private const val SORGU = "query T(\$f: TitleFilter!, \$country: Country!, \$language: Language!, \$first: Int!, \$o: OfferFilter!) { " +
        "popularTitles(country: \$country, filter: \$f, first: \$first, sortBy: POPULAR, sortRandomSeed: 0) { edges { node { objectType " +
        "content(country: \$country, language: \$language) { title originalTitle originalReleaseYear runtime clips { externalId provider name } } " +
        "offers(country: \$country, platform: WEB, filter: \$o) { monetizationType standardWebURL package { clearName technicalName } } } } } }"

    /** Abonelik adı (ayarlardaki) → JustWatch teknik adları. Amazon "Channel"ları ek abonelik ister, sayılmaz. */
    private val ABONELIK_TEKNIK = mapOf(
        "prime" to setOf("amazonprimevideo", "amazonprime"),
        "tod" to setOf("todtv", "tod"),
        "netflix" to setOf("netflix"),
        "hbo" to setOf("max", "hbomax"), "max" to setOf("max", "hbomax"),
        "tv+" to setOf("turkcelltvplus"), "tvplus" to setOf("turkcelltvplus"),
        "disney" to setOf("disneyplus"),
        "exxen" to setOf("exxen"),
        "gain" to setOf("gain"),
        "mubi" to setOf("mubi"),
        "tabii" to setOf("tabii"),
        "puhu" to setOf("puhutv"),
        "youtube" to setOf("youtube", "youtubefree", "youtubepremium"),
    )
    private val IZLE_TURLERI = setOf("FLATRATE", "FREE", "ADS")

    /** Yapım, adı söylenen platformda abonelikle ya da ücretsiz izlenebiliyor mu? (film önerisi süzgeci) */
    fun platformdaMi(f: Film, platform: String): Boolean {
        val p = normal(platform).replace(" ", "")
        if (p.isEmpty()) return false
        val teknik = if (platform.trim().lowercase().replace(" ", "") in setOf("tv+", "tvplus")) TVPLUS_TEKNIK
            else ABONELIK_TEKNIK.entries.firstOrNull { '+' !in it.key && p.contains(it.key) }?.value
        return f.teklifler.any { it.tur in IZLE_TURLERI && if (teknik != null) it.teknik in teknik else normal(it.platform).replace(" ", "").contains(p) }
    }

    fun sorguGovdesi(ad: String): JSONObject = JSONObject()
        .put("query", SORGU)
        .put("variables", JSONObject()
            .put("f", JSONObject().put("searchQuery", ad.trim().take(100)))
            .put("country", "TR").put("language", "tr").put("first", 5)
            .put("o", JSONObject().put("bestOnly", true)))

    /** Ağ çağrısı (arka plan iş parçacığında). */
    fun ara(ad: String): List<Film> {
        val r = Request.Builder().url(ADRES)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Android TV)")
            .post(sorguGovdesi(ad).toString().toRequestBody("application/json".toMediaType()))
            .build()
        WebAlici.http.newCall(r).execute().use { y ->
            if (!y.isSuccessful) throw IOException("JustWatch HTTP ${y.code}")
            return ayristir(y.body?.string().orEmpty())
        }
    }

    internal fun ayristir(json: String): List<Film> {
        val kenarlar = JSONObject(json).optJSONObject("data")?.optJSONObject("popularTitles")?.optJSONArray("edges") ?: return emptyList()
        return (0 until kenarlar.length()).mapNotNull { i ->
            val n = kenarlar.optJSONObject(i)?.optJSONObject("node") ?: return@mapNotNull null
            val c = n.optJSONObject("content") ?: return@mapNotNull null
            val teklifler = n.optJSONArray("offers") ?: JSONArray()
            val klipler = c.optJSONArray("clips") ?: JSONArray()
            Film(
                baslik = c.optString("title"), orijinal = c.optString("originalTitle"),
                yil = c.optInt("originalReleaseYear"), sureDk = c.optInt("runtime"), tur = n.optString("objectType"),
                teklifler = (0 until teklifler.length()).mapNotNull { k ->
                    val t = teklifler.optJSONObject(k) ?: return@mapNotNull null
                    val p = t.optJSONObject("package") ?: return@mapNotNull null
                    Teklif(p.optString("clearName"), p.optString("technicalName"), t.optString("monetizationType"), t.optString("standardWebURL"))
                },
                fragmanlar = (0 until klipler.length()).mapNotNull { k ->
                    val f = klipler.optJSONObject(k) ?: return@mapNotNull null
                    if (f.optString("provider") != "YOUTUBE") null
                    else f.optString("externalId").takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }?.let { Fragman(it, f.optString("name")) }
                },
            )
        }
    }

    fun normal(s: String): String = Normalizer.normalize(s.lowercase(Locale("tr", "TR")), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "").replace('ı', 'i').replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    /** İstenen ada gerçekten uyan film (başlık ya da özgün ad); "Sürpriz Baba" ≠ "Sürpriz Babalar". */
    fun eslesen(l: List<Film>, ad: String): Film? {
        val a = normal(ad)
        return l.firstOrNull { normal(it.baslik) == a || normal(it.orijinal) == a }
            ?: l.firstOrNull { (normal(it.baslik).startsWith("$a ") || normal(it.orijinal).startsWith("$a ")) && it.tur == "MOVIE" }
    }

    /** Fragman başlığı mı? (film yüklemesi değil) */
    fun fragmanAdiMi(ad: String): Boolean =
        Regex("fragman|trailer|teaser|tan[iı]t[iı]m|tizer|klip|kamera arkas", RegexOption.IGNORE_CASE).containsMatchIn(ad)

    private val TVPLUS_TEKNIK = setOf("turkcelltvplus")

    /**
     * Öncelik: abonelikteki UYGULAMA (açıp ekranda doğrulanabilir) → ücretsiz/reklamlı yasal yayın → TV+ kutusu
     * ([tvPlus] = kullanıcının TV+ aboneliği var) → izlenemez (yalnız bilgi). Abonelik DIŞI ücretli platformlar asla açılmaz.
     * [tvPlusUygulama]: TV'de TV+ UYGULAMASI kurulu; o zaman abonelik listesindeki "TV+" uygulama olarak açılır (kutuya gidilmez).
     */
    fun karar(f: Film, abonelikler: List<String>, tvPlus: Boolean = false, tvPlusUygulama: Boolean = false, kurulu: (String) -> Boolean = { true }): Karar {
        val izle = f.teklifler.filter { it.tur in IZLE_TURLERI }
        // 1) Kullanıcının abonelikleri (ayardaki sırayla)
        for (ab in abonelikler) {
            val anahtar = ABONELIK_TEKNIK.keys.firstOrNull { normal(ab).replace(" ", "").contains(it.replace("+", "")) || normal(ab).contains(it) } ?: continue
            val teknik = ABONELIK_TEKNIK.getValue(anahtar)
            if (teknik == TVPLUS_TEKNIK && !tvPlusUygulama) continue   // TV+ uygulaması yoksa kutu: aşağıda ayrıca
            val t = izle.firstOrNull { it.teknik in teknik && it.tur == "FLATRATE" } ?: continue
            if (kurulu(ab)) return Karar.Abonelik(f, t, ab)
        }
        // 2) Ücretsiz / reklamlı yasal yayın
        izle.firstOrNull { it.tur == "FREE" || it.tur == "ADS" }?.let { return Karar.Ucretsiz(f, it) }
        // 2b) TV+ kutusu (abonelik)
        if (tvPlus) izle.firstOrNull { it.teknik in TVPLUS_TEKNIK && it.tur == "FLATRATE" }?.let { return Karar.TvPlus(f, it) }
        // 3) İzlenemez: nerede var (abonelik dışı / kiralık / satın alma)
        val nerede = f.teklifler.map {
            it.platform + when (it.tur) { "RENT" -> " (kiralık)"; "BUY" -> " (satın alma)"; "FLATRATE" -> " (abonelik)"; else -> "" }
        }.distinct()
        return Karar.Izlenemez(f, nerede, f.fragmanlar.isNotEmpty())
    }
}
