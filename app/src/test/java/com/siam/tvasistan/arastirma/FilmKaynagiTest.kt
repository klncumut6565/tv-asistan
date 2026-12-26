package com.siam.tvasistan.arastirma

import com.siam.tvasistan.arastirma.FilmKaynagi.Karar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** JustWatch yanıtları 05.12.2026'da gerçek arayüzden alınan örneklerden kısaltıldı. */
class FilmKaynagiTest {
    private val surprizBaba = """{"data":{"popularTitles":{"edges":[
      {"node":{"objectType":"MOVIE","content":{"title":"Sürpriz Baba","originalTitle":"The Switch","originalReleaseYear":2010,"runtime":99,"clips":[]},"offers":[]}},
      {"node":{"objectType":"MOVIE","content":{"title":"Sürpriz Babalar","originalTitle":"Fathers' Day","originalReleaseYear":1997,"runtime":98,"clips":[]},"offers":[]}}]}}}"""

    private val eskiya = """{"data":{"popularTitles":{"edges":[{"node":{"objectType":"MOVIE","content":{"title":"Eşkıya","originalTitle":"Eşkıya","originalReleaseYear":1996,"runtime":128,
      "clips":[{"externalId":"OPJwwRUCQd4","provider":"YOUTUBE","name":"Eşkıya"}]},
      "offers":[{"monetizationType":"FLATRATE","standardWebURL":"https://app.primevideo.com/detail?gti=amzn1.dv.gti.5982869a","package":{"clearName":"Amazon Prime Video","technicalName":"amazonprimevideo"}},
                {"monetizationType":"FLATRATE","standardWebURL":"https://tvplus.com.tr/film-izle/eskiya--233231160","package":{"clearName":"TV+","technicalName":"turkcelltvplus"}}]}}]}}}"""

    private val kuruOtlar = """{"data":{"popularTitles":{"edges":[{"node":{"objectType":"MOVIE","content":{"title":"Kuru Otlar Üstüne","originalTitle":"Kuru Otlar Üstüne","originalReleaseYear":2023,"runtime":197,
      "clips":[{"externalId":"sWVNRJStorg","provider":"YOUTUBE","name":"Kuru Otlar Üstüne - Fragman"}]},
      "offers":[{"monetizationType":"FLATRATE","standardWebURL":"https://www.netflix.com/title/81699209","package":{"clearName":"Netflix","technicalName":"netflix"}},
                {"monetizationType":"RENT","standardWebURL":"https://tv.apple.com/x","package":{"clearName":"Apple TV Store","technicalName":"itunes"}}]}}]}}}"""

    private val abonelikler = listOf("Prime Video", "TOD")

    @Test fun surprizBabaYasalYayindaDegil() {
        val l = FilmKaynagi.ayristir(surprizBaba)
        val f = FilmKaynagi.eslesen(l, "sürpriz baba")!!
        assertEquals("The Switch", f.orijinal)   // "Sürpriz Babalar" ile karışmaz
        assertEquals(99, f.sureDk)
        val k = FilmKaynagi.karar(f, abonelikler) as Karar.Izlenemez
        assertTrue(k.nerede.isEmpty())
        assertFalse(k.fragmanVar)
    }

    @Test fun eskiyaPrimeAboneligindenAcilir() {
        val f = FilmKaynagi.eslesen(FilmKaynagi.ayristir(eskiya), "Eşkıya")!!
        val k = FilmKaynagi.karar(f, abonelikler) as Karar.Abonelik
        assertEquals("Prime Video", k.uygulama)
        assertTrue(k.teklif.adres.startsWith("https://app.primevideo.com/detail"))
    }

    @Test fun kuruluDegilseAbonelikAtlanir() {
        val f = FilmKaynagi.eslesen(FilmKaynagi.ayristir(eskiya), "eskiya")!!
        assertTrue(FilmKaynagi.karar(f, abonelikler) { false } is Karar.Izlenemez)
    }

    @Test fun primeVarsaTvPlusYerinePrime() {
        val f = FilmKaynagi.eslesen(FilmKaynagi.ayristir(eskiya), "Eşkıya")!!
        assertTrue(FilmKaynagi.karar(f, abonelikler, tvPlus = true) is Karar.Abonelik)
    }

    @Test fun yalnizTvPlustaysaKutuyaYonlendirir() {
        val f = FilmKaynagi.eslesen(FilmKaynagi.ayristir(eskiya), "Eşkıya")!!
        // Prime uygulaması kurulu değil → TV+ kutusu
        val k = FilmKaynagi.karar(f, abonelikler, tvPlus = true) { false } as Karar.TvPlus
        assertTrue(k.teklif.adres.contains("tvplus.com.tr"))
        // TV+ aboneliği yoksa eskisi gibi bilgi
        assertTrue(FilmKaynagi.karar(f, abonelikler, tvPlus = false) { false } is Karar.Izlenemez)
    }

