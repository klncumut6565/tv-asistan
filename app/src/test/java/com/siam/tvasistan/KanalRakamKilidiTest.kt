package com.siam.tvasistan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 363 yarım saniye arayla iki kez gönderilmez (TV 63/3 açıyordu); kullanıcı birkaç sn sonra tekrar isterse gönderilir. */
class KanalRakamKilidiTest {
    @Test fun ciftGonderimEngellenir() {
        val k = KanalRakamKilidi()
        assertTrue(k.izinVer("363", 10_000))
        assertFalse(k.izinVer("363", 10_500))      // hızlı yol + model çifti
        assertTrue(k.izinVer("363", 14_000))       // kullanıcı tekrar söyledi
    }

    @Test fun farkliNumaraHemenGider() {
        val k = KanalRakamKilidi()
        assertTrue(k.izinVer("363", 10_000))
        assertTrue(k.izinVer("7", 10_200))
        assertTrue(k.izinVer("363", 10_400))       // arada başka kanal: yeni istek
    }
}
