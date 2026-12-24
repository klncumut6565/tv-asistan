package com.siam.tvasistan

/**
 * KANAL İSTEĞİ BAŞKA YERE KAYMASIN (24.12.2026): "A Haber'i aç" kanal numarası bilinmeyince Gemini kanalı tarayıcıda,
 * YouTube'da, Prime'da ya da TV+'ta aramaya gidiyordu. Kullanıcının sözü yalnız bir kanalı açma isteğiyse (yerel hızlı yol
 * bunu kanal_ac olarak tanır) içerik/tarayıcı/uygulama/kaynak araçları reddedilir; kanal açılamazsa numarası sorulur.
 * Kullanıcı platformu kendisi söylerse ("A Haber'i YouTube'da aç") söz hızlı yolda kanal_ac olmaz, engel yoktur.
 */
object KanalKorumasi {
    val KORUNAN = setOf("youtube_ara", "youtube_oynat", "akilli_ara", "film_ac", "web_ara", "url_ac", "uygulama_ac",
        "gorev_yap", "kaynak_degistir", "spotify_ara")

    /** Reddedilecekse modele dönecek açıklama; değilse null. */
    fun reddet(arac: String, kullaniciSozu: String): String? {
        if (arac !in KORUNAN || kullaniciSozu.isBlank()) return null
        val k = HizliKomut.coz(kullaniciSozu)?.takeIf { it.arac == "kanal_ac" } ?: return null
        val kanal = k.args.optString("kanal").ifBlank { "Bu kanal" }
        return "'$kanal' bir canlı TV KANALI; kullanıcı yalnız kanalı açmak istedi. Tarayıcı, YouTube, Prime, TV+ ya da başka uygulamada " +
            "ARAMA/AÇMA. Yalnız kanal(islem=ac) kullanılır; kanal numarası bilinmiyorsa kullanıcıya kısaca '$kanal kaçıncı kanalda?' diye sor, " +
            "söylediği numarayı kanal(islem=kaydet) ile kaydet."
    }
}
