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

    @Test fun gorevHalkasiEnCok20() {
        repeat(25) { GorevOlcumu.kaydet(GorevOlcumu.Kayit("ses", it.toLong(), "tamam")) }
        val l = GorevOlcumu.sonKayitlar()
        assertEquals(20, l.size); assertEquals(24L, l.last().sureMs)
    }
}
