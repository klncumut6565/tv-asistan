package com.siam.tvasistan.arastirma

import java.net.URLEncoder

/**
 * YouTube'da aranan şeyin VİDEO KİMLİĞİNİ bulur (API anahtarı gerekmez), böylece video doğrudan başlatılır.
 * 1) youtube.com/results sayfasındaki videoRenderer kayıtları  2) yedek: Bing'de youtube.com/watch bağlantıları.
 * Reklam, kısa video (shorts) ve canlı yayın kayıtları elenir.
 */
object YouTubeBulucu {
    /** sureSn/tarih/izlenme sonuç sayfasında yoksa null (uydurulmaz). */
    data class Video(
        val id: String, val baslik: String, val kanal: String?,
        val sureSn: Int? = null, val tarih: String? = null, val izlenme: String? = null,
    )

    /** "9:58" / "1:02:03" → saniye; değilse null. */
    fun saniye(s: String): Int? {
        val p = s.trim().split(":")
        if (p.size !in 2..3 || p.any { it.isEmpty() || !it.all(Char::isDigit) }) return null
        return p.fold(0) { t, x -> t * 60 + x.toInt() }
    }

    /** Sayfada hangi kayıt türünden kaç tane var (0 sonuçta nedeni görmek için; yalnız log). */
    internal fun sayfaTani(html: String): String {
        fun say(t: String) = Regex("\"$t\":\\{").findAll(html).count()
        val baslik = Regex("<title>([^<]{0,80})").find(html)?.groupValues?.get(1)?.trim().orEmpty()
        return "boy=${html.length} videoRenderer=${say("videoRenderer")} videoWithContext=${say("videoWithContextRenderer")} " +
            "compactVideo=${say("compactVideoRenderer")} lockup=${say("lockupViewModel")} tile=${say("tileRenderer")} " +
            "ytInitialData=${"ytInitialData" in html} onay=${"consent.youtube.com" in html} başlık='$baslik'"
    }

    /** [tani]: her adımın ne döndürdüğü / hatası (yalnız log; sonucu etkilemez). */
    fun bul(sorgu: String, tani: (String) -> Unit = {}): List<Video> {
        val q = URLEncoder.encode(sorgu.trim().take(150), "UTF-8")
        val l = runCatching {
            // AB onay sayfasına düşmemek için onay çerezi
            // Geçici ağ hatasında bir kez daha (yan etkisiz okuma); olmazsa aşağıdaki Bing yedeği
            AgYeniden.dene {
                val y = WebAlici.getir("https://www.youtube.com/results?search_query=$q&hl=tr&gl=TR", 2_500_000,
                    ekBasliklar = mapOf("Cookie" to "CONSENT=YES+cb; SOCS=CAI"))
                sonucAyristir(y.metin).also { if (it.isEmpty()) tani("youtube sayfası 0 video: adres=${y.adres.substringBefore('?')} ${sayfaTani(y.metin)}") }
            }
        }.onFailure { tani("youtube sayfası HATA: ${it.javaClass.simpleName} ${it.message?.take(120)}") }.getOrDefault(emptyList())
        if (l.isNotEmpty()) return l
        return runCatching {
            val rss = WebAlici.getir("https://www.bing.com/search?format=rss&setlang=tr&q=" +
                URLEncoder.encode("site:youtube.com $sorgu", "UTF-8"), 400_000).metin
            val kayitlar = rssAyristir(rss, "bing")
            kayitlar.mapNotNull { a -> kimlik(a.adres)?.let { Video(it, a.baslik.removeSuffix(" - YouTube"), null) } }
                .also { tani("bing yedeği: boy=${rss.length} kayıt=${kayitlar.size} video=${it.size}") }
        }.onFailure { tani("bing yedeği HATA: ${it.javaClass.simpleName} ${it.message?.take(120)}") }.getOrDefault(emptyList())
    }

    private val KIMLIK = Regex("^[A-Za-z0-9_-]{11}$")

    /** watch?v=, youtu.be/, /embed/ adreslerinden 11 karakterlik kimlik. */
    fun kimlik(adres: String): String? {
        val m = Regex("(?:[?&]v=|youtu\\.be/|/embed/|/shorts/)([A-Za-z0-9_-]{11})").find(adres) ?: return null
        return m.groupValues[1].takeIf { KIMLIK.matches(it) }
    }

    internal fun sonucAyristir(html: String): List<Video> {
        val l = mutableListOf<Video>()
        val gorulen = mutableSetOf<String>()
        val eslesmeler = Regex("\"videoRenderer\":\\{\"videoId\":\"([A-Za-z0-9_-]{11})\"").findAll(html).toList()
        for ((n, m) in eslesmeler.withIndex()) {
            val id = m.groupValues[1]
            if (!gorulen.add(id)) continue
            // Yalnız BU videonun kaydı (sonraki videonun "canlı" işareti karışmasın)
            val son = minOf(html.length, m.range.first + 12000, eslesmeler.getOrNull(n + 1)?.range?.first ?: Int.MAX_VALUE)
            val parca = html.substring(m.range.first, son)
            val baslik = Regex("\"title\":\\{\"runs\":\\[\\{\"text\":\"((?:[^\"\\\\]|\\\\.)*)\"").find(parca)?.groupValues?.get(1)
                ?: Regex("\"title\":\\{\"accessibility\".*?\"label\":\"((?:[^\"\\\\]|\\\\.)*)\"").find(parca)?.groupValues?.get(1)
                ?: continue
            if (parca.contains("\"BADGE_STYLE_TYPE_LIVE_NOW\"")) continue // canlı yayın
            if (parca.contains("\"/shorts/") || parca.contains("\"reelWatchEndpoint\"")) continue // kısa video (Shorts)
            val kanal = Regex("\"ownerText\":\\{\"runs\":\\[\\{\"text\":\"((?:[^\"\\\\]|\\\\.)*)\"").find(parca)?.groupValues?.get(1)
            val sure = Regex("\"lengthText\":\\{.{0,300}?\"simpleText\":\"([0-9:]+)\"").find(parca)?.groupValues?.get(1)?.let { saniye(it) }
            val tarih = Regex("\"publishedTimeText\":\\{\"simpleText\":\"((?:[^\"\\\\]|\\\\.)*)\"").find(parca)?.groupValues?.get(1)
            val izlenme = Regex("\"viewCountText\":\\{\"simpleText\":\"((?:[^\"\\\\]|\\\\.)*)\"").find(parca)?.groupValues?.get(1)
            l += Video(id, coz(baslik), kanal?.let { coz(it) }, sure, tarih?.let { coz(it) }, izlenme?.let { coz(it) })
            if (l.size >= 8) break
        }
        return l
    }

    /** JSON kaçışlarını çözer (\\u00e7, \\", \\\\). */
    private fun coz(s: String): String = Regex("\\\\u([0-9a-fA-F]{4})").replace(s) { it.groupValues[1].toInt(16).toChar().toString() }
        .replace("\\\"", "\"").replace("\\\\", "\\").replace("\\/", "/")
}
