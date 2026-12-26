package com.siam.tvasistan.arastirma

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * API-Football (api-sports.io, resmî; ücretsiz plan günde 100 istek) — canlı skor kaynağı.
 * 1. AŞAMA: anahtar kurulumunda GERÇEK veriyle denetim raporu (3 istek).
 * 2. AŞAMA (16.12.2026): [sorgula] — bilgi(islem=mac) aracı; skor, dakika, golcü, kart, VAR, bugünkü ve sıradaki maç.
 * Anahtar repoda/APK'da YOK; telefondan şifreli kurulumla gelir, TV'de Keystore ile saklanır (Ayarlar.futbolAnahtari).
 * Ayrıştırma saf Kotlin (birim testli); ağ yalnız [kontrol] içinde.
 */
object FutbolApi {
    private const val TABAN = "https://v3.football.api-sports.io"

    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    /** API'nin "errors" alanı: boş dizi/nesne ise null, değilse okunur metin ("plan: Free plans do not have access…"). */
    fun hatalar(j: JSONObject): String? {
        val e = j.opt("errors") ?: return null
        val parcalar = when (e) {
            is JSONObject -> e.keys().asSequence().map { k -> "$k: ${e.optString(k)}" }.toList()
            is JSONArray -> (0 until e.length()).map { e.opt(it).toString() }
            else -> listOf(e.toString())
        }.filter { it.isNotBlank() }
        return parcalar.takeIf { it.isNotEmpty() }?.joinToString("; ")
    }

    /** /status → "Plan Free · bugün 3/100 istek" ya da null. */
    fun durumOzeti(j: JSONObject): String? {
        val r = j.optJSONObject("response") ?: return null
        val plan = r.optJSONObject("subscription")?.optString("plan").orEmpty()
        val istek = r.optJSONObject("requests")
        val kullanilan = istek?.optInt("current", -1) ?: -1
        val sinir = istek?.optInt("limit_day", -1) ?: -1
        if (plan.isBlank() && sinir < 0) return null
        return "Plan ${plan.ifBlank { "?" }} · bugün $kullanilan/$sinir istek"
    }

    /** /leagues?country=Turkey&current=true → "Süper Lig (203, 2026)" listesi (yalnız lig adı ve güncel sezon). */
    fun turkLigleri(j: JSONObject): List<String> {
        val r = j.optJSONArray("response") ?: return emptyList()
        return (0 until r.length()).mapNotNull { i ->
            val o = r.optJSONObject(i) ?: return@mapNotNull null
            val lig = o.optJSONObject("league") ?: return@mapNotNull null
            val sezon = o.optJSONArray("seasons")?.let { s ->
                (0 until s.length()).mapNotNull { s.optJSONObject(it) }.firstOrNull { it.optBoolean("current") }?.optInt("year")
            }
            "${lig.optString("name")} (${lig.optInt("id")}${sezon?.let { ", $it" } ?: ""})"
        }
    }

    /** /fixtures?live=all → Türkiye'deki canlı maçlar: "Çorum FK 0–4 Amed SK (88')". */
    fun turkCanliMaclar(j: JSONObject): List<String> {
        val r = j.optJSONArray("response") ?: return emptyList()
        return (0 until r.length()).mapNotNull { i ->
            val o = r.optJSONObject(i) ?: return@mapNotNull null
            if (o.optJSONObject("league")?.optString("country") != "Turkey") return@mapNotNull null
            val ev = o.optJSONObject("teams")?.optJSONObject("home")?.optString("name").orEmpty()
            val dep = o.optJSONObject("teams")?.optJSONObject("away")?.optString("name").orEmpty()
            val g = o.optJSONObject("goals")
            val dk = o.optJSONObject("fixture")?.optJSONObject("status")?.let { s ->
                if (s.isNull("elapsed")) s.optString("short") else "${s.optInt("elapsed")}'"
            }.orEmpty()
            "$ev ${g?.optInt("home") ?: "?"}–${g?.optInt("away") ?: "?"} $dep ($dk)"
        }
    }

    /** Anahtar geçerli mi (true/false) ya da denenemedi (null), ve kullanıcıya gösterilecek rapor. */
    data class Kontrol(val gecerli: Boolean?, val rapor: String)

