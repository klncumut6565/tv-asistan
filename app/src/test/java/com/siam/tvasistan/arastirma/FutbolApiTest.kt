package com.siam.tvasistan.arastirma

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FutbolApiTest {
    private val durum = JSONObject("""{"errors":[],"response":{"subscription":{"plan":"Free","active":true},
        "requests":{"current":3,"limit_day":100}}}""")
    private val ligler = JSONObject("""{"errors":[],"response":[
        {"league":{"id":203,"name":"Süper Lig"},"seasons":[{"year":2025,"current":false},{"year":2026,"current":true}]},
        {"league":{"id":204,"name":"1. Lig"},"seasons":[{"year":2026,"current":true}]}]}""")
    private val canli = JSONObject("""{"errors":[],"response":[
        {"fixture":{"status":{"short":"2H","elapsed":88}},"league":{"country":"Turkey"},
         "teams":{"home":{"name":"Çorum FK"},"away":{"name":"Amed SK"}},"goals":{"home":0,"away":4}},
        {"fixture":{"status":{"short":"HT","elapsed":null}},"league":{"country":"Spain"},
         "teams":{"home":{"name":"Betis"},"away":{"name":"Real Madrid"}},"goals":{"home":1,"away":1}}]}""")

    @Test fun gecerliAnahtarRaporu() {
        val k = FutbolApi.raporKur(durum, ligler, canli)
        assertEquals(true, k.gecerli)
        assertTrue(k.rapor, k.rapor.contains("Plan Free · bugün 3/100 istek"))
        assertTrue(k.rapor.contains("Süper Lig (203, 2026)"))
        assertTrue(k.rapor.contains("Çorum FK 0–4 Amed SK (88')"))
        assertTrue(!k.rapor.contains("Betis"))   // yalnız Türkiye
    }

    @Test fun gecersizAnahtar() {
        val k = FutbolApi.raporKur(JSONObject("""{"errors":{"token":"Error/Missing application key."},"response":[]}"""), null, null)
        assertEquals(false, k.gecerli)
        assertTrue(k.rapor.contains("token: Error/Missing application key."))
    }

    @Test fun ucretsizPlanSezonKisitiRaporaYansir() {
        val kisit = JSONObject("""{"errors":{"plan":"Free plans do not have access to this season."},"response":[]}""")
        val k = FutbolApi.raporKur(durum, ligler, kisit)
        assertEquals(true, k.gecerli)
        assertTrue(k.rapor.contains("Canlı maçlar: plan: Free plans do not have access to this season."))
    }

    @Test fun ulasilamadi() = assertNull(FutbolApi.raporKur(null, null, null).gecerli)

    @Test fun canliMacYok() =
        assertTrue(FutbolApi.raporKur(durum, ligler, JSONObject("""{"errors":[],"response":[]}""")).rapor.contains("canlı maç yok"))

    // ───────── 2. aşama: maç aracı ─────────
    private val canliAyrinti = JSONObject("""{"errors":[],"response":[
        {"fixture":{"id":1001,"date":"2026-12-16T19:00:00+03:00","status":{"long":"Second Half","short":"2H","elapsed":90,"extra":3}},
         "league":{"id":204,"name":"1. Lig","country":"Turkey"},
         "teams":{"home":{"name":"Çorum FK"},"away":{"name":"Amed SK"}},"goals":{"home":1,"away":2},
         "events":[
           {"time":{"elapsed":12,"extra":null},"team":{"name":"Amed SK"},"player":{"name":"A. Yılmaz"},"type":"Goal","detail":"Normal Goal"},
           {"time":{"elapsed":30,"extra":null},"team":{"name":"Çorum FK"},"player":{"name":"B. Kaya"},"type":"Card","detail":"Yellow Card"},
           {"time":{"elapsed":45,"extra":2},"team":{"name":"Çorum FK"},"player":{"name":"C. Demir"},"type":"Goal","detail":"Penalty"},
           {"time":{"elapsed":60,"extra":null},"team":{"name":"Amed SK"},"player":{"name":null},"type":"Var","detail":"Goal cancelled"},
           {"time":{"elapsed":77,"extra":null},"team":{"name":"Amed SK"},"player":{"name":"D. Şahin"},"type":"Goal","detail":"Own Goal"},
           {"time":{"elapsed":80,"extra":null},"team":{"name":"Çorum FK"},"player":{"name":"B. Kaya"},"type":"Card","detail":"Red Card"},
           {"time":{"elapsed":85,"extra":null},"team":{"name":"Amed SK"},"player":{"name":"E. Can"},"type":"subst","detail":"Substitution 1"}]},
        {"fixture":{"id":1002,"date":"2026-12-16T20:00:00+03:00","status":{"short":"HT","elapsed":45,"extra":null}},
         "league":{"name":"La Liga","country":"Spain"},"teams":{"home":{"name":"Betis"},"away":{"name":"Real Madrid"}},"goals":{"home":0,"away":0}}]}""")

    @Test fun canliMacAyrintiliAyristirilir() {
        val m = FutbolApi.macBul(FutbolApi.maclar(canliAyrinti), "Amedspor - Çorum FK").single()
        val o = FutbolApi.macOzeti(m, true)
        assertEquals("Çorum FK", o.getString("ev_sahibi")); assertEquals("Amed SK", o.getString("deplasman"))
        assertEquals("Çorum FK 1 – 2 Amed SK", o.getString("skor"))
        assertEquals("90+3'", o.getString("dakika"))
        assertEquals("canlı oynanıyor", o.getString("durum"))
        val goller = o.getJSONArray("goller").let { d -> (0 until d.length()).joinToString(" | ") { d.getString(it) } }
        assertTrue(goller, goller.contains("12' A. Yılmaz (Amed SK)"))
        assertTrue(goller.contains("45+2' C. Demir (Çorum FK) — penaltıdan"))
        assertTrue(goller.contains("77' D. Şahin (Amed SK) — kendi kalesine"))
        val kart = o.getJSONArray("kartlar").let { d -> (0 until d.length()).joinToString(" | ") { d.getString(it) } }
        assertTrue(kart, kart.contains("30' B. Kaya (Çorum FK) — sarı kart") && kart.contains("80' B. Kaya (Çorum FK) — kırmızı kart"))
        assertTrue(o.getJSONArray("diger_olaylar").toString().contains("VAR: Goal cancelled"))
        assertTrue(!o.toString().contains("Substitution"))   // oyuncu değişikliği özet değil
    }

    @Test fun takimAdlariEslesir() {
        assertTrue(FutbolApi.esles("Amedspor", "Amed SK"))
        assertTrue(FutbolApi.esles("Çorumspor", "Çorum FK"))
        assertTrue(FutbolApi.esles("Başakşehir", "Istanbul Basaksehir"))
        assertTrue(FutbolApi.esles("Fenerbahçe", "Fenerbahce"))
        assertTrue(FutbolApi.esles("Beşiktaş", "Besiktas JK"))
        assertTrue(!FutbolApi.esles("Galatasaray", "Fenerbahce"))
        assertTrue(!FutbolApi.esles("FK", "Çorum FK"))           // genel ek tek başına eşleşmez
        assertEquals(listOf("Amedspor", "Çorum FK"), FutbolApi.takimParcalari("Amedspor ve Çorum FK"))
        assertEquals(listOf("Amedspor", "Çorum FK"), FutbolApi.takimParcalari("Amedspor – Çorum FK"))
    }

    @Test fun macBulunamazsaSkorUretilmez() {
        assertTrue(FutbolApi.macBul(FutbolApi.maclar(canliAyrinti), "Galatasaray").isEmpty())
        assertTrue(FutbolApi.macBul(FutbolApi.maclar(canliAyrinti), "").isEmpty())
        // İki takım verildiyse İKİSİ de eşleşmeli (yalnız biri tutan başka maç seçilmez)
        assertTrue(FutbolApi.macBul(FutbolApi.maclar(canliAyrinti), "Amedspor - Galatasaray").isEmpty())
    }

    @Test fun sonMacYalnizBitenlerdenEnYenisi() {
        fun m(id: Long, ev: String, dep: String, durum: String, tarih: String) = FutbolApi.Mac(id, "La Liga", "Spain", ev, dep, 2, 1, durum, 90, null, tarih, null)
        val l = listOf(
            m(1, "Real Madrid", "Sevilla", "FT", "2026-12-12T21:00:00+03:00"),
            m(2, "Getafe", "Real Madrid", "FT", "2026-12-05T21:00:00+03:00"),
            m(3, "Real Madrid", "Valencia", "NS", "2026-12-20T21:00:00+03:00"),
            m(4, "Real Madrid", "Betis", "PST", "2026-12-16T21:00:00+03:00"),
            m(5, "Real Madrid", "Girona", "2H", "2026-12-17T21:00:00+03:00"))
        assertEquals(1L, FutbolApi.sonMac(l, "Real Madrid")!!.id)
        assertEquals(2L, FutbolApi.sonMac(l, "Real Madrid - Getafe")!!.id)
        assertNull(FutbolApi.sonMac(l, "Real Madrid - Barcelona"))
        assertNull(FutbolApi.sonMac(emptyList(), "Real Madrid"))
    }

    @Test fun olayVerisiYoksaUydurulmaz() {
        val m = FutbolApi.maclar(canli).first()   // canli örneğinde "events" alanı yok
        val o = FutbolApi.macOzeti(m, true)
        assertTrue(o.getString("olaylar").contains("YOK"))
        assertTrue(!o.has("goller"))
    }

    @Test fun durumlarAyrilir() {
        assertEquals("devre_arasi", FutbolApi.durumTuru("HT"))
        assertEquals("bitti", FutbolApi.durumTuru("FT")); assertEquals("bitti", FutbolApi.durumTuru("PEN"))
        assertEquals("baslamadi", FutbolApi.durumTuru("NS"))
        assertEquals("ertelendi_iptal", FutbolApi.durumTuru("PST"))
        val bas = FutbolApi.maclar(JSONObject("""{"response":[{"fixture":{"id":5,"date":"2026-12-16T21:45:00+03:00",
            "status":{"short":"NS","elapsed":null}},"league":{"name":"Süper Lig","country":"Turkey"},
            "teams":{"home":{"name":"Galatasaray"},"away":{"name":"Göztepe"}},"goals":{"home":null,"away":null}}]}""")).single()
        val o = FutbolApi.macOzeti(bas, true)
        assertEquals("henüz başlamadı", o.getString("durum"))
        assertEquals("2026-12-16 21:45", o.getString("baslama"))
        assertTrue(!o.has("skor") && !o.has("dakika"))      // başlamamış maça skor yazılmaz
        val bitti = FutbolApi.maclar(JSONObject("""{"response":[{"fixture":{"id":6,"status":{"short":"FT","elapsed":90}},
            "league":{"country":"Turkey","name":"Süper Lig"},"teams":{"home":{"name":"A"},"away":{"name":"B"}},"goals":{"home":2,"away":0}}]}""")).single()
        val b = FutbolApi.macOzeti(bitti, false)
        assertEquals("maç bitti", b.getString("durum")); assertTrue(!b.has("dakika"))
    }

    @Test fun oncelikliLigler() {
        val l = FutbolApi.maclar(canliAyrinti)
        assertEquals(1, FutbolApi.oncelik(l[0]))          // 1. Lig
        assertNull(FutbolApi.oncelik(l[1]))               // La Liga listelenmez (takım sorulursa yine bulunur)
        val sl = FutbolApi.Mac(1, "Süper Lig", "Turkey", "A", "B", 0, 0, "NS", null, null, "", null)
        val ucl = FutbolApi.Mac(2, "UEFA Champions League", "World", "A", "B", 0, 0, "NS", null, null, "", null)
        assertEquals(0, FutbolApi.oncelik(sl)); assertTrue(FutbolApi.oncelik(ucl)!! >= 10)
    }

    @Test fun hataTurleriAyrilir() {
        assertEquals("ag", FutbolApi.hataTuru(null)!!.first)
        assertEquals("anahtar_gecersiz", FutbolApi.hataTuru(JSONObject("""{"errors":{"token":"Error/Missing application key."}}"""))!!.first)
        assertEquals("kota", FutbolApi.hataTuru(JSONObject("""{"errors":{"requests":"You have reached the request limit for the day"}}"""))!!.first)
        assertEquals("dakika_siniri", FutbolApi.hataTuru(JSONObject("""{"errors":{"rateLimit":"Too many requests"}}"""))!!.first)
        assertEquals("plan_kisiti", FutbolApi.hataTuru(JSONObject("""{"errors":{"plan":"Free plans do not have access to this season."}}"""))!!.first)
        assertEquals("sunucu", FutbolApi.hataTuru(JSONObject("""{"errors":{"http":"HTTP 503"}}"""))!!.first)
        assertEquals("anahtar_gecersiz", FutbolApi.hataTuru(JSONObject("""{"errors":{"http":"HTTP 403"}}"""))!!.first)
        assertNull(FutbolApi.hataTuru(canliAyrinti))
    }

    @Test fun anahtarYoksaAgaGidilmedenYedek() {
        val r = FutbolApi.sorgula("", "canli", "Amedspor")
        assertTrue(r.getBoolean("yedek_gerekli")); assertEquals("anahtar_yok", r.getString("neden_kodu"))
    }

    // ── Puan durumu / fikstür (26.12.2026: önceden web aramasına gidip "güvenilir sonuç bulamadım" diyordu)
    private val tablo = JSONObject("""{"errors":[],"response":[{"league":{"id":203,"season":2026,"standings":[[
        {"rank":2,"team":{"name":"Trabzonspor"},"points":34,"goalsDiff":21,"form":"GGGGM","all":{"played":16,"win":10,"draw":4,"lose":2,"goals":{"for":33,"against":12}}},
        {"rank":1,"team":{"name":"Galatasaray"},"points":39,"goalsDiff":18,"form":"WDWWD","all":{"played":16,"win":12,"draw":3,"lose":1,"goals":{"for":35,"against":17}}},
        {"rank":3,"team":{"name":""},"points":1,"all":{"played":1}}]]}}]}""")

    @Test fun puanTablosuSiraylaAyrisir() {
        val l = FutbolApi.puanTablosu(tablo)
        assertEquals(2, l.size)                       // adsız satır atlanır
        assertEquals("Galatasaray", l[0].takim); assertEquals(39, l[0].puan); assertEquals(16, l[0].o)
        assertEquals(12, l[0].g); assertEquals(18, l[0].av); assertEquals(35, l[0].atilan)
        val j = FutbolApi.siraJson(l[1])
        assertEquals(2, j.getInt("sira")); assertEquals(34, j.getInt("p")); assertEquals("GGGGM", j.getString("form"))
        assertTrue(FutbolApi.puanTablosu(JSONObject("""{"errors":[],"response":[]}""")).isEmpty())
    }

    @Test fun guncelSezonOkunur() {
        val j = JSONObject("""{"response":[{"league":{"id":203},"seasons":[{"year":2025,"current":false},{"year":2026,"current":true}]}]}""")
        assertEquals(2026, FutbolApi.guncelSezon(j))
        assertNull(FutbolApi.guncelSezon(JSONObject("""{"response":[{"seasons":[{"year":2025,"current":false}]}]}""")))
        assertNull(FutbolApi.guncelSezon(JSONObject("{}")))
    }

    @Test fun puanDurumuAnahtarsizYedek() {
        for (k in listOf("puan_durumu", "fikstur", "sonuclar")) {
            val r = FutbolApi.sorgula("", k, "")
            assertTrue(r.getBoolean("yedek_gerekli")); assertEquals("anahtar_yok", r.getString("neden_kodu"))
        }
    }
}
