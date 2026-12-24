package com.siam.tvasistan

/**
 * TV'NİN KANAL LİSTESİNİ YEREL OCR İLE OKUMA (24.12.2026). Bu TV kanal veritabanını uygulamalara vermiyor ve listeyi
 * erişilebilirlik ağacına koymuyor; liste ekranda RESİM. OCR satırlarından "numara + ad" çıkarılır. Yön tuşuyla listede
 * GEZİNİLMEZ (canlı yayında yön tuşu kanal değiştirir); bulunan kanal RAKAM tuşlarıyla açılır. Koordinatlar ekran oranı.
 * Android'siz, birim testli.
 */
object KanalOcr {
    data class Yazi(val metin: String, val x0: Double, val y0: Double, val x1: Double, val y1: Double)
    data class Satir(val numara: String, val ad: String)

    private val SATIR = Regex("^\\s*0*(\\d{1,4})\\s*[.):\\-]?\\s+(.{2,40}?)\\s*$")
    private val KALITE = Regex("\\b(hd|fhd|uhd|sd|4k)\\b")

    /** Aynı yatay hizadaki OCR parçaları tek satırda birleşir (numara ve ad ayrı okunmuş olabilir), sonra ayrıştırılır. */
    fun satirlar(l: List<Yazi>): List<Satir> {
        val gruplar = mutableListOf<MutableList<Yazi>>()
        for (y in l.filter { it.metin.isNotBlank() }.sortedBy { (it.y0 + it.y1) / 2 }) {
            val cy = (y.y0 + y.y1) / 2; val h = (y.y1 - y.y0).coerceAtLeast(0.005)
            val g = gruplar.lastOrNull()?.takeIf { gr -> gr.any { kotlin.math.abs((it.y0 + it.y1) / 2 - cy) < h * 0.6 } }
            if (g != null) g += y else gruplar += mutableListOf(y)
        }
        return gruplar.mapNotNull { g ->
            val metin = g.sortedBy { it.x0 }.joinToString(" ") { it.metin.trim() }
            SATIR.find(metin)?.let { m ->
                val ad = m.groupValues[2].trim()
                if (ad.none { it.isLetter() }) null else Satir(m.groupValues[1].ifEmpty { "0" }, ad)
            }
        }
    }

    private fun anahtar(ad: String) = KanalHafizasi.anahtar(Uygulamalar.normal(ad).replace(KALITE, " ").trim())

    /** Aranan kanalın numarası: ad anahtarı TAM eşleşmeli ve tek bir numara çıkmalı; yoksa null (tahmin yok). */
    fun bul(l: List<Satir>, kanal: String): String? {
        val a = anahtar(kanal)
        if (a.length < 2) return null
        val numaralar = l.filter { anahtar(it.ad) == a }.map { it.numara }.distinct()
        return numaralar.singleOrNull()
    }
}
