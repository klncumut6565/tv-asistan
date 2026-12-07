package com.siam.tvasistan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Güncelleme "indiriliyor"da sonsuza dek kalmasın: sistem cevabı gelmezse 10 dk sonra yeniden denenebilir. */
class GuncellemeTest {
    @Test fun baslamadiysaSurmuyor() = assertFalse(Guncelleme.suruyor(0L, 5_000L))

    @Test fun yeniBasladiysaSuruyor() = assertTrue(Guncelleme.suruyor(1_000L, 1_000L + 60_000L))

    @Test fun takildiysaYenidenDenenebilir() =
        assertFalse(Guncelleme.suruyor(1_000L, 1_000L + Guncelleme.TAKILMA_MS + 1))
}
