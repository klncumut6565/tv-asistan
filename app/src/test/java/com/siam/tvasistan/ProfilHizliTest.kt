package com.siam.tvasistan

import com.siam.tvasistan.ProfilHizli.Yazi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Kim izliyor?" yerel hızlı yolu: yalnız emin olunca çalışır. */
class ProfilHizliTest {
    // Tipik ekran: başlık üstte, profiller ortada yan yana, adlar simgenin altında
    private val ekran = listOf(
        Yazi("Kim izliyor?", 0.40, 0.18, 0.60, 0.24),
        Yazi("Umut", 0.22, 0.62, 0.30, 0.66),
        Yazi("İbrahim", 0.40, 0.62, 0.50, 0.66),
        Yazi("Çocuklar", 0.58, 0.62, 0.68, 0.66),
        Yazi("Profil ekle", 0.74, 0.62, 0.86, 0.66),
    )

    @Test fun baslikTaninir() {
        assertTrue(ProfilHizli.profilEkraniMi(ekran))
        assertTrue(ProfilHizli.profilEkraniMi(listOf(Yazi("Who's watching?", 0.4, 0.2, 0.6, 0.25))))
        assertFalse(ProfilHizli.profilEkraniMi(listOf(Yazi("Ana Sayfa", 0.0, 0.0, 0.1, 0.05), Yazi("İbrahim", 0.4, 0.6, 0.5, 0.65))))
    }

    @Test fun hedefTekVeTamOlmali() {
        assertEquals("İbrahim", ProfilHizli.hedef(ekran, "ibrahim")!!.metin)
        assertNull(ProfilHizli.hedef(ekran, "İbo"))                                   // kısmi eşleşme yetmez
        assertNull(ProfilHizli.hedef(ekran + Yazi("İbrahim", 0.1, 0.9, 0.2, 0.95), "İbrahim"))   // iki tane: emin değil
        assertNull(ProfilHizli.hedef(ekran, ""))
    }

    @Test fun tusHedefeGoturur() {
        val h = ProfilHizli.hedef(ekran, "İbrahim")!!
        val umutOdak = PrimeKart.Kutu(0.20, 0.40, 0.32, 0.60)      // simge kutusu, ad altında
        val ibrahimOdak = PrimeKart.Kutu(0.39, 0.40, 0.51, 0.60)
        val cocukOdak = PrimeKart.Kutu(0.57, 0.40, 0.69, 0.60)
        assertEquals("sag", ProfilHizli.tus(umutOdak, h))
        assertEquals("sol", ProfilHizli.tus(cocukOdak, h))
        assertNull(ProfilHizli.tus(ibrahimOdak, h))
    }

    @Test fun tamamOncesiOdaktaAdKontrolu() {
        assertTrue(ProfilHizli.odaktaAdVar(listOf("İBRAHİM"), "İbrahim"))
        assertFalse(ProfilHizli.odaktaAdVar(listOf("Çocuklar"), "İbrahim"))
        assertFalse(ProfilHizli.odaktaAdVar(listOf("Profil ekle"), "İbrahim"))
        assertFalse(ProfilHizli.odaktaAdVar(emptyList(), "İbrahim"))
    }
}
