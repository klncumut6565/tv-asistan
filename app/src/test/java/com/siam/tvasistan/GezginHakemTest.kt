package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Görsel gezginin "bitti" demesinden sonra çalışan ikinci kontrolün (hakem) karar kuralı. */
class GezginHakemTest {
    private fun j(s: String) = JSONObject(s)

    @Test fun kanitliGerceklestiKabul() =
        assertEquals(true, GorselGezgin.hakemKarari(j("""{"gerceklesti":true,"kanit":"Video tam ekran oynuyor, süre 3:12/1:39:00"}""")))

    @Test fun kanitsizGerceklestiReddedilir() =
        assertEquals(false, GorselGezgin.hakemKarari(j("""{"gerceklesti":true,"kanit":"  "}""")))

    @Test fun gerceklesmediReddedilir() =
        assertEquals(false, GorselGezgin.hakemKarari(j("""{"gerceklesti":false,"kanit":"Arama sonuçları görünüyor","eksik":"video açılmadı"}""")))

    @Test fun eksikCevapBelirsiz() {
        assertNull(GorselGezgin.hakemKarari(j("""{"kanit":"x"}""")))
        assertNull(GorselGezgin.hakemKarari(null))
    }

    /** Hakeme ulaşılamadı (kota/ağ): eskiden basarili=true dönüyor, Jülide doğrulanmamış işe "açtım" diyebiliyordu. */
    @Test fun hakemYoksaBasariSayilmaz() {
        val s = GorselGezgin.dogrulanamadiSonucu("Film oynuyor görünüyor", listOf("1. tamam"))
        assertEquals(false, s.basarili)
        assertEquals(true, s.dogrulanamadi)
        assertEquals(emptyList<String>(), s.eylemler)
        assertEquals(false, GorselGezgin.Sonuc(false, "olmadı", emptyList()).dogrulanamadi)
    }

    @Test fun dogrulanamayanGorevdeActimDemekIhlaldir() {
        val m = GorselGezgin.dogrulanamadiMesaji("Prime'da 'X'", "Film oynuyor görünüyor")
        val arac = listOf(SozDenetcisi.AracKaydi("gorev_yap", false, m))
        assertEquals("actim", SozDenetcisi.degerlendir("Filmi açtım.", arac)?.iddia)
        assertNull(SozDenetcisi.degerlendir("Kontrol edemedim, ekranda görünüyor mu?", arac))
    }
}

/** Gezginin numaralı öğe (erişilebilirlik) seçimi: model numara verir, koordinat tahmini gerekmez. */
class GezginOgeTest {
    private val l = listOf(
        GorselGezgin.Oge(1, "Ara", 100, 50),
        GorselGezgin.Oge(2, "Kabe'de Hacılar - Resmî", 640, 400),
    )

    @Test fun gecerliNumaraSecilir() =
        assertEquals("Kabe'de Hacılar - Resmî", GorselGezgin.ogeSec(JSONObject("""{"eylem":"tikla","oge_no":2}"""), l)?.metin)

    @Test fun gecersizNumaraKoordinataDuser() {
        assertNull(GorselGezgin.ogeSec(JSONObject("""{"eylem":"tikla","oge_no":9,"nokta_yx":[500,500]}"""), l))
        assertNull(GorselGezgin.ogeSec(JSONObject("""{"eylem":"tikla","oge_no":0}"""), l))
        assertNull(GorselGezgin.ogeSec(JSONObject("""{"eylem":"tus","tus":"tamam","oge_no":1}"""), l))
    }

    @Test fun listeMetniNumaraliVeKisitli() {
        val m = GorselGezgin.ogeListesi(l)
        assertEquals(true, m.contains("[2] \"Kabe'de Hacılar - Resmî\""))
        assertEquals("", GorselGezgin.ogeListesi(emptyList()))
    }
}

/** "Dur / vazgeç" ile uzun ekran görevini durdurma. */
class GezginIptalTest {
    @Test fun kisaDurdurmaSozleri() {
        listOf("dur", "Dur!", "vazgeç", "iptal et", "yeter", "Jülide dur", "tamam yeter", "boş ver").forEach {
            assertEquals(it, true, GorselGezgin.iptalSozuMu(it))
        }
    }

    @Test fun uzunYaDaBaskaCumlelerDurdurmaz() {
        listOf("durum ne", "YouTube'da dur durak şarkısını aç", "videoyu durdur ve kapat lütfen hemen", "Kabe'de Hacılar", "").forEach {
            assertEquals(it, false, GorselGezgin.iptalSozuMu(it))
        }
    }

    @Test fun iptalPenceresi() {
        assertEquals(false, GorselGezgin.iptalPenceresinde(0L, 5_000L))
        assertEquals(true, GorselGezgin.iptalPenceresinde(1_000L, 30_000L))
        assertEquals(false, GorselGezgin.iptalPenceresinde(1_000L, 70_000L))
    }
}
