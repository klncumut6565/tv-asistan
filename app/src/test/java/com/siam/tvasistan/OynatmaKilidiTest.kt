package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Prime/Netflix vb. korumalı video oynarken (ekran görüntüsü siyah) "görev bitti" sinyali ve geri-çık/yeniden-ara döngüsünün engeli. */
class OynatmaKilidiTest {
    private val prime = "com.amazon.amazonvideo.livingroom"

    @Test fun korumaliAkisUygulamalari() {
        assertEquals(true, OynatmaKilidi.korumaliAkis(prime))
        assertEquals(true, OynatmaKilidi.korumaliAkis("com.netflix.ninja"))
        assertEquals(true, OynatmaKilidi.korumaliAkis("com.digiturk.todtv"))
        assertEquals(false, OynatmaKilidi.korumaliAkis("com.google.android.youtube.tv"))
        assertEquals(false, OynatmaKilidi.korumaliAkis(null))
    }

    @Test fun oynarkenGeriVeYenidenAramaEngellenir() {
        val k = OynatmaKilidi()
        k.kur(1_000, prime)
        assertNotNull(k.engel("tus", JSONObject().put("tus", "geri"), 5_000, prime))
        assertNotNull(k.engel("abonelikte_ara", JSONObject().put("ad", "Blade Runner"), 5_000, prime))
        assertNotNull(k.engel("akilli_ara", JSONObject().put("sorgu", "Blade Runner"), 5_000, prime))
        // Oynatmayı etkilemeyen işler serbest
        assertNull(k.engel("tus", JSONObject().put("tus", "tamam"), 5_000, prime))
        assertNull(k.engel("ses", JSONObject().put("islem", "artir"), 5_000, prime))
        assertNull(k.engel("ekrana_bak", JSONObject(), 5_000, prime))
    }

    @Test fun kilitSureyleVeUygulamaDegisinceKalkar() {
        val k = OynatmaKilidi()
        k.kur(1_000, prime)
        assertNull(k.engel("tus", JSONObject().put("tus", "geri"), 1_000 + OynatmaKilidi.SURE_MS + 1, prime))
        k.kur(1_000, prime)
        assertNull(k.engel("tus", JSONObject().put("tus", "geri"), 5_000, "com.google.android.youtube.tv"))
    }

    @Test fun yeniKullaniciTurundaKalkar() {
        val k = OynatmaKilidi()
        k.kur(1_000, prime)
        k.sifirla()   // kullanıcı yeni bir şey söyledi ("geri çık") → serbest
        assertNull(k.engel("tus", JSONObject().put("tus", "geri"), 5_000, prime))
    }
}
