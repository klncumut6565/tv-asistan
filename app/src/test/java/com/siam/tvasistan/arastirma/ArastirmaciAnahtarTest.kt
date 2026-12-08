package com.siam.tvasistan.arastirma

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Google aramasına GERÇEK API anahtarı gitmeli (önceden önbellek anahtarı gidiyordu). */
class ArastirmaciAnahtarTest {
    private val eski = Arastirmaci.googleArama

    @After fun geriAl() { Arastirmaci.googleArama = eski }

    @Test fun googleAramayaApiAnahtariGider() {
        var giden = ""; var gidenGuncellik = ""
        Arastirmaci.googleArama = { anahtar, _, g, _ -> giden = anahtar; gidenGuncellik = g; JSONObject().put("kanit_duzeyi", "orta") }
        val r = Arastirmaci.arastir("test sorusu anahtar ${System.nanoTime()}", "anlik", "spor", "", "GERCEK_API_ANAHTARI")
        assertEquals("GERCEK_API_ANAHTARI", giden)
        assertEquals("anlik", gidenGuncellik)
        assertEquals("orta", r.getString("kanit_duzeyi"))
    }

    @Test fun ikinciSorudaOnbellekKullanilir() {
        var cagri = 0
        Arastirmaci.googleArama = { _, _, _, _ -> cagri++; JSONObject().put("kanit_duzeyi", "orta") }
        val q = "önbellek sorusu ${System.nanoTime()}"
        Arastirmaci.arastir(q, "anlik", "spor", "", "K")
        val r = Arastirmaci.arastir(q, "anlik", "spor", "", "K")
        assertEquals(1, cagri)
        assertTrue(r.optBoolean("onbellekten"))
    }
}