    private val cirak = """{"data":{"popularTitles":{"edges":[{"node":{"objectType":"SHOW","content":{"title":"Çırak","originalTitle":"Çırak","originalReleaseYear":2024,"runtime":45,"clips":[]},
      "offers":[{"monetizationType":"FLATRATE","standardWebURL":"https://tvplus.com.tr/dizi-izle/cirak--1","package":{"clearName":"TV+","technicalName":"turkcelltvplus"}}]}}]}}}"""

    /** 26.12.2026 hatası: TV+ uygulaması kurulu, dizi TV+'ta; karar kutuya ya da "aboneliğinde yok"a gidiyordu. */
    @Test fun tvPlusUygulamasiVarsaDiziTvPlusUygulamasindaAcilir() {
        val f = FilmKaynagi.eslesen(FilmKaynagi.ayristir(cirak), "Çırak")!!
        assertEquals("SHOW", f.tur)
        val k = FilmKaynagi.karar(f, abonelikler + "TV+", tvPlus = true, tvPlusUygulama = true) as Karar.Abonelik
        assertEquals("TV+", k.uygulama)
        // Uygulama yoksa eskisi gibi kutu (kutu kuruluysa) ya da bilgi
        assertTrue(FilmKaynagi.karar(f, abonelikler + "TV+", tvPlus = true) is Karar.TvPlus)
        assertTrue(FilmKaynagi.karar(f, abonelikler) is Karar.Izlenemez)
    }

    @Test fun tvPlusUygulamasiPrimeOnceliginiBozmaz() {
        val f = FilmKaynagi.eslesen(FilmKaynagi.ayristir(eskiya), "Eşkıya")!!
        val k = FilmKaynagi.karar(f, abonelikler + "TV+", tvPlus = true, tvPlusUygulama = true) as Karar.Abonelik
        assertEquals("Prime Video", k.uygulama)
    }

    @Test fun abonelikDisiUcretliPlatformAcilmaz() {
        // Exxen/Netflix gibi abonelik dışı ücretli platform hiçbir zaman açılacak karar olmaz
        val f = FilmKaynagi.eslesen(FilmKaynagi.ayristir(kuruOtlar), "Kuru Otlar Üstüne")!!
        assertTrue(FilmKaynagi.karar(f, abonelikler, tvPlus = true) is Karar.Izlenemez)
    }

    @Test fun aboneOlunmayanPlatformBilgiOlarakDoner() {
        val f = FilmKaynagi.eslesen(FilmKaynagi.ayristir(kuruOtlar), "Kuru Otlar Üstüne")!!
        val k = FilmKaynagi.karar(f, abonelikler) as Karar.Izlenemez
        assertEquals(listOf("Netflix (abonelik)", "Apple TV Store (kiralık)"), k.nerede)
        assertTrue(k.fragmanVar)
        assertTrue(FilmKaynagi.fragmanAdiMi(f.fragmanlar.first().ad))
    }

    @Test fun ucretsizYasalYayinSecilir() {
        val j = """{"data":{"popularTitles":{"edges":[{"node":{"objectType":"MOVIE","content":{"title":"Örnek","originalTitle":"Ornek","originalReleaseYear":2000,"runtime":90,"clips":[]},
          "offers":[{"monetizationType":"ADS","standardWebURL":"https://puhutv.com/ornek-film","package":{"clearName":"puhutv","technicalName":"puhutv"}}]}}]}}}"""
        val k = FilmKaynagi.karar(FilmKaynagi.ayristir(j).first(), abonelikler) as Karar.Ucretsiz
        assertEquals("https://puhutv.com/ornek-film", k.teklif.adres)
    }

    @Test fun eslesmeyenAdNullDoner() {
        assertNull(FilmKaynagi.eslesen(FilmKaynagi.ayristir(surprizBaba), "Hızlı ve Öfkeli"))
    }

    @Test fun fragmanAdlari() {
        assertTrue(FilmKaynagi.fragmanAdiMi("SENİ BULACAM OĞLUM! | RESMİ FRAGMAN"))
        assertTrue(FilmKaynagi.fragmanAdiMi("Mucize - Official Trailer [2K]"))
        assertFalse(FilmKaynagi.fragmanAdiMi("Mucize (Full HD ve Çoklu Dillerde Altyazı Seçeneğiyle)"))
    }
}
