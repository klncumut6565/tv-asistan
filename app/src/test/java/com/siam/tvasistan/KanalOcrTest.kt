package com.siam.tvasistan

import com.siam.tvasistan.KanalOcr.Yazi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** TV kanal listesi OCR ayrıştırması: numara + ad; tahmin yok. */
class KanalOcrTest {
    private fun y(m: String, x: Double, yy: Double) = Yazi(m, x, yy, x + 0.15, yy + 0.04)

    @Test fun ayriOkunanNumaraVeAdBirlesir() {
        val l = KanalOcr.satirlar(listOf(y("1", 0.05, 0.20), y("TRT 1 HD", 0.10, 0.205), y("2", 0.05, 0.26), y("A HABER", 0.10, 0.26), y("Kanal Listesi", 0.05, 0.10)))
        assertEquals(listOf("1" to "TRT 1 HD", "2" to "A HABER"), l.map { it.numara to it.ad })
    }

    @Test fun tekParcaSatirVeSifirlar() {
        val l = KanalOcr.satirlar(listOf(y("012. Show TV", 0.05, 0.3), y("7 - ATV", 0.05, 0.4), y("21:45", 0.8, 0.05)))
        assertEquals(listOf("12" to "Show TV", "7" to "ATV"), l.map { it.numara to it.ad })   // saat satırı kanal değil
    }

    @Test fun bulTamEslesmeHdYokSayilir() {
        val l = listOf(KanalOcr.Satir("1", "TRT 1 HD"), KanalOcr.Satir("24", "A HABER HD"), KanalOcr.Satir("25", "A SPOR"))
        assertEquals("24", KanalOcr.bul(l, "A Haber"))
        assertEquals("1", KanalOcr.bul(l, "TRT 1"))
        assertNull(KanalOcr.bul(l, "TRT Haber"))           // kısmi benzerlik yetmez
        assertNull(KanalOcr.bul(l, "Haber"))
    }

    @Test fun ikiFarkliNumaraVarsaTahminEdilmez() {
        val l = listOf(KanalOcr.Satir("5", "ATV"), KanalOcr.Satir("105", "ATV HD"))
        assertNull(KanalOcr.bul(l, "ATV"))
        assertTrue(KanalOcr.satirlar(emptyList()).isEmpty())
    }
}
