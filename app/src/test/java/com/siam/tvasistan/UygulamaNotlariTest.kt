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

    // ───── 24.12.2026: doğrulanmış başarısızlık uyarısı, 30 gün, sürüm ─────
    private val gun = 24L * 3600 * 1000

    @Test fun nesnelBasarisizlikUyariOlur() {
        assertTrue(notlar.uyariKaydet("com.a", "dizi aç", listOf("sag×7", "tamam×1"), "ekran_degismedi", 10))
        val m = notlar.istemMetni("com.a")
        assertTrue(m, m.contains("UYARI") && m.contains("İŞE YARAMADI") && m.contains("ekran 3 adım değişmedi") && m.contains("sag×7 › tamam×1"))
    }

    @Test fun ogrenilmemesiGerekenlerKaydedilmez() {
        // doğrulanamadı / iptal / ağ / güvenlik / modelin "olmuyor"u → basarisizlikTuru null ya da bilinmeyen tür
        for (tur in listOf(null, "olmuyor", "iptal", "ag", "guvenlik", "dogrulanamadi"))
            assertFalse(tur.toString(), notlar.uyariKaydet("com.a", "aç", listOf("tamam×1"), tur, 10))
        assertFalse(notlar.uyariKaydet("com.a", "aç", emptyList(), "adim_siniri", 10))   // dizi yoksa ders yok
        assertEquals("", notlar.istemMetni("com.a"))
    }

    @Test fun ayniHataTekrarlanincaSayacArtar() {
        notlar.uyariKaydet("com.a", "aç", listOf("asagi×3"), "adim_siniri", 10)
        notlar.uyariKaydet("com.a", "aç", listOf("asagi×3"), "adim_siniri", 20)
        val satir = notlar.istemMetni("com.a").lines().filter { it.contains("UYARI") }
        assertEquals(1, satir.size); assertTrue(satir[0], satir[0].contains("2 kez"))
    }

    @Test fun enCokIkiUyariEnYeniBasta() {
        for (i in 1..4) notlar.uyariKaydet("com.a", "hedef $i", listOf("tamam×$i"), "hakem_reddetti", i.toLong())
        val satir = notlar.istemMetni("com.a").lines().filter { it.contains("UYARI") }
        assertEquals(UygulamaNotlari.EN_COK_UYARI, satir.size)
        assertTrue(satir[0].contains("hedef 4")); assertFalse(satir.any { it.contains("hedef 1") })
    }

    @Test fun basaridanSonraAyniHedefinUyarisiSilinir() {
        notlar.uyariKaydet("com.a", "aç", listOf("asagi×3"), "ekran_degismedi", 10)
        notlar.uyariKaydet("com.a", "başka", listOf("sol×1"), "ekran_degismedi", 11)
        notlar.kaydet("com.a", "aç", listOf("sag×2", "tamam×1"), 12)
        val m = notlar.istemMetni("com.a")
        assertFalse(m, m.contains("UYARI: geçen sefer 'aç'"))
        assertTrue(m.contains("UYARI: geçen sefer 'başka'"))
        assertTrue(m.contains("işe yarayan yol: sag×2 › tamam×1"))
    }

    @Test fun otuzGundenEskiKullanilmazVeSilinir() {
        notlar.kaydet("com.a", "eski", listOf("tamam×1"), 0)
        notlar.uyariKaydet("com.a", "eski uyarı", listOf("sol×1"), "adim_siniri", 0)
        assertEquals("", notlar.istemMetni("com.a", simdi = 31 * gun))          // okurken kullanılmaz
        assertTrue(notlar.istemMetni("com.a", simdi = 29 * gun).contains("eski"))
        notlar.kaydet("com.a", "yeni", listOf("tamam×2"), 31 * gun)           // yazarken bayatlar silinir
        val m = notlar.istemMetni("com.a")
        assertFalse(m, m.contains("'eski'") || m.contains("eski uyarı")); assertTrue(m.contains("yeni"))
    }

    @Test fun surumDegisinceEskiNotlarKullanilmaz() {
        notlar.kaydet("com.a", "aç", listOf("tamam×1"), 10, surum = "100")
        notlar.uyariKaydet("com.a", "kapat", listOf("geri×1"), "adim_siniri", 11, surum = "100")
        assertTrue(notlar.istemMetni("com.a", surum = "100").contains("aç"))
        assertEquals("", notlar.istemMetni("com.a", surum = "101"))              // güncellendi: menü değişmiş olabilir
        notlar.kaydet("com.a", "yeni yol", listOf("sag×1"), 12, surum = "101")   // yeni sürümde eski kayıt atılır
        val m = notlar.istemMetni("com.a", surum = "101")
        assertTrue(m.contains("yeni yol")); assertFalse(m.contains("'aç'") || m.contains("kapat"))
    }

    @Test fun ekranYazisiSaklanmazYalnizEylemVeHedef() {
        notlar.uyariKaydet("com.a", "aç", listOf("tamam×1"), "hakem_reddetti", 10)
        assertFalse(depo.contains("gozlem")); assertTrue(depo.contains("\"tur\":\"hakem_reddetti\""))
    }

    @Test fun korumaliVideoOynarkenYanlisUyariYazilmaz() {
        assertFalse(UygulamaNotlari.notYazilirMi(basarili = false, korumaliOynuyor = true))
        assertTrue(UygulamaNotlari.notYazilirMi(basarili = true, korumaliOynuyor = true))
        assertTrue(UygulamaNotlari.notYazilirMi(basarili = false, korumaliOynuyor = false))
    }
}
