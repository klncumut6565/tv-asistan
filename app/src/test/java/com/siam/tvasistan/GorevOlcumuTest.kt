package com.siam.tvasistan

import com.siam.tvasistan.SozDenetcisi.AracKaydi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GorevOlcumuTest {
    @Test fun turSiniflandirma() {
        assertEquals("gezinme", GorevOlcumu.tur(listOf(AracKaydi("internette_arastir", true), AracKaydi("youtube_oynat", true)), false))
        assertEquals("bilgi", GorevOlcumu.tur(listOf(AracKaydi("internette_arastir", true)), false))
        assertEquals("hizli", GorevOlcumu.tur(listOf(AracKaydi("ses_ayarla", true)), true))
        assertEquals("arac", GorevOlcumu.tur(listOf(AracKaydi("uygulama_ac", true)), false))
        assertEquals("sohbet", GorevOlcumu.tur(emptyList(), false))
    }

    @Test fun sonucKurallari() {
        assertEquals("yanit", GorevOlcumu.sonuc(emptyList(), null))
        assertEquals("tamam", GorevOlcumu.sonuc(listOf(AracKaydi("uygulama_ac", false, "x"), AracKaydi("uygulama_ac", true)), null))
        assertEquals("hata", GorevOlcumu.sonuc(listOf(AracKaydi("ekrana_bak", true), AracKaydi("uygulama_ac", false, "x")), null))
        assertEquals("tamam", GorevOlcumu.sonuc(listOf(AracKaydi("internette_arastir", true)), null))
        assertEquals("denetim_ihlali", GorevOlcumu.sonuc(listOf(AracKaydi("uygulama_ac", true)), SozDenetcisi.Ihlal("actim", "x")))
    }

    @Test fun satirBicimi() {
        val s = GorevOlcumu.satir("ses", 5300, 1200, 2,
            listOf(AracKaydi("internette_arastir", true), AracKaydi("kanal_ac", false, "TEKRAR ENGELLENDİ: …")), false, null)
        assertTrue(s, s.startsWith("TANI gorev kaynak=ses tur=bilgi sure_ms=5300 ilk_cevap_ms=1200 model_turu=2 arac=2 hata=0 engel=1"))
        assertTrue(s.contains("araclar=internette_arastir:ok,kanal_ac:engel"))
    }

    @Test fun retDenetimiAyriGorunur() {
        val s = GorevOlcumu.satir("yazi", 10, null, 0, emptyList(), false, SozDenetcisi.Ihlal("erisemiyorum", "x", ret = true))
        assertTrue(s, s.endsWith("araclar=- sonuc=denetim_ihlali denetim=ret"))
    }
}
