package com.siam.tvasistan

/**
 * ŞAKA (TEKRARLAMA) MODU KİLİDİ — mod YALNIZ kullanıcının son sözünde açık bir istek varsa açılır.
 * 13.12.2026: 11 Aralık'taki araç sadeleştirmesinden sonra mod "sohbet" adlı genel araçta kaldı; model sıradan
 * sohbette bu aracı çağırıp şaka modunu kullanıcı istemeden açtı ve komutları tekrar etti. Karar artık modelde değil,
 * kullanıcının söylediği yazıda. Android'siz, birim testli.
 */
object SakaModu {
    // Nesne zorunlu: "tekrar et" / "tekrar dene" tek başına (son işlemi tekrarla anlamında) modu AÇMAZ.
    private val NESNE = "(soylediklerimi|soyledigimi|soylediklerini|dediklerimi|dedigimi|ne dersem|her dedigimi|her soyledigimi|sozlerimi|beni)"
    private val ISTEK = Regex(
        "\\bsaka mod(u|unu|una)?\\b|" +
            "\\b$NESNE (aynen |aynisini |kelimesi kelimesine )?(tekrarla|tekrar et|tekrar edin|tekrar eder misin|tekrarlar misin|soyle|taklit et)\\b|" +
            "\\btaklit(ci)? (modu|modunu|et beni)\\b|\\bpapagan (modu|modunu|ol)\\b"
    )
    private val KAPAT = Regex("\\b(kapat|kapa|bitir|birak|durdur|cik|dur)\\b")

    /** Söz şaka modunu AÇMAyı mı istiyor? ("şaka modunu kapat" açma isteği değildir.) */
    fun istendiMi(metin: String): Boolean {
        val n = Uygulamalar.normal(metin)
        if (!ISTEK.containsMatchIn(n)) return false
        return !(n.contains("saka mod") && KAPAT.containsMatchIn(n))
    }

    const val DURUM_YAZISI = "Şaka modu AÇIK — kapatmak için \"şaka modunu kapat\""
}
