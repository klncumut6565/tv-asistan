package com.siam.tvasistan

/**
 * PROFİL EKRANINDA YEREL HIZLI YOL (24.12.2026): "Kim izliyor?" ekranı ve profil adları ekranda YAZI olarak durur; yerel
 * OCR okur, odak yön tuşlarıyla ada götürülür. Gemini çağrısı yok. KURAL: yalnız EMİN olunca; aksi halde çağıran bugünkü
 * Gemini'li yola döner. Tamam'dan ÖNCE odaktaki yazı aranan adla TAM eşleşmeli (Çocuklar / Profil ekle seçilemez).
 * Koordinatlar ekran oranıdır (0..1). Android'siz, birim testli.
 */
object ProfilHizli {
    data class Yazi(val metin: String, val x0: Double, val y0: Double, val x1: Double, val y1: Double) {
        val cx get() = (x0 + x1) / 2
        val cy get() = (y0 + y1) / 2
    }

    private val BASLIK = Regex("\\bkim izliyor\\b|\\bwho s watching\\b|\\bwhos watching\\b|\\bprofil(inizi|ini)? sec|\\bwho is watching\\b")

    /**
     * Açık uygulamaya göre görsel gezgine verilecek TERCİH EDİLEN profil (27.12.2026 talimat denetimi: TV+'ta
     * YouTube profili veriliyordu). TV+ → tvplus, Prime (amazon) → prime, diğerleri → youtube.
     */
    fun tercihEdilen(paket: String?, prime: String, youtube: String, tvplus: String): String = when {
        paket == Uygulamalar.TVPLUS_PAKET -> tvplus
        paket?.contains("amazon", true) == true -> prime
        else -> youtube
    }

    /** Ekranda profil seçim başlığı var mı? */
    fun profilEkraniMi(l: List<Yazi>): Boolean = l.any { BASLIK.containsMatchIn(Uygulamalar.normal(it.metin)) }

    /** Aranan profil adının yazısı: TEK ve TAM (normalize) eşleşme olmalı; birden çok ya da hiç yoksa null. */
    fun hedef(l: List<Yazi>, ad: String): Yazi? {
        val a = Uygulamalar.normal(ad)
        if (a.isEmpty()) return null
        val es = l.filter { Uygulamalar.normal(it.metin) == a }
        return es.singleOrNull()
    }

    /** Odak kutusu hedef adı kapsıyor mu (ad çoğu zaman simgenin ALTINDA: kutu + yüksekliğinin %60'ı aşağı pay). */
    fun odakHedefte(k: PrimeKart.Kutu, h: Yazi): Boolean {
        val pay = (k.y1 - k.y0) * 0.6
        return h.cx in (k.x0 - 0.01)..(k.x1 + 0.01) && h.cy in (k.y0 - 0.02)..(k.y1 + pay)
    }

    /** Hedefe giden tuş; odak zaten hedefteyse null. */
    fun tus(k: PrimeKart.Kutu, h: Yazi): String? = when {
        odakHedefte(k, h) -> null
        h.cx > k.x1 -> "sag"
        h.cx < k.x0 -> "sol"
        h.cy > k.y1 -> "asagi"
        else -> "yukari"
    }

    /**
     * TV+ profil satırı: hedef adla AYNI hizadaki ad yazıları (rozetler "Ana Profil"/"Çocuk" biraz aşağıda, alınmaz).
     * Soldan sağa sıralı.
     */
    fun satirAdlari(l: List<Yazi>, hedef: Yazi): List<Yazi> =
        l.filter { kotlin.math.abs(it.cy - hedef.cy) < 0.02 && Uygulamalar.normal(it.metin).isNotEmpty() }.sortedBy { it.cx }

    /** Seçilemeyecek profil yazıları (TV+): profil ekle / düzenle. */
    fun secilemezMi(ad: String): Boolean = Regex("profil ekle|ekle|duzenle|add profile|edit").containsMatchIn(Uygulamalar.normal(ad))

    /**
     * Sarı odak halkası hangi profilde? [sarilar]: ad → simgesindeki sarı piksel sayısı. Simgeler de sarı olabildiği için
     * (TV+ maskotu) karar yalnız açık farkla: en çok sarı ≥ [enAz] ve ikinciden en az %40 fazla; değilse null (emin değil).
     */
    fun odaktakiProfil(sarilar: Map<String, Int>, enAz: Int = 150): String? {
        val s = sarilar.entries.sortedByDescending { it.value }
        val ilk = s.firstOrNull() ?: return null
        if (ilk.value < enAz) return null
        val ikinci = s.getOrNull(1)?.value ?: 0
        return if (ilk.value >= ikinci * 1.4) ilk.key else null
    }

    /** Odak [odakX]'teki profilden hedef [hedefX]'e giden tuş; aynı yerdeyse null. */
    fun yatayTus(odakX: Double, hedefX: Double): String? = when {
        kotlin.math.abs(odakX - hedefX) < 0.02 -> null
        hedefX > odakX -> "sag"
        else -> "sol"
    }

    /** Odak kutusunun (aşağı paylı) içinden okunan yazılarda aranan ad TAM olarak var mı? Tamam'dan önceki son kontrol. */
    fun odaktaAdVar(odakYazilari: List<String>, ad: String): Boolean {
        val a = Uygulamalar.normal(ad)
        return a.isNotEmpty() && odakYazilari.any { Uygulamalar.normal(it) == a }
    }
}
