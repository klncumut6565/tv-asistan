package com.siam.tvasistan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** TV+ uygulama adı tanıma (26.12.2026: "TV+" normalleşince "tv" olup abonelik eşleşmesi bozuluyordu). */
class TvPlusAdiTest {
    @Test fun tvPlusAdlari() {
        for (a in listOf("TV+", "tv+", "TV Plus", "tvplus", "Turkcell TV+", " TV + ", "tv artı")) assertTrue(a, Uygulamalar.tvPlusAdiMi(a))
    }

    @Test fun tvPlusOlmayanlar() {
        for (a in listOf("TV", "Canlı TV", "TV+ kutusu", "kutu", "Prime Video", "TOD", "tabii", "TV8", "")) assertFalse(a, Uygulamalar.tvPlusAdiMi(a))
    }
}
