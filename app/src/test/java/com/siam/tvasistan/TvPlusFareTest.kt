package com.siam.tvasistan

import com.siam.tvasistan.TvPlusFare.Kutu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** TV+ faresi (27.12.2026: afiş kartları dokunmayla açılmıyordu). Ekran 1920x1080. */
class TvPlusFareTest {
    private val sayfa = Kutu(1920, 1080, true, true)
    private val satir = Kutu(1920, 460, true, true)
    private val kart = Kutu(270, 400, true, true)
    private val resim = Kutu(260, 380, false, false)

    @Test fun enKucukTiklanirKartSecilir() {
        val l = listOf(sayfa, satir, kart, resim)
        assertEquals(2, TvPlusFare.tiklanacak(l, 1920, 1080))
        assertEquals(2, TvPlusFare.odaklanacak(l, 1920, 1080))
    }

    @Test fun sayfaVeSatirKabinaBasilmaz() {
        assertEquals(null, TvPlusFare.tiklanacak(listOf(sayfa, satir, resim), 1920, 1080))
        assertEquals(null, TvPlusFare.odaklanacak(listOf(sayfa, satir), 1920, 1080))
        assertEquals(null, TvPlusFare.tiklanacak(emptyList(), 1920, 1080))
    }

    @Test fun yalnizOdaklananKart() {
        val l = listOf(sayfa, Kutu(270, 400, false, true), resim)
        assertEquals(null, TvPlusFare.tiklanacak(l, 1920, 1080))
        assertEquals(1, TvPlusFare.odaklanacak(l, 1920, 1080))
    }

    @Test fun dugmeKartSayilmaz() {
        assertTrue(TvPlusFare.kartMi(kart, 1920, 1080))
        assertTrue(TvPlusFare.kartMi(Kutu(400, 225, true, true), 1920, 1080))
        assertFalse(TvPlusFare.kartMi(Kutu(320, 72, true, true), 1920, 1080))
        assertFalse(TvPlusFare.kartMi(Kutu(80, 80, true, true), 1920, 1080))
    }
}
