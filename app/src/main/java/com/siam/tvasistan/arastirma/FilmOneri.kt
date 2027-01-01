package com.siam.tvasistan.arastirma

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/**
 * FİLM/DİZİ ÖNERİSİ ve KONUSU (01.01.2027): önceden genel web aramasına gidiyordu; eski listeler okunuyor ve sayfadan
 * modele tek film ulaşıyordu. Veri JustWatch'tan (Türkiye): tür, yıl, IMDb puanı, kısa konu, nerede izlenir.
 * Hiçbir şey AÇMAZ. Film açma ([FilmKaynagi]) sorgusundan bilerek ayrıdır: buradaki bir bozulma film açmayı etkilemez.
 */
object FilmOneri {
    data class Yapim(val film: FilmKaynagi.Film, val konu: String, val turler: List<String>, val puan: Double, val oy: Int)

    private const val ADRES = "https://apis.justwatch.com/graphql"
    private const val SORGU = "query O(\$f: TitleFilter!, \$country: Country!, \$language: Language!, \$first: Int!, \$o: OfferFilter!) { " +
        "popularTitles(country: \$country, filter: \$f, first: \$first, sortBy: POPULAR, sortRandomSeed: 0) { edges { node { objectType " +
        "content(country: \$country, language: \$language) { title originalTitle originalReleaseYear runtime shortDescription " +
        "genres { shortName } scoring { imdbScore imdbVotes } } " +
        "offers(country: \$country, platform: WEB, filter: \$o) { monetizationType standardWebURL package { clearName technicalName } } } } } }"

    /** Türkçe tür (sadeleştirilmiş kök) → JustWatch tür kodu. Sıra önemli: "bilim kurgu" → scf. */
    private val TURLER = listOf(
        listOf("bilim kurgu", "bilimkurgu", "sci fi", "uzay") to "scf",
        listOf("korku", "horror") to "hrr",
        listOf("komedi", "guldur", "comedy") to "cmy",
        listOf("gerilim", "gizem", "thriller", "polisiye") to "trl",
        listOf("aksiyon", "macera", "action") to "act",
        listOf("romantik", "ask ", "romance") to "rma",
        listOf("animasyon", "cizgi") to "ani",
        listOf("aile", "cocuk") to "fml",
        listOf("fantastik", "fantezi") to "fnt",
        listOf("savas") to "war",
        listOf("tarih") to "hst",
        listOf("belgesel") to "doc",
        listOf("suc", "mafya") to "crm",
        listOf("western", "kovboy") to "wsn",
        listOf("muzik", "muzikal") to "msc",
        listOf("spor") to "spt",
        listOf("dram", "duygusal") to "drm",
    )

    /** "bilim kurgu" → scf; "romantik komedi" → rma + cmy; tanınmazsa boş. */
    fun turKodlari(tur: String): List<String> {
        val n = FilmKaynagi.normal(tur) + " "
        return TURLER.filter { (adlar, _) -> adlar.any { Regex("\\b" + Regex.escape(it)).containsMatchIn(n) } }.map { it.second }
    }

    /** "son_yillar" → bu yıl dahil son 4 yıl; "yeni" → geçen yıl ve bu yıl; "klasik" → 2000 öncesi. Açık yıl verilirse o geçerli. */
    fun yilAraligi(donem: String, enAz: Int, enCok: Int, buYil: Int): Pair<Int?, Int?> = when {
        enAz in 1900..buYil || enCok in 1900..buYil ->
            enAz.takeIf { it in 1900..buYil } to enCok.takeIf { it in 1900..buYil }
        donem == "son_yillar" -> (buYil - 3) to buYil
        donem == "yeni" -> (buYil - 1) to buYil
        donem == "klasik" -> null to 1999
        else -> null to null
    }

    internal fun oneriGovdesi(turler: List<String>, yil: Pair<Int?, Int?>, dizi: Boolean): JSONObject {
        val f = JSONObject().put("objectTypes", JSONArray().put(if (dizi) "SHOW" else "MOVIE"))
        if (turler.isNotEmpty()) f.put("genres", JSONArray(turler))
        if (yil.first != null || yil.second != null) f.put("releaseYear", JSONObject().apply {
            yil.first?.let { put("min", it) }; yil.second?.let { put("max", it) }
        })
        return govde(f, 80)
    }

    internal fun aramaGovdesi(ad: String): JSONObject = govde(JSONObject().put("searchQuery", ad.trim().take(100)), 6)

    private fun govde(f: JSONObject, adet: Int) = JSONObject().put("query", SORGU).put("variables", JSONObject()
        .put("f", f).put("country", "TR").put("language", "tr").put("first", adet).put("o", JSONObject().put("bestOnly", true)))

