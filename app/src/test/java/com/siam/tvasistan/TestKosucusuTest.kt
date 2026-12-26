package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sistem testi saf kuralları: model listesi denetimi, görev özeti, rapor sayımı, görev kaydı halkası. */
class TestKosucusuTest {
    private val liste = JSONObject("""{"models":[
        {"name":"models/gemini-3.8-live","supportedGenerationMethods":["bidiGenerateContent"]},
        {"name":"models/gemini-2.5-flash","supportedGenerationMethods":["generateContent"]},
        {"name":"models/gemini-4.0-live-preview","supportedGenerationMethods":["bidiGenerateContent"]}]}""")

    @Test fun zincirCanliIseBasarili() {
        val (d, m) = TestKosucusu.modelDenetimi(liste, listOf("gemini-3.8-live"))
        assertEquals(TestKosucusu.BASARILI, d)
        assertTrue(m, m.contains("gemini-4.0-live-preview"))          // yeni aday bilgi olarak
    }

    @Test fun listedeYoksaUyariBasarisizDegil() {
        val (d, m) = TestKosucusu.modelDenetimi(liste, listOf("gemini-3.8-live", "gemini-2.5-flash-native-audio-preview-12-2025"))
        assertEquals(TestKosucusu.UYARI, d); assertTrue(m.contains("listede görünmüyor"))
        assertEquals(TestKosucusu.UYARI, TestKosucusu.modelDenetimi(liste, listOf("gemini-2.5-flash")).first)  // bidi yok
        assertEquals(TestKosucusu.UYARI, TestKosucusu.modelDenetimi(JSONObject("{}"), listOf("x")).first)
    }

    @Test fun gorevOzeti() {
        assertEquals(TestKosucusu.ATLANDI, TestKosucusu.gorevOzeti(emptyList()).first)
        val iyi = listOf(GorevOlcumu.Kayit("ses", 1000, "tamam"), GorevOlcumu.Kayit("yazi", 3000, "yanit"))
        assertEquals(TestKosucusu.BASARILI, TestKosucusu.gorevOzeti(iyi).first)
        val (d, m) = TestKosucusu.gorevOzeti(iyi + GorevOlcumu.Kayit("ses", 9000, "denetim_ihlali"))
        assertEquals(TestKosucusu.UYARI, d); assertTrue(m, m.contains("iddiası 1") && m.contains("en uzun 9000"))
    }

    @Test fun raporSayimiAtlananBasariliSayilmaz() {
        val o = TestKosucusu.ozet(listOf(
            TestKosucusu.Sonuc("a", "A", TestKosucusu.BASARILI, 1, ""), TestKosucusu.Sonuc("b", "B", TestKosucusu.ATLANDI, 0, ""),
            TestKosucusu.Sonuc("c", "C", TestKosucusu.BASARISIZ, 2, "")))
        assertEquals(1, o.getInt("basarili")); assertEquals(1, o.getInt("atlandi")); assertEquals(1, o.getInt("basarisiz"))
        assertFalse(TestKosucusu.Sonuc("a", "A", "x", 1, "k".repeat(500)).json().getString("m").length > 300)
    }

    /** 26.12.2026 incelemesi: çöken test boş liste dönüp "0 başarılı" gibi görünüyordu. */
    @Test fun bosYaDaKesilenRaporTamamlanmisSayilmaz() {
        assertEquals("kesildi", TestKosucusu.ozet(emptyList()).getString("durum"))
        val k = TestKosucusu.kesilme("ekran_ocr", NoClassDefFoundError("mlkit"))
        assertTrue(k.ayrinti, k.ayrinti.contains("ekran_ocr") && k.ayrinti.contains("NoClassDefFoundError"))
        val o = TestKosucusu.ozet(listOf(TestKosucusu.Sonuc("a", "A", TestKosucusu.BASARILI, 1, ""), k))
        assertEquals("kesildi", o.getString("durum")); assertEquals(2, o.getInt("toplam")); assertEquals(1, o.getInt("basarisiz"))
        assertEquals("tamamlandi", TestKosucusu.ozet(listOf(TestKosucusu.Sonuc("a", "A", TestKosucusu.BASARILI, 1, ""))).getString("durum"))
    }

    @Test fun goruntuHataNedenleriAyrilir() {
        // EkranGoruntusu'nun gerçek mesajları
        assertEquals("izin_yok", TestKosucusu.goruntuHataTuru("Ekran görüntüsü izni yok: Ayarlar → Erişilebilirlik → Jülide'yi bir kez KAPATIP yeniden AÇIN."))
        assertEquals("guvenli_ekran", TestKosucusu.goruntuHataTuru("Bu ekran korumalı (görüntü alınamaz)."))
        assertEquals("zaman_asimi", TestKosucusu.goruntuHataTuru("Ekran görüntüsü zaman aşımı."))
        assertEquals("goruntu_alinamadi", TestKosucusu.goruntuHataTuru("Ekran görüntüsü alınamadı (kod 3)."))
        assertEquals("goruntu_alinamadi", TestKosucusu.goruntuHataTuru(null))
        assertEquals(TestKosucusu.BASARISIZ, TestKosucusu.ocrSeviyesi("ocr_hata").first)
        assertEquals(TestKosucusu.UYARI, TestKosucusu.ocrSeviyesi("ocr_bos").first)
        assertEquals(TestKosucusu.UYARI, TestKosucusu.ocrSeviyesi("guvenli_ekran").first)
        assertEquals(TestKosucusu.BASARISIZ, TestKosucusu.ocrSeviyesi("izin_yok").first)
        assertEquals(TestKosucusu.BASARILI, TestKosucusu.ocrSeviyesi("tamam").first)
    }

    @Test fun yeniAdayDenenmediDiyeBelirtilir() {
        val (_, m) = TestKosucusu.modelDenetimi(liste, listOf("gemini-3.8-live"))
        assertTrue(m, m.contains("denenmedi"))
    }

    @Test fun gorevHalkasiEnCok20() {
        repeat(25) { GorevOlcumu.kaydet(GorevOlcumu.Kayit("ses", it.toLong(), "tamam")) }
        val l = GorevOlcumu.sonKayitlar()
        assertEquals(20, l.size); assertEquals(24L, l.last().sureMs)
    }
}
