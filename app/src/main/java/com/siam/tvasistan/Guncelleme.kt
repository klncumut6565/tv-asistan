package com.siam.tvasistan

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Kendi kendini güncelleme: GitHub Releases'taki son sürümü denetler, APK'yı
 * indirir ve Android'in kurulum onayını açar. (Android, Play Store dışı uygulamalarda
 * sessiz kurulumu YASAKLAR — kullanıcı bir kez "Yükle"ye basar.)
 */
object Guncelleme {
    data class Surum(val kod: Int, val ad: String, val apkUrl: String)

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    /** Kurulum bu süreden uzun sürdüyse takılmış sayılır (ör. "Yükle" ekranı arka planda açılamadı, cevap hiç gelmedi). */
    internal const val TAKILMA_MS = 10 * 60_000L

    @Volatile private var baslangic = 0L

    /** Bir kurulum sürüyor mu? Sistemden cevap gelmeden 10 dk geçtiyse HAYIR (yeniden denemeye izin verilir). */
    val kuruluyor: Boolean get() = suruyor(baslangic, SystemClock.elapsedRealtime())

    internal fun suruyor(baslangicMs: Long, simdiMs: Long): Boolean = baslangicMs > 0L && simdiMs - baslangicMs < TAKILMA_MS

    /** "Yükle" onay ekranı açılamadıysa saklanır; Jülide uygulaması öne gelince (MainActivity.onResume) açılır. */
    @Volatile var bekleyenOnay: Intent? = null

    /** Yeni sürüm varsa döndürür, yoksa null. Arka plan iş parçacığında çağrılmalı. */
    fun denetle(): Surum? {
        val istek = Request.Builder()
            .url("https://api.github.com/repos/${BuildConfig.GUNCELLEME_REPO}/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "tv-asistan")
            .build()
        http.newCall(istek).execute().use { r ->
            if (!r.isSuccessful) throw IOException("Sürüm bilgisi alınamadı (HTTP ${r.code}).")
            val j = JSONObject(r.body?.string().orEmpty())
            val etiket = j.optString("tag_name")
            val kod = etiket.substringAfterLast('.').toIntOrNull() ?: return null
            val varliklar = j.optJSONArray("assets") ?: return null
            var url: String? = null
            for (i in 0 until varliklar.length()) {
                val v = varliklar.optJSONObject(i) ?: continue
                if (v.optString("name").endsWith(".apk")) url = v.optString("browser_download_url")
            }
            if (url.isNullOrBlank() || kod <= BuildConfig.VERSION_CODE) return null
            return Surum(kod, etiket.removePrefix("v"), url)
        }
    }

    /** APK'yı indirir ve kurulum onayını başlatır. Arka plan iş parçacığında çağrılmalı. */
    fun kur(ctx: Context, s: Surum, ilerleme: (Int) -> Unit = {}) {
        if (kuruluyor) return
        baslangic = SystemClock.elapsedRealtime()
        bekleyenOnay = null
        try {
            val yukleyici = ctx.packageManager.packageInstaller
            // Önceki yarım kalmış/takılmış kurulum oturumlarını temizle (her denemede yeni oturum birikmesin)
            for (o in yukleyici.mySessions) runCatching { yukleyici.abandonSession(o.sessionId) }
                .onSuccess { Log.i("TvAsistan", "TANI güncelleme: eski kurulum oturumu ${o.sessionId} bırakıldı") }
            val prm = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            prm.setAppPackageName(ctx.packageName)
            val id = yukleyici.createSession(prm)
            Log.i("TvAsistan", "TANI güncelleme: ${s.ad} indiriliyor (oturum $id) ${s.apkUrl}")
            yukleyici.openSession(id).use { oturum ->
                // Toplam süre sınırı: yavaş/askıda bağlantıda sonsuza dek beklemesin
                val istek = http.newCall(Request.Builder().url(s.apkUrl).header("User-Agent", "tv-asistan").build())
                istek.timeout().timeout(6, TimeUnit.MINUTES)
                istek.execute().use { r ->
                    if (!r.isSuccessful) throw IOException("APK indirilemedi (HTTP ${r.code}).")
                    val govde = r.body ?: throw IOException("APK boş.")
                    val toplam = govde.contentLength()
                    var yazilan = 0L; var sonYuzde = -1
                    oturum.openWrite("tv-asistan.apk", 0, toplam).use { cikis ->
                        govde.byteStream().use { giris ->
                            val tampon = ByteArray(64 * 1024)
                            while (true) {
                                val n = giris.read(tampon)
                                if (n < 0) break
                                cikis.write(tampon, 0, n)
                                yazilan += n
                                if (toplam > 0) {
                                    val yuzde = (yazilan * 100 / toplam).toInt()
                                    if (yuzde >= sonYuzde + 5) { sonYuzde = yuzde; ilerleme(yuzde) }
                                }
                            }
                        }
                        oturum.fsync(cikis)
                    }
                    Log.i("TvAsistan", "TANI güncelleme: indirildi ${yazilan / 1024} KB / ${if (toplam > 0) "${toplam / 1024} KB" else "?"}")
                    if (toplam > 0 && yazilan != toplam) throw IOException("APK eksik indi (${yazilan / 1024}/${toplam / 1024} KB).")
                }
                val bayrak = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val pi = PendingIntent.getBroadcast(ctx, id, Intent(ctx, GuncellemeAlici::class.java), bayrak)
                oturum.commit(pi.intentSender)
                Log.i("TvAsistan", "TANI güncelleme: kurulum oturumu gönderildi, sistem onayı bekleniyor")
            }
        } catch (e: Exception) {
            Log.w("TvAsistan", "TANI güncelleme: başarısız: ${e.message}")
            baslangic = 0L
            throw e
        }
    }

    internal fun bitti() {
        baslangic = 0L
        bekleyenOnay = null
    }
}

/** Kurulum durumunu alır; onay gerekiyorsa sistemin "Yükle" ekranını açar. */
class GuncellemeAlici : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (val durum = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val onay: Intent? = if (Build.VERSION.SDK_INT >= 33) {
                    i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    i.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                Log.i("TvAsistan", "TANI güncelleme: sistem 'Yükle' onayı istiyor (onay=${onay != null})")
                if (onay != null) {
                    onay.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    // Android arka plandan açmayı SESSİZCE engelleyebilir: sakla, Jülide uygulaması açılınca yeniden açılsın
                    Guncelleme.bekleyenOnay = onay
                    try {
                        c.startActivity(onay)
                    } catch (e: Exception) {
                        Log.e("TvAsistan", "Kurulum onayı açılamadı", e)
                    }
                } else Guncelleme.bitti()
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Guncelleme.bitti()
                Toast.makeText(c, "Jülide güncellendi.", Toast.LENGTH_LONG).show()
            }
            else -> {
                Guncelleme.bitti()
                val m = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "kod $durum"
                Log.e("TvAsistan", "Güncelleme kurulamadı: durum=$durum $m")
                val aciklama = when (durum) {
                    PackageInstaller.STATUS_FAILURE_CONFLICT, PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                        "İmza farklı: TV'deki Jülide eski anahtarla imzalı. Bir kez kaldırıp yeni APK'yı kurun."
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "TV'de yer yok."
                    PackageInstaller.STATUS_FAILURE_ABORTED -> "Kurulum iptal edildi."
                    else -> m
                }
                Toast.makeText(c, "Güncelleme yapılamadı: $aciklama", Toast.LENGTH_LONG).show()
            }
        }
    }
}
