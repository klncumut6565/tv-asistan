package com.siam.tvasistan

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Basit komutların akışı:  ANLA (HizliKomut) → KARAR → YAP (yerel, anında) → DOĞRULA (araç sonucu).
 *
 * Gemini Live sesi yine duyar ve aynı aracı birazdan kendisi de çağırır. Bu sınıf o çağrıyı
 * YAKALAR: iş zaten yapıldıysa ikinci kez yapılmaz, yerel sonuç Gemini'ye verilir; Gemini yalnızca
 * kısaca onaylar. Böylece kanal/ses/HDMI/medya komutları modeli beklemeden uygulanır ve
 * "sonraki kanal" gibi komutlar iki kez çalışmaz.
 *
 * Güvenlik:
 *  - Model bu turda bir araç çağırdıysa yerel yol hiç devreye girmez (çift işlem yok).
 *  - Model AÇIKÇA farklı bir iş istiyorsa ("ATV'yi aç… yok, TRT 1'i aç") yerel sonuç verilmez; modelin isteği çalışır.
 *  - Yerel iş hata dönerse saklanmaz; model normal yoldan dener.
 *  - Saklanan sonuç [GECERLILIK_MS] sonra ya da yeni kullanıcı turunda silinir.
 */
class HizliYol(
    private val calistir: (String, JSONObject) -> JSONObject,
    private val bildir: (String) -> Unit,
) {
    companion object {
        private const val ETIKET = "TvAsistan"
        /** Son yazı parçasından sonra bu kadar sessizlik → söz bitti sayılır. */
        private const val BEKLEME_MS = 450L
        private const val GECERLILIK_MS = 8_000L
        private const val YEREL_BEKLEME_MS = 6_000L
    }

    private class Kayit(val arac: String, val args: JSONObject, val zaman: Long) {
        val bitti = CountDownLatch(1)
        @Volatile var sonuc: JSONObject? = null
    }

    private val ana = Handler(Looper.getMainLooper())
    private val isci = Executors.newSingleThreadExecutor { r -> Thread(r, "hizli-yol").apply { isDaemon = true } }
    private val kilit = Any()

    private var sonMetin = ""
    private var turdaModelAraciGeldi = false
    private var turdaYerelCalisti = false
    private val kayitlar = ArrayDeque<Kayit>()
    /** Modelin son araç çağrıları (ad, zaman): girdi dökümü araç çağrısından SONRA gelirse yerel iş tekrar etmesin. */
    private val modelCagrilari = ArrayDeque<Pair<String, Long>>()

    private val denetle = Runnable { sozBitti() }

    /** Yeni kullanıcı turu başladı. */
    fun yeniTur() { synchronized(kilit) {
        ana.removeCallbacks(denetle)
        sonMetin = ""
        turdaModelAraciGeldi = false
        turdaYerelCalisti = false
        val simdi = SystemClock.elapsedRealtime()
        kayitlar.removeAll { simdi - it.zaman > GECERLILIK_MS }
    } }

    /** Turun o ana kadarki tam yazısı (Gemini'nin girdi dökümü). */
    fun metin(tum: String) {
        synchronized(kilit) {
            sonMetin = tum
            ana.removeCallbacks(denetle)
            if (!turdaModelAraciGeldi && !turdaYerelCalisti) ana.postDelayed(denetle, BEKLEME_MS)
        }
    }

    fun kapat() {
        synchronized(kilit) {
            ana.removeCallbacks(denetle)
            kayitlar.clear()
        }
    }

    private fun sozBitti() {
        val secim: Pair<HizliKomut.Komut, Kayit> = synchronized(kilit) {
            if (turdaModelAraciGeldi || turdaYerelCalisti) return
            val k = HizliKomut.coz(sonMetin) ?: return
            // 25.12.2026: Gemini aracı çağırdı, döküm sonra geldi, yeni tur bayrağı sıfırlandı → kanal iki kez açılıyordu
            val simdi = SystemClock.elapsedRealtime()
            modelCagrilari.removeAll { simdi - it.second > GECERLILIK_MS }
            if (modelCagrilari.any { it.first == k.arac }) {
                Log.i(ETIKET, "TANI hızlı yol: '${sonMetin.take(40)}' → ${k.arac} ATLANDI (model bunu az önce zaten çağırdı)")
                return
            }
            turdaYerelCalisti = true
            val y = Kayit(k.arac, k.args, SystemClock.elapsedRealtime())
            kayitlar.addLast(y)
            k to y
        }
        val (komut, kayit) = secim
        Log.i(ETIKET, "TANI hızlı yol: '$sonMetin' → $komut")
        bildir("Hızlı: ${komut.arac.replace('_', ' ')}")
        isci.execute {
            val r = try { calistir(komut.arac, komut.args) } catch (e: Exception) { JSONObject().put("hata", e.message ?: e.toString()) }
            synchronized(kilit) {
                if (r.has("hata")) kayitlar.remove(kayit) else kayit.sonuc = r
            }
            kayit.bitti.countDown()
        }
    }

    /**
     * Model bir araç çağırdı. Aynı iş yerelde yapıldıysa (ya da yapılıyorsa) onun sonucu döner,
     * araç tekrar çalıştırılmaz. null → normal çalıştır.
     */
    fun modelCagrisi(arac: String, args: JSONObject): JSONObject? {
        val kayit: Kayit = synchronized(kilit) {
            turdaModelAraciGeldi = true
            modelCagrilari.addLast(arac to SystemClock.elapsedRealtime())
            while (modelCagrilari.size > 20) modelCagrilari.removeFirst()
            ana.removeCallbacks(denetle)
            val simdi = SystemClock.elapsedRealtime()
            kayitlar.removeAll { simdi - it.zaman > GECERLILIK_MS }
            val adaylar = kayitlar.filter { it.arac == arac }
            adaylar.firstOrNull { HizliKomut.ayniIstek(arac, it.args, args) } ?: adaylar.lastOrNull() ?: return null
        }
        // Farklı istekte de yerel işin bitmesi beklenir: yoksa geç biten eski iş, yeni isteğin üstüne yazabilir
        if (!kayit.bitti.await(YEREL_BEKLEME_MS, TimeUnit.MILLISECONDS)) return null
        // "ATV" yerelde 363 olarak açıldı, model "363" dedi: aynı kanal (numara sonuçta)
        val ayniNumara = arac == "kanal_ac" && args.optString("kanal").trim().let { m ->
            m.isNotEmpty() && m.all { it.isDigit() } && kayit.sonuc?.optString("numara") == m.trimStart('0')
        }
        if (!ayniNumara && !HizliKomut.ayniIstek(arac, kayit.args, args)) {
            synchronized(kilit) { kayitlar.removeAll { it.arac == arac } }
            Log.i(ETIKET, "TANI hızlı yol: model FARKLI istek gönderdi ($arac ${kayit.args} → $args), çalıştırılıyor")
            return null
        }
        synchronized(kilit) {
            val r = kayit.sonuc ?: return null      // yerelde hata oldu → model normal denesin
            if (!kayitlar.remove(kayit)) return null // başka çağrı zaten kullandı
            Log.i(ETIKET, "TANI hızlı yol: model çağrısı '$arac' yerel sonuçla karşılandı")
            return JSONObject(r.toString())
                .put("yerel_uygulandi", true)
                .put("not", "Bu komut Jülide tarafından ZATEN uygulandı; tekrar çağırma, yalnızca çok kısa onayla.")
        }
    }
}
