package com.siam.tvasistan

import org.json.JSONObject

/**
 * HIZLI YOL — "anla" adımı, LLM'siz.
 *
 * Basit ve kalıbı belli komutları ("ATV'yi aç", "HDMI 1'e geç", "sonraki kanal", "sesi kıs",
 * "duraklat") yazıya dökülmüş kullanıcı sözünden doğrudan araç çağrısına çevirir.
 *
 * Kurallar:
 *  - Kalıplar cümlenin TAMAMIYLA eşleşmeli (^…$). "ATV'yi açma", "ATV açık mı" eşleşmez.
 *  - Belirsiz sözler bilerek dışarıda: "sesi aç" (sesi mi yükselt, sessizi mi kaldır?),
 *    "devam et" (konuşmaya mı devam?), "dur", "kapat", TV'yi kapatma (onay ister).
 *  - Eşleşmeyen her şey eskisi gibi Gemini'ye kalır.
 */
object HizliKomut {

    data class Komut(val arac: String, val args: JSONObject) {
        override fun toString() = "$arac $args"
    }

    private val HITAP = Regex("^((hey|hay|ey) )?(julide|culide|julida)( |$)")
    private val NEZAKET = Regex("( (lutfen|hadi|bakalim|misin|musun|abla|canim))+$")

    /** Söz başındaki anlam taşımayan sözler. "yok/hayır/değil" BİLEREK yok: düzeltme cümlesi Gemini'ye kalmalı. */
    private val DOLGU = Regex("^((e{2,}|i{2,}|h?m{2,}|sey|simdi|tamam|peki|hadi|haydi|bir de) )+")

    private const val AC = "(ac|acar|acsana|acin|acabilir)"
    private const val GEC = "(gec|gecer|gecsene|gecin|gecebilir)"

    /** Söylenen biçim → kanal_ac'a verilecek ad. Yalnızca bilinen kanallar; uygulama adlarıyla karışmasın. */
    private val KANALLAR: Map<String, String> = linkedMapOf(
        "atv" to "ATV", "a tv" to "ATV",
        "show tv" to "Show TV", "show" to "Show TV",
        "kanal d" to "Kanal D", "kanal de" to "Kanal D", "kanalde" to "Kanal D",
        "star tv" to "Star", "star" to "Star",
        "now tv" to "NOW", "now" to "NOW", "fox tv" to "NOW", "fox" to "NOW",
        "tv8" to "TV8", "tv 8" to "TV8", "tv sekiz" to "TV8",
        "tv8 bucuk" to "TV8,5", "tv 8 bucuk" to "TV8,5",
        "trt 1" to "TRT 1", "trt1" to "TRT 1", "trt bir" to "TRT 1",
        "trt 2" to "TRT 2", "trt iki" to "TRT 2",
        "trt haber" to "TRT Haber", "trt spor" to "TRT Spor", "trt cocuk" to "TRT Çocuk",
        "trt belgesel" to "TRT Belgesel", "trt muzik" to "TRT Müzik",
        "haberturk" to "Habertürk", "cnn turk" to "CNN Türk", "ntv" to "NTV",
        "tv100" to "TV100", "tv 100" to "TV100",
        "beyaz tv" to "Beyaz TV", "teve2" to "teve2", "teve 2" to "teve2",
        "kanal 7" to "Kanal 7", "a haber" to "A Haber", "a spor" to "A Spor",
        "halk tv" to "Halk TV", "sozcu tv" to "Sözcü TV", "tgrt haber" to "TGRT Haber",
        "ekol tv" to "Ekol TV", "dmax" to "DMAX", "tlc" to "TLC", "360" to "360",
    )

    private val KANAL_ADI: Regex by lazy {
        val secenekler = KANALLAR.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
        Regex("^($secenekler)( kanal(i|ini|ina|a)?)?( ?(y|n)?[iuea])? ($AC|$GEC)$")
    }
    private val KANAL_NO = Regex("^(\\d{1,4}) ((inci|nci|unci|uncu|ncu) )?kanal(i|a)? ($AC|$GEC)$")

