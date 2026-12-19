package com.siam.tvasistan.arastirma

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeBulucuTest {
    @Test fun kimlik_adresten_cikarilir() {
        assertEquals("dQw4w9WgXcQ", YouTubeBulucu.kimlik("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=x"))
        assertEquals("dQw4w9WgXcQ", YouTubeBulucu.kimlik("https://youtu.be/dQw4w9WgXcQ"))
        assertNull(YouTubeBulucu.kimlik("https://www.youtube.com/channel/abc"))
    }

    @Test fun sonuc_sayfasi_ayristirilir_canli_ve_reklam_atlanir() {
        val html = """var ytInitialData = {"contents":[
            {"adSlotRenderer":{"videoId":"REKLAM00000"}},
            {"videoRenderer":{"videoId":"AAAAAAAAAA1","thumbnail":{},"title":{"runs":[{"text":"Yıldız Tilbe - Delikanlım \u0026 Klip"}]},"ownerText":{"runs":[{"text":"Yıldız Tilbe"}]}}},
            {"videoRenderer":{"videoId":"CANLI000001","title":{"runs":[{"text":"Canlı yayın"}]},"badges":[{"style":"BADGE_STYLE_TYPE_LIVE_NOW"}]}},
            {"videoRenderer":{"videoId":"AAAAAAAAAA1","title":{"runs":[{"text":"Tekrar"}]}}},
            {"videoRenderer":{"videoId":"BBBBBBBBBB2","title":{"runs":[{"text":"Ahmet Kaya - Kendine İyi Bak"}]}}}
        ]}"""
        val l = YouTubeBulucu.sonucAyristir(html)
        assertEquals(listOf("AAAAAAAAAA1", "BBBBBBBBBB2"), l.map { it.id })
        assertEquals("Yıldız Tilbe - Delikanlım & Klip", l[0].baslik)
        assertEquals("Yıldız Tilbe", l[0].kanal)
    }

    @Test fun shorts_elenir_sure_ve_tarih_okunur() {
        val html = """{"contents":[
            {"videoRenderer":{"videoId":"SHORT000001","title":{"runs":[{"text":"Gol! #shorts"}]},"navigationEndpoint":{"commandMetadata":{"webCommandMetadata":{"url":"/shorts/SHORT000001"}}}}},
            {"videoRenderer":{"videoId":"OZET0000001","title":{"runs":[{"text":"Real Betis 1-2 Real Madrid | Maç Özeti"}]},"publishedTimeText":{"simpleText":"2 gün önce"},"lengthText":{"accessibility":{"accessibilityData":{"label":"9 dakika, 58 saniye"}},"simpleText":"9:58"},"viewCountText":{"simpleText":"1.234.567 görüntüleme"},"ownerText":{"runs":[{"text":"beIN SPORTS Türkiye"}]}}}
        ]}"""
        val l = YouTubeBulucu.sonucAyristir(html)
        assertEquals(listOf("OZET0000001"), l.map { it.id })
        assertEquals(598, l[0].sureSn)
        assertEquals("2 gün önce", l[0].tarih)
        assertEquals(3723, YouTubeBulucu.saniye("1:02:03"))
        assertNull(YouTubeBulucu.saniye("canlı"))
    }

    @Test fun sayfa_tanisi_kayit_turlerini_sayar() {
        val t = YouTubeBulucu.sayfaTani("<title>a - YouTube</title> ytInitialData {\"videoWithContextRenderer\":{},\"x\":{\"videoWithContextRenderer\":{}}}")
        assertTrue(t, "videoRenderer=0" in t && "videoWithContext=2" in t && "ytInitialData=true" in t && "başlık='a - YouTube'" in t)
    }

    @Test fun bos_sayfa_bos_liste() {
        assertTrue(YouTubeBulucu.sonucAyristir("<html></html>").isEmpty())
    }
}
