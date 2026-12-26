package com.siam.tvasistan

import java.util.Locale

/**
 * TV+ UYGULAMASININ KENDİ EKRAN KLAVYESİ (26.12.2026 TV fotoğrafı): Android klavyesi DEĞİL, uygulamanın çizdiği
 * 7 sütunlu harf ızgarası; ADB "input text" buraya ulaşmaz. Arama ekranı açılınca odak 'a' tuşundadır (sarı).
 * Jülide harfe giden tuş yolunu HESAPLAR (önce yukarı/aşağı, sonra sağ/sol, sonra tamam): ekrana bakmadan,
 * Gemini'ye sormadan yazar. Sonuç ayrıca OCR ile arama kutusundan doğrulanır (Araclar).
 * Alt satır (boşluk / çöp / sil) genişlikleri farklı olduğu için kullanılmaz: yalnız İLK KELİME yazılır.
 */
object TvPlusKlavye {
    val IZGARA = listOf("abcçdef", "gğhıijk", "lmnoöpq", "rsştuüv", "wxyz123", "4567890")
    private val TR = Locale("tr", "TR")
    const val EN_COK_HARF = 20

    /** Harfin ızgaradaki (satır, sütun) yeri; yoksa null. */
    fun konum(c: Char): Pair<Int, Int>? {
        IZGARA.forEachIndexed { r, satir -> val k = satir.indexOf(c); if (k >= 0) return r to k }
        return null
    }

    /** Yazılacak kısım: Türkçe küçük harf, İLK kelime, ızgarada olmayan karakterler atılır. */
    fun yazilacak(metin: String): String =
        metin.trim().lowercase(TR).split(Regex("\\s+")).firstOrNull().orEmpty()
            .filter { konum(it) != null }.take(EN_COK_HARF)

    /** 'a'dan başlayarak [metin]'i (yazilacak'tan geçmiş) yazan tuş adları: yukari / asagi / sol / sag / tamam. */
    fun yol(metin: String): List<String> {
        val l = mutableListOf<String>()
        var r = 0; var c = 0
        for (ch in metin) {
            val (hr, hc) = konum(ch) ?: continue
            repeat(kotlin.math.abs(hr - r)) { l += if (hr > r) "asagi" else "yukari" }
            repeat(kotlin.math.abs(hc - c)) { l += if (hc > c) "sag" else "sol" }
            l += "tamam"
            r = hr; c = hc
        }
        return l
    }

    /**
     * Kutudaki OCR yazısı boş mu? Uygulamanın İPUCU yazısı ("Film, dizi, program, oyuncu ara"; kısmi okunursa "Aa")
     * yazılmış metin DEĞİLDİR (26.12.2026 TV fotoğrafı: ipucu yazılmış sanılıyordu).
     */
    fun kutuBosMu(okunan: String): Boolean {
        val n = Uygulamalar.normal(okunan).replace(" ", "")
        return n.isEmpty() || n == "aa" || n.contains("oyuncuara") || n.startsWith("filmdizi") || n.contains("programoyuncu")
    }

    /** Kutuda okunan yazı istenen kelimeyi içeriyor mu (OCR ç/c, ı/i karışıklığına dayanıklı). */
    fun dogruYazildiMi(okunan: String, metin: String): Boolean {
        val o = Uygulamalar.normal(okunan).replace(" ", "")
        val m = Uygulamalar.normal(metin).replace(" ", "")
        return m.isNotEmpty() && o.contains(m)
    }

    /** Sarı odak kutusunun merkezi (ekran oranı 0..1) 'a' tuşunun yeri mi (ızgaranın sol üstü)? */
    fun odakAdaMi(x: Double, y: Double): Boolean = x in 0.12..0.23 && y in 0.14..0.25

    /**
     * Odağı 'a'ya götürmek için sıradaki tuş: "hazir" ('a'da), "yukari" (alt satırlarda), "sol" (ilk satırda sağda),
     * null (odak 'a'nın solunda/üstünde: kenar menü ya da arama kutusu — körlemesine basılmaz).
     * Yukarı yalnız ilk satırın ALTINDAYKEN, sol yalnız 'a'nın SAĞINDAYKEN: ızgaradan dışarı çıkılmaz.
     */
    fun odakYonu(x: Double, y: Double, genislik: Double = 0.0): String? = when {
        // Sarı çerçeve geniş ve ızgaranın üstündeyse odak ARAMA KUTUSUNDA: aşağı ile ızgaraya inilir (sol kenar menüye kaçırır)
        genislik > 0.15 && y < 0.14 -> "asagi"
        genislik > 0.15 -> null
        odakAdaMi(x, y) -> "hazir"
        y > 0.25 -> "yukari"
        y >= 0.14 && x > 0.23 -> "sol"
        else -> null
    }

    /**
     * ARAMA KUTUSUNU TEMİZLE (çöp tuşu): 'a'dan 6 aşağı alt satırın ilk tuşuna (boşluk), 1 sağ çöp kutusuna, tamam.
     * Yalnız bu sabit yol: ekrandaki başka hiçbir "sil" düğmesine erişmez (genel "sil" yasağı korunur).
     */
    val TEMIZLE_YOLU: List<String> = List(IZGARA.size) { "asagi" } + listOf("sag", "tamam")
}
