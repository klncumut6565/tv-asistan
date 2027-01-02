package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ModelSirasiTest {

    private var saat = 1_000_000L
    private val s = ModelSirasi { saat }
    private val liste = listOf("a", "b", "c")

    @Test fun sorunYokkenSiraDegismez() = assertEquals(liste, s.sirala(liste))

    @Test fun takilanModelSonaGiderSuresiDolunceDoner() {
        assertTrue(s.hata("a", SocketTimeoutException("timeout")))
        assertEquals(listOf("b", "c", "a"), s.sirala(liste))
        saat += ModelSirasi.TAKILMA_BEKLEME_MS
        assertEquals(liste, s.sirala(liste))
    }

    @Test fun kotasiDolanTakilandanDaSonra() {
        s.kota("a"); s.hata("b", IOException("HTTP 503 high demand"))
        assertEquals(listOf("c", "b", "a"), s.sirala(liste))
        saat += ModelSirasi.TAKILMA_BEKLEME_MS
        assertEquals(listOf("b", "c", "a"), s.sirala(liste))
        saat += ModelSirasi.KOTA_BEKLEME_MS
        assertEquals(liste, s.sirala(liste))
    }

    @Test fun hepsiTakilirsaHicbiriListedenCikmaz() {
        liste.forEach { s.hata(it, InterruptedIOException("timeout")) }
        assertEquals(liste, s.sirala(liste))
    }

    @Test fun yalnizTakilmaHatalariSayilir() {
        assertFalse(s.hata("a", UnknownHostException("dns")))
        assertFalse(s.hata("a", IOException("HTTP 400 bad request")))
        assertFalse(s.hata("a", IOException("Gemini anahtarı geçersiz.")))
        assertEquals(liste, s.sirala(liste))
    }

    @Test fun basariliCevapTakilmayiSiler() {
        s.hata("a", SocketTimeoutException()); s.basarili("a")
        assertEquals(liste, s.sirala(liste))
    }

    @Test fun kisaBeklemeYalnizSaglikliYedekVarken() {
        assertTrue(s.yedekVar(liste, "a"))
        assertFalse(s.yedekVar(liste, "c"))
        s.kota("b"); s.hata("c", SocketTimeoutException())
        assertFalse(s.yedekVar(s.sirala(liste), "a"))
    }

    /** 01.01.2027: kapanan model listelerde kalmasın (aynı yedeğe iki kez gidiliyordu). */
    @Test fun kapananModelListelerdeYok() {
        for (l in listOf(MetinKomut.MODELLER, GorselGezgin.MODELLER)) {
            org.junit.Assert.assertFalse("gemini-2.5-flash" in l)
            org.junit.Assert.assertTrue("gemini-3.5-flash-lite" in l)
        }
    }
}
