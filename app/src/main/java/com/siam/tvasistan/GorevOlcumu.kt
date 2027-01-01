package com.siam.tvasistan

/**
 * GÖREV ÖLÇÜMÜ — her komut için TEK log satırı (yalnız log; davranış değiştirmez, Android'siz, birim testli).
 *
 *   TANI gorev kaynak=ses tur=bilgi sure_ms=5300 ilk_cevap_ms=1200 model_turu=2 arac=1 hata=0 engel=0
 *              araclar=internette_arastir:ok sonuc=tamam denetim=yok
 *
 * Amaç: aynı komut setini (bkz. TV_ASISTANI_AGENT_ARASTIRMASI_SONUCU.md, bölüm 6) her değişiklikten önce ve sonra
 * çalıştırıp başarı oranı, medyan/p95 süre ve yanlış başarı (denetim ihlali) sayısını `adb logcat | grep "TANI gorev"`
 * çıktısından hesaplamak. Kaynak fikir: OpenAI Agents SDK tracing, ADK callbacks — Kotlin'de en küçük karşılığı.
 */
object GorevOlcumu {

    /** Sistem testi için son görevlerin kısa kaydı (yalnız süre ve sonuç; komut içeriği TUTULMAZ). */
    data class Kayit(val kaynak: String, val sureMs: Long, val sonuc: String)
    private const val SON_KAC = 20
    private val sonGorevler = ArrayDeque<Kayit>()

    fun kaydet(k: Kayit) = synchronized(sonGorevler) {
        sonGorevler.addLast(k)
        while (sonGorevler.size > SON_KAC) sonGorevler.removeFirst()
    }

    fun sonKayitlar(): List<Kayit> = synchronized(sonGorevler) { sonGorevler.toList() }

    /** Çok adımlı ekran görevleri (görsel gezgin kullananlar). */
    private val GEZINME = setOf("ekranda_gorev", "gorev_yap", "youtube_oynat", "film_ac", "sayfada_oynat", "arama_sonucu")
    private val BILGI = setOf("internette_arastir", "internette_ara", "doviz_kuru", "hava_durumu", "saat_tarih", "mac_bilgisi", "film_oner", "film_bilgi")

    /** Komut türü: gezinme > bilgi > hizli > arac > sohbet. */
    fun tur(araclar: List<SozDenetcisi.AracKaydi>, hizli: Boolean): String = when {
        araclar.any { it.ad in GEZINME } -> "gezinme"
        araclar.any { it.ad in BILGI } -> "bilgi"
        hizli -> "hizli"
        araclar.isNotEmpty() -> "arac"
        else -> "sohbet"
    }

    private fun engellendi(a: SozDenetcisi.AracKaydi) = a.hata?.contains("ENGELLEN") == true

    /** Sonuç: denetim_ihlali > hata (eylem araçlarının hiçbiri başarılı değil) > tamam; araç yoksa yanit. */
    fun sonuc(araclar: List<SozDenetcisi.AracKaydi>, ihlal: SozDenetcisi.Ihlal?): String {
        if (ihlal != null) return "denetim_ihlali"
        if (araclar.isEmpty()) return "yanit"
        val eylem = araclar.filter { it.ad !in SozDenetcisi.OKUMA_ARACLARI }
        val bakilan = eylem.ifEmpty { araclar }
        return if (bakilan.any { it.basarili }) "tamam" else "hata"
    }

    fun satir(
        kaynak: String, sureMs: Long, ilkCevapMs: Long?, modelTuru: Int,
        araclar: List<SozDenetcisi.AracKaydi>, hizli: Boolean, ihlal: SozDenetcisi.Ihlal?,
    ): String {
        val liste = araclar.joinToString(",") { "${it.ad}:${if (it.basarili) "ok" else if (engellendi(it)) "engel" else "hata"}" }
        kaydet(Kayit(kaynak, sureMs, sonuc(araclar, ihlal)))
        return "TANI gorev kaynak=$kaynak tur=${tur(araclar, hizli)} sure_ms=$sureMs ilk_cevap_ms=${ilkCevapMs ?: "-"} " +
            "model_turu=$modelTuru arac=${araclar.size} hata=${araclar.count { !it.basarili && !engellendi(it) }} " +
            "engel=${araclar.count { engellendi(it) }} araclar=${liste.ifEmpty { "-" }} sonuc=${sonuc(araclar, ihlal)} " +
            "denetim=${when { ihlal == null -> "yok"; ihlal.ret -> "ret"; else -> "iddia" }}"
    }
}
