package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Görsel gezgin: kör çoklu basış sınırı ve odak satırı (yerel ölçüm modele verilir). */
class GezginOdakTest {

    @Test fun tekAdimdaEnCokUcBasis() {
        assertEquals(3, GorselGezgin.tekrarSayisi(JSONObject().put("tekrar", 8)))
        assertEquals(3, GorselGezgin.tekrarSayisi(JSONObject().put("tekrar", 3)))
        assertEquals(2, GorselGezgin.tekrarSayisi(JSONObject().put("tekrar", 2)))
        assertEquals(1, GorselGezgin.tekrarSayisi(JSONObject().put("tekrar", 0)))
        assertEquals(1, GorselGezgin.tekrarSayisi(JSONObject()))
    }

    @Test fun bulunanOdakYesilCerceveVeKonumla() {
        val m = GorselGezgin.odakSatiri(OdakBulucu.Durum.BULUNDU, intArrayOf(1400, 100, 1700, 400), 1920, 1080)
        assertTrue(m.startsWith("ODAK (yerel ölçüm"))
        assertTrue(m.contains("YEŞİL"))
        assertTrue(m.contains("sağda"))
        assertTrue(m.contains("üstte"))
        assertTrue(m.endsWith("\n"))
    }

    @Test fun kutusuzBulunduBosOlur() {
        assertEquals("", GorselGezgin.odakSatiri(OdakBulucu.Durum.BULUNDU, null, 1920, 1080))
        assertEquals("", GorselGezgin.odakSatiri(OdakBulucu.Durum.BELIRSIZ, null, 1920, 1080))
    }

    @Test fun degismeyenTusUyarisi() {
        assertTrue(GorselGezgin.odakSatiri(OdakBulucu.Durum.DEGISMEDI, null, 1920, 1080).contains("DEĞİŞİKLİK YAPMADI"))
        assertTrue(GorselGezgin.odakSatiri(OdakBulucu.Durum.SAYFA_DEGISTI, null, 1920, 1080).contains("DEĞİŞTİ"))
    }

    @Test fun konumTarifi() {
        assertTrue(GorselGezgin.konumTarifi(0, 0, 200, 200, 1920, 1080).contains("üstte solda"))
        assertTrue(GorselGezgin.konumTarifi(860, 440, 1060, 640, 1920, 1080).contains("orta hizada ortada"))
        assertTrue(GorselGezgin.konumTarifi(1700, 900, 1900, 1070, 1920, 1080).contains("altta sağda"))
    }
}