    private val CANLI_TV = Regex("^(televizyon(u|a)?|tv ?(yi|ye|i|e)?|canli tv ?(yi|ye|i|e)?|canli yayin(a|i)?|kanallar(a|i)?|antene?) ($AC|$GEC|don|donelim|dön)$")
    private val SONRAKI_KANAL = Regex("^(((bir )?sonraki|ileriki) kanal(a)?( ($GEC|$AC))?|kanal(i)? (yukari|ileri))$")
    private val ONCEKI_KANAL = Regex("^((bir )?onceki kanal(a)?( ($GEC|$AC|don))?|kanal(i)? (asagi|geri))$")

    private val SES_ARTIR = Regex("^ses(i)?( (biraz|bir tik|az|biraz daha))? (artir(ir)?|yukselt(ir)?|yukari al|yukari)$")
    private val SES_AZALT = Regex("^ses(i)?( (biraz|bir tik|az|biraz daha))? (azalt(ir)?|kis(ar)?|dusur(ur)?|alcalt(ir)?|asagi al|asagi)$")
    private val SESSIZ = Regex("^(sessize al|sesi kapat|sesi kes)$")
    /** "ses seviyesini 17 yap", "sesi 13'e getir", "ses 20 olsun": TV'nin kendi ses kademesi (yüzde değil). */
    private val SES_SEVIYE = Regex("^ses(i|in)?( seviye(si|sini)?)? (\\d{1,3})( (e|a|ye|ya|e kadar|a kadar))? (yap|ayarla|olsun|getir|al|cek|ver)$")

    private const val MEDYA_NESNE = "((videoyu|filmi|diziyi|sarkiyi|muzigi|yayini) )?"
    private val DURAKLAT = Regex("^$MEDYA_NESNE(duraklat(ir)?|durdur(ur)?)$")
    private val OYNAT = Regex("^(${MEDYA_NESNE}oynat|(videoyu|filmi|diziyi|sarkiyi|muzigi) (devam ettir|baslat)|videoya devam et)$")
    private val ILERI_SAR = Regex("^(biraz )?ileri sar$")
    private val GERI_SAR = Regex("^(biraz )?geri sar$")

    private val HDMI = Regex("^hdmi ?(1|2|3|4|bir|iki|uc|dort|dord)( ?(e|ye|a|ya|ine|ina|i|yi|u))? ((girisine|girise|kaynagina) )?($GEC|$AC)$")
    private val SAYI = mapOf("bir" to "1", "iki" to "2", "uc" to "3", "dort" to "4", "dord" to "4")

    /** Bilinen kanalların asıl adları (arka planda kanal adresi öğrenmek için). */
    fun bilinenKanalAdlari(): Set<String> = KANALLAR.values.toSet()

    /** Söylenen ad bilinen bir kanalsa asıl adı ("kanal de" → "Kanal D"); değilse null. */
    fun kanonikKanalAdi(ad: String): String? {
        val a = KanalHafizasi.anahtar(ad)
        return KANALLAR.entries.firstOrNull { KanalHafizasi.anahtar(it.key) == a }?.value
    }

    /** Ad, bilinen bir kanal adı mı ("trt 1", "TV8", "Kanal 7")? */
    fun bilinenKanalMi(ad: String): Boolean {
        val a = KanalHafizasi.anahtar(ad)
        return a.isNotEmpty() && KANALLAR.keys.any { KanalHafizasi.anahtar(it) == a }
    }

    /** "Fox TV" ve "NOW" aynı kanaldır: bilinen adlar tek ada indirilip karşılaştırma anahtarı üretilir. */
    private fun kanalKimligi(ad: String): String {
        val a = KanalHafizasi.anahtar(ad)
        val bilinen = KANALLAR.entries.firstOrNull { KanalHafizasi.anahtar(it.key) == a }?.value
        return if (bilinen != null) KanalHafizasi.anahtar(bilinen) else a
    }

