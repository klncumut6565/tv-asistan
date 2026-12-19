package com.siam.tvasistan

import com.siam.tvasistan.PrimeKart.Kart
import com.siam.tvasistan.PrimeKart.Kutu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Veriler: kullanıcının "Blade Runner" arama sayfası fotoğrafı (19.12.2026). */
class PrimeKartTest {
    private val dizi2099 = Kart("Blade Runner 2099", "", "dizi", "prime", "devam", 0.42, 0.29)
    private val ucretli = Kart("Blade Runner: The Final Cut", "", "film", "ucretli", "tam", 0.63, 0.29)
    private val film2049 = Kart("Blade Runner 2049", "2017", "film", "prime", "devam", 0.84, 0.29)
    private val dogru = Kart("Blade Runner: The Final Cut", "1982", "film", "prime", "tam", 0.42, 0.52)
    private val matrix = Kart("The Matrix", "", "film", "prime", "baska", 0.63, 0.52)
    private val sayfa = listOf(dizi2099, ucretli, film2049, dogru, matrix)

    @Test fun ayniAfistenPrimeLogoluOlanSecilir() = assertEquals(dogru, PrimeKart.sec(sayfa, "Blade Runner", 0.13).kart)

    @Test fun yalnizUcretliVarsaSecilmezVeBildirilir() {
        val s = PrimeKart.sec(sayfa - dogru, "Blade Runner", 0.13)
        assertNull(s.kart); assertTrue(s.yalnizUcretli)
    }

    @Test fun modelSayiliYapimaTamDeseDeSecilmez() =
        assertNull(PrimeKart.sec(listOf(film2049.copy(uyum = "tam"), dizi2099.copy(uyum = "tam")), "Blade Runner", 0.13).kart)

    @Test fun sayiIstenirseSecilir() =
        assertEquals("Blade Runner 2049", PrimeKart.sec(listOf(film2049.copy(uyum = "tam")), "Blade Runner 2049", 0.13).kart?.ad)

    @Test fun ustMetinVeKlavyeBolgesiReddedilir() {
        assertNull(PrimeKart.sec(listOf(dogru.copy(y = 0.09)), "Blade Runner", 0.13).kart)
        assertNull(PrimeKart.sec(listOf(dogru.copy(x = 0.2)), "Blade Runner", 0.13).kart)
    }

    @Test fun ayniAdliDiziFilmYoksaSecilir() {
        val d = Kart("Fallout", "", "dizi", "prime", "tam", 0.5, 0.5)
        assertEquals(d, PrimeKart.sec(listOf(d), "Fallout", 0.13).kart)
    }

    @Test fun onerilerdenIkiAsagi() {
        val oneri = Kutu(0.31, 0.07, 0.42, 0.12)
        assertEquals("asagi", PrimeKart.yon(oneri, dogru.x, dogru.y))
        assertEquals("asagi", PrimeKart.yon(Kutu(0.32, 0.19, 0.52, 0.39), dogru.x, dogru.y))
        assertNull(PrimeKart.yon(Kutu(0.32, 0.42, 0.52, 0.62), dogru.x, dogru.y))
    }

    /** 19.12.2026 04:27 kaydı: klavyede a→e ölçülemedi, 6. SAĞ'da odak önerideki "Blade Runner" (600,60,816,132 / 1920×1080). */
    @Test fun kayittakiYol_altiSagIkiAsagi() {
        for (n in 0 until 6) assertEquals("sag", PrimeKart.tus(null, n, dogru.x, dogru.y))
        val oneri = Kutu(600 / 1920.0, 60 / 1080.0, 816 / 1920.0, 132 / 1080.0)
        assertEquals("asagi", PrimeKart.tus(oneri, 6, dogru.x, dogru.y))
        assertEquals("asagi", PrimeKart.tus(Kutu(0.32, 0.19, 0.52, 0.39), 6, dogru.x, dogru.y))
        assertNull(PrimeKart.tus(Kutu(0.32, 0.42, 0.52, 0.62), 6, dogru.x, dogru.y))
    }

    @Test fun aramaSayfasiTaninir() {
        fun y(m: String, x: Double, t: Double) = PrimeKart.Yazi(m, x, t)
        assertTrue(PrimeKart.aramaSayfasiMi(listOf(y("En iyi sonuçlar", 0.32, 0.16)), "Blade Runner"))
        val dolu = List(10) { y("rozet $it", 0.5, 0.3) }
        assertTrue(PrimeKart.aramaSayfasiMi(dolu + y("Blade Runner", 0.12, 0.08), "blade runner"))
        // açılış / profil ekranı (3 satır) ve başka dolu sayfa
        assertTrue(!PrimeKart.aramaSayfasiMi(listOf(y("Kim izliyor?", 0.4, 0.2), y("İbrahim", 0.3, 0.6), y("Çocuklar", 0.5, 0.6)), "Blade Runner"))
        assertTrue(!PrimeKart.aramaSayfasiMi(listOf(y("Blade Runner", 0.12, 0.08)), "Blade Runner"))
        assertTrue(!PrimeKart.aramaSayfasiMi(dolu, "Blade Runner"))
    }

    @Test fun klavyedenSagaYanKartaYana() {
        assertEquals("sag", PrimeKart.yon(Kutu(0.1, 0.5, 0.13, 0.55), dogru.x, dogru.y))
        assertEquals("sol", PrimeKart.yon(Kutu(0.53, 0.42, 0.73, 0.62), dogru.x, dogru.y))
        assertEquals("yukari", PrimeKart.yon(Kutu(0.32, 0.70, 0.52, 0.90), dogru.x, dogru.y))
    }

    @Test fun ustSinirBasliktan() {
        assertEquals(0.16, PrimeKart.ustSinir(listOf("Blade Runner 2099" to 0.08, "En iyi sonuçlar" to 0.16), true), 0.001)
        assertEquals(PrimeKart.UST_SINIR, PrimeKart.ustSinir(emptyList(), true), 0.001)
        assertEquals(0.0, PrimeKart.ustSinir(emptyList(), false), 0.001)
    }

    @Test fun genelGorevdenFilmAdi() {
        assertEquals("Blade Runner", PrimeKart.filmAdi("Blade Runner filmini bul ve oynat"))
        assertEquals("Blade Runner", PrimeKart.filmAdi("Blade Runner'ı oynat"))
        assertEquals("Blade Runner", PrimeKart.filmAdi("'Blade Runner' filmini aç ve oynat"))
        assertEquals("Blade Runner", PrimeKart.filmAdi("Prime Video'da Blade Runner filmini izle"))
        assertEquals("Blade Runner 2049", PrimeKart.filmAdi("Blade Runner 2049 filmini başlat"))
    }

    @Test fun filmOlmayanGorevlereKarismaz() {
        for (h in listOf("İbrahim profilini seç", "İbrahim profilini seç ve Blade Runner oynat", "Ayarlar'a gir", "İlk filmi oynat",
            "Seçili filmi oynat", "ekrandaki filmi oynat", "İzleme listesini aç")) assertNull(h, PrimeKart.filmAdi(h))
    }
}
