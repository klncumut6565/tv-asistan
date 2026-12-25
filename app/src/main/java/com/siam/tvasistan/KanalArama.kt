package com.siam.tvasistan

/**
 * KANALI RAKAMSIZ AÇMA (25.12.2026, TV'de denendi): Bu TV kanalları Android'in ortak veritabanına yazmıyor, ama canlı TV
 * uygulamasının arama sağlayıcısı (content://com.mediatek.wwtv.tvcenter.search/search_suggest_query/<sorgu>) ADB ile
 * sorgulanınca kanalı adresiyle veriyor: "atv" → ATV content://android.media.tv/channel/29361; "363" → ilk satır ATV.
 * "am start -d <adres>" Prime açıkken bile ATV'yi açtı. Rakam tuşlama (yutulan/çift rakam → 63, 3) gerekmez.
 * Bu sınıf yalnız ham çıktıyı ayrıştırır ve TAHMİNSİZ seçer. Android'siz, birim testli.
 */
object KanalArama {
    const val SAGLAYICI = "content://com.mediatek.wwtv.tvcenter.search/search_suggest_query/"
    val ADRES = Regex("^content://android\\.media\\.tv/channel/\\d{1,9}$")

    data class Sonuc(val ad: String, val adres: String)

    private val SATIR = Regex("suggest_text_1=(.*?), suggest_text_2=.*?suggest_intent_data=(content://android\\.media\\.tv/channel/\\d{1,9})")
    private val KALITE = Regex("\\b(hd|fhd|uhd|sd|4k)\\b")

    /** `content query` çıktısı → (ad, adres) listesi; kanal olmayan satırlar (giriş, passthrough) atılır. */
    fun coz(cikti: String): List<Sonuc> = cikti.lineSequence()
        .filter { it.trimStart().startsWith("Row:") }
        .mapNotNull { SATIR.find(it)?.let { m -> Sonuc(m.groupValues[1].trim(), m.groupValues[2]) } }
        .filter { it.ad.isNotEmpty() && it.ad != "NULL" }
        .toList()

    private fun anahtar(ad: String) = KanalHafizasi.anahtar(Uygulamalar.normal(ad).replace(KALITE, " ").trim())

    private val HD = Regex("\\b(hd|fhd|uhd)\\b")

    /**
     * Adı BİREBİR eşleşen kanal ("ATV"; "atv avrupa", "ATV SNG" değil). Aynı adlı birden çok kayıt (KANAL D HD + KANAL D)
     * aynı kanaldır: HER ZAMAN HD olan seçilir, diğeri yok sayılır (kullanıcı kararı, 25.12.2026); HD yoksa ilk kayıt.
     */
    fun adlaSec(l: List<Sonuc>, kanal: String): Sonuc? {
        val a = anahtar(kanal)
        if (a.length < 2) return null
        val es = l.filter { anahtar(it.ad) == a }.distinctBy { it.adres }
        return es.firstOrNull { HD.containsMatchIn(Uygulamalar.normal(it.ad)) } ?: es.firstOrNull()
    }

    /**
     * Numara araması: adında numara GEÇMEYEN satır numara eşleşmesidir ("363" → ATV; "E 363 M" ad eşleşmesi, seçilmez).
     * Tek değilse (ör. "3" birçok kanala uyar) null.
     */
    fun numarayaSec(l: List<Sonuc>, numara: String): Sonuc? {
        if (numara.isEmpty() || !numara.all { it.isDigit() }) return null
        return l.filter { !it.ad.contains(numara) }.distinctBy { it.adres }.singleOrNull()
    }
}
