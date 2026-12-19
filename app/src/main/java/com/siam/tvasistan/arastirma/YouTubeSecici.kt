package com.siam.tvasistan.arastirma

import com.siam.tvasistan.arastirma.YouTubeBulucu.Video
import java.text.Normalizer
import java.util.Locale

/**
 * YouTube arama sonuçlarından İSTEĞE EN UYGUN videoyu seçer (ilk sonucu körlemesine açmaz).
 * Saf Kotlin (birim testli). Puan: sorgudaki anlamlı kelimelerin başlık+kanalda bulunma oranı, istenen içerik türü
 * (özet / tam maç / canlı), istenmeyen türler (tepki, oyun, cover…), resmî kanal ve süre uyumu.
 * Ayrıca YouTube "Kim izliyor?" profil kuralı.
 */
object YouTubeSecici {
    class Aday(val video: Video, val sira: Int, val puan: Int, val kapsam: Double, val gerekce: String) {
        /** Kendiliğinden açılacak kadar güvenilir: sorgunun anlamlı kelimelerinin çoğu var ve puan yeterli. */
        val guvenli get() = kapsam >= 0.75 && puan >= 50
    }

    private val TR = Locale("tr", "TR")

    fun normal(s: String): String {
        val k = s.lowercase(TR).replace('ı', 'i').replace('ş', 's').replace('ğ', 'g')
            .replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')
        return Normalizer.normalize(k, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
    }

    /** Sorgunun içerik türü kelimeleri (anlamlı kelime sayılmaz, tür sinyali olarak kullanılır). */
    private val TUR_KELIMELERI = setOf(
        "mac", "ozet", "ozeti", "ozetleri", "highlights", "highlight", "genis", "tam", "full", "match", "canli", "live",
        "izle", "ac", "oynat", "cal", "video", "videosu", "youtube", "youtubedan", "youtubeda", "dinle", "sarki", "sarkisi",
        "klip", "klibi", "resmi", "official", "ve", "ile", "vs", "de", "da", "bir", "en", "son", "yeni",
    )
    private val OZET = Regex("\\b(ozet|ozeti|ozetleri|highlights?|genis ozet|extended)\\b")
    private val TAM_MAC = Regex("\\b(full match|tam mac|macin tamami|full game|90 dakika)\\b")
    private val CANLI = Regex("\\b(canli|live|canli yayin)\\b")
    private val ISTENMEYEN = Regex("\\b(reaction|tepki|react|gameplay|fifa|pes|efootball|simulation|simulasyon|cover|karaoke|" +
        "parody|parodi|tahmin|prediction|preview|on izleme|analiz|yorum|shorts?)\\b")
    private val RESMI_KANAL = Regex("\\b(bein|laliga|la liga|uefa|fifa tv|trt spor|tabii|s sport|exxen spor|tivibu spor|" +
        "premier league|bundesliga|serie a|ligue 1|super lig|tff|official|resmi|vevo|topic)\\b")

    private fun kelimeler(s: String) = normal(s).split(' ').filter { it.length >= 2 }

    fun sirala(sorgu: String, videolar: List<Video>): List<Aday> {
        val q = normal(sorgu)
        val anlamli = kelimeler(sorgu).filter { it !in TUR_KELIMELERI }.distinct()
        val ozetIstendi = OZET.containsMatchIn(q)
        val tamMacIstendi = TAM_MAC.containsMatchIn(q)
        val canliIstendi = CANLI.containsMatchIn(q)
        val istenmeyenSorguda = ISTENMEYEN.containsMatchIn(q)
        return videolar.mapIndexed { i, v ->
            val b = normal(v.baslik)
            val k = normal(v.kanal.orEmpty())
            val metin = " $b $k "
            val bulunan = anlamli.count { w -> metin.contains(" $w") }   // kelime başı eşleşmesi ("madrid" ↔ "madrid'in")
            val kapsam = if (anlamli.isEmpty()) 1.0 else bulunan.toDouble() / anlamli.size
            var puan = (kapsam * 60).toInt()
            val g = mutableListOf("kelime ${bulunan}/${anlamli.size}")
            if (ozetIstendi) {
                if (OZET.containsMatchIn(b)) { puan += 20; g += "özet" }
                if (TAM_MAC.containsMatchIn(b)) { puan -= 30; g += "tam maç (özet istendi)" }
                v.sureSn?.let { if (it in 120..1800) { puan += 5; g += "özet süresi" } else if (it > 3600) { puan -= 15; g += "çok uzun" } }
            }
            if (tamMacIstendi) {
                if (TAM_MAC.containsMatchIn(b) || (v.sureSn ?: 0) > 4800) { puan += 20; g += "tam maç" }
                if (OZET.containsMatchIn(b)) { puan -= 15; g += "özet (tam maç istendi)" }
            }
            if (!canliIstendi && CANLI.containsMatchIn(b)) { puan -= 10; g += "canlı/yayın" }
            if (!istenmeyenSorguda && ISTENMEYEN.containsMatchIn(b)) { puan -= 30; g += "istenmeyen tür" }
            if (RESMI_KANAL.containsMatchIn(k) || (anlamli.isNotEmpty() && anlamli.all { w -> " $k ".contains(" $w") })) {
                puan += 8; g += "resmî/sanatçı kanalı"
            }
            puan += maxOf(0, 4 - i)   // eşitlikte YouTube sırası
            Aday(v, i + 1, puan, kapsam, g.joinToString(", "))
        }.sortedByDescending { it.puan }
    }

    // ---- "Kim izliyor?" profil kuralı
    class ProfilKarari(val ad: String?, val sorulacak: List<String>)

    /** normal() edilmiş adla eşleşir (büyük Ç/Ö/İ harfleri de yakalanır: "Çocuklar" → "cocuklar"). */
    private val GECERSIZ_PROFIL = Regex("misafir|guest|cocuk|kids|hesap ekle|add account|\\bekle\\b|yonet|manage")

    /**
     * Kayıtlı tercih ekranda varsa o; tercih yoksa ve TEK kişisel profil varsa o. Aksi halde rastgele basılmaz:
     * birden çok kişisel profil (ya da kayıtlı profil ekranda yok) → kullanıcıya sorulacak liste; adlar okunamadıysa boş.
     */
    fun profilKarari(profiller: List<String>, tercih: String): ProfilKarari {
        val kisisel = profiller.map { it.trim() }.filter { it.isNotEmpty() && !GECERSIZ_PROFIL.containsMatchIn(normal(it)) }
        if (tercih.isNotBlank()) {
            kisisel.firstOrNull { normal(it) == normal(tercih) }?.let { return ProfilKarari(it, emptyList()) }
            return ProfilKarari(null, kisisel)
        }
        return if (kisisel.size == 1) ProfilKarari(kisisel[0], emptyList()) else ProfilKarari(null, kisisel)
    }

    /**
     * YALNIZ YouTube (kullanıcı kararı, 19.12.2026): kayıtlı (Premium) profil ekranda yoksa ya da tercih kaydedilmemişse
     * sormak yerine ekrandaki İLK kişisel hesap seçilir. Çocuklar/Misafir/Hesap ekle yine asla. Prime [profilKarari] kullanır.
     */
    fun youtubeProfili(profiller: List<String>, tercih: String): String? =
        profilKarari(profiller, tercih).let { it.ad ?: it.sorulacak.firstOrNull() }
}
