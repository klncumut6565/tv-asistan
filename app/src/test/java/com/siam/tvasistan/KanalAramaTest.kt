package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** TV'deki gerçek çıktı (25.12.2026) ile: ATV birebir seçilir, benzerleri seçilmez; numara araması ATV'yi verir. */
class KanalAramaTest {
    private val atv = """
Row: 0 suggest_text_1=ATV, suggest_text_2=NULL, suggest_result_card_image=android.resource://com.mediatek.wwtv.tvcenter/drawable/icon, suggest_intent_action=android.intent.action.VIEW, suggest_intent_data=content://android.media.tv/channel/29361?source=TvSearch, suggest_content_type=vnd.android.cursor.item/program, suggest_is_live=1
Row: 1 suggest_text_1=atv avrupa, suggest_text_2=NULL, suggest_result_card_image=x, suggest_intent_action=android.intent.action.VIEW, suggest_intent_data=content://android.media.tv/channel/29362?source=TvSearch, suggest_is_live=1
Row: 2 suggest_text_1=ATV SNG 4 MAIN, suggest_text_2=NULL, suggest_result_card_image=x, suggest_intent_action=android.intent.action.VIEW, suggest_intent_data=content://android.media.tv/channel/29366?source=TvSearch, suggest_is_live=1
Row: 3 suggest_text_1=atv avrupa, suggest_text_2=description, suggest_result_card_image=x, suggest_intent_action=android.intent.action.VIEW, suggest_intent_data=content://android.media.tv/channel/29700?source=TvSearch, suggest_is_live=1
Row: 6 suggest_text_1=Tuner(ATV), suggest_text_2=NULL, suggest_result_card_image=x, suggest_intent_action=android.intent.action.VIEW, suggest_intent_data=content://android.media.tv/passthrough/com.mediatek.tvinput%2F.tuner.TunerInputService%2FHW1, suggest_is_live=0
""".trimIndent()

    private val no363 = """
Row: 0 suggest_text_1=ATV, suggest_text_2=NULL, suggest_result_card_image=x, suggest_intent_action=android.intent.action.VIEW, suggest_intent_data=content://android.media.tv/channel/29361?source=TvSearch, suggest_is_live=1
Row: 1 suggest_text_1=E 363 M, suggest_text_2=description, suggest_result_card_image=x, suggest_intent_action=android.intent.action.VIEW, suggest_intent_data=content://android.media.tv/channel/29724?source=TvSearch, suggest_is_live=1
""".trimIndent()

    @Test fun cozumGirisSatiriniAtar() {
        val l = KanalArama.coz(atv)
        assertEquals(4, l.size)                                   // passthrough (Tuner) kanal değil
        assertEquals("content://android.media.tv/channel/29361", l[0].adres)
    }

    @Test fun adBirebirSecilir() {
        val l = KanalArama.coz(atv)
        assertEquals("content://android.media.tv/channel/29361", KanalArama.adlaSec(l, "ATV")!!.adres)
        assertEquals("content://android.media.tv/channel/29361", KanalArama.adlaSec(l, "atv")!!.adres)
        assertEquals("content://android.media.tv/channel/29362", KanalArama.adlaSec(l, "atv avrupa")!!.adres)  // aynı ad: ilk kayıt
        assertNull(KanalArama.adlaSec(l, "A Haber"))
    }

    @Test fun numaraAramasi() {
        val l = KanalArama.coz(no363)
        assertEquals("ATV", KanalArama.numarayaSec(l, "363")!!.ad)  // "E 363 M" ad eşleşmesi, seçilmez
        assertNull(KanalArama.numarayaSec(KanalArama.coz(atv), "3")) // birçok aday: tahmin yok
        assertNull(KanalArama.numarayaSec(l, "abc"))
    }

    @Test fun adresKalibi() {
        assert(KanalArama.ADRES.matches("content://android.media.tv/channel/29361"))
        assert(!KanalArama.ADRES.matches("content://android.media.tv/channel/29361'; rm -rf /"))
        assert(!KanalArama.ADRES.matches("http://x/channel/1"))
    }

    @Test fun okunusEslesmesi() {
        assertEquals(KanalHafizasi.anahtar("Kanal D"), KanalHafizasi.anahtar("Kanal De"))
        assertEquals(KanalHafizasi.anahtar("Kanal D"), KanalHafizasi.anahtar("Kanalde'yi"))
        assertEquals("Kanal D", HizliKomut.kanonikKanalAdi("kanal de"))
        assertEquals("kanal_ac", HizliKomut.coz("Kanal De'yi aç")?.arac)
        val kd = KanalArama.coz("Row: 0 suggest_text_1=KANAL D HD, suggest_text_2=NULL, suggest_intent_data=content://android.media.tv/channel/29400?source=TvSearch")
        assertEquals("content://android.media.tv/channel/29400", KanalArama.adlaSec(kd, "Kanal De")!!.adres)
    }

    @Test fun ayniAdliKayitlardaHdSecilir() {
        val l = KanalArama.coz("""
Row: 0 suggest_text_1=KANAL D, suggest_text_2=NULL, suggest_intent_data=content://android.media.tv/channel/100?source=TvSearch
Row: 1 suggest_text_1=KANAL D HD, suggest_text_2=NULL, suggest_intent_data=content://android.media.tv/channel/200?source=TvSearch
Row: 2 suggest_text_1=Euro D, suggest_text_2=NULL, suggest_intent_data=content://android.media.tv/channel/300?source=TvSearch
""".trimIndent())
        assertEquals("content://android.media.tv/channel/200", KanalArama.adlaSec(l, "Kanal D")!!.adres)
        assertNull(KanalArama.adlaSec(l, "D"))                    // tek harf: tahmin yok
    }
}