    /** Rapor metnini üç yanıttan kurar (saf; test edilir). */
    fun raporKur(durum: JSONObject?, ligler: JSONObject?, canli: JSONObject?): Kontrol {
        if (durum == null) return Kontrol(null, "API-Football'a ulaşılamadı; anahtar kaydedildi ama denenemedi.")
        hatalar(durum)?.let { return Kontrol(false, "API-Football anahtarı kabul etmedi: $it") }
        val satirlar = mutableListOf("Anahtar geçerli ve TV'ye kaydedildi. ${durumOzeti(durum) ?: ""}".trim())
        satirlar += when {
            ligler == null -> "Ligler: sorgulanamadı."
            hatalar(ligler) != null -> "Ligler: ${hatalar(ligler)}"
            else -> turkLigleri(ligler).let { l -> if (l.isEmpty()) "Türkiye ligleri: bulunamadı." else "Türkiye ligleri: ${l.take(6).joinToString(", ")}" }
        }
        satirlar += when {
            canli == null -> "Canlı maçlar: sorgulanamadı."
            hatalar(canli) != null -> "Canlı maçlar: ${hatalar(canli)}"
            else -> turkCanliMaclar(canli).let { l ->
                if (l.isEmpty()) "Şu an Türkiye'de canlı maç yok (ya da ücretsiz planda görünmüyor)." else "Canlı: ${l.take(5).joinToString(" · ")}"
            }
        }
        return Kontrol(true, satirlar.joinToString("\n"))
    }

    private fun getir(anahtar: String, yol: String): JSONObject? = try {
        http.newCall(Request.Builder().url("$TABAN$yol").header("x-apisports-key", anahtar).build()).execute().use { r ->
            if (!r.isSuccessful) JSONObject().put("errors", JSONObject().put("http", "HTTP ${r.code}"))
            else JSONObject(r.body?.string().orEmpty())
        }
    } catch (_: Exception) { null }

    /** Sistem testi: yalnız /status (API-Football'a göre günlük kotadan düşmez). Ağ yoksa null. */
    fun durum(anahtar: String): JSONObject? = getir(anahtar, "/status")

    /** Kurulumda GERÇEK veriyle denetim (3 istek: status, Türkiye ligleri, canlı maçlar). Ağ iş parçacığında çağrılır. */
    fun kontrol(anahtar: String): Kontrol {
        val durum = getir(anahtar, "/status")
        if (durum == null || hatalar(durum) != null) return raporKur(durum, null, null)
        return raporKur(durum, getir(anahtar, "/leagues?country=Turkey&current=true"), getir(anahtar, "/fixtures?live=all"))
    }

    // ───────── 2. AŞAMA: maç aracı (bilgi(islem=mac) → Araclar "mac_bilgisi") ─────────
    // Ayrıştırma/eşleştirme/biçim saf (birim testli); ağ ve önbellek yalnız [sorgula] içinde.

    /** Maç olayı (gol, kart, VAR…). dakika/ek API'den aynen; tahmin yok. */
    data class Olay(val dakika: Int?, val ek: Int?, val takim: String, val oyuncu: String, val tur: String, val detay: String)

    /** olaylar: null = yanıtta olay alanı YOK (ayrıca sorulmalı); boş liste = olay yok. */
    data class Mac(
        val id: Long, val lig: String, val ulke: String, val ev: String, val dep: String,
        val golEv: Int?, val golDep: Int?, val kisa: String, val dakika: Int?, val ek: Int?, val tarih: String,
        val olaylar: List<Olay>?,
    )

    /** API durum kodu → canli / devre_arasi / bitti / baslamadi / durdu / ertelendi_iptal / bilinmiyor. */
    fun durumTuru(kisa: String): String = when (kisa) {
        "1H", "2H", "ET", "P", "LIVE" -> "canli"
        "HT", "BT" -> "devre_arasi"
        "FT", "AET", "PEN" -> "bitti"
        "NS", "TBD" -> "baslamadi"
        "INT", "SUSP" -> "durdu"
        "PST", "CANC", "ABD", "AWD", "WO" -> "ertelendi_iptal"
        else -> "bilinmiyor"
    }

    private val DURUM_YAZI = mapOf(
        "canli" to "canlı oynanıyor", "devre_arasi" to "devre arası", "bitti" to "maç bitti", "baslamadi" to "henüz başlamadı",
        "durdu" to "maç durduruldu", "ertelendi_iptal" to "ertelendi ya da iptal", "bilinmiyor" to "durum bilinmiyor",
    )

