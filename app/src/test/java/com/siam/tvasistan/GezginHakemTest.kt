package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Görsel gezginin "bitti" demesinden sonra çalışan ikinci kontrolün (hakem) karar kuralı. */
class GezginHakemTest {
    private fun j(s: String) = JSONObject(s)

    @Test fun kanitliGerceklestiKabul() =
        assertEquals(true, GorselGezgin.hakemKarari(j("""{"gerceklesti":true,"kanit":"Video tam ekran oynuyor, süre 3:12/1:39:00"}""")))

    @Test fun kanitsizGerceklestiReddedilir() =
        assertEquals(false, GorselGezgin.hakemKarari(j("""{"gerceklesti":true,"kanit":"  "}""")))

    @Test fun gerceklesmediReddedilir() =
        assertEquals(false, GorselGezgin.hakemKarari(j("""{"gerceklesti":false,"kanit":"Arama sonuçları görünüyor","eksik":"video açılmadı"}""")))

    @Test fun eksikCevapBelirsiz() {
        assertNull(GorselGezgin.hakemKarari(j("""{"kanit":"x"}""")))
        assertNull(GorselGezgin.hakemKarari(null))
    }
}
