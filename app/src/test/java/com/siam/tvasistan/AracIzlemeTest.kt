package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AracIzlemeTest {

    private var saat = 1000L
    private val iz = AracIzleme { saat }
    private fun j(vararg p: Pair<String, Any>) = JSONObject().apply { p.forEach { put(it.first, it.second) } }

    @Test fun kesintisizAkisSessizdir() {
        assertNull(iz.geldi("1", "kanal", j("islem" to "sonraki")))
        iz.basladi("1"); iz.bitti("1")
        assertNull(iz.gonderildi("1"))
        assertNull(iz.kesildi()) // süren araç yok
        assertNull(iz.geldi("2", "kanal", j("islem" to "sonraki"))) // sıradan tekrar, kesinti yok
    }

    @Test fun kesintiSurenAraclariDurumuylaYazar() {
        iz.geldi("1", "ekran", j("hedef" to "a"))
        iz.geldi("2", "kanal", j("islem" to "sonraki"))
        iz.basladi("1")
        saat += 500
        assertEquals("kesinti geldi, süren araç: ekran (çalışıyor, 500 ms), kanal (sırada, 500 ms)", iz.kesildi())
    }

    @Test fun gecCevapIlkKesintidenOlculur() {
        iz.geldi("1", "ekran", j())
        iz.basladi("1")
        saat += 100; iz.kesildi()
        saat += 200; iz.kesildi()
        iz.bitti("1")
        saat += 300
        assertEquals("GEÇ CEVAP: ekran sonucu kesintiden 500 ms sonra hazır oldu (araç toplam 600 ms)", iz.gonderildi("1"))
        assertNull(iz.gonderildi("1"))
    }

    @Test fun kesintidenSonraAyniKomutTekrarSayilir() {
        iz.geldi("1", "kanal", j("islem" to "sonraki", "adet" to 1))
        iz.kesildi(); iz.gonderildi("1")
        saat += 2000
        assertNull(iz.geldi("2", "kanal", j("islem" to "onceki", "adet" to 1)))
        val m = iz.geldi("3", "kanal", j("adet" to 1, "islem" to "sonraki"))
        assertNotNull(m)
        assertTrue(m!!, "2000 ms" in m)
    }

    @Test fun sureGecinceTekrarSayilmaz() {
        iz.geldi("1", "kanal", j()); iz.kesildi(); iz.gonderildi("1")
        saat += AracIzleme.TEKRAR_MS + 1
        assertNull(iz.geldi("2", "kanal", j()))
    }

    @Test fun iptalMesajiBilinenVeBilinmeyen() {
        iz.geldi("1", "ekran", j()); iz.basladi("1")
        assertEquals("İPTAL MESAJI geldi: ekran (çalışıyor), bilinmeyen/bitmiş çağrı", iz.iptal(listOf("1", "x")))
    }

    @Test fun argumanlarLogaYazilmaz() {
        val a = j("metin" to "gizli söz")
        iz.geldi("1", "yaz", a)
        val satirlar = listOf(iz.kesildi(), iz.iptal(listOf("1")), iz.gonderildi("1"), iz.geldi("2", "yaz", a))
        satirlar.forEach { assertFalse("gizli" in it!!) }
    }
}
