package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HizliKomutTest {

    private fun k(m: String) = HizliKomut.coz(m)?.let { c ->
        c.arac + " " + c.args.keys().asSequence().sorted().joinToString(",") { "$it=${c.args.get(it)}" }
    }

    @Test fun kanalAdlari() {
        assertEquals("kanal_ac kanal=ATV", k("ATV'yi aç"))
        assertEquals("kanal_ac kanal=ATV", k("Jülide ATV'yi açar mısın"))
        assertEquals("kanal_ac kanal=Show TV", k("Show TV'ye geç"))
        assertEquals("kanal_ac kanal=TRT 1", k("TRT 1'i aç."))
        assertEquals("kanal_ac kanal=TRT 1", k("hey jülide trt bir'i aç lütfen"))
        assertEquals("kanal_ac kanal=Kanal D", k("Kanal D'yi aç"))
        assertEquals("kanal_ac kanal=Star", k("Star'ı aç"))
        assertEquals("kanal_ac kanal=TRT Haber", k("TRT Haber kanalını aç"))
        assertEquals("kanal_ac kanal=7", k("7. kanalı aç"))
    }

    /** 26.12.2026: arama kutusunu temizleme hızlı yolu; genel "sil" isteği (ör. kanal kaydı) buraya düşmez. */
    @Test fun aramaKutusunuTemizle() {
        for (m in listOf("Arama kutusunu temizle", "aramayı temizle", "Jülide yazıyı sil", "arama çubuğunu temizle", "kutuyu boşalt"))
            assertEquals(m, "arama_temizle ", k(m))
        assertEquals(null, k("uygulamayı sil"))
        assertEquals(null, k("profili sil"))
    }

    @Test fun hdmi() {
        assertEquals("kaynak_degistir kaynak=HDMI 1", k("HDMI 1'e geç"))
        assertEquals("kaynak_degistir kaynak=HDMI 2", k("HDMI ikiye geç"))
        assertEquals("kaynak_degistir kaynak=HDMI 3", k("hdmi 3 girişine geç"))
    }

    @Test fun kanalDegistir() {
        assertEquals("kanal_degistir adet=1,yon=sonraki", k("Sonraki kanal"))
        assertEquals("kanal_degistir adet=1,yon=sonraki", k("bir sonraki kanala geç"))
        assertEquals("kanal_degistir adet=1,yon=onceki", k("önceki kanala dön"))
        assertEquals("kanal_degistir adet=1,yon=onceki", k("kanalı aşağı"))
    }

    @Test fun sesSeviyesi() {
        assertEquals("ses islem=seviye,seviye=17", k("ses seviyesini 17 yap"))
        assertEquals("ses islem=seviye,seviye=13", k("sesi 13 yap"))
        assertEquals("ses islem=seviye,seviye=13", k("Sesi 13'e getir"))
        assertEquals("ses islem=seviye,seviye=20", k("ses 20 olsun"))
        assertEquals("ses islem=seviye,seviye=5", k("ses seviyesi 5 yap"))
        assertNull(k("ses 17 dakika sonra kapansın"))
    }

    @Test fun sesVeMedya() {
        assertEquals("ses islem=azalt,seviye=2", k("Sesi kıs"))
        assertEquals("ses islem=artir,seviye=2", k("sesi biraz artır"))
        assertEquals("ses islem=sessiz", k("sessize al"))
        assertEquals("medya islem=duraklat", k("Videoyu durdur"))
        assertEquals("medya islem=oynat", k("oynat"))
        assertEquals("medya islem=ileri_sar", k("biraz ileri sar"))
    }

    @Test fun dogalKonusma() {
        for (m in listOf("şimdi sesi biraz azalt", "eee sesi kıs", "sesi kısar mısın", "sesi azaltır mısın", "tamam sesi kıs", "Tamam Jülide sesi kıs"))
            assertEquals(m, "ses islem=azalt,seviye=2", k(m))
        assertEquals("ses islem=artir,seviye=2", k("bir de sesi artır"))
        assertEquals("kanal_ac kanal=TRT 1", k("ııı TRT 1'i aç"))
        assertEquals("medya islem=duraklat", k("videoyu durdurur musun"))
        for (m in listOf("HDMI 2'yi aç", "HDMI 2'yi açar mısın", "şimdi HDMI ikiyi aç")) assertEquals(m, "kaynak_degistir kaynak=HDMI 2", k(m))
        assertEquals("kaynak_degistir kaynak=HDMI 1", k("HDMI 1'i aç"))
        assertEquals("kaynak_degistir kaynak=HDMI 3", k("HDMI 3'ü aç"))
        assertEquals("kaynak_degistir kaynak=HDMI 4", k("HDMI dörde geç"))
    }

    /** Düzeltme, onay ve belirsiz sözler dolgu atılsa da Gemini'ye kalmalı. */
    @Test fun dolguluAmaGeminiye() {
        for (m in listOf(
            "ATV'yi aç yok TRT 1'i aç", "yok ATV'yi aç", "tamam", "tamam oynat", "tamam kapat", "şimdi sesi aç", "tamam dur",
            "şimdi televizyonu kapat", "sesi kısma", "sesi kısmaz mısın", "şimdi ne var",
        )) assertNull(m, k(m))
    }

    private fun ayni(arac: String, y: String, m: String) = HizliKomut.ayniIstek(arac, JSONObject(y), JSONObject(m))

    /** "ATV'yi aç… yok, TRT 1'i aç": modelin ikinci isteği "zaten yapıldı" diye yutulmamalı. */
    @Test fun farkliIstekYutulmaz() {
        assertEquals(false, ayni("kanal_ac", """{"kanal":"ATV"}""", """{"kanal":"TRT 1"}"""))
        assertEquals(false, ayni("kaynak_degistir", """{"kaynak":"HDMI 1"}""", """{"kaynak":"HDMI 2"}"""))
        assertEquals(false, ayni("kanal_degistir", """{"yon":"sonraki","adet":1}""", """{"yon":"onceki"}"""))
        assertEquals(false, ayni("ses", """{"islem":"azalt","seviye":2}""", """{"islem":"artir"}"""))
        assertEquals(false, ayni("ses", """{"islem":"seviye","seviye":17}""", """{"islem":"seviye","seviye":12}"""))
        assertEquals(false, ayni("medya", """{"islem":"duraklat"}""", """{"islem":"oynat"}"""))
    }

    /** Aynı iş farklı yazımla gelirse İKİNCİ KEZ çalışmamalı. */
    @Test fun ayniIstekTekrarlanmaz() {
        assertEquals(true, ayni("kanal_ac", """{"kanal":"Show TV"}""", """{"kanal":"show"}"""))
        assertEquals(true, ayni("kanal_ac", """{"kanal":"NOW"}""", """{"kanal":"Fox TV"}"""))
        assertEquals(true, ayni("kanal_ac", """{"kanal":"TRT 1"}""", """{"kanal":"TRT1"}"""))
        assertEquals(true, ayni("kaynak_degistir", """{"kaynak":"HDMI 2"}""", """{"kaynak":"hdmi2"}"""))
        assertEquals(true, ayni("kanal_degistir", """{"yon":"sonraki","adet":1}""", """{"yon":"sonraki"}"""))
        assertEquals(true, ayni("ses", """{"islem":"azalt","seviye":2}""", """{"islem":"azalt","seviye":1}"""))
        assertEquals(true, ayni("ses", """{"islem":"azalt","seviye":2}""", """{"islem":"ayarla","seviye":20}"""))
        assertEquals(true, ayni("ses", """{"islem":"seviye","seviye":17}""", """{"islem":"ayarla","seviye":17}"""))
        assertEquals(true, ayni("medya", """{"islem":"duraklat"}""", """{"islem":"durdur"}"""))
    }

    /** Bunlar Gemini'ye kalmalı: olumsuz, soru, belirsiz ya da uygulama adı. */
    @Test fun eslesmemeli() {
        for (m in listOf(
            "ATV'yi açma", "ATV açık mı", "ATV'de ne var", "YouTube'u aç", "Netflix'i aç",
            "sesi aç", "devam et", "dur", "kapat", "televizyonu kapat", "sayfayı kapat",
            "sonraki kanalda ne var", "TRT 1'de akşam ne var", "hdmi", "bugün hangi maçlar var",
            "Kemal Sunal filmi aç", "sesi biraz açar mısın", "",
        )) assertNull(m, k(m))
    }
}

