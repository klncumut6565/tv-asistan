package com.siam.tvasistan

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * SÖZLEŞME TESTİ (Skill Doctor'daki "yapısal tarama" fikri). Kaynak kodu METİN olarak okur, hiçbir şey çalıştırmaz.
 *
 * Yakalanan hata türü: bir tarafta var olan bir şeyin öbür tarafta sessizce kaybolması. Örnek: v0.1.96'ya dönüşte
 * telefondaki "TV'yi güncelle" ve "Jülide'nin sesi" düğmeleri TV'de karşılıksız kaldı, kimse fark etmedi.
 *
 *  1. Her iç araç (eskiBildirimler) Araclar.calistir'de karşılanıyor; modele gösterilen her üst araç (bildirimler) ve islem
 *     değeri AracYonlendirici ile bir iç araca çevriliyor.
 *  2. Sistem talimatında adı geçen her araç ve islem gerçekten tanımlı; eski iç araç adları anılmıyor.
 *  3. Hızlı yolun ürettiği ve tekrar korumasında muaf tutulan araç adları tanımlı.
 *  4. Telefon sayfasının gönderdiği her olay TV'de karşılanıyor; TV'nin gönderdiği her olay telefonda dinleniyor.
 */
class SozlesmeTest {

    private fun dosya(yol: String): String {
        val adaylar = listOf(File(yol), File("app/$yol"), File("../$yol"))
        return (adaylar.firstOrNull { it.exists() } ?: error("Bulunamadı: $yol")).readText()
    }

    private fun kaynak(ad: String) = dosya("src/main/java/com/siam/tvasistan/$ad")

    private fun blok(s: String, bas: String, son: String): String {
        val i = s.indexOf(bas).also { assertTrue("'$bas' bulunamadı", it >= 0) }
        val j = s.indexOf(son, i + bas.length).also { assertTrue("'$son' bulunamadı", it >= 0) }
        return s.substring(i, j)
    }

    private fun bul(r: String, s: String, m: Set<RegexOption> = emptySet()) =
        Regex(r, m).findAll(s).map { it.groupValues[1] }.toSet()

    private val araclar by lazy { kaynak("Araclar.kt") }

    private fun adlar(l: org.json.JSONArray) = (0 until l.length()).map { l.getJSONObject(it).getString("name") }.toSet()

    /** Gemini'ye tanımlanan ÜST araçlar (modelin gördüğü). */
    private val tanimli by lazy { adlar(AracTanimi.bildirimler()) }

    /** İç (eski) araçlar: Araclar.calistir bunlarla çalışır, üst araçlar bunlara çevrilir. */
    private val ic by lazy { adlar(AracTanimi.eskiBildirimler()) }

    private fun farkYok(neyi: String, eksik: Set<String>) =
        assertTrue("$neyi: ${eksik.sorted()}", eksik.isEmpty())

    @Test fun araclarTanimVeDagitimEslesir() {
        val bas = araclar.indexOf("    fun calistir(")
        assertTrue(bas >= 0)
        val sonra = araclar.substring(bas + 10)
        // calistir iki parçalı (kısa sarmalayıcı + asıl dağıtım): ikisini de kapsa, sonraki BAŞKA fonksiyonda dur
        val son = Regex("""\n {4}(private )?fun (?!calistir)""").find(sonra)?.range?.first ?: sonra.length
        val dagitim = bul("""^\s+"([a-z_]+)"(?:, "[a-z_]+")* ->""", sonra.substring(0, son), setOf(RegexOption.MULTILINE))

        assertTrue("İç araç listesi okunamadı (${ic.size})", ic.size >= 40)
        farkYok("İç araç tanımlı ama calistir'de KARŞILIĞI YOK", ic - dagitim)
        farkYok("calistir'de var ama iç araç olarak TANIMLI DEĞİL", dagitim - ic)
    }

    @Test fun ustAraclarYonlendiriciyleEslesir() {
        farkYok("Modele tanımlı ama yönlendiricide YOK", tanimli - AracYonlendirici.UST_ARACLAR)
        farkYok("Yönlendiricide var ama modele TANIMLI DEĞİL", AracYonlendirici.UST_ARACLAR - tanimli)
        assertTrue("Model az araç görmeli (${tanimli.size})", tanimli.size <= 16)
        // Her üst aracın islem seçenekleri yönlendiricinin bildiği islem listesiyle aynı
        val l = AracTanimi.bildirimler()
        for (i in 0 until l.length()) {
            val f = l.getJSONObject(i)
            val ad = f.getString("name")
            val bilinen = AracYonlendirici.ISLEMLER[ad] ?: continue
            val sec = f.getJSONObject("parameters").getJSONObject("properties").getJSONObject("islem").getJSONArray("enum")
            val tanimdaki = (0 until sec.length()).map { sec.getString(it) }.toSet()
            farkYok("$ad: tanımda olup yönlendiricide olmayan islem", tanimdaki - bilinen.toSet())
            farkYok("$ad: yönlendiricide olup tanımda olmayan islem", bilinen.toSet() - tanimdaki)
        }
    }

    @Test fun herCeviriIcAracaGider() {
        val hedefler = mutableSetOf<String>()
        val ornek = org.json.JSONObject().put("sorgu", "x").put("ad", "x").put("hedef", "x").put("metin", "x").put("kanal", "x")
        for ((ust, islemler) in AracYonlendirici.ISLEMLER) for (islem in islemler) {
            val c = AracYonlendirici.cevir(ust, org.json.JSONObject(ornek.toString()).put("islem", islem)) { AracYonlendirici.Baglam.DIGER }
            assertTrue("$ust($islem) çevrilemedi", c.ad != AracYonlendirici.GECERSIZ)
            hedefler += c.ad
        }
        for (b in AracYonlendirici.Baglam.values()) for (p in listOf("", "YouTube", "Spotify", "tarayıcı", "Prime Video"))
            for (t in listOf("", "film", "muzik")) for (s in listOf(false, true)) for (fr in listOf(false, true)) {
                val a = org.json.JSONObject().put("sorgu", "x").put("platform", p).put("tur", t).put("sadece_ara", s).put("fragman", fr)
                hedefler += AracYonlendirici.cevir("icerik", a) { b }.ad
            }
        for (ad in listOf("gorev", "imlec", "ses", "medya")) hedefler += AracYonlendirici.cevir(ad, ornek) { AracYonlendirici.Baglam.DIGER }.ad
        farkYok("Üst araç OLMAYAN iç araca çevriliyor", hedefler - ic)
        // Modelin artık ulaşamadığı iç araçlar bilerek bu kadar (yenisi eklenirse burada görünür)
        farkYok("Hiçbir üst araçtan ulaşılamayan iç araç", ic - hedefler - setOf("icerik_ara", "abonelikte_ara", "ekranda_gorev"))
    }

    @Test fun talimattakiAraclarVar() {
        val talimat = blok(araclar, "fun talimatMetni", "\"\"\".trim()")
        val anilan = bul("""\b([a-z]+(?:_[a-z]+)*)\(""", talimat)
        assertTrue("Talimatta araç adı okunamadı (${anilan.size})", anilan.size >= 10)
        farkYok("Sistem talimatı OLMAYAN araçları anıyor", anilan - tanimli)
        // "ekran(islem=tikla)" gibi anılan her islem o araçta gerçekten var
        val yanlis = Regex("""\b([a-z]+)\(islem=([a-z_]+)""").findAll(talimat)
            .map { it.groupValues[1] to it.groupValues[2] }
            .filter { (ad, islem) -> islem !in AracYonlendirici.ISLEMLER[ad].orEmpty() }
            .map { "${it.first}(islem=${it.second})" }.toSet()
        farkYok("Talimatta olmayan islem", yanlis)
        // Eski iç araç adları talimatta anılmamalı (model onları göremez)
        farkYok("Talimat ESKİ araç adı anıyor", bul("""\b([a-z]+(?:_[a-z]+)+)\b""", talimat).intersect(ic - tanimli - AracYonlendirici.ISLEMLER.values.flatten().toSet()))
    }

    @Test fun hizliYolVeKorumaAdlariVar() {
        val hizli = bul("""Komut\("([a-z_]+)"""", kaynak("HizliKomut.kt"))
        assertTrue(hizli.isNotEmpty())
        farkYok("Hızlı yol OLMAYAN aracı çağırıyor", hizli - ic)
        farkYok("Tekrar korumasında muaf tutulan ad araç değil (eski ad?)", AracKorumasi.MUAF - ic)
    }

    @Test fun telefonVeTvMesajlariEslesir() {
        val web = dosya("web/index.html")
        val telefonGonderir = bul("""tvyeGonder\("([a-z_]+)"""", web) + bul("""kanalGonder\("([a-z_]+)"""", web) +
            bul("""\.send\(\{ type: "broadcast", event: "([a-z_]+)"""", web)
        var telefonDinler = bul("""\.on\("broadcast", \{ event: "([a-z_]+)"""", web)
        Regex("""\[((?:"[a-z_]+",?\s*)+)]\.forEach\(\(e\) => \w+\.on\("broadcast"""").findAll(web).forEach { m ->
            telefonDinler = telefonDinler + bul(""""([a-z_]+)"""", m.groupValues[1])
        }

        val kopru = kaynak("TelefonKoprusu.kt")
        val servis = kaynak("AsistanServisi.kt")
        val tvKarsilar = bul(""""([a-z_]+)" ->""", blok(kopru, "override fun onMessage", "\"phx_reply\"")) +
            bul(""""([a-z_]+)" ->""", blok(servis, "olayGeldi = { olay, yuk ->", "ekranAcik ="))
        val tvGonderir = bul("""olayGonder\("([a-z_]+)"""", kopru + servis) +
            bul("""put\("event", "([a-z_]+)"\)""", kopru) - setOf("heartbeat", "phx_join", "broadcast")

        assertTrue("Telefon olayları okunamadı (${telefonGonderir.size})", telefonGonderir.size >= 6)
        assertTrue("TV olayları okunamadı (${tvGonderir.size})", tvGonderir.size >= 4)
        farkYok("Telefon gönderiyor ama TV KARŞILAMIYOR (düğme sessizce çalışmaz)", telefonGonderir - tvKarsilar)
        farkYok("TV gönderiyor ama telefon DİNLEMİYOR", tvGonderir - telefonDinler)
    }
}
