package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** TV+ harf ızgarası (26.12.2026 TV fotoğrafındaki düzen). */
class TvPlusKlavyeTest {
    @Test fun konumlar() {
        assertEquals(0 to 0, TvPlusKlavye.konum('a'))
        assertEquals(0 to 3, TvPlusKlavye.konum('ç'))
        assertEquals(1 to 3, TvPlusKlavye.konum('ı'))
        assertEquals(1 to 4, TvPlusKlavye.konum('i'))
        assertEquals(3 to 0, TvPlusKlavye.konum('r'))
        assertEquals(5 to 6, TvPlusKlavye.konum('0'))
        assertEquals(null, TvPlusKlavye.konum('!'))
    }

    @Test fun cirakYolu() {
        val m = TvPlusKlavye.yazilacak("Çırak")
        assertEquals("çırak", m)
        val y = TvPlusKlavye.yol(m)
        // ç: sag×3 tamam | ı: asagi tamam | r: asagi×2 sol×3 tamam | a: yukari×3 tamam | k: asagi sag×6 tamam
        assertEquals(listOf("sag", "sag", "sag", "tamam", "asagi", "tamam", "asagi", "asagi", "sol", "sol", "sol", "tamam",
            "yukari", "yukari", "yukari", "tamam", "asagi", "sag", "sag", "sag", "sag", "sag", "sag", "tamam"), y)
        assertEquals(5, y.count { it == "tamam" })
    }

    @Test fun yalnizIlkKelimeVeIzgaradakiHarfler() {
        assertEquals("kurtlar", TvPlusKlavye.yazilacak("Kurtlar Vadisi Pusu"))
        assertEquals("ısırgan", TvPlusKlavye.yazilacak("ISIRGAN"))      // Türkçe büyük I → ı
        assertEquals("istanbul", TvPlusKlavye.yazilacak("İstanbul"))
        assertEquals("", TvPlusKlavye.yazilacak("  "))
        assertTrue(TvPlusKlavye.yol("aaa").all { it == "tamam" })
    }

    @Test fun kutuDogrulama() {
        assertTrue(TvPlusKlavye.kutuBosMu("Aa")); assertTrue(TvPlusKlavye.kutuBosMu(""))
        assertTrue(TvPlusKlavye.kutuBosMu("Film, dizi, program, oyuncu ara"))   // ipucu yazısı (TV fotoğrafı)
        assertTrue(TvPlusKlavye.kutuBosMu("Q Film, dizi, program, oyuncu ara"))
        assertTrue(TvPlusKlavye.kutuBosMu("Film, dizi, progra"))
        assertFalse(TvPlusKlavye.kutuBosMu("çırak"))
        assertTrue(TvPlusKlavye.dogruYazildiMi("Q cirak", "çırak"))      // OCR ç/ı yerine c/i okuyabilir
        assertFalse(TvPlusKlavye.dogruYazildiMi("çıra", "çırak"))
        assertFalse(TvPlusKlavye.dogruYazildiMi("Aa", "çırak"))
    }

    @Test fun odakYeri() {
        assertTrue(TvPlusKlavye.odakAdaMi(0.19, 0.20))
        assertFalse(TvPlusKlavye.odakAdaMi(0.45, 0.20))   // 'f' gibi sağdaki tuş
        assertFalse(TvPlusKlavye.odakAdaMi(0.19, 0.55))   // alt satırlar
        assertFalse(TvPlusKlavye.odakAdaMi(0.245, 0.20))  // 'b' (fotoğrafta 'a'nın sağı)
        assertFalse(TvPlusKlavye.odakAdaMi(0.19, 0.27))   // 'g' (alt satır)
    }

    @Test fun odagiAyaGetirmeYonleri() {
        assertEquals("hazir", TvPlusKlavye.odakYonu(0.19, 0.20))
        assertEquals("yukari", TvPlusKlavye.odakYonu(0.45, 0.55))   // alt satırdaki bir harf → önce yukarı
        assertEquals("sol", TvPlusKlavye.odakYonu(0.45, 0.20))      // ilk satırda sağda → sola
        assertEquals(null, TvPlusKlavye.odakYonu(0.05, 0.20))       // kenar menü: körlemesine basılmaz
        assertEquals(null, TvPlusKlavye.odakYonu(0.30, 0.08))       // arama kutusu (ızgaranın üstü)
        assertEquals("asagi", TvPlusKlavye.odakYonu(0.30, 0.10, 0.28))  // sarı çerçeveli arama kutusu → aşağı (sol değil)
        assertEquals(null, TvPlusKlavye.odakYonu(0.30, 0.40, 0.28))     // geniş sarı başka yerde: körlemesine basılmaz
    }

    /** Temizleme yalnız sabit çöp tuşu yolu: 6 aşağı, 1 sağ, tamam (başka silme düğmesine gidemez). */
    @Test fun temizlemeYolu() {
        assertEquals(List(6) { "asagi" } + listOf("sag", "tamam"), TvPlusKlavye.TEMIZLE_YOLU)
    }
}