    private fun iste(g: JSONObject): List<Yapim> {
        val r = Request.Builder().url(ADRES)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Android TV)")
            .post(g.toString().toRequestBody("application/json".toMediaType())).build()
        WebAlici.http.newCall(r).execute().use { y ->
            if (!y.isSuccessful) throw IOException("JustWatch HTTP ${y.code}")
            return ayristir(y.body?.string().orEmpty())
        }
    }

    internal fun ayristir(json: String): List<Yapim> {
        val kok = JSONObject(json)
        // Sorgu alanı değişirse JustWatch 200 + "errors" döner: boş liste "film yok" sanılmasın
        kok.optJSONArray("errors")?.takeIf { it.length() > 0 }?.let {
            throw IOException("JustWatch HTTP 400: ${it.optJSONObject(0)?.optString("message")?.take(100)}")
        }
        val kenarlar = kok.optJSONObject("data")?.optJSONObject("popularTitles")?.optJSONArray("edges") ?: return emptyList()
        return (0 until kenarlar.length()).mapNotNull { i ->
            val n = kenarlar.optJSONObject(i)?.optJSONObject("node") ?: return@mapNotNull null
            val c = n.optJSONObject("content") ?: return@mapNotNull null
            if (metin(c, "title").isBlank()) return@mapNotNull null
            val t = n.optJSONArray("offers") ?: JSONArray()
            val g = c.optJSONArray("genres") ?: JSONArray()
            val p = c.optJSONObject("scoring")
            Yapim(
                FilmKaynagi.Film(metin(c, "title"), metin(c, "originalTitle"), c.optInt("originalReleaseYear"), c.optInt("runtime"), n.optString("objectType"),
                    (0 until t.length()).mapNotNull { k ->
                        val o = t.optJSONObject(k) ?: return@mapNotNull null
                        val pk = o.optJSONObject("package") ?: return@mapNotNull null
                        FilmKaynagi.Teklif(pk.optString("clearName"), pk.optString("technicalName"), o.optString("monetizationType"), o.optString("standardWebURL"))
                    }, emptyList()),
                metin(c, "shortDescription"), (0 until g.length()).mapNotNull { g.optJSONObject(it)?.optString("shortName") },
                p?.optDouble("imdbScore", 0.0)?.takeIf { !it.isNaN() } ?: 0.0, p?.optInt("imdbVotes") ?: 0)
        }
    }

    /** JSON null'ı "null" yazısına çevirmeden okur. */
    private fun metin(j: JSONObject, k: String) = if (j.isNull(k)) "" else j.optString(k).trim()

    /** Az oylu 9.0, çok oylu 8.0'ı geçmesin: puan, oy sayısına göre ortalamaya (6,5) çekilir. */
    internal fun agirlikli(y: Yapim): Double = (y.puan * y.oy + 6.5 * 5000) / (y.oy + 5000)

    /** Nerede izlenir: (aboneliğinde ya da ücretsiz mi, açıklama). */
    internal fun nerede(f: FilmKaynagi.Film, abonelikler: List<String>, tvPlusUygulama: Boolean): Pair<Boolean, String> =
        when (val k = FilmKaynagi.karar(f, abonelikler, tvPlusUygulama = tvPlusUygulama)) {
            is FilmKaynagi.Karar.Abonelik -> true to "${k.uygulama} (aboneliğinde var)"
            is FilmKaynagi.Karar.Ucretsiz -> true to "${k.teklif.platform} (ücretsiz)"
            is FilmKaynagi.Karar.TvPlus -> true to "TV+ kutusu"
            is FilmKaynagi.Karar.Izlenemez -> false to (if (k.nerede.isEmpty()) "Türkiye'de dijital yayında görünmüyor"
                else "aboneliğinde yok; ${k.nerede.take(3).joinToString(", ")}")
        }

    /**
     * Seçim: beğenilen (ağırlıklı puan ≥ 6,5) yapımlar; izleyebilecekleri önce, her grupta puana göre.
     * [platform] verilirse yalnız orada abonelikle/ücretsiz olanlar; [haric] daha önce önerilenler.
     */
    internal fun sec(l: List<Yapim>, abonelikler: List<String>, tvPlusUygulama: Boolean, platform: String, haric: List<String>, adet: Int = 5): List<Yapim> {
        val atla = haric.map { FilmKaynagi.normal(it) }.filter { it.isNotEmpty() }.toSet()
        return l.filter { it.puan > 0 && agirlikli(it) >= 6.5 }
            .filter { FilmKaynagi.normal(it.film.baslik) !in atla && FilmKaynagi.normal(it.film.orijinal) !in atla }
            .filter { platform.isBlank() || FilmKaynagi.platformdaMi(it.film, platform) }
            .distinctBy { FilmKaynagi.normal(it.film.baslik) + it.film.yil }
            .sortedWith(compareByDescending<Yapim> { nerede(it.film, abonelikler, tvPlusUygulama).first }.thenByDescending { agirlikli(it) })
            .take(adet)
    }

    private fun yapimJson(y: Yapim, abonelikler: List<String>, tvPlusUygulama: Boolean, konuSinir: Int): JSONObject {
        val j = JSONObject().put("ad", y.film.baslik).put("yil", y.film.yil)
        if (y.film.orijinal.isNotBlank() && y.film.orijinal != y.film.baslik) j.put("ozgun_ad", y.film.orijinal)
        if (y.puan > 0) j.put("imdb", y.puan)
        if (y.film.sureDk > 0) j.put("sure_dk", y.film.sureDk)
        return j.put("konu", y.konu.take(konuSinir).ifBlank { "VERİ YOK" }).put("nerede", nerede(y.film, abonelikler, tvPlusUygulama).second)
    }

    /** Ağ çağrısı. Sonuç yoksa null (çağıran web aramasına düşer); ağ hatasında IOException. */
    fun oner(tur: String, donem: String, yilEnAz: Int, yilEnCok: Int, dizi: Boolean, platform: String, haric: List<String>,
             abonelikler: List<String>, tvPlusUygulama: Boolean, buYil: Int): JSONObject? {
        val kodlar = turKodlari(tur)
        val ham = AgYeniden.dene { iste(oneriGovdesi(kodlar, yilAraligi(donem, yilEnAz, yilEnCok, buYil), dizi)) }
            // Birden çok tür ("romantik komedi") istenirse hepsini taşıyanlar
            .let { l -> if (kodlar.size < 2) l else l.filter { it.turler.containsAll(kodlar) }.ifEmpty { l } }
        val s = sec(ham, abonelikler, tvPlusUygulama, platform, haric)
        if (s.isEmpty()) return null
        val sonuc = JSONObject().put("kaynak", "JustWatch Türkiye (IMDb puanıyla)")
            .put("oneriler", JSONArray(s.map { yapimJson(it, abonelikler, tvPlusUygulama, 260) }))
        if (tur.isNotBlank() && kodlar.isEmpty()) sonuc.put("tur_notu", "'$tur' türü tanınmadı; liste türe göre süzülmedi. Kullanıcıya bunu söyle ya da türü sor.")
        return sonuc.put("not", "HİÇBİR ŞEY AÇILMADI. 3 tanesini doğal Türkçe öner: ad, yıl ve 'konu'dan tek cümle; nerede izleneceğini kısaca söyle. " +
            "Aboneliğinde olmayanı yalnız bilgi olarak belirt. Sonra 'hangisinin konusunu anlatayım ya da açayım?' diye sor. " +
            "Listede olmayan film, puan ya da yıl EKLEME. 'Başka öner' derse haric alanına söylediklerini yaz.")
    }

    /** Filmin konusu. Hiç sonuç yoksa null (çağıran web aramasına düşer); ad tam uymuyorsa adaylar döner. */
    fun bilgi(ad: String, yil: Int, abonelikler: List<String>, tvPlusUygulama: Boolean): JSONObject? =
        bilgiSec(AgYeniden.dene { iste(aramaGovdesi(ad)) }, ad, yil, abonelikler, tvPlusUygulama)

    internal fun bilgiSec(l: List<Yapim>, ad: String, yil: Int, abonelikler: List<String>, tvPlusUygulama: Boolean): JSONObject? {
        if (l.isEmpty()) return null
        val yilUyan = if (yil > 0) l.filter { kotlin.math.abs(it.film.yil - yil) <= 1 }.ifEmpty { l } else l
        val film = FilmKaynagi.eslesen(yilUyan.map { it.film }, ad)
        val y = film?.let { f -> yilUyan.first { it.film === f } }
            ?: return JSONObject().put("kaynak", "JustWatch Türkiye")
                .put("adaylar", JSONArray(l.take(3).map { yapimJson(it, abonelikler, tvPlusUygulama, 300) }))
                .put("not", "'$ad' adı tam uymadı. Konuşmadan hangisi olduğu belliyse onun 'konu'sunu anlat, değilse hangisini kastettiğini sor. HİÇBİR ŞEY AÇILMADI.")
        if (y.konu.isBlank()) return null
        return yapimJson(y, abonelikler, tvPlusUygulama, 900).put("kaynak", "JustWatch Türkiye")
            .put("not", "Konuyu 2-3 cümleyle, sesli ve doğal Türkçe anlat; 'konu'da yazmayanı ekleme, SONUNU ya da sürprizini söyleme. " +
                (if (nerede(y.film, abonelikler, tvPlusUygulama).first) "Ardından 'açayım mı?' diye sor." else "Aboneliğinde olmadığını söyle; açmayı ÖNERME.") +
                " HİÇBİR ŞEY AÇILMADI.")
    }
}
