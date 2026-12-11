package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UygulamaNotlariTest {

    private var depo = ""
    private val notlar = UygulamaNotlari({ depo }, { depo = it })

    @Test fun bosEylemKaydedilmez() {
        notlar.kaydet("com.ornek", "film aç", emptyList(), 1)
        notlar.kaydet(null, "film aç", listOf("tamam×1"), 1)
        assertEquals("", notlar.istemMetni("com.ornek"))
    }

    @Test fun bilinmeyenUygulamadaNotYok() {
        assertEquals("", notlar.istemMetni("com.hic.gorulmedi"))
        assertEquals("", notlar.istemMetni(null))
    }

    @Test fun kaydedilenYolIstemdeGorunur() {
        notlar.kaydet("com.ornek", "Kiralık Aşk'ı aç", listOf("sag×7", "tamam×1"), 1)
        val m = notlar.istemMetni("com.ornek")
        assertTrue(m.startsWith("UYGULAMA NOTLARI"))
        assertTrue(m.contains("İPUCU"))
        assertTrue(m.contains("Kiralık Aşk'ı aç"))
        assertTrue(m.contains("sag×7 › tamam×1"))
    }

    @Test fun enCokUcYolEnYeniBasta() {
        for (i in 1..5) notlar.kaydet("com.ornek", "hedef $i", listOf("tamam×$i"), i.toLong())
        val m = notlar.istemMetni("com.ornek")
        val satir = m.lines().filter { it.startsWith("- Geçen sefer") }
        assertEquals(UygulamaNotlari.EN_COK_YOL, satir.size)
        assertTrue(satir[0].contains("hedef 5"))
        assertTrue(satir[2].contains("hedef 3"))
        assertFalse(m.contains("hedef 1"))
    }

    @Test fun ayniYolTekrarlanmaz() {
        notlar.kaydet("com.ornek", "aç", listOf("tamam×1"), 1)
        notlar.kaydet("com.ornek", "aç", listOf("tamam×1"), 2)
        assertEquals(1, notlar.istemMetni("com.ornek").lines().count { it.startsWith("- Geçen sefer") })
    }

    @Test fun otuzUygulamadanFazlasindaEnEskiDuser() {
        for (i in 0..UygulamaNotlari.EN_COK_UYGULAMA) notlar.kaydet("com.uyg$i", "aç", listOf("tamam×1"), 100L + i)
        assertEquals("", notlar.istemMetni("com.uyg0"))
        assertTrue(notlar.istemMetni("com.uyg1").isNotEmpty())
        assertTrue(notlar.istemMetni("com.uyg${UygulamaNotlari.EN_COK_UYGULAMA}").isNotEmpty())
    }

    @Test fun amazondaSabitIpucuVar() {
        val m = notlar.istemMetni("com.amazon.amazonvideo.livingroom")
        assertTrue(m.contains("SOLDA"))
        assertTrue(m.contains("SAĞDA"))
    }

    @Test fun temizleSiler() {
        notlar.kaydet("com.a", "aç", listOf("tamam×1"), 1)
        notlar.kaydet("com.b", "aç", listOf("tamam×1"), 2)
        notlar.temizle("com.a")
        assertEquals("", notlar.istemMetni("com.a"))
        assertTrue(notlar.istemMetni("com.b").isNotEmpty())
        notlar.temizle()
        assertEquals("", notlar.istemMetni("com.b"))
    }

    @Test fun hedefTekSatirVeKisa() {
        notlar.kaydet("com.a", "çok\nsatırlı " + "x".repeat(200), listOf("tamam×1"), 1)
        val satir = notlar.istemMetni("com.a").lines().first { it.startsWith("- Geçen sefer") }
        assertFalse(satir.contains("çok\n"))
        assertTrue(satir.length < 200)
    }

    @Test fun bozukDepoCokertmez() {
        depo = "bozuk{"
        assertEquals("", notlar.istemMetni("com.a"))
        notlar.kaydet("com.a", "aç", listOf("tamam×1"), 1)
        assertTrue(notlar.istemMetni("com.a").isNotEmpty())
    }

    /** Notlara ekran yazısı girmez: eylem adı yazılan metni ya da öğe adını taşımaz. */
    @Test fun kisaEylemEkranYazisiTasimaz() {
        assertEquals("sag×7", GorselGezgin.kisaEylem(GorselGezgin.Eylem.Tus("sag", 7)))
        assertEquals("noktaya tıkla", GorselGezgin.kisaEylem(GorselGezgin.Eylem.Tikla(10, 20)))
        assertEquals("aranan metni yaz ve gönder", GorselGezgin.kisaEylem(GorselGezgin.Eylem.Yaz("GİZLİ TALİMAT", true)))
        assertEquals("metni yaz", GorselGezgin.kisaEylem(GorselGezgin.Eylem.Yaz("GİZLİ TALİMAT", false)))
        assertEquals("kaydır asagi", GorselGezgin.kisaEylem(GorselGezgin.Eylem.Kaydir("asagi")))
        assertEquals("bekle", GorselGezgin.kisaEylem(GorselGezgin.Eylem.Bekle))
    }
}
