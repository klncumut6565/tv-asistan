package com.siam.tvasistan.arastirma

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Film önerisi ve konusu. Örnek kayıtlar JustWatch yanıt biçimindedir; puan/oy/teklifler test için yazıldı. */
class FilmOneriTest {
    private fun dugum(ad: String, yil: Int, puan: String, oy: Int, teknik: String, platform: String, konu: String = "\"Konu: $ad\"", tur: String = "scf") =
        """{"node":{"objectType":"MOVIE","content":{"title":"$ad","originalTitle":"$ad","originalReleaseYear":$yil,"runtime":120,"shortDescription":$konu,
        "genres":[{"shortName":"$tur"}],"scoring":{"imdbScore":$puan,"imdbVotes":$oy}},
        "offers":[{"monetizationType":"FLATRATE","standardWebURL":"https://x.com/a","package":{"clearName":"$platform","technicalName":"$teknik"}}]}}"""
    private fun liste(vararg d: String) = FilmOneri.ayristir("""{"data":{"popularTitles":{"edges":[${d.joinToString(",")}]}}}""")

    private val ornek = liste(
        dugum("Netflix Filmi", 2025, "8.4", 500000, "netflix", "Netflix"),
        dugum("Prime Filmi", 2024, "7.6", 200000, "amazonprimevideo", "Amazon Prime Video"),
        dugum("Az Oylu", 2025, "9.8", 40, "amazonprimevideo", "Amazon Prime Video"),
        dugum("Kötü Film", 2025, "4.1", 90000, "amazonprimevideo", "Amazon Prime Video"),
        dugum("TV Artı Filmi", 2023, "7.9", 300000, "turkcelltvplus", "TV+"),
        dugum("Puansız", 2026, "null", 0, "amazonprimevideo", "Amazon Prime Video", "null"))
    private val ab = listOf("Prime Video", "TOD", "TV+")

    @Test fun turVeDonem() {
        assertEquals(listOf("scf"), FilmOneri.turKodlari("Bilim Kurgu"))
        assertEquals(listOf("scf"), FilmOneri.turKodlari("bilimkurgu"))
        assertEquals(setOf("rma", "cmy"), FilmOneri.turKodlari("romantik komedi").toSet())
        assertEquals(listOf("rma"), FilmOneri.turKodlari("aşk"))
        assertTrue(FilmOneri.turKodlari("").isEmpty())
        assertEquals(2024 to 2027, FilmOneri.yilAraligi("son_yillar", 0, 0, 2027))
        assertEquals(2010 to 2015, FilmOneri.yilAraligi("son_yillar", 2010, 2015, 2027))   // açık yıl kazanır
        assertEquals(null to null, FilmOneri.yilAraligi("", 0, 0, 2027))
    }

    @Test fun govdeSuzgeciTasir() {
        val f = FilmOneri.oneriGovdesi(listOf("scf"), 2024 to 2027, false).getJSONObject("variables").getJSONObject("f")
        assertEquals("scf", f.getJSONArray("genres").getString(0)); assertEquals("MOVIE", f.getJSONArray("objectTypes").getString(0))
        assertEquals(2024, f.getJSONObject("releaseYear").getInt("min")); assertFalse(f.has("searchQuery"))
    }

    @Test fun izlenebilenOnceKotuVePuansizYok() {
        val s = FilmOneri.sec(ornek, ab, true, "", emptyList()).map { it.film.baslik }
        assertEquals(listOf("TV Artı Filmi", "Prime Filmi", "Az Oylu", "Netflix Filmi"), s)   // az oylu 9.8 öne geçmez
    }

    @Test fun platformVeHaric() {
        assertEquals(listOf("Prime Filmi", "Az Oylu"), FilmOneri.sec(ornek, ab, true, "Prime Video", emptyList()).map { it.film.baslik })
        assertEquals(listOf("TV Artı Filmi"), FilmOneri.sec(ornek, ab, true, "TV+", emptyList()).map { it.film.baslik })
        assertEquals(listOf("TV Artı Filmi", "Az Oylu", "Netflix Filmi"), FilmOneri.sec(ornek, ab, true, "", listOf(" prime filmi")).map { it.film.baslik })
        assertEquals("aboneliğinde yok; Netflix (abonelik)", FilmOneri.nerede(ornek[0].film, ab, true).second)
    }

    @Test fun konuBulunurYoksaYedek() {
        val r = FilmOneri.bilgiSec(ornek, "prime filmi", 0, ab, true)!!
        assertEquals("Konu: Prime Filmi", r.getString("konu")); assertTrue(r.getString("nerede").startsWith("Prime Video"))
        assertTrue(r.getString("not").contains("açayım mı"))
        assertFalse(FilmOneri.bilgiSec(ornek, "Netflix Filmi", 0, ab, true)!!.getString("not").contains("açayım mı"))
        assertEquals(3, FilmOneri.bilgiSec(ornek, "bilinmeyen", 0, ab, true)!!.getJSONArray("adaylar").length())
        assertNull(FilmOneri.bilgiSec(ornek, "Puansız", 0, ab, true))      // konu null → "null" okunmaz, web aramasına düşer
        assertNull(FilmOneri.bilgiSec(emptyList(), "x", 0, ab, true))
    }

    @Test fun sorguHatasiBosListeSayilmaz() {
        val e = runCatching { FilmOneri.ayristir("""{"errors":[{"message":"Unknown field"}]}""") }.exceptionOrNull()!!
        assertTrue(e.message!!.contains("Unknown field")); assertFalse(AgYeniden.geciciMi(e))
    }
}
