package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Google sonuç ekranında mavi başlığı bulma (02.01.2027). Yerleşim örnektir, TV fotoğrafı değildir. */
class MaviBaslikTest {
    private fun s(m: String, y: Int, mavi: Boolean = false, boy: Int = 24, x: Int = 100, gen: Int = 600) = MaviBaslik.Satir(m, x, y, x + gen, y + boy, mavi)
    private val sekme = s("Tümü  Görseller  Haberler  Videolar", 120)

    @Test fun renkler() {
        for ((r, g, b) in listOf(Triple(0x1A, 0x0D, 0xAB), Triple(0x8A, 0xB4, 0xF8), Triple(0x99, 0xC3, 0xFF), Triple(0x68, 0x1D, 0xA8), Triple(0xC5, 0x8A, 0xF9)))
            assertTrue("$r,$g,$b", MaviBaslik.baglantiRengi(r, g, b))
        for ((r, g, b) in listOf(Triple(0, 0, 0), Triple(255, 255, 255), Triple(0xBD, 0xC1, 0xC6), Triple(0x4D, 0x51, 0x56), Triple(0x20, 0x21, 0x24), Triple(0x18, 0x80, 0x38), Triple(0xD9, 0x30, 0x25)))
            assertFalse("$r,$g,$b", MaviBaslik.baglantiRengi(r, g, b))
    }

    /** Harf gövdesi her 6 pikselin 2'si; zemin ve yazı rengi verilir. */
    private fun resim(zemin: Int, yazi: Int) = { x: Int, y: Int -> if (y in 4..19 && x % 6 < 2) yazi else zemin }

    @Test fun yaziRengiZemindenAyrilir() {
        assertTrue(MaviBaslik.yaziMaviMi(0, 0, 200, 24, resim(0xFFFFFF, 0x1A0DAB)))
        assertTrue(MaviBaslik.yaziMaviMi(0, 0, 200, 24, resim(0x202124, 0x8AB4F8)))
        assertFalse(MaviBaslik.yaziMaviMi(0, 0, 200, 24, resim(0xFFFFFF, 0x4D5156)))
        assertFalse("mavi düğmedeki beyaz yazı", MaviBaslik.yaziMaviMi(0, 0, 200, 24, resim(0x1A73E8, 0xFFFFFF)))
    }

    @Test fun reklamVeAltBaglantiSayilmaz() {
        val l = listOf(sekme,
            s("Sponsorlu", 180), s("https://reklam.com", 210), s("Reklam Başlığı", 240, true, 34),
            s("https://tr.wikipedia.org › wiki › Kurtlar", 340), s("Kurtlar Vadisi - Vikipedi", 370, true, 34), s("Türk televizyon dizisi...", 412),
            s("Oyuncular", 450, true, 26), s("Bölümler", 485, true, 26),
            s("www.imdb.com", 560), s("Kurtlar Vadisi (2003) - IMDb", 590, true, 34))
        val b = MaviBaslik.basliklar(l, 1080)
        assertEquals(listOf("Kurtlar Vadisi - Vikipedi", "Kurtlar Vadisi (2003) - IMDb"), b.map { it.metin })
        assertEquals(listOf("tr.wikipedia.org", "imdb.com"), b.map { it.site })
        assertTrue(b[0].y in 370..404 && b[0].x in 100..700)   // dokunma noktası başlığın İÇİNDE
    }

    @Test fun sponsorluGrupGizleyeKadarAtlanir() {
        val reklam = listOf(sekme, s("Sponsorlu sonuçlar", 180), s("a.com", 210), s("Birinci Reklam", 240, true, 34), s("b.com", 300), s("İkinci Reklam", 330, true, 34))
        assertTrue(MaviBaslik.basliklar(reklam, 1080).isEmpty())   // grubun sonu görünmüyor: tahmin yok
        val l = reklam + listOf(s("Sponsorlu sonuçları gizle", 390), s("c.com", 440), s("Gerçek Sonuç", 470, true, 34))
        assertEquals(listOf("Gerçek Sonuç"), MaviBaslik.basliklar(l, 1080).map { it.metin })
    }

    @Test fun yalnizSonucEkranininBasinda() {
        val site = listOf(s("ornek.com", 200), s("Mavi bağlantı", 230, true, 34))
        assertTrue(MaviBaslik.basliklar(site, 1080).isEmpty())                                  // sıradan site
        assertTrue(MaviBaslik.basliklar(site + s("Tümü Görseller", 900), 1080).isEmpty())       // sekmeler altta: sonuç başı değil
        assertEquals(1, MaviBaslik.basliklar(site + sekme, 1080).size)
    }
}
