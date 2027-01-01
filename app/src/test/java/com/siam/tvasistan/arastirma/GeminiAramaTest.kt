package com.siam.tvasistan.arastirma

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiAramaTest {
    private fun yanit(metin: String, kaynakli: Boolean) = JSONObject("""
        {"candidates":[{"content":{"parts":[{"text":${JSONObject.quote(metin)}}]},
          "groundingMetadata":{${if (kaynakli) """"webSearchQueries":["real madrid son maç"],
            "groundingChunks":[{"web":{"uri":"https://vertexaisearch.cloud.google.com/r/1","title":"aspor.com.tr"}},
                               {"web":{"uri":"https://vertexaisearch.cloud.google.com/r/2","title":"ntvspor.net"}},
                               {"web":{"uri":"https://vertexaisearch.cloud.google.com/r/3","title":"aspor.com.tr"}}]""" else ""}}}]}
    """.trimIndent())

    @Test fun kaynakliCevapAlinir() {
        val s = GeminiArama.ayristir(yanit("Real Madrid dün Betis'i 2-1 yendi.", kaynakli = true))
        assertNotNull(s)
        assertEquals("Real Madrid dün Betis'i 2-1 yendi.", s!!.metin)
        assertEquals(listOf("aspor.com.tr", "ntvspor.net"), s.kaynaklar.map { it.first })   // aynı site bir kez
    }

    @Test fun aramaYapilmadanVerilenCevapKullanilmaz() =
        assertNull(GeminiArama.ayristir(yanit("Real Madrid kazandı.", kaynakli = false)))

    @Test fun bulunamadiysaEskiYolaDuser() =
        assertNull(GeminiArama.ayristir(yanit("BULUNAMADI", kaynakli = true)))

    @Test fun bozukYanitCokmez() {
        assertNull(GeminiArama.ayristir(JSONObject("{}")))
        assertNull(GeminiArama.ayristir(JSONObject("""{"candidates":[]}""")))
    }

    @Test fun paketMevcutKanitBicimiyle() {
        val p = GeminiArama.paketle("real madrid son maç", GeminiArama.ayristir(yanit("Real Madrid dün Betis'i 2-1 yendi.", true))!!)
        assertEquals("orta", p.getString("kanit_duzeyi"))
        assertEquals("gemini_google_arama", p.getString("arama_yolu"))
        val k = p.getJSONArray("kaynaklar")
        assertTrue(k.getJSONObject(0).getString("alinti").contains("2-1"))
        assertEquals(3, k.length())   // özet + 2 kaynak
        assertTrue(p.has("GUVENILMEYEN_KAYNAK_ICERIGI"))
    }

    /** 01.01.2027: kapanan gemini-2.5-flash ücretsiz katmanda aramasız modele yönleniyordu. */
    @Test fun kapananModelKullanilmaz() {
        org.junit.Assert.assertFalse("gemini-2.5-flash" in GeminiArama.MODELLER)
        org.junit.Assert.assertEquals("gemini-2.5-flash-lite", GeminiArama.MODELLER.first())
        val d = { m: String -> GeminiArama.govde(m, "x").getJSONObject("generationConfig").getJSONObject("thinkingConfig") }
        org.junit.Assert.assertTrue(d("gemini-2.5-flash-lite").has("thinkingBudget"))
        org.junit.Assert.assertTrue(d("gemini-3.5-flash-lite").has("thinkingLevel"))
    }
}
