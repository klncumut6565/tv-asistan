package com.siam.tvasistan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Film isteklerinde araç seçimi çelişmesin: "tarayıcıda/Google'da" denince film_ac (JustWatch) çağrılmaz;
 * film_ac yalnız platform söylenmeyen film isteklerinde. Sistem talimatı ile araç açıklamaları aynı şeyi söyler.
 */
class FilmYonlendirmeTest {
    private val talimat = Araclar.talimatMetni(false, listOf("Prime Video", "TOD"), "", "", "")
    private fun satir(bas: String) = talimat.lines().firstOrNull { it.trimStart().startsWith(bas) }
        ?: error("Talimatta '$bas' kuralı yok")
    private fun aciklama(ad: String): String {
        val l = AracTanimi.bildirimler()
        for (i in 0 until l.length()) l.getJSONObject(i).takeIf { it.getString("name") == ad }?.let { return it.getString("description") }
        error("$ad tanımlı değil")
    }

    @Test fun tarayiciDenincefilmAcCagrilmaz() {
        val t = satir("- TARAYICIDA FİLM")
        assertTrue(t.contains("film_ac'ı ASLA"))
        assertTrue(t.contains("siteyi SEN seçme"))
        assertTrue(t.contains("sayfada_oynat"))
        // Eski çelişki: FİLM AÇMA örneklerinde "tarayıcıdan X filmini aç" film_ac'a gitmemeli
        val f = satir("- FİLM AÇMA")
        assertFalse(f.contains("\"tarayıcıdan X filmini aç\""))
        assertTrue(f.contains("PLATFORM SÖYLEMEDEN"))
        assertTrue(f.contains("film_ac KULLANMA"))
    }

    @Test fun youtubeAcmaYoutubeOynataGider() {
        // akilli_ara YouTube'da yalnız ARAR; aç/oynat/çal isteği oynatıp doğrulayan youtube_oynat'a gitmeli
        val b = satir("- BAĞLAM")
        assertTrue(b.contains("youtube_oynat"))
        assertFalse(b.contains("\"YouTube'dan\") platform'a onu yaz"))
        assertTrue(aciklama("akilli_ara").contains("youtube_oynat"))
    }

    @Test fun acikUygulamaFilmKuraliTekYonde() {
        // Platformsuz film: YouTube/tarayıcı açıkken orada; değilse film_ac. Üç yer de aynı şeyi söylemeli.
        assertTrue(satir("- FİLM AÇMA").contains("YouTube ya da tarayıcı AÇIKKEN"))
        assertTrue(aciklama("film_ac").contains("YouTube ya da tarayıcı açıkken"))
        assertTrue(aciklama("akilli_ara").contains("YouTube/tarayıcı açık değilken"))
    }

    @Test fun yasalYoksaTarayiciOnerilmez() {
        val f = satir("- FİLM/DİZİ")
        assertFalse(f.contains("film_ac filmi bulamazsa"))
        assertTrue(f.contains("tarayıcıyı ÖNERME"))
    }

    @Test fun ekrandaGorevTarayiciAramasiOrnegiYok() =
        assertFalse(satir("- EKRANA BAKARAK GÖREV").contains("ör. tarayıcıda ara"))

    @Test fun aracAciklamalariTalimatlaUyumlu() {
        assertTrue(aciklama("film_ac").contains("platform söylediyse KULLANMA"))
        assertTrue(aciklama("akilli_ara").contains("İstisna: platform söylenmeden adı belli bir FİLM istenirse film_ac"))
        assertNotNull(aciklama("sayfada_oynat"))
        assertTrue(aciklama("sayfada_oynat").contains("ödeme"))
    }
}
