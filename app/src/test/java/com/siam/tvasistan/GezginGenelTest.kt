package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Genel görev (gorev_yap): her uygulamada geçerli güvenlik ve ekran kuralları. */
class GezginGenelTest {
    private fun j(s: String) = JSONObject(s)

    @Test fun parayaVeGeriAlinamazaBasilmaz() {
        listOf("Kirala", "HD Kirala ₺49,99", "Satın al", "Buy 4K", "Abone ol", "Kanal ekle", "Ücretsiz deneyin",
            "Ödeme yap", "Öde", "Rent", "Kaldır", "Devre dışı bırak", "Sil", "Fabrika ayarlarına sıfırla").forEach {
            assertTrue(it, GorselGezgin.odakHassasMi(it))
        }
    }

    @Test fun oynatmaDugmeleriVeAdlarSerbest() {
        listOf("İzle", "Şimdi izle", "Devam et", "Oynat", "1. Bölüm", "S1 B1", "Fragmanı izle", "Blade Runner",
            "Kiralık Aşk", "Paylaş", "Bölümler", "Ana sayfa", "Prime ile izle", "").forEach {
            assertFalse(it, GorselGezgin.odakHassasMi(it))
        }
    }

    @Test fun tamamVeTiklamaDenetlenir() {
        assertEquals("Kirala", GorselGezgin.hassasBasis(j("""{"eylem":"tus","tus":"tamam","hedef_yazi":"Kirala"}""")))
        assertEquals("Satın al", GorselGezgin.hassasBasis(j("""{"eylem":"tikla","nokta_yx":[500,500],"hedef_yazi":"Satın al"}""")))
        assertNull(GorselGezgin.hassasBasis(j("""{"eylem":"tus","tus":"tamam","hedef_yazi":"İzle"}""")))
    }

    @Test fun yonTusuVeYazisizKararEngellenmez() {
        // Yön tuşu odağı yalnız taşır: Kirala'nın üzerinden geçmek serbest
        assertNull(GorselGezgin.hassasBasis(j("""{"eylem":"tus","tus":"sag","hedef_yazi":"Kirala"}""")))
        assertNull(GorselGezgin.hassasBasis(j("""{"eylem":"tus","tus":"tamam"}""")))
        assertNull(GorselGezgin.hassasBasis(j("""{"eylem":"bekle","hedef_yazi":"Satın al"}""")))
    }

    @Test fun resimliUygulamadaNumaraliListeVerilmez() {
        assertTrue(GorselGezgin.resimliMi(0))
        assertTrue(GorselGezgin.resimliMi(5))
        assertFalse(GorselGezgin.resimliMi(40))
    }

    @Test fun profilTercihiSatiri() {
        assertEquals("", GorselGezgin.profilSatiri("  "))
        assertTrue(GorselGezgin.profilSatiri("Umut").contains("TERCİH EDİLEN PROFİL: Umut"))
    }
}

/** gorev_yap modele doğru tanıtılıyor mu (talimat + araç açıklaması). */
class GorevYapTanimTest {
    private val talimat = Araclar.talimatMetni(false, listOf("Prime Video", "TOD"), "", "", "")

    @Test fun talimattaGenelGorevKuraliVar() {
        val t = talimat.lines().firstOrNull { it.trimStart().startsWith("- GENEL GÖREV") } ?: error("GENEL GÖREV kuralı yok")
        assertTrue(t.contains("gorev(hedef, uygulama)"))
        assertTrue(t.contains("BİR kez"))
        assertTrue(talimat.contains("Abonelik dışı ÜCRETLİ"))
    }

    @Test fun aracAciklamasiGuvenligiSoyler() {
        val l = AracTanimi.bildirimler()
        val a = (0 until l.length()).map { l.getJSONObject(it) }.first { it.getString("name") == "gorev" }
        assertTrue(a.getString("description").contains("Satın al"))
        assertTrue(a.getString("description").contains("Abonelik dışı ücretli"))
        val p = a.getJSONObject("parameters")
        assertEquals("hedef", p.getJSONArray("required").getString(0))
        assertEquals("gorev_yap", AracYonlendirici.cevir("gorev", JSONObject().put("hedef", "x")) { AracYonlendirici.Baglam.DIGER }.ad)
    }
}