/** "Maç sonuçlarını aç": beIN canlı skor sayfası hızlı yoldan; sorular ve tek başına "sonuçları göster" buraya gelmez. */
class MacSonuclariHizliYolTest {
    private val url = "url_ac url=${HizliKomut.CANLI_SKOR_ADRESI}"
    private fun k(m: String) = HizliKomut.coz(m)?.let { c -> c.arac + " " + c.args.keys().asSequence().sorted().joinToString(",") { "$it=${c.args.get(it)}" } }

    @Test fun acmasiGerekenler() {
        listOf("Maç sonuçlarını aç", "Bugünkü maç sonuçlarını göster", "Bugün oynanan maç sonuçlarını aç",
            "Canlı skoru aç", "Skorları göster", "Jülide canlı skor sayfasını açar mısın", "Futbol sonuçlarını getir")
            .forEach { assertEquals(it, url, k(it)) }
    }

    @Test fun acmamasiGerekenler() {
        listOf("Bugün hangi maçlar var", "Maçı aç", "Sonuçları göster", "Maç sonuçlarını anlat",
            "Amed maçı kaç kaç", "YouTube'da maç özetini aç", "Maç sonuçlarını söyle")
            .forEach { assertEquals(it, false, k(it) == url) }
    }

    // 25.12.2026: uygulamadayken "televizyonu aç" TV'nin kendi canlı yayınına döner; "TV+'ı aç" kutudur, bu değil
    @Test fun canliTvyeDonus() {
        for (m in listOf("Televizyonu aç", "TV'yi aç", "tvyi aç", "canlı TV'ye geç", "canlı yayına geç", "kanallara dön", "antene geç"))
            assertEquals(m, "canli_tv_ac", HizliKomut.coz(m)?.arac)
        for (m in listOf("TV+'ı aç", "TV plus'ı aç", "televizyonu kapat", "ATV'yi aç", "TV8'i aç"))
            assertNotEquals(m, "canli_tv_ac", HizliKomut.coz(m)?.arac)
        assertEquals("kanal_ac", HizliKomut.coz("ATV'yi aç")?.arac)
    }
}