    private fun intYaDaNull(o: JSONObject?, k: String): Int? = if (o == null || o.isNull(k) || !o.has(k)) null else o.optInt(k)

    fun olaylariOku(dizi: JSONArray?): List<Olay>? {
        if (dizi == null) return null
        return (0 until dizi.length()).mapNotNull { i ->
            val e = dizi.optJSONObject(i) ?: return@mapNotNull null
            val t = e.optJSONObject("time")
            Olay(intYaDaNull(t, "elapsed"), intYaDaNull(t, "extra"), e.optJSONObject("team")?.optString("name").orEmpty(),
                e.optJSONObject("player")?.optString("name").orEmpty().takeIf { it != "null" }.orEmpty(),
                e.optString("type"), e.optString("detail"))
        }
    }

    /** /fixtures yanıtı → maç listesi (live=all, date=…, id=… ve team&next için aynı biçim). */
    fun maclar(j: JSONObject): List<Mac> {
        val r = j.optJSONArray("response") ?: return emptyList()
        return (0 until r.length()).mapNotNull { i ->
            val o = r.optJSONObject(i) ?: return@mapNotNull null
            val f = o.optJSONObject("fixture") ?: return@mapNotNull null
            val st = f.optJSONObject("status")
            val lig = o.optJSONObject("league")
            val g = o.optJSONObject("goals")
            Mac(f.optLong("id"), lig?.optString("name").orEmpty(), lig?.optString("country").orEmpty(),
                o.optJSONObject("teams")?.optJSONObject("home")?.optString("name").orEmpty(),
                o.optJSONObject("teams")?.optJSONObject("away")?.optString("name").orEmpty(),
                intYaDaNull(g, "home"), intYaDaNull(g, "away"), st?.optString("short").orEmpty(),
                intYaDaNull(st, "elapsed"), intYaDaNull(st, "extra"), f.optString("date"),
                if (o.has("events")) olaylariOku(o.optJSONArray("events")) else null)
        }
    }

    // ───── PUAN DURUMU ve LİG FİKSTÜRÜ (26.12.2026: önceden genel web aramasına gidiyordu; kaynaklar farklı sezon/hafta
    // gösterip çeliştiği için Jülide "güvenilir sonuç bulamadım" diyordu) ─────

    /** Trendyol Süper Lig'in API-Football kimliği. */
    const val SUPER_LIG = 203

    /** /leagues?id=…&current=true → güncel sezon yılı (2026 = 2026/2027); yoksa null. */
    fun guncelSezon(j: JSONObject): Int? {
        val s = j.optJSONArray("response")?.optJSONObject(0)?.optJSONArray("seasons") ?: return null
        return (0 until s.length()).mapNotNull { s.optJSONObject(it) }.firstOrNull { it.optBoolean("current") }
            ?.takeIf { it.has("year") }?.optInt("year")
    }

    data class Sira(val sira: Int, val takim: String, val o: Int, val g: Int, val b: Int, val m: Int,
                    val atilan: Int, val yenilen: Int, val av: Int, val puan: Int, val form: String)

    /** /standings yanıtı → ana grup sıralaması (sıra numarasına göre). Grup yoksa boş. */
    fun puanTablosu(j: JSONObject): List<Sira> {
        val gruplar = j.optJSONArray("response")?.optJSONObject(0)?.optJSONObject("league")?.optJSONArray("standings") ?: return emptyList()
        val grup = gruplar.optJSONArray(0) ?: return emptyList()
        return (0 until grup.length()).mapNotNull { i ->
            val t = grup.optJSONObject(i) ?: return@mapNotNull null
            val ad = t.optJSONObject("team")?.optString("name").orEmpty()
            val tum = t.optJSONObject("all") ?: return@mapNotNull null
            val gol = tum.optJSONObject("goals")
            if (ad.isBlank() || !t.has("rank") || !t.has("points")) return@mapNotNull null
            Sira(t.optInt("rank"), ad, tum.optInt("played"), tum.optInt("win"), tum.optInt("draw"), tum.optInt("lose"),
                gol?.optInt("for") ?: 0, gol?.optInt("against") ?: 0, t.optInt("goalsDiff"), t.optInt("points"), t.optString("form"))
        }.sortedBy { it.sira }
    }

