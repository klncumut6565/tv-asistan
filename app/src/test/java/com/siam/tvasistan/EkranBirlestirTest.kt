package com.siam.tvasistan

import com.siam.tvasistan.EkranBirlestir.Karar
import com.siam.tvasistan.EkranBirlestir.Kutu
import com.siam.tvasistan.EkranBirlestir.Yazi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ağaç + OCR birleştirme: eşikler, aynı metin aynı/başka yer, boş OCR, koordinat dönüşümü, kapsama. */
class EkranBirlestirTest {
    @Test fun esikler() {
        assertEquals(Karar.SADECE_OCR, EkranBirlestir.karar(0))
        assertEquals(Karar.SADECE_OCR, EkranBirlestir.karar(2))
        assertEquals(Karar.AGAC_VE_OCR, EkranBirlestir.karar(3))
        assertEquals(Karar.AGAC_VE_OCR, EkranBirlestir.karar(15))
        assertEquals(Karar.SADECE_AGAC, EkranBirlestir.karar(16))
    }

    // Prime benzeri: üst menü ağaçta, kart başlıkları yalnız görüntüde
    private val agac = listOf(
        Yazi("Ana Sayfa", Kutu(50, 30, 150, 70)), Yazi("Filmler", Kutu(170, 30, 260, 70)), Yazi("Diziler", Kutu(280, 30, 370, 70)),
        Yazi("Blade Runner", Kutu(600, 100, 900, 140)),    // üstteki tanıtım başlığı ağaçta
    )

    @Test fun ayniMetinAyniYerAtilirBaskaYerKorunur() {
        val ocr = listOf(
            Yazi("Ana Sayfa", Kutu(52, 32, 148, 68)),         // ağaçta, aynı yer → atılır
            Yazi("Blade Runner", Kutu(100, 600, 300, 640)),   // aynı ad ama KART üzerinde, başka yer → korunur
            Yazi("Dune", Kutu(350, 600, 450, 640)),           // yalnız görüntüde → eklenir
            Yazi("Dune", Kutu(352, 602, 448, 638)),           // OCR içi tekrar → atılır
            Yazi("x", Kutu(10, 10, 20, 20)),                  // tek harf → atılır
        )
        val e = EkranBirlestir.ekler(agac, ocr)
        assertEquals(listOf("Blade Runner", "Dune"), e.map { it.metin })
        assertEquals(600, e[0].kutu!!.y0)
    }

    @Test fun bosOcrVeKutusuz() {
        assertTrue(EkranBirlestir.ekler(agac, emptyList()).isEmpty())
        assertTrue(EkranBirlestir.ekler(agac, listOf(Yazi("Dune", null))).isEmpty())
        assertEquals(1, EkranBirlestir.ekler(emptyList(), listOf(Yazi("Dune", Kutu(1, 1, 50, 50)))).size)
    }

    @Test fun koordinatDonusumu() {
        assertEquals(Kutu(500, 500, 1000, 1000), EkranBirlestir.binde(960, 540, 1920, 1080, 1920, 1080))
        assertEquals(Kutu(500, 500, 1000, 1000), EkranBirlestir.binde(640, 360, 1280, 720, 1280, 720))  // farklı çözünürlük aynı yer
        assertNull(EkranBirlestir.binde(10, 10, 5, 20, 1920, 1080))
        assertNull(EkranBirlestir.binde(0, 0, 10, 10, 0, 1080))
    }

    @Test fun kapsama() {
        assertEquals(0, EkranBirlestir.kapsama(emptyList()))
        assertEquals(100, EkranBirlestir.kapsama(listOf(Yazi("tam", Kutu(0, 0, 1000, 1000)))))
        assertTrue(EkranBirlestir.kapsama(agac) < 10)      // yalnız menü: ekranın küçük kısmı
    }
}