    /**
     * Yerelde yapılan iş ile modelin istediği iş AYNI mı? ("ATV'yi aç… yok, TRT 1'i aç": yerel ATV, model TRT 1 → farklı.)
     * Yalnız AÇIKÇA farklı olanlar farklı sayılır; belirsizler (ör. yerel "azalt", model "seviye 10") eskisi gibi aynı kabul
     * edilir ki ses/kanal iki kez değişmesin.
     */
    fun ayniIstek(arac: String, yerel: JSONObject, model: JSONObject): Boolean = when (arac) {
        "kanal_ac" -> model.optString("kanal").isBlank() || kanalKimligi(yerel.optString("kanal")) == kanalKimligi(model.optString("kanal"))
        "kaynak_degistir" -> {
            fun giris(a: JSONObject) = Uygulamalar.normal(a.optString("kaynak")).replace(" ", "")
            giris(model).isEmpty() || giris(yerel) == giris(model)
        }
        "kanal_degistir" -> model.optString("yon").isBlank() || yerel.optString("yon") == model.optString("yon")
        "medya" -> !(yerel.optString("islem") to model.optString("islem")).let { (y, m) ->
            (y == "duraklat" && m == "oynat") || (y == "oynat" && m in setOf("duraklat", "durdur")) ||
                (y == "ileri_sar" && m == "geri_sar") || (y == "geri_sar" && m == "ileri_sar")
        }
        "ses" -> {
            val y = yerel.optString("islem")
            val m = model.optString("islem")
            val kesin = setOf("seviye", "ayarla")
            when {
                y in kesin && m in kesin -> yerel.optInt("seviye") == model.optInt("seviye")
                y == "artir" -> m != "azalt" && m != "sessiz"
                y == "azalt" -> m != "artir" && m != "sessiz"
                y == "sessiz" -> m != "artir" && m != "sesi_ac"
                else -> true
            }
        }
        else -> true
    }

    /** "Maç sonuçlarını aç / canlı skoru göster": beIN canlı skor sayfası TV tarayıcısında, Gemini beklenmeden. */
    const val CANLI_SKOR_ADRESI = "https://beinsports.com.tr/canli-skor"

    // "sonuç" tek başına YETMEZ (tarayıcıda "sonuçları göster" Google sonuçlarını listeler): önünde maç/futbol/lig olmalı
    // ya da doğrudan "skor" geçmeli. Fiil zorunlu (aç/göster/getir): "hangi maçlar var", "kaç kaç" soruları buraya GELMEZ.
    private val MAC_SONUCLARI = Regex(
        "^((bugun(ku(n)?)?|bu (gece|aksam)(ki)?|guncel|son) )?((oynanan|oynayan|biten) )?" +
            "(((mac|maclar|maclarin|futbol|lig|super lig) (sonuc(u|unu|lar|lari|larini)?))|((canli )?skor(u|lar|lari|larini)?))" +
            "( (sayfasini|sayfasi|ekranini|tablosunu|listesini))? ($AC|goster|gosterir|gostersene|getir)$"
    )

    private val KANAL_LISTESI = Regex("^(kayitli |ogrendigin )?kanal(lar|lari|larin)?( listesi| listesini| listeni| listeyi)? (goster|gosterir|gostersene|ac|listele|getir)$")

    /** Sözün normalleştirilmiş, hitap ve nezaket ekleri atılmış hali. Testlerde de kullanılır. */
    fun sadelestir(metin: String): String {
        var n = Uygulamalar.normal(metin)
        n = n.replace(HITAP, "").trim()
        n = n.replace(NEZAKET, "").trim()
        return n
    }

