package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Test

/** Yazılı komut geçmişi 10 dakikadan eski turları Gemini'ye göndermez (22.12.2026: "tekrar dene" → eski YouTube komutu). */
class MetinKomutGecmisTest {
    private val dk = 60_000L

    @Test fun eskiTurlarAtilirYenilerKalir() {
        val simdi = 100 * dk
        // 3 saat, 30 dk, 11 dk, 9 dk, 1 dk önce
        val z = listOf(simdi - 180 * dk, simdi - 30 * dk, simdi - 11 * dk, simdi - 9 * dk, simdi - dk)
        assertEquals(3, MetinKomut.eskiTurSayisi(z, simdi))
    }

    @Test fun hepsiEskiyseHepsiAtilir() {
        assertEquals(2, MetinKomut.eskiTurSayisi(listOf(0L, 5 * dk), 60 * dk))
    }

    @Test fun hepsiTazeyseHicbiriAtilmaz() {
        assertEquals(0, MetinKomut.eskiTurSayisi(listOf(55 * dk, 59 * dk), 60 * dk))
        assertEquals(0, MetinKomut.eskiTurSayisi(emptyList(), 60 * dk))
    }

    @Test fun tamOnDakikaKalir() {
        assertEquals(0, MetinKomut.eskiTurSayisi(listOf(50 * dk), 60 * dk))
    }
}
