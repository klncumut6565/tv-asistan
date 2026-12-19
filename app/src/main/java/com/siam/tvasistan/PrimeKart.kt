package com.siam.tvasistan

/**
 * PRIME VIDEO ARAMA SAYFASI — hangi film kartı, hangi tuş (Android'siz, birim testli; kullanıcının 19.12.2026 fotoğrafı).
 *
 * Sayfa: solda klavye + menü, üstte yalnız YAZIDAN oluşan arama önerileri (hiçbir içeriği açmaz), altta 3 sütun GÖRSELLİ
 * kart. Aynı filmin iki kartı olabilir: "prime" logolu (abonelikle) ve sarı ÇANTA işaretli (kirala/satın al).
 * Bütün konumlar ekran oranıdır (0..1).
 */
object PrimeKart {
    /** Klavye ve menü bunun solunda; kartlar sağında. */
    const val SOL_SINIR = 0.30
    /** Arama önerileri bunun üstünde (sayfa kaydırılmamışken). */
    const val UST_SINIR = 0.13

    /** tur: film/dizi/fragman/belirsiz · erisim: prime/ucretli/belirsiz · uyum: tam (aynı yapım, sürüm adı olabilir)/devam/baska */
    data class Kart(val ad: String, val yil: String, val tur: String, val erisim: String, val uyum: String,
                    val x: Double, val y: Double, val odakta: Boolean = false)

    data class Kutu(val x0: Double, val y0: Double, val x1: Double, val y1: Double) {
        fun icinde(x: Double, y: Double) = x in x0..x1 && y in y0..y1
        /** Kart ya da düğme boyutunda mı (geniş bölge = sayfa/afiş değişimi, odak değil). */
        val makul get() = x1 - x0 < 0.36 && y1 - y0 < 0.45
    }

    class Secim(val kart: Kart?, val yalnizUcretli: Boolean)

    private val SAYI = Regex("\\d+")

    /** Model "tam" dese de adda istenmeyen bir sayı varsa ("2049") başka yapımdır. Yapım yılı sayılmaz. */
    private fun tamMi(k: Kart, aranan: String): Boolean {
        if (k.uyum != "tam") return false
        val istenen = SAYI.findAll(aranan).map { it.value }.toSet()
        return SAYI.findAll(k.ad).map { it.value }.all { it in istenen || it == k.yil }
    }

    /** Doğru kart: aynı yapım, ücretli değil, fragman değil; önce film sonra aynı adlı dizi; önce "prime" logolu. */
    fun sec(kartlar: List<Kart>, aranan: String, ust: Double): Secim {
        val tam = kartlar.filter { it.x > SOL_SINIR && it.x < 1.0 && it.y > ust && it.y < 1.0 && it.tur != "fragman" && tamMi(it, aranan) }
        val uygun = tam.filter { it.erisim != "ucretli" }
        val sirali = uygun.sortedWith(compareBy({ if (it.tur == "dizi") 1 else 0 }, { if (it.erisim == "prime") 0 else 1 }))
        return Secim(sirali.firstOrNull(), uygun.isEmpty() && tam.isNotEmpty())
    }

    /** Odaktan hedefe TEK tuş; null = odak hedefin üzerinde. */
    fun yon(odak: Kutu, x: Double, y: Double): String? = when {
        (odak.x0 + odak.x1) / 2 < SOL_SINIR -> "sag"       // klavye/menü: önce kartlara çık
        odak.icinde(x, y) -> null
        y > odak.y1 -> "asagi"
        y < odak.y0 -> "yukari"
        x > odak.x1 -> "sag"
        else -> "sol"
    }

