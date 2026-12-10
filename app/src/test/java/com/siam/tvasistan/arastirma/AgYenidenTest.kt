package com.siam.tvasistan.arastirma

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class AgYenidenTest {
    @Test fun geciciHatadaBirKezDahaDener() {
        var n = 0; val beklemeler = mutableListOf<Long>()
        val r = AgYeniden.dene(bekle = { beklemeler += it }) { n++; if (n == 1) throw SocketTimeoutException("zaman aşımı") else "tamam" }
        assertEquals("tamam", r); assertEquals(2, n); assertEquals(listOf(500L), beklemeler)
    }

    @Test fun kaliciHataHemenFirlatilir() {
        var n = 0
        try { AgYeniden.dene(bekle = {}) { n++; throw IOException("JustWatch HTTP 404") }; fail() } catch (e: IOException) { }
        assertEquals(1, n)
    }

    @Test fun denemeSinirinaUyar() {
        var n = 0
        try { AgYeniden.dene(deneme = 2, bekle = {}) { n++; throw IOException("JustWatch HTTP 503") }; fail() } catch (e: IOException) { }
        assertEquals(2, n)
    }

    @Test fun siniflandirma() {
        assertTrue(AgYeniden.geciciMi(IOException("bağlantı koptu")))
        assertTrue(AgYeniden.geciciMi(IOException("HTTP 429")))
        assertTrue(AgYeniden.geciciMi(IOException("HTTP 502")))
        assertFalse(AgYeniden.geciciMi(IOException("HTTP 400")))
        assertFalse(AgYeniden.geciciMi(IOException("Güvensiz adres: http://x")))
        assertFalse(AgYeniden.geciciMi(IOException("Özel/yerel ağ adresi engellendi: router")))
        assertFalse(AgYeniden.geciciMi(IllegalStateException("x")))
    }
}
