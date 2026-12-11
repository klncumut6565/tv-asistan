package com.siam.tvasistan.arastirma

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FutbolApiTest {
    private val durum = JSONObject("""{"errors":[],"response":{"subscription":{"plan":"Free","active":true},
        "requests":{"current":3,"limit_day":100}}}""")
    private val ligler = JSONObject("""{"errors":[],"response":[
        {"league":{"id":203,"name":"Süper Lig"},"seasons":[{"year":2025,"current":false},{"year":2026,"current":true}]},
        {"league":{"id":204,"name":"1. Lig"},"seasons":[{"year":2026,"current":true}]}]}""")
    private val canli = JSONObject("""{"errors":[],"response":[
        {"fixture":{"status":{"short":"2H","elapsed":88}},"league":{"country":"Turkey"},
         "teams":{"home":{"name":"Çorum FK"},"away":{"name":"Amed SK"}},"goals":{"home":0,"away":4}},
        {"fixture":{"status":{"short":"HT","elapsed":null}},"league":{"country":"Spain"},
         "teams":{"home":{"name":"Betis"},"away":{"name":"Real Madrid"}},"goals":{"home":1,"away":1}}]}""")

    @Test fun gecerliAnahtarRaporu() {
        val k = FutbolApi.raporKur(durum, ligler, canli)
        assertEquals(true, k.gecerli)
        assertTrue(k.rapor, k.rapor.contains("Plan Free · bugün 3/100 istek"))
        assertTrue(k.rapor.contains("Süper Lig (203, 2026)"))
        assertTrue(k.rapor.contains("Çorum FK 0–4 Amed SK (88')"))
        assertTrue(!k.rapor.contains("Betis"))   // yalnız Türkiye
    }

    @Test fun gecersizAnahtar() {
        val k = FutbolApi.raporKur(JSONObject("""{"errors":{"token":"Error/Missing application key."},"response":[]}"""), null, null)
        assertEquals(false, k.gecerli)
        assertTrue(k.rapor.contains("token: Error/Missing application key."))
    }

    @Test fun ucretsizPlanSezonKisitiRaporaYansir() {
        val kisit = JSONObject("""{"errors":{"plan":"Free plans do not have access to this season."},"response":[]}""")
        val k = FutbolApi.raporKur(durum, ligler, kisit)
        assertEquals(true, k.gecerli)
        assertTrue(k.rapor.contains("Canlı maçlar: plan: Free plans do not have access to this season."))
    }

    @Test fun ulasilamadi() = assertNull(FutbolApi.raporKur(null, null, null).gecerli)

    @Test fun canliMacYok() =
        assertTrue(FutbolApi.raporKur(durum, ligler, JSONObject("""{"errors":[],"response":[]}""")).rapor.contains("canlı maç yok"))
}
