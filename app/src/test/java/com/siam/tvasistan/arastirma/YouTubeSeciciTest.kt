package com.siam.tvasistan.arastirma

import com.siam.tvasistan.arastirma.YouTubeBulucu.Video
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeSeciciTest {
    private val sorgu = "Real Betis Real Madrid maç özeti"
    private val tamMac = Video("TAMMAC00001", "Real Betis vs Real Madrid | FULL MATCH", "Futbol Arşiv", 6100)
    private val ozet = Video("OZET0000001", "Real Betis 1-2 Real Madrid | Maç Özeti | LaLiga", "beIN SPORTS Türkiye", 598)
    private val tekTakim = Video("TEKTAKIM001", "Real Madrid'in en güzel golleri", "Gol Kanalı", 700)
    private val tepki = Video("TEPKI000001", "Real Betis Real Madrid maç özeti TEPKİ (reaction)", "Bir Yorumcu", 1500)
    private val oyun = Video("OYUN0000001", "Real Betis vs Real Madrid FIFA 25 gameplay", "Oyun Kanalı", 900)

    @Test fun ikiTakimVeOzetEnUstte() {
        val s = YouTubeSecici.sirala(sorgu, listOf(tamMac, tekTakim, tepki, oyun, ozet))
        assertEquals("OZET0000001", s.first().video.id)
        assertTrue(s.first().guvenli)
    }

    @Test fun ozetIstenirkenTamMacGeride() {
        val s = YouTubeSecici.sirala(sorgu, listOf(tamMac, ozet))
        assertTrue(s.first { it.video.id == "OZET0000001" }.puan > s.first { it.video.id == "TAMMAC00001" }.puan)
    }

    @Test fun tamMacIstenirseTamMacOne() {
        val s = YouTubeSecici.sirala("Real Betis Real Madrid tam maç", listOf(ozet, tamMac))
        assertEquals("TAMMAC00001", s.first().video.id)
    }

    @Test fun yalnizBirTakimGuvenliDegil() {
        val s = YouTubeSecici.sirala(sorgu, listOf(tekTakim))
        assertFalse(s.first().guvenli)
    }

    @Test fun tepkiVeOyunVideosuGeride() {
        val s = YouTubeSecici.sirala(sorgu, listOf(tepki, oyun, ozet))
        assertEquals("OZET0000001", s.first().video.id)
        assertTrue(s.last().puan < s.first().puan)
    }

    @Test fun benzerOzetlerdeResmiKanalOnde() {
        val gayri = Video("OZET0000002", "Real Betis 1-2 Real Madrid maç özeti", "Rastgele Kanal", 600)
        val s = YouTubeSecici.sirala(sorgu, listOf(gayri, ozet))
        assertEquals("OZET0000001", s.first().video.id)
    }

    @Test fun kanalAdiYoksaCokmez() {
        val s = YouTubeSecici.sirala(sorgu, listOf(Video("KANALSIZ001", "Real Betis - Real Madrid maç özeti", null)))
        assertTrue(s.first().guvenli)
    }

    @Test fun sarkiSorgusuBozulmaz() {
        val s = YouTubeSecici.sirala("Yıldız Tilbe Delikanlım", listOf(
            Video("KLIP0000001", "Yıldız Tilbe - Delikanlım (Official Video)", "Yıldız Tilbe", 260),
            Video("COVER000001", "Delikanlım cover", "Biri", 200)))
        assertEquals("KLIP0000001", s.first().video.id)
        assertTrue(s.first().guvenli)
    }

    @Test fun bosSonucBosListe() = assertTrue(YouTubeSecici.sirala(sorgu, emptyList()).isEmpty())

    // --- YouTube profil kuralı
    @Test fun kayitliProfilEslesir() =
        assertEquals("Umut", YouTubeSecici.profilKarari(listOf("Ayşe", "Umut", "Misafir"), "umut").ad)

    @Test fun tekKisiselProfilOtomatik() =
        assertEquals("Umut", YouTubeSecici.profilKarari(listOf("Umut", "Misafir", "Hesap ekle"), "").ad)

    @Test fun birdenCokProfilVeTercihYoksaSorar() {
        val k = YouTubeSecici.profilKarari(listOf("Ayşe", "Umut", "Çocuklar"), "")
        assertNull(k.ad)
        assertEquals(listOf("Ayşe", "Umut"), k.sorulacak)
    }

    @Test fun adlarOkunamazsaRastgeleSecmez() {
        val k = YouTubeSecici.profilKarari(emptyList(), "")
        assertNull(k.ad)
        assertTrue(k.sorulacak.isEmpty())
    }

    @Test fun kayitliProfilEkrandaYoksaSorar() {
        val k = YouTubeSecici.profilKarari(listOf("Ayşe", "Mehmet"), "Umut")
        assertNull(k.ad)
        assertEquals(listOf("Ayşe", "Mehmet"), k.sorulacak)
    }

    @Test fun youtubeKayitliProfilVarsaOnuSecer() =
        assertEquals("Umut", YouTubeSecici.youtubeProfili(listOf("Ayşe", "Umut", "Misafir"), "umut"))

    @Test fun youtubeKayitliYoksaIlkKisiselHesap() {
        assertEquals("Ayşe", YouTubeSecici.youtubeProfili(listOf("Çocuklar", "Ayşe", "Mehmet"), "Umut"))
        assertEquals("Ayşe", YouTubeSecici.youtubeProfili(listOf("Ayşe", "Mehmet", "Misafir"), ""))
    }

    @Test fun youtubeCocuklarMisafirAslaSecilmez() {
        assertNull(YouTubeSecici.youtubeProfili(listOf("Çocuklar", "Misafir", "Hesap ekle"), "Umut"))
        assertNull(YouTubeSecici.youtubeProfili(emptyList(), ""))
    }
}
