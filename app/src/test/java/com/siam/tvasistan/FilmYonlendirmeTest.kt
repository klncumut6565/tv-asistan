package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Film isteklerinde araç seçimi çelişmesin. 11.12.2026'dan beri seçim talimatta değil KODDA (AracYonlendirici):
 * "tarayıcıda/Google'da" denince film_ac (JustWatch) çağrılmaz; film_ac yalnız platform söylenmeyen ve YouTube/tarayıcı
 * önde değilken; YouTube önde ya da YouTube söylendiyse aç/oynat isteği youtube_oynat'a gider.
 */
class FilmYonlendirmeTest {
    private val talimat = Araclar.talimatMetni(false, listOf("Prime Video", "TOD"), "", "", "")
    private fun satir(bas: String) = talimat.lines().firstOrNull { it.trimStart().startsWith(bas) }
        ?: error("Talimatta '$bas' kuralı yok")
    private fun icerik(args: String, b: AracYonlendirici.Baglam = AracYonlendirici.Baglam.DIGER) =
        AracYonlendirici.cevir("icerik", JSONObject(args)) { b }

    @Test fun tarayiciDenincefilmAcCagrilmaz() {
        for (b in AracYonlendirici.Baglam.values()) for (p in listOf("tarayıcı", "Google", "internet")) {
            val c = icerik("""{"sorgu":"Sürpriz Baba hd türkçe izle","platform":"$p","tur":"film"}""", b)
            assertEquals("akilli_ara", c.ad)
            assertEquals("tarayıcı", c.args.getString("platform"))
            assertEquals("Sürpriz Baba hd türkçe izle", c.args.getString("sorgu"))
        }
        val t = satir("- TARAYICIDA ARAMA")
        assertTrue(t.contains("siteyi SEN seçme"))
        assertTrue(t.contains("sayfada_oynat"))
    }

    @Test fun youtubeAcmaYoutubeOynataGider() {
        assertEquals("youtube_oynat", icerik("""{"sorgu":"Tarkan Kuzu Kuzu","platform":"YouTube"}""").ad)
        assertEquals("youtube_oynat", icerik("""{"sorgu":"Tarkan Kuzu Kuzu"}""", AracYonlendirici.Baglam.YOUTUBE).ad)
        assertEquals("youtube_ara", icerik("""{"sorgu":"Tarkan","platform":"YouTube","sadece_ara":true}""").ad)
    }

    @Test fun acikUygulamaFilmKuraliTekYonde() {
        // Platformsuz film: YouTube/tarayıcı açıkken orada; değilse film_ac
        assertEquals("youtube_oynat", icerik("""{"sorgu":"Sürpriz Baba","tur":"film"}""", AracYonlendirici.Baglam.YOUTUBE).ad)
        assertEquals("akilli_ara", icerik("""{"sorgu":"Sürpriz Baba","tur":"film"}""", AracYonlendirici.Baglam.TARAYICI).ad)
        assertEquals("film_ac", icerik("""{"sorgu":"Sürpriz Baba","tur":"film"}""").ad)
        // Platform söylendiyse film_ac değil, o platform
        assertEquals("akilli_ara", icerik("""{"sorgu":"Sürpriz Baba","tur":"film","platform":"TOD"}""").ad)
    }

    @Test fun yasalYoksaTarayiciOnerilmez() {
        val f = satir("- FİLM:")
        assertTrue(f.contains("Tarayıcı önerme"))
        assertTrue(f.contains("lisanssız site açma"))
        assertTrue(f.contains("fragman=true"))
    }

    @Test fun ucretliPlatformKurali() {
        val a = satir("- ABONELİK")
        assertTrue(a.contains("Prime Video, TOD"))
        assertTrue(a.contains("Netflix"))
    }

    @Test fun icerikAciklamasiPlatformuBosBiraktirir() {
        val l = AracTanimi.bildirimler()
        val d = (0 until l.length()).map { l.getJSONObject(it) }.first { it.getString("name") == "icerik" }
        val p = d.getJSONObject("parameters").getJSONObject("properties").getJSONObject("platform").getString("description")
        assertTrue(p.contains("BOŞ bırak"))
        assertTrue(d.getString("description").contains("soru_sor"))
    }

    @Test fun sayfadaOynatOdemeyeBasmaz() {
        val l = AracTanimi.eskiBildirimler()
        val d = (0 until l.length()).map { l.getJSONObject(it) }.first { it.getString("name") == "sayfada_oynat" }
        assertTrue(d.getString("description").contains("ödeme"))
        assertFalse(talimat.contains("film_ac"))
    }
}
