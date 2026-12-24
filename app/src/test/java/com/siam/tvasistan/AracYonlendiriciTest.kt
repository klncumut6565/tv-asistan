package com.siam.tvasistan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AracYonlendiriciTest {

    private fun cevir(ad: String, args: String, b: AracYonlendirici.Baglam = AracYonlendirici.Baglam.DIGER) =
        AracYonlendirici.cevir(ad, JSONObject(args)) { b }

    @Test fun icerikPlatformSoylendiyseOrayaGider() {
        assertEquals("youtube_oynat", cevir("icerik", """{"sorgu":"Tarkan","platform":"YouTube"}""").ad)
        assertEquals("youtube_ara", cevir("icerik", """{"sorgu":"Tarkan","platform":"YouTube","sadece_ara":true}""").ad)
        val sp = cevir("icerik", """{"sorgu":"Ahmet Kaya","platform":"Spotify","hemen_cal":true}""")
        assertEquals("spotify_ara", sp.ad)
        assertTrue(sp.args.getBoolean("hemen_cal"))
        val web = cevir("icerik", """{"sorgu":"Sürpriz Baba hd izle","platform":"Tarayıcıdan","tur":"film"}""", AracYonlendirici.Baglam.YOUTUBE)
        assertEquals("akilli_ara", web.ad)
        assertEquals("tarayıcı", web.args.getString("platform"))
        assertEquals("Sürpriz Baba hd izle", web.args.getString("sorgu"))
        val prime = cevir("icerik", """{"sorgu":"Blade Runner","platform":"Prime Video","tur":"film"}""")
        assertEquals("akilli_ara", prime.ad)
        assertEquals("Prime Video", prime.args.getString("platform"))
    }

    @Test fun icerikPlatformYoksaAcikUygulamaYaDaTur() {
        val yt = cevir("icerik", """{"sorgu":"Cehennem Melekleri","tur":"film","sira":2}""", AracYonlendirici.Baglam.YOUTUBE)
        assertEquals("youtube_oynat", yt.ad)
        assertEquals(2, yt.args.getInt("sira"))
        val tr = cevir("icerik", """{"sorgu":"Cehennem Melekleri","tur":"film"}""", AracYonlendirici.Baglam.TARAYICI)
        assertEquals("akilli_ara", tr.ad)
        assertFalse(tr.args.has("platform"))
        val film = cevir("icerik", """{"sorgu":"Sürpriz Baba","tur":"film"}""")
        assertEquals("film_ac", film.ad)
        assertEquals("Sürpriz Baba", film.args.getString("ad"))
        assertEquals("akilli_ara", cevir("icerik", """{"sorgu":"Yalı Çapkını","tur":"dizi"}""").ad)
        assertEquals("akilli_ara", cevir("icerik", """{"sorgu":"Tarkan"}""").ad)
    }

    @Test fun fragmanHerZamanFilmAc() {
        val f = cevir("icerik", """{"sorgu":"Sürpriz Baba","fragman":true}""", AracYonlendirici.Baglam.YOUTUBE)
        assertEquals("film_ac", f.ad)
        assertTrue(f.args.getBoolean("fragman"))
    }

    @Test fun islemliAraclarDogruIcAracaVeArgumanlaraGider() {
        assertEquals("kanal_kaydet", cevir("kanal", """{"islem":"kaydet","kanal":"Show TV","numara":4}""").ad)
        val sil = cevir("kanal", """{"islem":"sil","kanal":"ATV"}""")
        assertEquals("kanal_kaydet", sil.ad); assertTrue(sil.args.getBoolean("sil"))
        val sonraki = cevir("kanal", """{"islem":"onceki","adet":2}""")
        assertEquals("kanal_degistir", sonraki.ad); assertEquals("onceki", sonraki.args.getString("yon")); assertEquals(2, sonraki.args.getInt("adet"))
        assertEquals("gizle", cevir("kanal", """{"islem":"listeyi_gizle"}""").args.getString("islem"))
        val kapat = cevir("tv", """{"islem":"kapat"}""")
        assertEquals("tv_kapat", kapat.ad); assertFalse(kapat.args.getBoolean("onayli"))
        val uyku = cevir("tv", """{"islem":"uyku_kur","dakika":30}""")
        assertEquals("uyku_zamanlayicisi", uyku.ad); assertEquals("kur", uyku.args.getString("islem")); assertEquals(30, uyku.args.getInt("dakika"))
        val sonuc = cevir("tarayici", """{"islem":"sonucu_ac","sira":2}""")
        assertEquals("arama_sonucu", sonuc.ad); assertEquals("ac", sonuc.args.getString("islem")); assertEquals(2, sonuc.args.getInt("sira"))
        val tus = cevir("ekran", """{"islem":"tus","tus":"sag","tekrar":3}""")
        assertEquals("tus", tus.ad); assertEquals("sag", tus.args.getString("tus")); assertFalse(tus.args.has("islem"))
        val kutu = cevir("kutu", """{"islem":"kisayol_calistir","ad":"YouTube"}""")
        assertEquals("kutu_kisayol", kutu.ad); assertEquals("calistir", kutu.args.getString("islem"))
        assertEquals("internette_arastir", cevir("bilgi", """{"islem":"arastir","sorgu":"maç","guncellik":"anlik"}""").ad)
        assertEquals("doviz_kuru", cevir("bilgi", """{"islem":"doviz","birim":"dolar"}""").ad)
        assertEquals("canli_tv_ac", cevir("kanal", """{"islem":"canli_tv"}""").ad)
        val mac = cevir("bilgi", """{"islem":"mac","takim":"Amedspor - Çorum FK","kapsam":"canli","sorgu":"kaç kaç"}""")
        assertEquals("mac_bilgisi", mac.ad); assertEquals("Amedspor - Çorum FK", mac.args.getString("takim"))
        assertEquals("canli", mac.args.getString("kapsam")); assertFalse(mac.args.has("islem"))
        assertTrue(cevir("sohbet", """{"islem":"saka_ac"}""").args.getBoolean("acik"))
        assertEquals("gorev_yap", cevir("gorev", """{"hedef":"Blade Runner'ı oynat","uygulama":"Prime Video"}""").ad)
    }

    @Test fun eskiAdlarVeDegismeyenlerAynenGecer() {
        val ses = cevir("ses", """{"islem":"artir"}""")
        assertEquals("ses", ses.ad); assertEquals("artir", ses.args.getString("islem"))
        assertEquals("kanal_ac", cevir("kanal_ac", """{"kanal":"ATV"}""").ad)
        assertEquals("imlec", cevir("imlec", """{"islem":"goster"}""").ad)
    }

    @Test fun gecersizIslemAciklamaliHataDoner() {
        val g = cevir("tv", """{"islem":"patlat"}""")
        assertEquals(AracYonlendirici.GECERSIZ, g.ad)
        assertTrue(g.args.getString("hata").contains("uyku_kur"))
        assertTrue(cevir("kanal", "{}").args.getString("hata").contains("islem verilmedi"))
    }

    @Test fun sonuctakiEskiAdlarUstAracBiciminecevrilir() {
        val r = JSONObject().put("soru_sor", "Cevap gelince akilli_ara'yı AYNI sorgu ile tekrar çağır.")
            .put("not", "Kullanıcı 'ikincisini aç' derse youtube_oynat'ı sira=2 ile çağır; olmazsa tikla(metin) ya da numaralari_goster.")
            .put("alt", JSONObject().put("m", "ekrani_oku ile bak"))
        val y = AracYonlendirici.sonucuCevir(r)
        assertTrue(y.getString("soru_sor").contains("icerik'"))
        assertTrue(y.getString("not").contains("icerik'ı sira=2"))
        assertTrue(y.getString("not"), y.getString("not").contains("ekran(islem=tikla, metin)"))
        assertTrue(y.getString("not").contains("ekran(islem=numaralari_goster)"))
        assertEquals("ekran(islem=oku) ile bak", y.getJSONObject("alt").getString("m"))
    }

    @Test fun tekSozcukluAdlarDuzYazidaDegismez() {
        // "tikla", "tus", "unut" gibi sözcükler ekran yazısında / kaynak metninde geçebilir: yalnız çağrı biçimi çevrilir
        assertEquals("Lütfen buraya tikla ve unut", AracYonlendirici.metniCevir("Lütfen buraya tikla ve unut"))
    }
}