    /**
     * Görüntünün üstten kapatılacak oranı. "En iyi sonuçlar" başlığı görünüyorsa onun üstü; görünmüyorsa ilk bakışta
     * [UST_SINIR], sonrasında 0 (sayfa kaymış, öneriler gitmiş olabilir; kart gizlenmesin). [satirlar]: yazı → üst kenar oranı.
     */
    fun ustSinir(satirlar: List<Pair<String, Double>>, ilk: Boolean): Double =
        satirlar.firstOrNull { (m, y) -> y < 0.5 && Regex("en iyi sonuc|top results|best results").containsMatchIn(sade(m)) }?.second
            ?.coerceIn(0.0, 0.5) ?: if (ilk) UST_SINIR else 0.0

    /** Yerel yazı tanıma satırı: sol/üst kenar ekran oranı. */
    data class Yazi(val metin: String, val x: Double, val y: Double)

    /**
     * Prime ARAMA sayfası yüklendi mi? Sonuç başlığı görünüyor ya da (dolu sayfada) sol üstteki arama kutusunda [aranan]
     * yazıyor. Açılış ve profil ekranında birkaç satır yazı vardır → false. (19.12.2026 kaydı: 3 satır → 47 satır)
     */
    fun aramaSayfasiMi(l: List<Yazi>, aranan: String): Boolean =
        l.any { Regex("en iyi sonuc|bu aramanin trend|top results").containsMatchIn(sade(it.metin)) } ||
            (aranan.isNotBlank() && l.size >= 8 && l.any { it.x < SOL_SINIR && it.y < 0.2 && sade(it.metin).trim() == sade(aranan).trim() })

    /**
     * Sıradaki tuş. Odak ölçülemediyse ([odak] null) sayfa açılışında odak KLAVYEDEDİR ve harften harfe geçiş ölçülemeyecek
     * kadar küçüktür: önerilere/kartlara varılana dek SAĞ ([sag] kez basıldı; klavye 6 sütun). Dönüş null = odak hedefte.
     */
    fun tus(odak: Kutu?, sag: Int, x: Double, y: Double): String? = if (odak == null) (if (sag < 7) "sag" else "asagi") else yon(odak, x, y)

    private fun sade(s: String) = s.lowercase(java.util.Locale("tr"))
        .replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')

    private val OYNAT = Regex("\\b(oynat|izle(?!me)|baslat)")
    private val TIRNAKLI = Regex("[\"“”«‘'’]([^\"“”»‘’']{2,80})[\"“”»’'](?=\\s|$|[,.])")
    private val PLATFORM = Regex("^(amazon\\s+)?prime(\\s+video)?(['’]?[a-zçğıöşü]{1,4})?\\s+", RegexOption.IGNORE_CASE)
    private val BITIS = Regex("['’]|\\s+(adlı|isimli|film|dizi|bul|ara|aç|ac|oynat|izle|başlat|baslat|seç|sec)", RegexOption.IGNORE_CASE)
    /** Ad yerine geçen sözler ("ilk", "ekrandaki", "seçili bir"); YALNIZ bunlardan oluşuyorsa film adı değildir. */
    private val GENEL = Regex("(ekran|sonuc|arama|listede|acik)\\w*|ilk|ikinci|ucuncu|secili|odaktaki|bu|su|o|devam|video|herhangi|bir")

    /**
     * Genel görev hedefi aslında "şu filmi Prime'da aç" mı? Öyleyse film adı, değilse null.
     * ("Blade Runner filmini bul ve oynat" → "Blade Runner"; "İbrahim profilini seç" → null)
     */
    fun filmAdi(hedef: String): String? {
        val h = hedef.trim().replace(PLATFORM, "")
        val n = sade(h)
        if (!OYNAT.containsMatchIn(n) || "profil" in n || "fragman" in n) return null
        val ad = (TIRNAKLI.find(h)?.groupValues?.get(1) ?: BITIS.find(h)?.let { h.substring(0, it.range.first) } ?: return null).trim()
        return ad.takeIf { it.length in 2..80 && !sade(it).split(Regex("\\s+")).all { w -> GENEL.matches(w) } }
    }
}
