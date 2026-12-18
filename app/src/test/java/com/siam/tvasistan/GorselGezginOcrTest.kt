package com.siam.tvasistan

import com.siam.tvasistan.GorselGezgin.Companion.adaySatiri
import com.siam.tvasistan.GorselGezgin.Companion.ocrAdaylari
import com.siam.tvasistan.GorselGezgin.Companion.odakAdaydaMi
import com.siam.tvasistan.GorselGezgin.OcrSatir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1A ölçüm: OCR adayları yalnız loglanır; burada sınıflandırmanın doğru olduğu sınanır. 1920×1080 ekran. */
class GorselGezginOcrTest {
    private val yuk = 1080

    @Test fun tamParcaVeFazlasiAyrilir() {
        val l = listOf(
            OcrSatir("blade runner 2049", 200, 150, 600, 180),     // Prime yazılı arama önerisi
            OcrSatir("Blade Runner", 1100, 700, 1400, 740),        // kart başlığı
            OcrSatir("Runner", 900, 700, 1000, 740),
            OcrSatir("Ana Sayfa", 50, 40, 200, 70),
        )
        val a = ocrAdaylari(l, "Blade Runner", yuk)
        assertEquals(listOf("tam", "parca", "fazlasi_var"), a.map { it.tur })
        assertEquals("Blade Runner", a.first().satir.metin)
    }

    @Test fun panelSeridiIsaretlenirVeSonaDuser() {
        val l = listOf(
            OcrSatir("PRIME: 'BLADE RUNNER' ARANIYOR", 700, 1000, 1200, 1030),   // Jülide panel şeridi
            OcrSatir("Blade Runner", 1100, 700, 1400, 740),
        )
        val a = ocrAdaylari(l, "Blade Runner", yuk)
        assertFalse(a.first().panelMi)
        assertTrue(a.last().panelMi)
    }

    @Test fun eslesmeyenVeBosArananAdayVermez() {
        val l = listOf(OcrSatir("Yüzüklerin Efendisi", 100, 100, 400, 140), OcrSatir("Bl", 0, 0, 10, 10))
        assertTrue(ocrAdaylari(l, "Blade Runner", yuk).isEmpty())
        assertTrue(ocrAdaylari(l, " ", yuk).isEmpty())
    }

    @Test fun turkceBuyukKucukHarfEslesir() {
        val a = ocrAdaylari(listOf(OcrSatir("ŞAHSİYET", 100, 300, 400, 340)), "Şahsiyet", yuk)
        assertEquals("tam", a.single().tur); assertFalse(a.single().panelMi)   // ekranın üstünde: panel değil
    }

    @Test fun odakKutusuBasligiKapsiyorMu() {
        val kart = intArrayOf(1080, 450, 1420, 690)                 // afiş kutusu; başlık hemen altında
        assertTrue(odakAdaydaMi(kart, OcrSatir("Blade Runner", 1100, 700, 1400, 740)))
        assertFalse(odakAdaydaMi(kart, OcrSatir("blade runner 2049", 200, 150, 600, 180)))
    }

    @Test fun logSatiriKisaVeKonumlu() {
        val a = ocrAdaylari(listOf(OcrSatir("Blade Runner", 1100, 700, 1400, 740)), "Blade Runner", yuk).single()
        val s = adaySatiri(a, 1920, yuk)
        assertTrue(s, s.startsWith("tam:\"Blade Runner\"@x%65,y%66"))
    }
}
