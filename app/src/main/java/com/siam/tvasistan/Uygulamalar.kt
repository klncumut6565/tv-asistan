package com.siam.tvasistan

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import java.text.Normalizer
import java.util.Locale

/** TV'de kurulu uygulamaları listeleme, isimle bulma ve açma. */
object Uygulamalar {
    data class Uyg(val ad: String, val paket: String)

    private val TR = Locale("tr", "TR")

    /** Türkçe karakterleri sadeleştirip küçük harfe çevirir: "Tarayıcı" → "tarayici". */
    fun normal(s: String): String {
        val k = s.lowercase(TR)
            .replace('ı', 'i').replace('ş', 's').replace('ğ', 'g')
            .replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')
        return Normalizer.normalize(k, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Kurulu uygulamalar. [hepsi] false iken ayarlardan PASİF yapılanlar çıkarılır:
     * Jülide onları talimatta görmez, adıyla bulamaz ve açamaz.
     */
    fun liste(ctx: Context, hepsi: Boolean = false): List<Uyg> {
        val tum = tumu(ctx)
        if (hepsi) return tum
        val pasif = Ayarlar(ctx).pasifUygulamalar
        return if (pasif.isEmpty()) tum else tum.filter { it.paket !in pasif }
    }

    // Etiket yükleme (loadLabel) uygulama başına disk/kaynak okuması yapar; liste her araç
    // çağrısında yeniden taranmasın diye 60 sn önbelleklenir.
    private const val ONBELLEK_MS = 60_000L
    @Volatile private var onbellek: List<Uyg> = emptyList()
    @Volatile private var onbellekZamani = 0L

    @Synchronized
    private fun tumu(ctx: Context): List<Uyg> {
        val simdi = android.os.SystemClock.elapsedRealtime()
        if (onbellek.isNotEmpty() && simdi - onbellekZamani < ONBELLEK_MS) return onbellek
        val pm = ctx.packageManager
        val sonuc = LinkedHashMap<String, Uyg>()
        for (kat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val i = Intent(Intent.ACTION_MAIN).addCategory(kat)
            for (ri in pm.queryIntentActivities(i, 0)) {
                val paket = ri.activityInfo.packageName
                if (paket == ctx.packageName || sonuc.containsKey(paket)) continue
                sonuc[paket] = Uyg(ri.loadLabel(pm).toString(), paket)
            }
        }
        onbellek = sonuc.values.sortedBy { it.ad.lowercase(TR) }
        onbellekZamani = simdi
        return onbellek
    }

    /** Yeni uygulama kurulunca/kaldırılınca listeyi hemen tazelemek için. */
    fun onbellegiTemizle() {
        onbellekZamani = 0L
        tarayiciZamani = 0L
    }

    /** Paket adında geçerse tarayıcı sayılır (web adresi filtresi bildirmeyen TV tarayıcıları için). */
    private val TARAYICI_PAKET_IZLERI = listOf(
        "browser", "yandex", "chrome", "firefox", "opera", "vewd", "puffin", "tvbro", "tvweb", "vivaldi",
        "sbrowser", "duckduckgo", "brave", "kiwi", "mozilla",
    )

    /** Uygulama ADI tarayıcıya benziyor mu ("Tarayıcı", "Yandex Browser", "Internet"). Testlerde de kullanılır. */
    fun tarayiciAdiMi(ad: String, paket: String): Boolean {
        val a = normal(ad)
        val p = paket.lowercase(TR)
        if ("youtube" in p || "youtube" in a) return false
        return a == "tarayici" || a.startsWith("tarayici ") || a.endsWith(" tarayici") || a.contains("tarayicisi") ||
            a.contains("browser") || a == "internet" || a.startsWith("internet ") && !a.contains("hiz") ||
            TARAYICI_PAKET_IZLERI.any { it in p }
    }

    @Volatile private var tarayiciOnbellek: List<Uyg> = emptyList()
    @Volatile private var tarayiciZamani = 0L

    /** Web adresi açabilen paketler. MATCH_ALL: Android 6+ web sorgularını varsayılan tarayıcıya göre FİLTRELEMESİN. */
    fun webAcabilenler(ctx: Context): Set<String> {
        val pm = ctx.packageManager
        val l = linkedSetOf<String>()
        for (sema in listOf("https", "http")) for (kategori in listOf(true, false)) {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse("$sema://www.google.com"))
            if (kategori) i.addCategory(Intent.CATEGORY_BROWSABLE)
            try { pm.queryIntentActivities(i, PackageManager.MATCH_ALL).forEach { l += it.activityInfo.packageName } } catch (_: Exception) {}
        }
        return l
    }

    /**
     * Tarayıcılar: web adresi açabilenler + adı/paketi tarayıcı olan uygulamalar
     * (ör. Vestel "Tarayıcı" uygulaması web adresi filtresi bildirmese de listeye girer). 30 sn önbellekli.
     */
    @Synchronized
    fun tarayicilar(ctx: Context): List<Uyg> {
        val simdi = android.os.SystemClock.elapsedRealtime()
        if (tarayiciOnbellek.isNotEmpty() && simdi - tarayiciZamani < 30_000) return tarayiciOnbellek
        val pm = ctx.packageManager
        val sonuc = LinkedHashMap<String, Uyg>()
        val kurulu = tumu(ctx).associateBy { it.paket }
        for (p in webAcabilenler(ctx)) {
            // "Activity Stub" (com.android.tv.frameworkpackagestubs): sistemin "uygulama yok" yer tutucusu, tarayıcı DEĞİL
            if (p == ctx.packageName || "youtube" in p.lowercase(TR) || "stub" in p.lowercase(TR)) continue
            val ad = kurulu[p]?.ad ?: try { pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString() } catch (_: Exception) { p }
            sonuc[p] = Uyg(ad, p)
        }
        for (u in kurulu.values) if (u.paket !in sonuc && tarayiciAdiMi(u.ad, u.paket)) sonuc[u.paket] = u
        tarayiciOnbellek = sonuc.values.toList()
        tarayiciZamani = simdi
        android.util.Log.i("TvAsistan", "Tarayıcılar: " + tarayiciOnbellek.joinToString { "${it.ad} (${it.paket})" })
        return tarayiciOnbellek
    }

    /**
     * Web sayfası açılacak tarayıcı: yalnızca Jülide ayarlarında AKTİF olanlardan seçilir
     * (Android'in varsayılan tarayıcısı pasif yapılmış olsa bile ona gidilmez).
     * Öncelik: tercih edilen paket (aktifse) → adı "Tarayıcı/Browser/Internet" olan → ilk aktif tarayıcı.
     */
    fun aktifTarayici(ctx: Context, tercih: String? = null): String? = aktifTarayicilar(ctx, tercih).firstOrNull()

    /** Aktif tarayıcılar, denenme sırasıyla: tercih → "Tarayıcı" → adı tarayıcıya benzeyen → diğerleri. */
    fun aktifTarayicilar(ctx: Context, tercih: String? = null): List<String> {
        val aktifler = liste(ctx).map { it.paket }.toSet()
        val l = tarayicilar(ctx).filter { it.paket in aktifler && it.paket != ctx.packageName }
        val sira = l.sortedBy { u ->
            val a = normal(u.ad)
            when {
                u.paket == tercih -> 0
                a == "tarayici" || a.startsWith("tarayici") -> 1
                "tarayici" in a || "browser" in a || "internet" in a -> 2
                else -> 3
            }
        }
        return sira.map { it.paket }
    }

    /** Paket Jülide ayarlarında pasif mi. */
    fun pasifMi(ctx: Context, paket: String): Boolean = paket in Ayarlar(ctx).pasifUygulamalar

    private val TARAYICI_KELIMELERI = setOf("tarayici", "internet", "browser", "web", "chrome")

    /** TV'deki Turkcell TV+ UYGULAMASI (HDMI'deki TV+ kutusu değil). 26.12.2026: kullanıcı kutu yerine uygulamayı kullanıyor. */
    const val TVPLUS_PAKET = "com.turkcell.ott"
    private val TVPLUS_AD = Regex("^\\s*(turkcell\\s*)?tv\\s*(\\+|plus|pılus|pilus|artı|arti)\\s*$", RegexOption.IGNORE_CASE)

    /** Ad yalnız TV+'ı mı anlatıyor ("TV+", "TV Plus", "Turkcell TV+")? "TV+ kutusu" HAYIR (kutu ayrı). Normalleştirmeden ÖNCE: "TV+" → "tv". */
    fun tvPlusAdiMi(ad: String): Boolean = TVPLUS_AD.matches(ad)

    /** Kurulu (ve aktif) TV+ uygulaması; yoksa null. */
    fun tvPlus(ctx: Context, pasifDahil: Boolean = false): Uyg? = liste(ctx, pasifDahil).firstOrNull { it.paket == TVPLUS_PAKET }

    /** İsme göre en iyi eşleşmeler (en iyisi başta). */
    fun bul(ctx: Context, ad: String, pasifDahil: Boolean = false): List<Uyg> {
        val h = normal(ad)
        if (h.isEmpty()) return emptyList()
        // "TV+" normalleşince "tv" olur ve adında TV geçen her uygulamaya uyar: TV+ uygulamasını paketinden bul
        if (tvPlusAdiMi(ad)) tvPlus(ctx, pasifDahil)?.let { return listOf(it) }
        val hepsi = liste(ctx, pasifDahil)
        if (h in TARAYICI_KELIMELERI) {
            val t = tarayicilar(ctx).filter { tr -> hepsi.any { it.paket == tr.paket } }
            if (t.isNotEmpty()) return t
        }
        return hepsi
            .map { u -> u to puan(h, normal(u.ad), u.paket.lowercase(TR)) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun puan(h: String, ad: String, paket: String): Int = when {
        ad == h -> 100
        ad.replace(" ", "") == h.replace(" ", "") -> 95
        ad.startsWith(h) -> 80
        ad.split(" ").any { it == h } -> 70
        ad.contains(h) -> 60
        h.length >= 3 && h.contains(ad) && ad.length >= 3 -> 50
        h.length >= 4 && paket.contains(h.replace(" ", "")) -> 40
        else -> 0
    }

    fun ac(ctx: Context, paket: String): Boolean {
        val pm = ctx.packageManager
        val i = pm.getLeanbackLaunchIntentForPackage(paket) ?: pm.getLaunchIntentForPackage(paket) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun anaEkranPaketi(ctx: Context): String? =
        ctx.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            ?.activityInfo?.packageName

    /** Arka plandaki uygulamanın sürecini sonlandırır (KILL_BACKGROUND_PROCESSES). */
    fun sonlandir(ctx: Context, paket: String) {
        if (SistemPaketleri.korumaliMi(paket)) return
        try {
            ctx.getSystemService(ActivityManager::class.java).killBackgroundProcesses(paket)
        } catch (_: Exception) {
        }
    }
}
