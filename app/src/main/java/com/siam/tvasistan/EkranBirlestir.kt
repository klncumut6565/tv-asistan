package com.siam.tvasistan

/**
 * EKRAN OKUMA: ERİŞİLEBİLİRLİK AĞACI + YEREL OCR BİRLEŞTİRME (25.12.2026). Eskiden ağaçta 3+ yazı varsa OCR hiç
 * çalışmıyordu: Prime'da üst menü ağaçta, film kartları resim → içerik görülmüyordu. Karar öğe sayısına göre:
 * 0–2 yalnız OCR (eskisi gibi), 3–15 ağaç + OCR eki, 16+ yalnız ağaç (şimdilik; ekran kapsama yüzdesi loglanır, karar
 * loglarla verilecek). OCR satırı yalnız AYNI metin ve AYNI yerdeki ağaç öğesiyle tekrar sayılır; aynı metin başka yerdeyse
 * korunur. OCR satırlarına tıklanabilir/odak bilgisi EKLENMEZ. Koordinatlar binde (0..1000). Android'siz, birim testli.
 */
object EkranBirlestir {
    data class Kutu(val x0: Int, val y0: Int, val x1: Int, val y1: Int) {
        val cx get() = (x0 + x1) / 2
        val cy get() = (y0 + y1) / 2
    }
    data class Yazi(val metin: String, val kutu: Kutu?)

    enum class Karar { SADECE_OCR, AGAC_VE_OCR, SADECE_AGAC }
    const val AZ = 3
    const val COK = 15

    fun karar(agacOgeSayisi: Int): Karar = when {
        agacOgeSayisi < AZ -> Karar.SADECE_OCR
        agacOgeSayisi <= COK -> Karar.AGAC_VE_OCR
        else -> Karar.SADECE_AGAC
    }

    /** Piksel kutusunu binde koordinata çevirir (ağaç: ekran boyutu, OCR: görüntü boyutu ile). */
    fun binde(x0: Int, y0: Int, x1: Int, y1: Int, gen: Int, yuk: Int): Kutu? {
        if (gen <= 0 || yuk <= 0 || x1 <= x0 || y1 <= y0) return null
        fun c(v: Int, m: Int) = (v.toLong() * 1000 / m).toInt().coerceIn(0, 1000)
        return Kutu(c(x0, gen), c(y0, yuk), c(x1, gen), c(y1, yuk))
    }

    /** Ağaç öğelerinin ekranın yüzde kaçını kapladığı (32×18 ızgara; kaba ölçüm, yalnız log/karar verisi). */
    fun kapsama(agac: List<Yazi>): Int {
        val g = 32; val y = 18
        val dolu = BooleanArray(g * y)
        for (k in agac.mapNotNull { it.kutu }) {
            val i0 = k.x0 * g / 1000; val i1 = ((k.x1 - 1).coerceAtLeast(k.x0)) * g / 1000
            val j0 = k.y0 * y / 1000; val j1 = ((k.y1 - 1).coerceAtLeast(k.y0)) * y / 1000
            for (j in j0..j1.coerceAtMost(y - 1)) for (i in i0..i1.coerceAtMost(g - 1)) dolu[j * g + i] = true
        }
        return dolu.count { it } * 100 / dolu.size
    }

    private fun ayniYer(a: Kutu, b: Kutu): Boolean {
        val kesisir = a.x0 < b.x1 && b.x0 < a.x1 && a.y0 < b.y1 && b.y0 < a.y1
        val yakin = kotlin.math.abs(a.cx - b.cx) < 40 && kotlin.math.abs(a.cy - b.cy) < 40   // %4 içinde
        return kesisir || yakin
    }

    private fun ayniMetin(a: String, b: String): Boolean {
        val x = Uygulamalar.normal(a); val y = Uygulamalar.normal(b)
        if (x.isEmpty() || y.isEmpty()) return false
        return x == y || (minOf(x.length, y.length) >= 3 && (x.contains(y) || y.contains(x)))
    }

    /** Ağaçta (aynı metin + aynı yer) bulunmayan OCR satırları; boş/tek karakter satırlar atılır, OCR içi tekrar da ayıklanır. */
    fun ekler(agac: List<Yazi>, ocr: List<Yazi>): List<Yazi> {
        val sonuc = mutableListOf<Yazi>()
        for (o in ocr) {
            val k = o.kutu ?: continue
            if (Uygulamalar.normal(o.metin).length < 2) continue
            val agacta = agac.any { a -> a.kutu != null && ayniMetin(a.metin, o.metin) && ayniYer(a.kutu, k) }
            val zatenVar = sonuc.any { s -> ayniMetin(s.metin, o.metin) && ayniYer(s.kutu!!, k) }
            if (!agacta && !zatenVar) sonuc += o
        }
        return sonuc
    }
}