    /** Sıra satırı → kısa JSON (modele). */
    fun siraJson(r: Sira): JSONObject = JSONObject().put("sira", r.sira).put("takim", r.takim).put("o", r.o)
        .put("g", r.g).put("b", r.b).put("m", r.m).put("av", r.av).put("p", r.puan).apply { if (r.form.isNotBlank()) put("form", r.form) }

    // Takım adı eşleştirme: "Amedspor" ↔ "Amed SK", "Çorumspor" ↔ "Çorum FK", "Başakşehir" ↔ "Istanbul Basaksehir"
    private val GENEL_EK = setOf("sk", "fk", "jk", "as", "fc", "cf", "sc", "ac", "spor", "kulubu", "futbol", "kulub", "belediyespor")

    fun takimAnahtari(ad: String): String {
        val k = ad.lowercase(java.util.Locale.forLanguageTag("tr"))
            .replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')
            .replace('é', 'e').replace('á', 'a')
            .replace(Regex("[^a-z0-9 ]"), " ")
        return k.split(' ').filter { it.length >= 2 && it !in GENEL_EK }
            .joinToString("") { if (it.length > 6 && it.endsWith("spor")) it.dropLast(4) else it }
    }

    fun esles(istenen: String, ad: String): Boolean {
        val a = takimAnahtari(istenen); val b = takimAnahtari(ad)
        if (a.length < 3 || b.length < 3) return false
        return a == b || (a.length >= 4 && b.contains(a)) || (b.length >= 4 && a.contains(b))
    }

    /** "Amedspor - Çorum FK", "Amedspor ve Çorum", "Galatasaray" → takım parçaları. */
    fun takimParcalari(takim: String): List<String> =
        takim.split(Regex("\\s+[-–—]\\s+|[-–—/]|\\s+(ve|vs|ile|v)\\s+", RegexOption.IGNORE_CASE))
            .map { it.trim() }.filter { takimAnahtari(it).length >= 3 }

    fun macBul(liste: List<Mac>, takim: String): List<Mac> {
        val p = takimParcalari(takim)
        if (p.isEmpty()) return emptyList()
        return liste.filter { m -> p.all { esles(it, m.ev) || esles(it, m.dep) } }
    }

    /** BİTMİŞ en yeni maç: [takim]'da iki takım varsa aralarındaki. Canlı, ertelenen ve başlamamış maçlar sayılmaz. */
    fun sonMac(liste: List<Mac>, takim: String): Mac? {
        val p = takimParcalari(takim)
        return liste.filter { m -> durumTuru(m.kisa) == "bitti" && (p.size < 2 || p.all { esles(it, m.ev) || esles(it, m.dep) }) }
            .maxByOrNull { it.tarih }
    }

    /** Öncelikli ligler (ID varsayılmaz, ad/ülke ile): Türkiye, UEFA kupaları, büyük uluslararası turnuvalar. */
    private val ULUSLARARASI = listOf("champions league", "europa league", "conference league", "world cup", "euro championship",
        "nations league", "copa america", "africa cup")
    private val TURK_SIRA = listOf("super lig", "1. lig", "2. lig", "3. lig", "cup")

    fun oncelik(m: Mac): Int? {
        val lig = m.lig.lowercase(java.util.Locale.ROOT).replace('ü', 'u').replace('ş', 's').replace('ı', 'i')
        if (m.ulke == "Turkey") return TURK_SIRA.indexOfFirst { lig.contains(it) }.let { if (it < 0) 5 else it }
        if (m.ulke == "World" || m.ulke == "Europe") ULUSLARARASI.indexOfFirst { lig.contains(it) }.let { if (it >= 0) return 10 + it }
        return null
    }

    fun dakikaYazisi(m: Mac): String? = m.dakika?.let { d -> if (m.ek != null && m.ek > 0) "$d+${m.ek}'" else "$d'" }

