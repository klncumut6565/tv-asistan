package com.siam.tvasistan

/**
 * Google SONUÇ EKRANINDAKİ tıklanabilir başlıkları renginden bulur (02.01.2027, kullanıcı önerisi): sonuç başlıkları
 * mavi, daha önce açılmış olanlar mordur. Tarayıcı sonuç listesini erişilebilirlik ağacına vermediğinde, Gemini'ye
 * sormadan (kota yok) OCR satırlarından doğru noktayı verir.
 *
 * YALNIZ Google sonuç ekranının başında çalışır ([sonucEkraniMi]); başka sayfada mavi yazı reklam da olabilir.
 * Emin olunamayan her durumda boş liste döner, çağıran eski yola (Gemini görsel) geçer. Android'siz, birim testli.
 */
object MaviBaslik {
    /** OCR satırı; [mavi]: yazının rengi bağlantı rengi mi. */
    data class Satir(val metin: String, val x0: Int, val y0: Int, val x1: Int, val y1: Int, val mavi: Boolean) {
        val boy get() = y1 - y0
    }
    class Baslik(val metin: String, val site: String?, val x: Int, val y: Int)

    /** Bağlantı rengi mi: açık temada 1A0DAB / mor 681DA8, koyu temada 8AB4F8, 99C3FF / mor C58AF9. Gri ve siyah yazı değil. */
    fun baglantiRengi(r: Int, g: Int, b: Int): Boolean {
        val enCok = maxOf(r, g, b); val enAz = minOf(r, g, b)
        if (b != enCok || enCok < 90) return false
        if ((enCok - enAz) < enCok * 0.28) return false      // gri tonları
        val ton = 240.0 + 60.0 * (r - g) / (enCok - enAz)    // mavi en büyükken renk tonu (derece)
        return ton in 205.0..290.0
    }

    /**
     * Yazı kutusundaki yazı bağlantı renginde mi? [piksel] 0xRRGGBB verir. Zemin = kutunun kenarındaki en sık renk;
     * yazı = zeminden belirgin ayrılan pikseller. Beyaz yazılı mavi düğme sayılmaz (yazısı beyaz).
     */
    fun yaziMaviMi(x0: Int, y0: Int, x1: Int, y1: Int, piksel: (Int, Int) -> Int): Boolean {
        if (x1 - x0 < 8 || y1 - y0 < 6) return false
        fun k(p: Int, s: Int) = (p shr s) and 0xFF
        val kenar = HashMap<Int, Int>()
        for (x in x0 until x1 step 2) for (y in intArrayOf(y0, y1 - 1)) kenar.merge(piksel(x, y) and 0xF0F0F0, 1, Int::plus)
        val z = kenar.maxByOrNull { it.value }!!.key
        var yazi = 0; var mavi = 0
        for (y in y0 until y1 step 2) for (x in x0 until x1 step 2) {
            val p = piksel(x, y)
            val fark = kotlin.math.abs(k(p, 16) - k(z, 16)) + kotlin.math.abs(k(p, 8) - k(z, 8)) + kotlin.math.abs(k(p, 0) - k(z, 0))
            if (fark < 180) continue                         // zemin ve yumuşatılmış kenarlar
            yazi++
            if (baglantiRengi(k(p, 16), k(p, 8), k(p, 0))) mavi++
        }
        return yazi >= 12 && mavi >= yazi * 0.6
    }

    private val SEKMELER = listOf("tumu", "gorseller", "haberler", "videolar", "kisa videolar", "haritalar", "alisveris", "yapay zeka modu",
        "all", "images", "news", "videos", "short videos", "maps", "shopping", "ai mode")
    private val ALAN = Regex("\\b([a-z0-9-]+\\.)+[a-z]{2,}\\b", RegexOption.IGNORE_CASE)

    /** Google sonuç sayfasının BAŞI mı: üst yarıda sekmelerden en az ikisi ("Tümü", "Görseller"…). Kaydırılmış sayfada sıra güvenilmez. */
    fun sonucEkraniMi(l: List<Satir>, yuk: Int): Boolean {
        val ust = l.filter { it.y1 < yuk * 0.5 }.joinToString(" | ") { Uygulamalar.normal(it.metin) }
        return SEKMELER.count { Regex("\\b" + it + "\\b").containsMatchIn(ust) } >= 2
    }

    /**
     * Organik sonuç başlıkları (yukarıdan aşağı). Başlık = üstünde site adresi satırı olan ilk mavi satır; sonucun altındaki
     * küçük alt bağlantıların kendi adres satırı olmadığı için sayılmaz. Sponsorlular atlanır.
     */
    fun basliklar(l: List<Satir>, yuk: Int): List<Baslik> {
        if (!sonucEkraniMi(l, yuk)) return emptyList()
        val s = l.sortedBy { it.y0 }
        val sonuc = mutableListOf<Baslik>()
        var reklamGrubu = false                              // "Sponsorlu sonuçlar" başlığından "gizle"ye kadar
        var reklamTek = false                                // tek sonucun "Sponsorlu" etiketi
        val kullanilan = HashSet<Satir>()
        for (c in s) {
            val n = Uygulamalar.normal(c.metin)
            // Etiket mavi değildir; "Reklam Ajansı…" gibi bir BAŞLIK etiket sanılmasın
            if (!c.mavi && Regex("^(sponsorlu|sponsored)\\b|^(reklam|reklamlar|ads?)( gizle)?$").containsMatchIn(n)) {
                when {
                    Regex("gizle|hide").containsMatchIn(n) -> { reklamGrubu = false; reklamTek = false }
                    Regex("sonuc|result|reklamlar").containsMatchIn(n) -> reklamGrubu = true
                    else -> reklamTek = true
                }
                continue
            }
            val alan = if (c.mavi) null else ALAN.find(c.metin)?.value?.lowercase()
            if (alan == null) continue
            // Adresin hemen altındaki, aynı sütunda başlayan mavi satır
            val b = s.firstOrNull { it.mavi && it !in kullanilan && it.metin.length >= 4 && it.boy >= c.boy &&
                it.y0 >= c.y0 + c.boy / 2 && it.y0 - c.y1 <= c.boy * 2.5 && kotlin.math.abs(it.x0 - c.x0) <= c.boy * 5 } ?: continue
            kullanilan += b
            if (!reklamGrubu && !reklamTek) sonuc += Baslik(b.metin.take(120), alan.removePrefix("www."),
                b.x0 + minOf((b.x1 - b.x0) / 2, b.boy * 5), (b.y0 + b.y1) / 2)
            reklamTek = false
        }
        return sonuc
    }
}
