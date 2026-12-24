package com.siam.tvasistan

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** "A Haber'i aç" tarayıcıya/YouTube'a/Prime'a/TV+'a kaymaz; platformu kullanıcı söylerse engel yok. */
class KanalKorumasiTest {
    @Test fun kanalIstegindeBaskaYolReddedilir() {
        for (arac in listOf("web_ara", "youtube_oynat", "akilli_ara", "film_ac", "uygulama_ac", "gorev_yap", "kaynak_degistir"))
            assertNotNull(arac, KanalKorumasi.reddet(arac, "A Haber'i aç"))
        assertNotNull(KanalKorumasi.reddet("web_ara", "a haber kanalını aç"))
        assertNotNull(KanalKorumasi.reddet("akilli_ara", "ATV'yi aç"))
    }

    @Test fun kanalAraclariVeBilgiSerbest() {
        for (arac in listOf("kanal_ac", "kanal_kaydet", "internette_arastir", "mac_bilgisi"))
            assertNull(arac, KanalKorumasi.reddet(arac, "A Haber'i aç"))
    }

    @Test fun platformSoylenirseYaDaKanalDegilseEngelYok() {
        assertNull(KanalKorumasi.reddet("youtube_oynat", "A Haber'i YouTube'da aç"))
        assertNull(KanalKorumasi.reddet("film_ac", "Star Wars'ı aç"))
        assertNull(KanalKorumasi.reddet("akilli_ara", "Kızılcık Şerbeti'ni aç"))
        assertNull(KanalKorumasi.reddet("web_ara", ""))
    }
}