    /** Modelin söyleyeceği maç özeti: yalnız API'deki alanlar, eksik olan açıkça "yok" yazılır. */
    fun macOzeti(m: Mac, detay: Boolean): JSONObject {
        val tur = durumTuru(m.kisa)
        val o = JSONObject().put("ev_sahibi", m.ev).put("deplasman", m.dep).put("lig", m.lig)
            .put("durum", DURUM_YAZI[tur] ?: tur)
        if (tur == "baslamadi" || tur == "ertelendi_iptal") {
            if (m.tarih.length >= 16) o.put("baslama", m.tarih.substring(0, 10) + " " + m.tarih.substring(11, 16))
        } else {
            o.put("skor", if (m.golEv != null && m.golDep != null) "${m.ev} ${m.golEv} – ${m.golDep} ${m.dep}" else "skor verisi yok")
            if (tur == "canli" || tur == "durdu") dakikaYazisi(m)?.let { o.put("dakika", it) }
        }
        if (!detay || tur == "baslamadi") return o
        val ol = m.olaylar
        if (ol == null) return o.put("olaylar", "API olay verisi vermedi; golcü/kart bilgisi YOK, uydurma")
        fun zaman(e: Olay) = e.dakika?.let { d -> if (e.ek != null && e.ek > 0) "$d+${e.ek}'" else "$d'" } ?: "?'"
        fun kim(e: Olay) = e.oyuncu.ifBlank { "oyuncu adı yok" } + " (${e.takim})"
        val goller = ol.filter { it.tur == "Goal" && it.detay != "Missed Penalty" }.map {
            "${zaman(it)} ${kim(it)}" + when (it.detay) { "Own Goal" -> " — kendi kalesine"; "Penalty" -> " — penaltıdan"; else -> "" }
        }
        val kartlar = ol.filter { it.tur == "Card" }.map {
            "${zaman(it)} ${kim(it)} — " + when { it.detay.contains("Red", true) -> "kırmızı kart"; it.detay.contains("Second", true) -> "ikinci sarıdan kırmızı"; else -> "sarı kart" }
        }
        val diger = ol.filter { it.tur == "Var" || it.detay == "Missed Penalty" }.map {
            "${zaman(it)} " + (if (it.detay == "Missed Penalty") "kaçan penaltı: ${kim(it)}" else "VAR: ${it.detay} (${it.takim})")
        }
        return o.put("goller", JSONArray(goller)).put("kartlar", JSONArray(kartlar)).put("diger_olaylar", JSONArray(diger))
    }

    /** Hata türü: anahtar_gecersiz / kota / dakika_siniri / plan_kisiti / sunucu / ag / diger. null = hata yok. */
    fun hataTuru(j: JSONObject?): Pair<String, String>? {
        if (j == null) return "ag" to "API-Football'a ulaşılamadı (internet bağlantısı ya da sunucu)"
        val e = hatalar(j) ?: return null
        val k = e.lowercase(java.util.Locale.ROOT)
        return when {
            k.startsWith("token") || k.contains("http 401") || k.contains("http 403") -> "anahtar_gecersiz" to "API-Football anahtarı geçersiz"
            k.startsWith("requests") || k.contains("http 429") || k.contains("request limit") -> "kota" to "API-Football günlük istek sınırı doldu"
            k.startsWith("ratelimit") -> "dakika_siniri" to "API-Football dakikalık istek sınırı doldu"
            k.startsWith("plan") -> "plan_kisiti" to "ücretsiz plan bu veriye izin vermiyor ($e)"
            k.contains("http 5") -> "sunucu" to "API-Football sunucusu cevap vermiyor"
            else -> "diger" to "API-Football hatası: $e"
        }
    }

    private fun yedek(kod: String, neden: String) = JSONObject().put("yedek_gerekli", true).put("neden_kodu", kod).put("neden", neden)

    // ───── ağ + kısa önbellek (canlı 45 sn; günün listesi 3 dk; takım kimliği 1 gün) ─────
    private class Kayit(val zaman: Long, val j: JSONObject)
    private val onbellek = java.util.concurrent.ConcurrentHashMap<String, Kayit>()
    @Volatile private var kalan: Pair<String, Int>? = null   // (gün, kalan istek) — x-ratelimit-requests-remaining
    private val IST = java.time.ZoneId.of("Europe/Istanbul")