    /** Söz basit bir komutsa araç çağrısı, değilse null (→ karar Gemini'ye kalır). */
    fun coz(metin: String): Komut? {
        // "4. kanalda Show TV var", "TRT 1 birinci kanalda" → kanalı numarasıyla hafızaya al
        KanalHafizasi.kayitCumlesi(metin)?.let { (ad, no) ->
            return Komut("kanal_kaydet", JSONObject().put("kanal", ad).put("numara", no))
        }
        val ham = sadelestir(metin)
        // "şimdi sesi kıs", "tamam Jülide ATV'yi aç" → dolgu (ve arkasındaki hitap) atılır
        val n = ham.replace(DOLGU, "").replace(HITAP, "").replace(DOLGU, "").trim()
        if (n.isEmpty() || n.length > 40) return null
        // "Televizyonu aç", "TV'yi aç", "canlı TV'ye geç": uygulamadayken TV'nin KENDİ yayınına dön ("TV+'ı aç" kutudur, hariç)
        if (CANLI_TV.matches(n) && !KutuModu.tvplusMu(metin)) return Komut("canli_tv_ac", JSONObject())
        val k = kalip(n) ?: return null
        // "tamam oynat" Jülide'nin sorusuna cevap olabilir (hangi içerik?) → medya komutunda dolgu varsa Gemini karar versin
        return if (k.arac == "medya" && n != ham) null else k
    }

    /** "Arama kutusunu temizle", "aramayı temizle", "yazıyı sil" → yalnız arama kutusu temizlenir (başka silme yok). */
    private val ARAMA_TEMIZLE = Regex("^(arama kutusunu|arama kutusundaki yaziyi|arama cubugunu|aramayi|yaziyi|kutuyu|arama yazisini) (temizle|sil|bosalt)$")

    private fun kalip(n: String): Komut? {
        if (ARAMA_TEMIZLE.matches(n)) return Komut("arama_temizle", JSONObject())
        if (KANAL_LISTESI.matches(n)) return Komut("kanal_listesi", JSONObject().put("islem", "goster"))
        if (MAC_SONUCLARI.matches(n)) return Komut("url_ac", JSONObject().put("url", CANLI_SKOR_ADRESI))

        HDMI.find(n)?.let { m ->
            val no = m.groupValues[1].let { SAYI[it] ?: it }
            return Komut("kaynak_degistir", JSONObject().put("kaynak", "HDMI $no"))
        }
        KANAL_NO.find(n)?.let { m ->
            return Komut("kanal_ac", JSONObject().put("kanal", m.groupValues[1]))
        }
        KANAL_ADI.find(n)?.let { m ->
            val ad = KANALLAR[m.groupValues[1]] ?: return null
            return Komut("kanal_ac", JSONObject().put("kanal", ad))
        }
        if (SONRAKI_KANAL.matches(n)) return Komut("kanal_degistir", JSONObject().put("yon", "sonraki").put("adet", 1))
        if (ONCEKI_KANAL.matches(n)) return Komut("kanal_degistir", JSONObject().put("yon", "onceki").put("adet", 1))
        if (SESSIZ.matches(n)) return Komut("ses", JSONObject().put("islem", "sessiz"))
        SES_SEVIYE.find(n)?.let { m ->
            return Komut("ses", JSONObject().put("islem", "seviye").put("seviye", m.groupValues[4].toInt().coerceIn(0, 100)))
        }
        if (SES_ARTIR.matches(n)) return Komut("ses", JSONObject().put("islem", "artir").put("seviye", 2))
        if (SES_AZALT.matches(n)) return Komut("ses", JSONObject().put("islem", "azalt").put("seviye", 2))
        if (DURAKLAT.matches(n)) return Komut("medya", JSONObject().put("islem", "duraklat"))
        if (OYNAT.matches(n)) return Komut("medya", JSONObject().put("islem", "oynat"))
        if (ILERI_SAR.matches(n)) return Komut("medya", JSONObject().put("islem", "ileri_sar"))
        if (GERI_SAR.matches(n)) return Komut("medya", JSONObject().put("islem", "geri_sar"))
        return null
    }
}