    private fun bugun(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(IST).toLocalDate().toString()

    private fun istek(anahtar: String, yol: String, omurMs: Long, simdi: Long): Pair<JSONObject?, Long> {
        onbellek[yol]?.let { if (simdi - it.zaman < omurMs) return it.j to (simdi - it.zaman) }
        kalan?.let { (gun, n) -> if (gun == bugun(simdi) && n <= 2) return JSONObject().put("errors", JSONObject().put("requests", "request limit (kalan $n)")) to 0L }
        val j = try {
            http.newCall(Request.Builder().url("$TABAN$yol").header("x-apisports-key", anahtar).build()).execute().use { r ->
                r.header("x-ratelimit-requests-remaining")?.toIntOrNull()?.let { kalan = bugun(simdi) to it }
                if (!r.isSuccessful) JSONObject().put("errors", JSONObject().put("http", "HTTP ${r.code}"))
                else JSONObject(r.body?.string().orEmpty())
            }
        } catch (_: Exception) { null }
        if (j != null && hatalar(j) == null) onbellek[yol] = Kayit(simdi, j)
        return j to 0L
    }

    /** Son bilinen günlük kalan istek (TANI logu için); bilinmiyorsa null. */
    fun kalanIstek(): Int? = kalan?.second

    /**
     * Aracın tek girişi (ağ iş parçacığında). kapsam: canli | bugun | siradaki | son. takim boş olabilir (liste).
     * Dönüş ya API verisi (kaynak=API-Football) ya da yedek_gerekli=true + neden (Araclar internet aramasına düşer).
     */
    fun sorgula(anahtar: String, kapsam: String, takim: String, simdi: Long = System.currentTimeMillis()): JSONObject {
        if (anahtar.isBlank()) return yedek("anahtar_yok", "API-Football anahtarı kurulmamış")
        if (kapsam == "puan_durumu") return tablo(anahtar, takim, simdi)
        if (kapsam == "fikstur" || kapsam == "sonuclar") return fikstur(anahtar, kapsam == "sonuclar", takim, simdi)
        val tz = "&timezone=Europe/Istanbul"
        fun sonuc(ozetler: List<JSONObject>, yas: Long, not: String) = JSONObject()
            .put("kaynak", "API-Football (resmî maç verisi)")
            .put("veri_saati", java.time.Instant.ofEpochMilli(simdi - yas).atZone(IST).toLocalTime().toString().take(5))
            .put("veri_yasi_sn", yas / 1000).put("maclar", JSONArray(ozetler)).put("not", not)

        fun ayrinti(m: Mac): Mac {
            if (m.olaylar != null || durumTuru(m.kisa) == "baslamadi") return m
            val (j, _) = istek(anahtar, "/fixtures?id=${m.id}$tz", 45_000L, simdi)
            return if (hataTuru(j) == null) maclar(j!!).firstOrNull() ?: m else m
        }

        if (kapsam == "siradaki" || kapsam == "son") {
            val p = takimParcalari(takim).firstOrNull() ?: return yedek("takim_yok", "hangi takımın maçı sorulduğu belli değil")
            val (tj, _) = istek(anahtar, "/teams?search=" + java.net.URLEncoder.encode(takimAnahtari(p), "UTF-8"), 86_400_000L, simdi)
            hataTuru(tj)?.let { return yedek(it.first, it.second) }
            val tr = tj!!.optJSONArray("response") ?: JSONArray()
            val id = (0 until tr.length()).mapNotNull { tr.optJSONObject(it)?.optJSONObject("team") }
                .firstOrNull { esles(p, it.optString("name")) }?.optLong("id") ?: return yedek("takim_bulunamadi", "API'de '$p' takımı bulunamadı")
            if (kapsam == "son") {
                // Ücretsiz plan "last" parametresine izin vermeyebilir → plan_kisiti → internet araması (Araclar)
                val (sj, sYas) = istek(anahtar, "/fixtures?team=$id&last=5$tz", 600_000L, simdi)
                hataTuru(sj)?.let { return yedek(it.first, it.second) }
                val m = sonMac(maclar(sj!!), takim) ?: return yedek("mac_bulunamadi", "API'de '$takim' için bitmiş maç yok")
                return sonuc(listOf(macOzeti(ayrinti(m), true).put("tarih", m.tarih.take(10))), sYas,
                    "Takımın BİTMİŞ son maçı; tarihini de söyle. Golcü bilgisi yoksa uydurma.")
            }
            val (fj, yas) = istek(anahtar, "/fixtures?team=$id&next=1$tz", 600_000L, simdi)
            hataTuru(fj)?.let { return yedek(it.first, it.second) }
            val m = maclar(fj!!).firstOrNull() ?: return yedek("mac_bulunamadi", "API'de '$p' için sıradaki maç yok")
            return sonuc(listOf(macOzeti(m, false)), yas, "Takımın sıradaki maçı; saat İstanbul saatidir.")
        }

        // Canlı veri (45 sn) her durumda gerekebilir: canlı maçın skoru 3 dakikalık günlük listeden SÖYLENMEZ.
        fun canliListe(): Pair<List<Mac>?, Pair<Long, Pair<String, String>?>> {
            val (j, yas) = istek(anahtar, "/fixtures?live=all$tz", 45_000L, simdi)
            val h = hataTuru(j)
            return (if (h == null) maclar(j!!) else null) to (yas to h)
        }

        if (kapsam != "bugun" && takim.isNotBlank()) {
            val (canli, bilgi) = canliListe()
            bilgi.second?.let { return yedek(it.first, it.second) }
            macBul(canli!!, takim).takeIf { it.isNotEmpty() }?.let { l ->
                return sonuc(l.take(2).map { macOzeti(ayrinti(it), true) }, bilgi.first, "Canlı maç verisi.")
            }
            // Canlıda yok: bugün başlamamış ya da bitmiş olabilir → günün listesine bak
        }
        if (kapsam != "bugun" && takim.isBlank()) {
            val (canli, bilgi) = canliListe()
            bilgi.second?.let { return yedek(it.first, it.second) }
            val secili = canli!!.mapNotNull { m -> oncelik(m)?.let { it to m } }.sortedBy { it.first }.map { it.second }
            if (secili.isEmpty()) return sonuc(emptyList(), bilgi.first,
                "Şu an Türkiye liglerinde ve UEFA/uluslararası kupalarda canlı maç yok" +
                    (if (canli.isNotEmpty()) " (dünyada ${canli.size} canlı maç var; takım adı verilirse bakılır)." else "."))
            return sonuc(secili.take(12).map { macOzeti(it, false) }, bilgi.first,
                "Toplam ${secili.size} canlı maç" + (if (secili.size > 12) "; ilk 12 verildi, 3-5 tanesini söyle, devamını sor." else "."))
        }
        val (gj, gYas) = istek(anahtar, "/fixtures?date=${bugun(simdi)}$tz", 180_000L, simdi)
        hataTuru(gj)?.let { return yedek(it.first, it.second) }
        var gun = maclar(gj!!)
        // Günün listesinde canlı görünen maçlar 45 sn'lik canlı veriyle tazelenir (eski skor canlı diye söylenmez)
        if (gun.any { durumTuru(it.kisa) in setOf("canli", "devre_arasi", "durdu") }) {
            val (canli, _) = canliListe()
            if (canli != null) gun = gun.map { g -> canli.firstOrNull { it.id == g.id } ?: g }
            else gun = gun.filterNot { durumTuru(it.kisa) in setOf("canli", "devre_arasi", "durdu") }
        }
        if (takim.isNotBlank()) {
            val l = macBul(gun, takim)
            if (l.isEmpty()) return yedek("mac_bulunamadi", "API'de bugün '$takim' maçı yok")
            return sonuc(l.take(2).map { macOzeti(ayrinti(it), true) }, gYas, "Bugünkü maç; saatler İstanbul saatidir.")
        }
        val secili = gun.mapNotNull { m -> oncelik(m)?.let { it to m } }
            .sortedWith(compareBy({ it.first }, { it.second.tarih })).map { it.second }
        if (secili.isEmpty()) return sonuc(emptyList(), gYas, "Bugün Türkiye liglerinde ve UEFA/uluslararası kupalarda API'de maç görünmüyor.")
        return sonuc(secili.take(12).map { macOzeti(it, false) }, gYas,
            "Toplam ${secili.size} maç" + (if (secili.size > 12) "; ilk 12 verildi, 3-5 tanesini söyle, devamını sor." else "."))
    }

    /** Güncel Süper Lig sezonu (günde bir istek) ya da yedek nedeni. */
    private fun sezon(anahtar: String, simdi: Long): Pair<Int?, JSONObject?> {
        val (j, _) = istek(anahtar, "/leagues?id=$SUPER_LIG&current=true", 86_400_000L, simdi)
        hataTuru(j)?.let { return null to yedek(it.first, it.second) }
        return (guncelSezon(j!!) ?: return null to yedek("sezon_yok", "API'de Süper Lig'in güncel sezonu görünmüyor")) to null
    }

    private fun sezonAdi(s: Int) = "$s/${s + 1}"

    /** Süper Lig puan durumu (10 dk önbellek). [takim] verilirse o takımın satırı ayrıca döner. */
    private fun tablo(anahtar: String, takim: String, simdi: Long): JSONObject {
        val (s, h) = sezon(anahtar, simdi); if (s == null) return h!!
        val (j, yas) = istek(anahtar, "/standings?league=$SUPER_LIG&season=$s", 600_000L, simdi)
        hataTuru(j)?.let { return yedek(it.first, it.second) }
        val l = puanTablosu(j!!)
        if (l.isEmpty()) return yedek("tablo_bos", "API'de ${sezonAdi(s)} Süper Lig puan durumu boş geldi")
        val sonuc = JSONObject().put("kaynak", "API-Football (resmî lig verisi)").put("lig", "Trendyol Süper Lig").put("sezon", sezonAdi(s))
            .put("veri_saati", java.time.Instant.ofEpochMilli(simdi - yas).atZone(IST).toLocalTime().toString().take(5))
            .put("en_cok_oynanan_mac", l.maxOf { it.o })
            .put("tablo", JSONArray(l.map { siraJson(it) }))
            .put("not", "o=oynanan, g/b/m=galibiyet/beraberlik/mağlubiyet, av=averaj, p=puan. Tablonun tamamını OKUMA: ilk 3-5 sırayı " +
                "(ve sorulan takımı) söyle, devamını isterse oku. Sayıları yalnız bu tablodan söyle.")
        val p = takimParcalari(takim).firstOrNull()
        if (p != null) {
            val t = l.firstOrNull { esles(p, it.takim) }
            if (t != null) sonuc.put("sorulan_takim", siraJson(t)) else sonuc.put("sorulan_takim_notu", "'$p' tabloda bulunamadı; adını kullanıcıya sor")
        }
        return sonuc
    }

    /** Süper Lig fikstürü: önümüzdeki 7 gün ya da ([gecmis]) son 7 günün sonuçları (3 dk önbellek). */
    private fun fikstur(anahtar: String, gecmis: Boolean, takim: String, simdi: Long): JSONObject {
        val (s, h) = sezon(anahtar, simdi); if (s == null) return h!!
        val gun = java.time.Instant.ofEpochMilli(simdi).atZone(IST).toLocalDate()
        val (bas, son) = if (gecmis) gun.minusDays(7) to gun else gun to gun.plusDays(7)
        val (j, yas) = istek(anahtar, "/fixtures?league=$SUPER_LIG&season=$s&from=$bas&to=$son&timezone=Europe/Istanbul", 180_000L, simdi)
        hataTuru(j)?.let { return yedek(it.first, it.second) }
        var l = maclar(j!!).sortedBy { it.tarih }
        l = if (gecmis) l.filter { durumTuru(it.kisa) == "bitti" } else l.filter { durumTuru(it.kisa) != "bitti" }
        takimParcalari(takim).firstOrNull()?.let { p -> l = l.filter { esles(p, it.ev) || esles(p, it.dep) } }
        val sonuc = JSONObject().put("kaynak", "API-Football (resmî maç verisi)").put("lig", "Trendyol Süper Lig").put("sezon", sezonAdi(s))
            .put("veri_saati", java.time.Instant.ofEpochMilli(simdi - yas).atZone(IST).toLocalTime().toString().take(5))
            .put("aralik", "$bas – $son")
            .put("maclar", JSONArray(l.take(14).map { macOzeti(it, false).put("tarih", it.tarih.take(16).replace('T', ' ')) }))
        sonuc.put("not", when {
            l.isEmpty() && gecmis -> "Son 7 günde biten Süper Lig maçı yok."
            l.isEmpty() -> "Önümüzdeki 7 günde Süper Lig maçı görünmüyor (lig arası olabilir)."
            gecmis -> "Son 7 günün BİTMİŞ maçları (en eski önce). Hepsini okuma; son haftanın birkaç sonucunu söyle, devamını sor."
            else -> "Önümüzdeki 7 günün maçları; saatler İstanbul saatidir. Hepsini okuma; ilk birkaçını söyle, devamını sor."
        })
        return sonuc
    }
}
