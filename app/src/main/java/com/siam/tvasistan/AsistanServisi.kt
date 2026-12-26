package com.siam.tvasistan

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Asistanın merkezi: kumanda tuşunu dinler, sesli oturumu yönetir,
 * araçlar üzerinden diğer uygulamaları açar/kontrol eder.
 */
class AsistanServisi : AccessibilityService(), GeminiLive.Dinleyici {

    companion object {
        private const val ETIKET = "TvAsistan"
        /** Yeni sürüm denetim aralığı. */
        private const val GUNCELLEME_ARALIGI_MS = 6 * 60 * 60 * 1000L
        @Volatile var ornek: AsistanServisi? = null
            private set

        private val VARSAYILAN_TETIKLER = setOf(
            KeyEvent.KEYCODE_SEARCH,
            KeyEvent.KEYCODE_ASSIST,
            KeyEvent.KEYCODE_VOICE_ASSIST,
        )
        /** Öğrenme modunda tetik olarak atanamayacak tuşlar (kilitlenmeyi önler). */
        private val YASAKLI = setOf(
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME,
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_POWER,
        )
    }

    enum class Durum { BOSTA, BAGLANIYOR, DINLIYOR }

    private val ana = Handler(Looper.getMainLooper())
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var ayarlar: Ayarlar
    private lateinit var panel: Panel
    private lateinit var araclar: Araclar

    @Volatile var durum = Durum.BOSTA
    // Her oturumBaslat yeni bir numara alır; eski (iptal edilmiş) kurulum coroutine'leri bunu kontrol eder
    private var oturumNo = 0L
        private set
    private var live: GeminiLive? = null

    /** Basit komutlar (kanal, ses, HDMI, medya) için LLM'siz hızlı yol. */
    private val hizli by lazy {
        HizliYol(
            calistir = { ad, args -> olcHizli = true; araclar.calistir(ad, args).also { aracKaydet(ad, it) } },
            bildir = { m -> ana.post { panel.durum(m) } },
        )
    }

    // ---- SÖZ DENETÇİSİ: Jülide yapmadığı işi "yaptım" demesin (bkz. SozDenetcisi)
    private val turAraclari = java.util.Collections.synchronizedList(mutableListOf<SozDenetcisi.AracKaydi>())
    private val calisanArac = java.util.concurrent.atomic.AtomicInteger(0)
    @Volatile private var aracSayaci = 0
    private var denetimSayaci = -1
    private var turDuzeltildi = false
    private val sozDenetimi = Runnable { sozuDenetle() }

    // ---- GÖREV ÖLÇÜMÜ (yalnız log; bkz. GorevOlcumu). Hepsi ana iş parçacığında güncellenir.
    private var olcBas = 0L
    private var olcIlkCevap = 0L
    private var olcSon = 0L
    private var olcModelTuru = 0
    @Volatile private var olcHizli = false
    private var olcIhlal: SozDenetcisi.Ihlal? = null

    /** Önceki kullanıcı turunun ölçüm satırını yazar (yeni tur başlarken ya da oturum biterken). */
    private fun olcumuYaz() {
        if (olcBas == 0L) return
        val ar = synchronized(turAraclari) { turAraclari.toList() }
        Log.i(ETIKET, GorevOlcumu.satir("ses", (olcSon - olcBas).coerceAtLeast(0), olcIlkCevap.takeIf { it > 0 }?.minus(olcBas),
            olcModelTuru, ar, olcHizli, olcIhlal))
        olcBas = 0L
    }

    private fun aracKaydet(ad: String, sonuc: JSONObject) {
        turAraclari += SozDenetcisi.AracKaydi(ad, !sonuc.has("hata"), sonuc.optString("hata").takeIf { it.isNotEmpty() })
    }

    /** Tur bitti: söylenenle yapılanı karşılaştır; tutmazsa modele düzeltme gönder (turda en çok bir kez). */
    private fun sozuDenetle() {
        if (durum != Durum.DINLIYOR || bekleyenKapat || sakaModu || turDuzeltildi) return
        if (calisanArac.get() > 0 || aracSayaci != denetimSayaci) return // araç sürüyor/yeni araç geldi: sonraki tur sonunda bakılır
        val metin = asistanMetin.toString()
        val araclarListesi = synchronized(turAraclari) { turAraclari.toList() }
        val ihlal = SozDenetcisi.degerlendir(metin, araclarListesi) ?: return
        olcIhlal = ihlal
        val l = live ?: return
        turDuzeltildi = true
        Log.w(ETIKET, "TANI söz denetimi: iddia='${ihlal.iddia}' neden='${ihlal.neden}' araçlar=${araclarListesi.map { "${it.ad}:${if (it.basarili) "ok" else "hata"}" }}")
        telefon?.durumGonder("Denetim: \"${ihlal.iddia}\" doğrulanmadı — Jülide düzeltiyor")
        l.metinGonder(SozDenetcisi.duzeltmeMesaji(ihlal))
    }

    /** Ekranda GERÇEKTEN önde olan pencerenin paketi (olay önbelleği değil, canlı sorgu). Bilinmiyorsa null. */
    fun canliPaket(): String? = try { rootInActiveWindow?.packageName?.toString() } catch (_: Exception) { null }

    /** Araçlar için: ekran görüntüsünü canlı Gemini oturumuna gönderir. */
    fun gorselGonder(jpeg: ByteArray): Boolean {
        val l = live ?: return false
        l.gorselGonder(jpeg)
        return true
    }
    private var mikrofon: Mikrofon? = null
    @Volatile private var oynatici: Oynatici? = null
    private var odakIstegi: AudioFocusRequest? = null
    /** Bas-konuş sırasında videoyu duraklatmak/kısmak için alınan ses odağı. */
    private var konusOdagi: AudioFocusRequest? = null
    @Volatile private var konusurkenDuraklat = true

    /** Sistem testi kendi iş parçacığında: tuş/klavye kuyruğunu bekletmez. */
    private val testIsci by lazy { java.util.concurrent.Executors.newSingleThreadExecutor() }
    @Volatile var sonEtkinlik = 0L
        private set
    @Volatile private var bostaZamanAsimiMs = 20_000L
    /** true: oturum yalnız "sohbeti kapat" (veya tetik tuşuna uzun basış) ile kapanır. */
    @Volatile private var surekliSohbet = true
    /** Kalabalık modu: pencere dışında ses Gemini'ye gitmez (oturum başında ayardan okunur). */
    @Volatile private var kalabalik = false
    /** Video/müzik çalarken mikrofon yalnız bu ana kadar açık (tetik tuşuyla açılır). */
    @Volatile private var konusmaPenceresiBitis = 0L
    @Volatile private var medyaSessizUyarisi = false
    /** Son denetimde video/müzik çalıyordu (zamanlayıcı 500 ms'de bir günceller). */
    @Volatile private var medyaAktif = false
    /** Hoparlör çıkışını uyanık tutar; yoksa bu TV'nin mikrofonu sessizlikte sıfır verir. */
    private var sessizCikis: SessizCikis? = null
    /** "Jülide" uyandırma dinleyicisi (yalnız sohbet açıkken; TV sesi varken beslenir). */
    @Volatile private var uyandirma: Uyandirma? = null
    /** ŞAKA (tekrarlama) modu: sohbet kapanana ya da kullanıcı kapatana kadar açık. */
    @Volatile var sakaModu = false
    /** Kullanıcının bu turdaki son sözü (ses dökümü ya da telefondan yazılan komut): şaka modu kilidi buna bakar. */
    @Volatile var sonKullaniciSozu = ""
    /** Panelin durum satırına yazar (ana iş parçacığında). */
    fun panelDurumu(m: String) { ana.post { panel.durum(m) } }

    // ---- Telefon mikrofonu (TelefonKoprusu) ----
    private var telefon: TelefonKoprusu? = null
    /** Oturum açılırken (Gemini bağlanırken) telefondan gelen ilk sesler burada bekler (en çok ~4 sn). */
    private val telefonTampon = ArrayDeque<ByteArray>()
    @Volatile private var sonTelefonSesi = 0L
    /** Uyandırmadan önceki son ~3 sn mikrofon sesi ("Jülide, TRT Haber'i aç" kaybolmasın). */
    private val sonSesler = ArrayDeque<ByteArray>()
    @Volatile private var tamponuGonder = false
    /** Art arda gelen tamamen sessiz (dijital sıfır) mikrofon parçası sayısı. */
    @Volatile private var sifirParca = 0
    private var mikrofonUyarisi = false
    private var sonMikrofonYenileme = 0L
    // Tanılama: 2 sn'lik pencerede mikrofon istatistikleri (mikrofon iş parçacığı yazar)
    @Volatile private var tPar = 0
    @Volatile private var tSifir = 0
    @Volatile private var tRmsToplam = 0.0
    @Volatile private var tRmsMaks = 0.0
    @Volatile private var tKapali = 0
    private var sonTani = 0L
    private var oncekiCaliyor = false
    @Volatile private var sonCalma = 0L
    @Volatile private var yenidenBaglaniyor = false
    /** Yeniden bağlanma sürerken eldeki oturum tutamacı: ilk deneme başarısız olsa da sohbet bağlamı kaybolmaz. */
    private var bekleyenTutamac: String? = null
    private var yenidenDenemeler = 0
    private var tusInisZamani = 0L
    private var uyari: Uzak.Yapilandirma? = null
    /** İndirilmeyi bekleyen yeni sürüm (TV ana ekrandayken kurulum onayı açılır). */
    @Volatile private var bekleyenSurum: Guncelleme.Surum? = null
    @Volatile private var bekleyenKapat = false
    @Volatile private var oturumSonuOynat = false

    @Volatile var aktifPaket: String? = null
        private set

    private val kullaniciMetin = StringBuilder()
    private val asistanMetin = StringBuilder()
    private var yeniTur = true

    // ------------------------------------------------------------ yaşam döngüsü

    override fun onServiceConnected() {
        super.onServiceConnected()
        Mikrofon.sesYoneticisi = getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
        ayarlar = Ayarlar(this)
        panel = Panel(this)
        araclar = Araclar(this)
        ornek = this
        ServisOnarim.kaydet(this)
        telefonuAyarla()
        ekranDinle()
        Log.i(ETIKET, "Erişilebilirlik servisi bağlandı")
        guncellemeDongusu()
        kanalOnbellekDongusu()
    }

    /** Kanal adreslerini arka planda öğrenir (açılıştan 60 sn sonra, sonra günde bir): "Kanal D'yi aç" beklemeden açılsın. */
    private fun kanalOnbellekDongusu() {
        kapsam.launch {
            delay(60_000)
            while (true) {
                try { withContext(Dispatchers.IO) { araclar.kanalAdresleriniOgren() } }
                catch (e: Exception) { Log.w(ETIKET, "TANI kanal önbellek: ${e.message}") }
                delay(24L * 3600 * 1000)
            }
        }
    }

    /** Kullanıcı servisi Ayarlar'dan kendisi kapattı: Jülide kendini bir daha açmasın. */
    override fun onUnbind(intent: Intent?): Boolean {
        ServisOnarim.kaydiSil(this)
        Log.i(ETIKET, "Erişilebilirlik servisi kapatıldı (onarım kaydı silindi)")
        return super.onUnbind(intent)
    }

    // ------------------------------------------------------------ otomatik güncelleme

    private fun guncellemeDongusu() {
        kapsam.launch {
            delay(30_000)
            var sonDenetim = 0L
            while (true) {
                val simdi = SystemClock.elapsedRealtime()
                if (ayarlar.otomatikGuncelleme && (sonDenetim == 0L || simdi - sonDenetim > GUNCELLEME_ARALIGI_MS)) {
                    sonDenetim = simdi
                    bekleyenSurum = try {
                        withContext(Dispatchers.IO) { Guncelleme.denetle() }
                    } catch (e: Exception) {
                        Log.w(ETIKET, "Güncelleme denetlenemedi: ${e.message}")
                        bekleyenSurum
                    }
                }
                val s = bekleyenSurum
                // Film izlerken araya girmemek için onay yalnızca TV ana ekrandayken açılır.
                // Vestel/Toshiba'da ana ekran paketi farklı algılanabiliyor: hiçbir şey çalmıyorsa da kur.
                if (s != null && durum == Durum.BOSTA && (anaEkrandaMi() || !medyaCaliyor()) && !Guncelleme.kuruluyor) {
                    guncellemeyiKur(s)
                }
                // Bekleyen sürüm yoksa 15 dk uyu; varsa ana ekrana dönülmesini dakikada bir kontrol et
                delay(if (bekleyenSurum != null) 60_000 else 15 * 60_000)
            }
        }
    }

    /** Telefon sayfasındaki "TV'yi güncelle" düğmesi: denetler, varsa indirip kurulum onayını açar; sonucu telefona bildirir. */
    private fun telefondanGuncelle() {
        fun bildir(m: String, tamam: Boolean = false) {
            Log.i(ETIKET, "Telefondan güncelleme: $m")
            telefon?.olayGonder("guncelleme_durum", org.json.JSONObject().put("m", m).put("tamam", tamam).put("surum", BuildConfig.VERSION_NAME))
        }
        if (Guncelleme.kuruluyor) {
            // İndirme bitmiş, "Yükle" ekranı açılamamış olabilir: yeniden aç
            Guncelleme.bekleyenOnay?.let { onay ->
                if (runCatching { startActivity(onay) }.isSuccess) { bildir("Kurulum ekranı TV'de yeniden açıldı: kumandayla Yükle'ye basın."); return }
            }
            bildir("Güncelleme zaten indiriliyor… (10 dk içinde bitmezse yeniden denenebilir)"); return
        }
        bildir("Güncelleme denetleniyor…")
        kapsam.launch {
            try {
                val yeni = withContext(Dispatchers.IO) { Guncelleme.denetle() }
                if (yeni == null) { bildir("Zaten en son sürüm (${BuildConfig.VERSION_NAME}).", true); return@launch }
                if (!packageManager.canRequestPackageInstalls()) {
                    bildir("TV'de izin gerekli: Ayarlar → Uygulamalar → Özel erişim → Bilinmeyen uygulamaları yükle → Jülide'yi açın.")
                    return@launch
                }
                ekraniUyandir()
                if (durum != Durum.BOSTA) bitir()
                guncellemeyiKur(yeni)
                bildir("${yeni.ad} indiriliyor. TV ekranında çıkan 'Yükle'ye kumandayla basın.", true)
            } catch (e: Exception) {
                val m = e.message.orEmpty()
                bildir(if (m.contains("chain", true) || m.contains("certificate", true))
                    "Denetlenemedi: TV'nin tarih/saati yanlış olabilir (Ayarlar → Tarih ve saat → Otomatik)."
                else "Denetlenemedi: ${m.take(120)}")
            }
        }
    }

    private fun anaEkrandaMi(): Boolean {
        val ana = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            ?.activityInfo?.packageName ?: return false
        return aktifPaket == ana
    }

    // ---- YAZILI KOMUT ve TELEFON KUMANDASI (ses hattından bağımsız)
    @Volatile private var bekleyenKlavye: org.json.JSONObject? = null
    private val tusIsci = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "telefon-tus").apply { isDaemon = true } }
    private val komutIsci = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "yazili-komut").apply { isDaemon = true } }
    private val metinKomut by lazy {
        MetinKomut(anahtar = { ayarlar.geminiAnahtari }, talimat = { araclar.sistemTalimati() },
            calistir = { ad, a -> araclar.calistir(ad, a) },
            cevir = { ad, a -> araclar.cevir(ad, a) },
            ekran = { araclar.yaziliEkranJpeg() },
            soyle = { m -> telefondanSoyle(m) })
    }

    // ---- YAZILI KOMUT → TV HOPARLÖRÜ: metni Jülide'nin KENDİ sesiyle (Gemini Live) söylet
    @Volatile private var soyleBekleyen: java.util.concurrent.CountDownLatch? = null
    @Volatile private var soyleIcinAcildi = false
    @Volatile private var soyleGonderim = 0L

    /**
     * komutIsci'den çağrılır (engelleyici). Sesli oturum açıksa metni oturuma verir; kapalıysa kısa süreliğine açar,
     * söyletir ve konuşma bitince kapatır. Söylendiği, Jülide'nin konuşma turu bitince doğrulanır.
     */
    private fun telefondanSoyle(metin: String): org.json.JSONObject {
        val m = metin.trim().take(600)
        if (m.isEmpty()) return org.json.JSONObject().put("hata", "Söylenecek metin boş.")
        if (durum == Durum.BOSTA) { soyleIcinAcildi = true; ana.post { oturumBaslat() } }
        val sinir = SystemClock.elapsedRealtime() + 20_000
        while (durum != Durum.DINLIYOR && SystemClock.elapsedRealtime() < sinir) SystemClock.sleep(250)
        val l = live
        if (durum != Durum.DINLIYOR || l == null) {
            if (soyleIcinAcildi) { soyleIcinAcildi = false; ana.post { if (durum != Durum.BOSTA) bitir() } }
            return org.json.JSONObject().put("hata", "Jülide'nin sesli oturumu açılamadı (mikrofon izni ya da Gemini Live kotası). Metin söylenemedi.")
        }
        // Oturum yeni açıldıysa: bu TV ses çıkışını boşta uyutur (bkz. SessizCikis); çıkış uyanmadan konuşulursa
        // cümlenin başı ya da tamamı duyulmaz → çıkışın uyanması için bekle
        if (soyleIcinAcildi) SystemClock.sleep(2500)
        val bekle = java.util.concurrent.CountDownLatch(1)
        soyleBekleyen = bekle
        soyleGonderim = SystemClock.elapsedRealtime()
        Log.i(ETIKET, "Telefondan sesli söyletme (${m.length} karakter, şaka=$sakaModu)")
        // Şaka modunda Live zaten duyduğunu AYNEN tekrarlar: yalnız metni ver (talimat da okunmasın)
        l.metinGonder(if (sakaModu) m else "[TELEFONDAN YAZILI İSTEK] Aşağıdaki metni AYNEN, kelimesi kelimesine, Türkçe ve sesli söyle. " +
            "Başına ya da sonuna HİÇBİR ŞEY ekleme, araç çağırma:\n«$m»")
        val konustu = bekle.await(30, java.util.concurrent.TimeUnit.SECONDS)
        soyleBekleyen = null
        // "Tur bitti" = Gemini sesi ÜRETMEYİ bitirdi; hoparlörde hâlâ çalıyor olabilir → ÇALMA bitene kadar bekle
        val calmaSiniri = SystemClock.elapsedRealtime() + 30_000
        SystemClock.sleep(500)
        while (oynatici?.caliyor() == true && SystemClock.elapsedRealtime() < calmaSiniri) SystemClock.sleep(200)
        Log.i(ETIKET, "Telefondan sesli söyletme bitti: tur=${konustu}, çalma bitti, oturum ${if (soyleIcinAcildi) "kapanacak" else "açık kalıyor"}")
        if (soyleIcinAcildi) { soyleIcinAcildi = false; ana.postDelayed({ if (durum == Durum.DINLIYOR) bitir() }, 1000) }
        return if (konustu) org.json.JSONObject().put("sonuc", "TV hoparlöründen Jülide'nin sesiyle söylendi: «${m.take(120)}»")
        else org.json.JSONObject().put("hata", "Metin Jülide'ye verildi ama 30 sn içinde konuşması tamamlanmadı.")
    }

    /** Telefondan yazılan komutu sesli oturum açmadan yürütür; ara durumları ve sonucu telefona yazar. */
    private fun telefondanKomut(metin: String) {
        val m = metin.trim().take(500)
        if (m.isEmpty()) return
        sonKullaniciSozu = m
        // ok: true = yapıldı, false = yapılamadı, yok = bilgi/ara durum (telefon sayfası rozet gösterir)
        fun yanit(y: String, bitti: Boolean, ok: Boolean? = null) {
            telefon?.olayGonder("komut_yanit", org.json.JSONObject().put("m", y).put("bitti", bitti).apply { ok?.let { put("ok", it) } })
        }
        yanit("Komut alındı, çalışıyor…", false)
        araclar.oynatmaKilidi.sifirla()
        komutIsci.execute {
            Log.i(ETIKET, "Yazılı komut: $m")
            panel.durum("Telefon: ${m.take(40)}")
            // Uzun işlerde (film açma, ekranda gezinme) telefon "cevap gelmedi" sanmasın: 15 sn'de bir nabız
            val baslangic = SystemClock.elapsedRealtime()
            val sonAra = java.util.concurrent.atomic.AtomicReference("Çalışıyor…")
            val nabiz = object : Runnable {
                override fun run() {
                    yanit("${sonAra.get()} (${(SystemClock.elapsedRealtime() - baslangic) / 1000} sn)", false)
                    ana.postDelayed(this, 15_000)
                }
            }
            ana.postDelayed(nabiz, 15_000)
            var s = try {
                metinKomut.yurut(m) { ara -> sonAra.set(ara); yanit(ara, false); panel.durum(ara.take(40)) }
            } catch (e: Exception) { MetinKomut.Sonuc("Hata: ${e.message}", emptyList(), hata = true) }
            // "Açtım" yalnız gerçekten açıldıysa: söz denetçisi tutarsızlık bulursa uyarı ekle ve başarı sayma
            var ihlal = try { SozDenetcisi.degerlendir(s.mesaj, s.araclar) } catch (_: Exception) { null }
            // Sesli yoldaki gibi BİR düzeltme turu: model "seçiyorum" deyip araç çağırmadıysa ya da denemeden "erişemedim" dediyse
            // düzeltme mesajıyla bir kez daha çalıştırılır (geçmiş korunur; hızlı yol atlanır). (11.12.2026: "İbrahim profilini seçiyorum")
            ihlal?.let { i ->
                Log.w(ETIKET, "TANI söz denetimi (yazılı): iddia='${i.iddia}' neden='${i.neden}' → düzeltme turu")
                yanit("Denetim: \"${i.iddia}\" doğrulanmadı, yeniden deneniyor…", false)
                val ikinci = try {
                    metinKomut.yurut(SozDenetcisi.duzeltmeMesaji(i), hizliYol = false) { ara -> sonAra.set(ara); yanit(ara, false); panel.durum(ara.take(40)) }
                } catch (e: Exception) { null }
                if (ikinci != null) {
                    s = MetinKomut.Sonuc(ikinci.mesaj, s.araclar + ikinci.araclar)
                    ihlal = try { SozDenetcisi.degerlendir(ikinci.mesaj, ikinci.araclar) } catch (_: Exception) { null }
                }
            }
            ana.removeCallbacks(nabiz)
            Log.i(ETIKET, GorevOlcumu.satir("yazi", SystemClock.elapsedRealtime() - baslangic, null, metinKomut.sonModelTuru,
                s.araclar, s.mesaj.startsWith("✓ "), ihlal))
            Log.i(ETIKET, "Yazılı komut sonucu: basari=${s.basari} ihlal=${ihlal != null} araclar=${s.araclar.map { it.ad + ":" + it.basarili }}")
            if (ihlal == null) yanit(s.mesaj, true, s.basari)
            else yanit("${s.mesaj}\n⚠ Doğrulanmadı: ${ihlal.neden}", true, false)
        }
    }

    /** Sesli komut ("kendini güncelle") veya otomatik döngü tarafından çağrılır. */
    fun guncellemeyiKur(s: Guncelleme.Surum) {
        bekleyenSurum = null
        panel.goster("Yeni sürüm ${s.ad} indiriliyor…")
        kapsam.launch {
            try {
                withContext(Dispatchers.IO) { Guncelleme.kur(this@AsistanServisi, s) { y -> panel.durum("Yeni sürüm ${s.ad} indiriliyor… %$y") } }
                panel.durum("Kurulum için ekrandaki Yükle'ye basın. Ekran gelmediyse Jülide uygulamasını açın.")
            } catch (e: Exception) {
                panel.durum("Güncelleme yapılamadı: ${e.message}")
            }
            delay(6000)
            if (durum == Durum.BOSTA) panel.gizle()
        }
    }

    /** Eylemlerden hemen sonra TV'nin gösterdiği bildirim/uyarı yazıları (araç sonucuna eklenir; bkz. CihazTepkisi). */
    val cihazTepkisi = CihazTepkisi()

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val p = event.packageName?.toString() ?: return
            if (p != packageName && p != "com.android.systemui") aktifPaket = p
            if (p != packageName && CihazTepkisi.pencereUyarisiMi(event.className?.toString()))
                cihazTepkisi.ekle(SystemClock.elapsedRealtime(), "uyari", event.text.joinToString(" "))
        } else if (event?.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            kaydirmaOlayi(event)
        } else if (event?.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            // Yalnız ekrandaki kısa bildirimler (Toast); bildirim çubuğu bildirimleri değil
            if (event.packageName?.toString() != packageName && event.className?.toString()?.contains("Toast") == true)
                cihazTepkisi.ekle(SystemClock.elapsedRealtime(), "bildirim", event.text.joinToString(" "))
        }
    }

    // ---- Tarayıcıda sayfa konumu → telefon kaydırma şeridindeki çubuk
    private var sonKaydirma: org.json.JSONObject? = null
    private val kaydirmaGonder = Runnable { sonKaydirma?.let { telefon?.olayGonder("kaydirma_konum", it) } }

    private fun kaydirmaOlayi(e: AccessibilityEvent) {
        if (telefon == null || !::araclar.isInitialized) return
        val p = e.packageName?.toString() ?: return
        if (p != aktifPaket || !araclar.tarayiciPaketiMi(p)) return
        val max = e.maxScrollY
        if (max <= 0) return
        val gorunur = try { e.source?.let { val r = android.graphics.Rect(); it.getBoundsInScreen(r); r.height() } ?: 0 } catch (_: Exception) { 0 }
        // Sayfanın kendisi (küçük iç kutular değil): ekran yüksekliğinin yarısından büyük kaydırılabilir alan
        if (gorunur in 1 until resources.displayMetrics.heightPixels / 2) return
        sonKaydirma = org.json.JSONObject().put("y", e.scrollY.coerceIn(0, max)).put("max", max).put("gorunur", gorunur)
        ana.removeCallbacks(kaydirmaGonder)
        ana.postDelayed(kaydirmaGonder, 250)
    }

    override fun onInterrupt() {}

    /** TV beklemeye girince/çıkınca telefona hemen bildir (ışık 20 sn beklemeden kırmızı/yeşil olsun). */
    private val ekranAlici = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context?, i: Intent?) {
            Log.i(ETIKET, "Ekran: ${i?.action}")
            telefon?.nabizGonder()
            ana.postDelayed({ telefon?.nabizGonder() }, 1500)
        }
    }

    private fun ekranDinle() {
        try {
            registerReceiver(ekranAlici, android.content.IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON)
            })
        } catch (e: Exception) { Log.w(ETIKET, "Ekran dinlenemedi: ${e.message}") }
    }

    override fun onDestroy() {
        try { unregisterReceiver(ekranAlici) } catch (_: Exception) {}
        if (::araclar.isInitialized) araclar.uyku.iptal()
        telefon?.durdur()
        telefon = null
        bitir()
        ornek = null
        kapsam.cancel()
        super.onDestroy()
    }

    // ------------------------------------------------------------ telefon mikrofonu

    /** Ayara göre telefon köprüsünü başlatır/durdurur (servis bağlanınca ve ayar değişince). */
    fun telefonuAyarla() {
        val kod = ayarlar.telefonKodu
        telefon?.durdur()
        telefon = null
        if (!ayarlar.telefonAktif || kod.isBlank()) return
        telefon = TelefonKoprusu(kod, sesGeldi = { pcm, meta -> telefonSesi(pcm, meta) }, durumDegisti = { d ->
            Log.i(ETIKET, "Telefon: $d")
            when (d) {
                "telefon bağlandı" -> ana.post { if (durum != Durum.BAGLANIYOR) halBildir() }
                // Telefondaki "Jülide'yi aç / kapat" düğmesi
                "ac" -> ana.post { ekraniUyandir(); if (durum == Durum.BOSTA) oturumBaslat() }
                // Telefondaki "TV'yi kapat" düğmesi (onay telefonda alınır)
                "tv_kapat" -> ana.post {
                    araclar.uyku.iptal(); araclar.uyku.hemenKapat(araclar.adb)
                }
                "kapat" -> ana.post { if (durum != Durum.BOSTA) bitir() }
            }
        }, olayGeldi = { olay, yuk ->
            when (olay) {
                // Telefon sayfasındaki "Jülide'nin sesi" ayarı
                "ses_ayari" -> ana.post { sesAyariGeldi(yuk) }
                // Telefon sayfasındaki "TV'yi güncelle" düğmesi
                "guncelle" -> ana.post { telefondanGuncelle() }
                // Telefon sayfasındaki "Sistem testi" (1. aşama: yalnız okuyan kontroller; TestKosucusu)
                "test_baslat" -> {
                    val id = yuk.optString("id").take(24)
                    telefon?.olayGonder("test_basladi", org.json.JSONObject().put("id", id).put("surum", BuildConfig.VERSION_NAME))
                    testIsci.execute {
                        val l = try { TestKosucusu(this, araclar, ayarlar).calistir { r -> telefon?.olayGonder("test_sonuc", r.json().put("id", id)) } }
                            catch (e: Throwable) { Log.w(ETIKET, "Sistem testi: ${e.message}"); listOf(TestKosucusu.kesilme("", e)) }
                        try {
                            telefon?.olayGonder("test_bitti", (if (l == null) org.json.JSONObject().put("hata", "Test zaten çalışıyor")
                                else TestKosucusu.ozet(l)).put("id", id).put("surum", BuildConfig.VERSION_NAME))
                        } catch (e: Throwable) { Log.w(ETIKET, "Sistem testi sonucu gönderilemedi: ${e.message}") }
                    }
                }
                // Telefon sayfasındaki yazılı komut kutusu (sesli oturum açmadan)
                "komut" -> yuk.optString("m").let { m ->
                    // Sürmekte olan ekran görevini telefondan "dur" ile durdurma: komut kuyruğunu beklemeden
                    if (araclar.gezginiDurdur(m)) telefon?.olayGonder("komut_yanit", org.json.JSONObject()
                        .put("m", "Durduruluyor: görev bir sonraki adımda bırakılacak.").put("bitti", true).put("ok", true))
                    else telefondanKomut(m)
                }
                // Telefon sayfasındaki yön tuşları ve Tamam
                "tus" -> yuk.optString("t").let { t ->
                    tusIsci.execute {
                        val ok = try { araclar.kumandaTusu(t, yuk.optBoolean("bag", true)) } catch (e: Exception) { Log.w(ETIKET, "Telefon tuşu ($t): ${e.message}"); false }
                        telefon?.olayGonder("tus_onay", org.json.JSONObject().put("t", t).put("ok", ok)
                            .apply { araclar.sonTusMesaji?.let { put("m", it) }; yuk.optString("id").takeIf { it.isNotEmpty() }?.let { put("id", it.take(24)) } })
                    }
                }
                // Telefon sayfasındaki klavye: yalnız EN SON metin işlenir (hızlı yazımda kuyruk birikmez)
                "klavye" -> {
                    bekleyenKlavye = yuk
                    tusIsci.execute {
                        val y = bekleyenKlavye ?: return@execute
                        bekleyenKlavye = null
                        val r = try { araclar.telefonKlavye(y) } catch (e: Exception) { org.json.JSONObject().put("hata", e.message ?: "hata") }
                        telefon?.olayGonder("klavye_onay", r.put("canli", y.optBoolean("canli")).put("gonder", y.optBoolean("gonder")))
                    }
                }
                // Telefon sayfasındaki dokunmatik fare alanı: hareket anında (iş parçacığı beklemeden), tık/kaydırma sırayla
                "fare" -> if (yuk.has("tik") || yuk.has("kay")) tusIsci.execute {
                    // Tıklama/kaydırma sonucu telefona: işlem kimliğiyle (hangi işlemin onayı olduğu karışmasın)
                    val r = try { araclar.telefonFare(yuk) } catch (e: Exception) {
                        Log.w(ETIKET, "Telefon faresi: ${e.message}"); org.json.JSONObject().put("ok", false).put("yol", "hata: ${e.message?.take(60)}")
                    }
                    r?.let { o -> yuk.optString("id").takeIf { it.isNotEmpty() }?.let { o.put("id", it.take(24)) }; telefon?.olayGonder("fare_onay", o) }
                } else try { araclar.telefonFare(yuk) } catch (e: Exception) { Log.w(ETIKET, "Telefon faresi: ${e.message}") }
            }
        }, ekranAcik = { getSystemService(android.os.PowerManager::class.java)?.isInteractive != false }).also { it.baslat() }
    }

    /**
     * TV bekleme modundaysa ekranı açar (telefondaki "TV'yi aç" / "Jülide'yi aç").
     * Yalnızca TV beklemede ağa bağlı kalıyorsa işe yarar (Ayarlar → Ağ bekleme / Hızlı başlatma).
     */
    @Suppress("DEPRECATION")
    fun ekraniUyandir(): Boolean {
        val pm = getSystemService(android.os.PowerManager::class.java) ?: return false
        if (pm.isInteractive) return true
        return try {
            pm.newWakeLock(
                android.os.PowerManager.SCREEN_BRIGHT_WAKE_LOCK or android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "julide:uyandir"
            ).acquire(5_000)
            Log.i(ETIKET, "TV uyandırıldı (telefon)")
            true
        } catch (e: Exception) {
            Log.w(ETIKET, "TV uyandırılamadı: ${e.message}")
            false
        }
    }

    /** Telefona sohbet ve konuşma durumunu bildirir (sayfa düğmeyi ve dinleme eşiğini buna göre ayarlar). */
    private fun halBildir() {
        val ses = Uzak.sesDogrula(ayarlar.sesTercihi.ifBlank { uyari?.ses ?: "Kore" })
        val duygu = when (ayarlar.duyguTercihi) { 0 -> false; 1 -> true; else -> uyari?.duyguUyumu ?: false }
        telefon?.halGonder(durum != Durum.BOSTA, oynatici?.caliyor() == true, ses, duygu)
    }

    /** Telefon sayfasındaki "Jülide'nin sesi" ayarı: kaydedilir; sohbet açıksa yeni sesle yeniden başlatılır. */
    private fun sesAyariGeldi(yuk: org.json.JSONObject) {
        sesiUygula(yuk.optString("ses"), if (yuk.has("duygu")) yuk.optBoolean("duygu") else null, "telefon")
    }

    /** Ses seçimi (telefondan ya da TV ayarlarından): kaydedilir; sohbet açıksa yeni sesle yeniden başlatılır. Ana iş parçacığında çağrılmalı. */
    fun sesiUygula(istenen: String, duygu: Boolean?, kaynak: String) {
        val ses = Uzak.sesDogrula(istenen)
        ayarlar.sesTercihi = ses
        if (duygu != null) ayarlar.duyguTercihi = if (duygu) 1 else 0
        val acikti = durum != Durum.BOSTA
        Log.i(ETIKET, "Ses ayarı ($kaynak): $ses (istenen: $istenen), sohbet açık=$acikti")
        telefon?.olayGonder("ses_onay", org.json.JSONObject().put("ses", ses).put("yeniden_baslatildi", acikti)
            .put("duygu", ayarlar.duyguTercihi == 1))
        if (acikti) {
            // Ses yalnız oturum kurulurken seçilebilir: sohbeti yeni sesle yeniden başlat
            bitir()
            ana.postDelayed({ if (durum == Durum.BOSTA) oturumBaslat() }, 900)
        }
        halBildir()
    }

    /** Telefondan PCM geldi (okhttp iş parçacığı). */
    private fun telefonSesi(pcm: ByteArray, meta: JSONObject = JSONObject()) {
        val simdi = SystemClock.elapsedRealtime()
        // YANKI KORUMASI (mobil veride gecikme): Jülide TV'den konuşurken telefon bunu henüz bilmiyorsa
        // (jk=false) gelen ses büyük olasılıkla Jülide'nin kendi sesidir: söz kesilmez, modele gönderilmez.
        if (meta.has("jk") && !meta.optBoolean("jk") && oynatici?.caliyor(if (sakaModu) 1500 else 300) == true) return
        // Yeni konuşma: sayfa ilk parçayı b=1 ile işaretler; mobil ağdaki gecikmeli parçalar yeni konuşma sanılmaz.
        val yeniKonusma = if (meta.has("b")) meta.optInt("b") == 1 else simdi - sonTelefonSesi > 1_500
        sonTelefonSesi = simdi
        if (yeniKonusma) ana.post { telefonKonusmasiBasladi() }
        // Sohbet kapalıyken telefon sesi YOK SAYILIR: sohbet yalnız telefondaki "Jülide'yi aç" düğmesiyle
        // ya da kumanda tuşuyla açılır ("sohbeti kapat"tan sonra en ufak ses sohbeti yeniden açmasın).
        if (durum == Durum.BOSTA) return
        val m = mikrofon
        if (m != null && durum == Durum.DINLIYOR) {
            m.disaridanEkle(pcm)
        } else {
            synchronized(telefonTampon) {
                telefonTampon.addLast(pcm)
                var toplam = telefonTampon.sumOf { it.size }
                while (toplam > 4 * 32_000 && telefonTampon.isNotEmpty()) toplam -= telefonTampon.removeFirst().size
            }
        }
    }

    /**
     * Telefonda yeni bir konuşma başladı (sohbet açıkken): kumanda tuşuna basılmış gibi dinleme penceresi
     * açılır (video çalıyorsa duraklatılır). Jülide konuşuyorsa SÖZÜ KESİLİR: telefon kullanıcının yanında
     * olduğu için sesi TV hoparlöründen gelen Jülide sesinden çok daha güçlüdür; sayfa da Jülide konuşurken
     * algılama eşiğini yükseltir, böylece Jülide kendi sesiyle kendini kesmez.
     */
    private fun telefonKonusmasiBasladi() {
        when (durum) {
            Durum.BOSTA, Durum.BAGLANIYOR -> {}
            Durum.DINLIYOR -> {
                // Kalabalık modunda telefondaki her konuşma pencere açmaz: önce "Jülide" ya da tuş gerekir
                if (!DinlemeKapisi.telefonPencereAcsin(kalabalik, SystemClock.elapsedRealtime(), konusmaPenceresiBitis)) return
                // Jülide konuşurken telefonun duyduğu ses büyük olasılıkla TV'nin kendi sesi (yankı): sözünü KESME.
                // Söz kesmek için "Jülide" denir (uyandırma dinleyicisi) ya da kumanda tuşuna basılır.
                if (oynatici?.caliyor() == true) return
                konusmaPenceresiBitis = SystemClock.elapsedRealtime() + 12_000
                if (medyaAktif) konusOdagiAl()
                medyaSessizUyarisi = false
                panel.durum("Dinliyorum (telefon)…")
            }
        }
    }

    // ------------------------------------------------------------ kumanda tuşu

    private val GOOGLE_TUSLARI = setOf(
        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
    )
    @Volatile private var googleTutulan = -1

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!::ayarlar.isInitialized) return false
        val kod = event.keyCode

        if (ayarlar.tusOgrenme) {
            if (kod in YASAKLI) return false
            if (event.action == KeyEvent.ACTION_UP) {
                ayarlar.tetikTusu = kod
                ayarlar.tusOgrenme = false
                ana.post {
                    Toast.makeText(this, "Tetik tuşu kaydedildi: ${KeyEvent.keyCodeToString(kod)}", Toast.LENGTH_LONG).show()
                }
            }
            return true
        }

        // Google sonuç sayfası: aşağı/yukarı sonuçlar arasında gezinir, orta tuş seçili sonucu açar
        if (kod in GOOGLE_TUSLARI && ::araclar.isInitialized) {
            val orta = kod != KeyEvent.KEYCODE_DPAD_DOWN && kod != KeyEvent.KEYCODE_DPAD_UP
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (event.repeatCount > 0 && orta) return googleTutulan == kod
                val al = try { araclar.googleTusu(kod) } catch (e: Exception) { Log.w(ETIKET, "Google tuşu: ${e.message}"); false }
                if (al) { googleTutulan = kod; return true }
                if (event.repeatCount == 0) googleTutulan = -1
            } else if (event.action == KeyEvent.ACTION_UP && googleTutulan == kod) {
                googleTutulan = -1
                return true
            }
            return false
        }

        val tetik = ayarlar.tetikTusu
        val eslesti = if (tetik > 0) kod == tetik else kod in VARSAYILAN_TETIKLER
        if (!eslesti) return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            tusInisZamani = SystemClock.elapsedRealtime()
            // Kumanda mikrofonu bu tuşla açılır; mikrofon sesin gelişini beklesin (gerekirse kaydı yeniler).
            mikrofon?.tusaBasildi()
        }
        if (event.action == KeyEvent.ACTION_UP) {
            val uzun = tusInisZamani > 0 && SystemClock.elapsedRealtime() - tusInisZamani > 1000
            tusInisZamani = 0
            ana.post { if (uzun && durum != Durum.BOSTA) bitir() else tetiklendi() }
        }
        return true
    }

    fun tetiklendi() {
        when (durum) {
            Durum.BOSTA -> oturumBaslat()
            Durum.BAGLANIYOR -> bitir()
            Durum.DINLIYOR -> {
                // Oturum açıkken kısa basış: Jülide'yi sustur ve dinlemeye geç (video açıkken
                // mikrofonu 12 sn açar). Kapatmak için "sohbeti kapat" de ya da tuşa uzun bas.
                oynatici?.let { if (it.caliyor()) it.temizle("kumanda tuşuna basıldı") }
                konusmaPenceresiBitis = SystemClock.elapsedRealtime() + 12_000
                // Video/müzik açıksa konuşurken TV sesini sustur: odak alınca uygulamalar duraklar
                // (ya da sesini kısar), pencere bitince odak bırakılır ve kaldığı yerden devam eder.
                if (medyaAktif) konusOdagiAl()
                medyaSessizUyarisi = false
                panel.durum("Dinliyorum…")
            }
        }
    }

    // ------------------------------------------------------------ oturum

    fun oturumBaslat() {
        if (durum != Durum.BOSTA) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            panel.goster("Mikrofon izni yok — Jülide uygulamasını açıp izin verin.")
            ana.postDelayed({ if (durum == Durum.BOSTA) panel.gizle() }, 6000)
            return
        }
        durum = Durum.BAGLANIYOR
        val benimNo = ++oturumNo
        bekleyenKapat = false
        oturumSonuOynat = false
        kullaniciMetin.clear()
        asistanMetin.clear()
        sonKullaniciSozu = ""
        yeniTur = true
        konusmaPenceresiBitis = SystemClock.elapsedRealtime() + 12_000
        medyaSessizUyarisi = false
        yenidenDenemeler = 0
        sonMikrofonYenileme = 0L
        panel.goster("Bağlanıyor…")
        try {
            startForegroundService(Intent(this, MikrofonServisi::class.java))
        } catch (e: Exception) {
            Log.w(ETIKET, "Ön plan servisi başlatılamadı: ${e.message}")
        }

        kapsam.launch {
            try {
                // AÇILIŞ: kayıtlı uzak ayar varsa ağı BEKLEMEDEN onunla bağlan, güncel ayar arka planda alınır (sonraki
                // oturumda geçerli olur). Kayıt yoksa (ilk kurulum) eskisi gibi ağdan beklenir.
                val tBas = SystemClock.elapsedRealtime()
                val kayitliAyar = Uzak.kayitli(ayarlar)
                val y = kayitliAyar?.also { kapsam.launch(Dispatchers.IO) { runCatching { Uzak.getir(ayarlar) } } }
                    ?: withContext(Dispatchers.IO) { Uzak.getir(ayarlar) }
                val tAyar = SystemClock.elapsedRealtime()
                uyari = y
                bostaZamanAsimiMs = y.bostaSn * 1000L
                surekliSohbet = y.surekliSohbet
                kalabalik = ayarlar.kalabalikModu
                konusurkenDuraklat = y.konusurkenDuraklat
                araclar.abonelikler = y.abonelikler
                val talimat = withContext(Dispatchers.IO) { araclar.sistemTalimati() }
                val l = GeminiLive(this@AsistanServisi)
                live = l
                withContext(Dispatchers.IO) { l.baglan(ayarlar.geminiAnahtari, y, talimat, araclar.bildirimler()) }
                val tBag = SystemClock.elapsedRealtime()
                when (l.geriDonus) {
                    "duygu" -> {
                        // Duygu uyumu bu modelde reddedildi; seçilen ses KORUNDU
                        Log.w(ETIKET, "Duygu uyumu reddedildi (${l.modelEtiketi}); ${y.ses} sesiyle, duygu uyumu kapalı bağlanıldı")
                        telefon?.olayGonder("ses_onay", org.json.JSONObject().put("ses", y.ses).put("yeniden_baslatildi", false)
                            .put("duygu", false).put("uyari", "Duygu uyumu bu modelde desteklenmiyor; ${y.ses} sesi duygu uyumu olmadan kullanılıyor"))
                    }
                    "ses" -> {
                        Log.w(ETIKET, "Seçilen ses (${y.ses}, duygu=${y.duyguUyumu}) reddedildi; Kore sesiyle bağlanıldı")
                        telefon?.olayGonder("ses_onay", org.json.JSONObject().put("ses", "Kore").put("yeniden_baslatildi", false)
                            .put("duygu", false).put("uyari", "${y.ses} sesi bu modelde kullanılamadı; Kore ile bağlanıldı"))
                    }
                }
                if (durum != Durum.BAGLANIYOR || oturumNo != benimNo) {
                    l.kapat()
                    return@launch
                }
                val sesYon = getSystemService(AudioManager::class.java)
                val dusukSes = DusukSes({ sesYon.getStreamVolume(AudioManager.STREAM_MUSIC) }, { sesYon.isStreamMute(AudioManager.STREAM_MUSIC) }) { v ->
                    sesYon.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
                    Log.i(ETIKET, "TANI düşük ses: $v (en çok ${sesYon.getStreamMaxVolume(AudioManager.STREAM_MUSIC)})")
                }
                val oy = Oynatici(dusukSes) { panel.asistanSeviyesi(it) }
                oynatici = oy
                val kapi = SesKapisi(y.vadEsik, gonder = { live?.sesGonder(it) }, kapandi = { live?.sesAkisiBitti() })
                val m = Mikrofon(y.yankiEngelle, hata = { mesaj -> ana.post { hataGoster(mesaj) } }) { pcm ->
                    // Yarı çift yönlü: asistan konuşurken TV hoparlöründen gelen sesi modele geri gönderme.
                    run {
                        val r = pcmRms(pcm)
                        tPar++
                        if (r < 1.0) tSifir++
                        tRmsToplam += r
                        if (r > tRmsMaks) tRmsMaks = r
                    }
                    // Şaka modunda Jülide'nin tekrarı mikrofona geri girip sonsuz tekrar döngüsü yapmasın:
                    // hoparlör tamponu bitene kadar (+1,5 sn) TV mikrofonu kapalı. Normal modda davranış AYNI.
                    if (sakaModu && !oy.caliyor() && oy.caliyor(1500)) { tKapali++; return@Mikrofon }
                    if (oy.caliyor()) {
                        // Jülide konuşurken telefon mikrofonu TV hoparlöründen gelen sesi (Jülide'nin kendi sesi,
                        // TV+ yayını) duyar. Sesin yüksekliğiyle söz kesmek bu yankıda Jülide'yi sürekli susturuyordu
                        // (logda saatte ~70 "KOPMA kesme: telefon mikrofonunda konuşma"). Artık telefon sesi yalnız
                        // "Jülide" kelimesi için dinlenir; söz kesme "Jülide" deyince ya da kumanda tuşuyla olur.
                        if (SystemClock.elapsedRealtime() - sonTelefonSesi < 700) uyandirma?.besle(pcm)
                        tKapali++; return@Mikrofon
                    }
                    // Video/müzik çalarken TV sesi mikrofona girer: yalnız tetik tuşuyla açılan pencerede dinle.
                    val simdi = SystemClock.elapsedRealtime()
                    if (DinlemeKapisi.yol(surekliSohbet, simdi, konusmaPenceresiBitis, medyaAktif, konusOdagi != null, kalabalik) == DinlemeKapisi.Yol.YEREL) {
                        // TV sesi var ya da kalabalık modu: ses Gemini'ye GİTMEZ, yalnız yerel "Jülide" dinleyicisine gider
                        kapi.kes()
                        panel.mikrofonSeviyesi(0f)
                        uyandirma?.besle(pcm)
                        synchronized(sonSesler) {
                            sonSesler.addLast(pcm)
                            while (sonSesler.size > 75) sonSesler.removeFirst() // ~3 sn
                        }
                        return@Mikrofon
                    }
                    if (tamponuGonder) {
                        // Uyandırma: "Jülide, …" ile başlayan son saniyeleri de Gemini'ye ilet
                        tamponuGonder = false
                        val eski = synchronized(sonSesler) { sonSesler.toList().also { sonSesler.clear() } }
                        kapi.esikCarpani = 1.0
                        for (p in eski) kapi.isle(p)
                    }
                    val rms = pcmRms(pcm)
                    // Başka bir uygulama mikrofonu alırsa Android bize dijital sıfır verir
                    sifirParca = if (rms < 1.0) sifirParca + 1 else 0
                    panel.mikrofonSeviyesi(sesSeviyesi(rms, 7.0))
                    // TV sesi açıkken (pencere içinde) yalnız belirgin şekilde yüksek sesi konuşma say
                    kapi.esikCarpani = if (medyaAktif && konusOdagi == null) 2.2 else 1.0
                    kapi.isle(pcm)
                    // Konuşma sürerken bas-konuş penceresi kapanmasın
                    if (kapi.acik && konusmaPenceresiBitis > 0) konusmaPenceresiBitis = maxOf(konusmaPenceresiBitis, simdi + 3000)
                }
                sessizCikis = SessizCikis().also { it.baslat() }
                withContext(Dispatchers.IO) { m.baslat() }
                // m.baslat() sürerken bitir() çağrıldıysa mikrofonu geri bağlama, kendi kaynağını kapat
                if (durum != Durum.BAGLANIYOR || oturumNo != benimNo) {
                    m.durdur()
                    return@launch
                }
                mikrofon = m
                // Uzak ayar izin verse bile kullanıcı ayar ekranından açmadıkça uyandırma kelimesi çalışmaz.
                // Telefon mikrofonu bağlıyken de açılır (model inmişse): Jülide konuşurken söz kesmek için "Jülide" denir
                if (y.uyandirma && surekliSohbet && (ayarlar.uyandirmaAktif || kalabalik ||
                        (telefon != null && Uyandirma.modelHazirMi(this@AsistanServisi)))) {
                    uyandirma = Uyandirma(this@AsistanServisi, y.uyandirmaKelimeleri) { ana.post { uyandirmaDuyuldu() } }
                        .also { it.baslat() }
                }
                durum = Durum.DINLIYOR
                sonEtkinlik = SystemClock.elapsedRealtime()
                Log.i(ETIKET, "TANI açılış: ayar=${tAyar - tBas} ms (${if (kayitliAyar != null) "kayıtlı" else "ağdan"}) " +
                    "bağlantı=${tBag - tAyar} ms mikrofon=${sonEtkinlik - tBag} ms toplam=${sonEtkinlik - tBas} ms model=${l.modelEtiketi}")
                panel.durum("Jülide dinliyor…")
                // Oturumu telefondan gelen konuşma açtıysa, bağlanırken biriken sesi şimdi ilet.
                val bekleyen = synchronized(telefonTampon) { telefonTampon.toList().also { telefonTampon.clear() } }
                if (SystemClock.elapsedRealtime() - sonTelefonSesi < 8_000) bekleyen.forEach { m.disaridanEkle(it) }
                telefon?.durumGonder("Jülide dinliyor")
                halBildir()
                zamanlayici()
            } catch (e: Exception) {
                Log.e(ETIKET, "Oturum başlatılamadı", e)
                hataGoster(e.message ?: "Bilinmeyen hata")
            }
        }
    }

    private fun zamanlayici() {
        kapsam.launch {
            while (durum == Durum.DINLIYOR) {
                delay(500)
                val caliyor = oynatici?.caliyor() == true
                val simdi = SystemClock.elapsedRealtime()
                medyaAktif = medyaCaliyor()
                // Tanılama: Jülide'nin konuşmaya başlaması/bitmesi ve 2 sn'de bir mikrofon özeti
                if (caliyor != oncekiCaliyor) {
                    oncekiCaliyor = caliyor
                    Log.i(ETIKET, if (caliyor) "TANI olay: Jülide konuşmaya başladı" else "TANI olay: Jülide sustu")
                    halBildir()
                }
                if (simdi - sonTani >= 2000) {
                    sonTani = simdi
                    val n = tPar
                    if (n > 0) {
                        Log.i(ETIKET, "TANI mik: parça=$n sıfır=%${tSifir * 100 / n} ort=${(tRmsToplam / n).toInt()} maks=${tRmsMaks.toInt()} " +
                            "jülideKonuşuyor=$caliyor kapalı=$tKapali medya=$medyaAktif kaynak=${mikrofon?.kaynakAdi} odak=${odakIstegi != null || konusOdagi != null}")
                    } else {
                        Log.i(ETIKET, "TANI mik: HİÇ PARÇA GELMEDİ kaynak=${mikrofon?.kaynakAdi}")
                    }
                    tPar = 0; tSifir = 0; tRmsToplam = 0.0; tRmsMaks = 0.0; tKapali = 0
                }
                if (caliyor) {
                    sonEtkinlik = simdi
                    sonCalma = simdi
                    // Ses odağı yalnız Jülide konuşurken: video duraklamaz, sesi kısılır (ducking).
                    if (odakIstegi == null && konusOdagi == null) sesOdagiAl()
                } else if (odakIstegi != null && simdi - sonCalma > 800) {
                    sesOdagiBirak()
                }
                // Bas-konuş bitti ve Jülide sustu → videoyu geri bırak
                if (konusOdagi != null && !caliyor && simdi > konusmaPenceresiBitis && simdi - sonCalma > 1500) {
                    konusOdagiBirak()
                }
                // Kapanış: Jülide'nin veda cümlesi bitince (hiç konuşmazsa en geç 3 sn sonra) küre söner.
                if (bekleyenKapat && !caliyor && (sonCalma > kapatmaIstegi || simdi - kapatmaIstegi > 3000)) {
                    bitir()
                    break
                }
                if (!surekliSohbet && simdi - sonEtkinlik > bostaZamanAsimiMs) {
                    bitir()
                    break
                }
                if (!caliyor && !yenidenBaglaniyor) {
                    val sessizMik = sifirParca > 75 // ~3 sn
                    // Android mikrofonu susturduysa: görünmez ekranla servisi öndeyken yeniden başlat
                    // (en çok 20 sn'de bir; video duraklamasın diye Jülide konuşmuyorken)
                    // Çıkış uykuya geçtiyse (sessiz akış durduysa) yeniden başlat
                    // Bu TV'de ses yalnız kumanda mikrofonundan gelir (Asistan tuşuyla ~15 sn). Tuşa
                    // basılmamışken sıfır normaldir: sessiz çıkışı yeniden başlatmak gibi çareler aranmaz,
                    // kullanıcıya tuşa basması söylenir.
                    if (sessizMik && !mikrofonUyarisi) {
                        mikrofonUyarisi = true
                        Log.i(ETIKET, "Kumanda mikrofonu kapalı — konuşmak için Asistan tuşu bekleniyor")
                        panel.durum("Konuşmak için kumandadaki Asistan tuşuna basın")
                    } else if (!sessizMik && mikrofonUyarisi) {
                        mikrofonUyarisi = false
                        panel.durum("Jülide dinliyor…")
                    }
                }
                if (surekliSohbet && !caliyor && !yenidenBaglaniyor && !mikrofonUyarisi) {
                    val sessiz = simdi > konusmaPenceresiBitis && (medyaAktif || kalabalik)
                    if (sessiz && !medyaSessizUyarisi) {
                        medyaSessizUyarisi = true
                        val bas = if (kalabalik && !medyaAktif) "Kalabalık modu" else "Video açık"
                        panel.durum(if (uyandirma != null && Uyandirma.modelHazirMi(this@AsistanServisi))
                            "$bas — \"Jülide\" de ya da tuşa bas" else "$bas — konuşmak için tuşa bas")
                    } else if (!sessiz && medyaSessizUyarisi) {
                        medyaSessizUyarisi = false
                        panel.durum("Jülide dinliyor…")
                    }
                }
            }
        }
    }

    private val KAPATMA = listOf("sohbeti kapat", "sohbet kapat", "sohbeti bitir", "julide kapan", "julide kapat", "seni kapat", "konusmayi kapat", "konusmayi bitir")

    private fun kapatmaKomutuMu(metin: String): Boolean {
        val n = Uygulamalar.normal(metin)
        return KAPATMA.any { n.contains(it) }
    }

    /** Yerel dinleyici "Jülide"yi duydu: TV'yi kıs/duraklat, dinlemeye geç, son saniyeleri ilet. */
    private fun uyandirmaDuyuldu() {
        if (durum != Durum.DINLIYOR || bekleyenKapat) return
        // Jülide konuşurken "Jülide" dendi: kullanıcı söz kesmek istiyor
        oynatici?.let { if (it.caliyor()) it.temizle("kullanıcı 'Jülide' dedi") }
        konusmaPenceresiBitis = SystemClock.elapsedRealtime() + 10_000
        if (medyaAktif) konusOdagiAl()
        medyaSessizUyarisi = false
        tamponuGonder = true
        panel.durum("Dinliyorum…")
    }

    /** Araç: numara rozetlerini çiz / kaldır. */
    fun numaralariCiz(l: List<Pair<Int, android.graphics.Rect>>): Boolean = panel.numaralar(l)
    fun numaralariGizle() = panel.numaralariGizle()

    /** Araç: kullanıcı "tamam/kapat" dedi — asistanın veda cümlesi bitince kapat. */
    fun oturumuKapatIste() {
        if (bekleyenKapat) return
        kapatmaIstegi = SystemClock.elapsedRealtime()
        bekleyenKapat = true
        panel.durum("Sohbet kapatılıyor")
    }

    @Volatile private var kapatmaIstegi = 0L

    /** Video/müzik çalıyor mu? (Jülide'nin kendi sesi USAGE_ASSISTANT olduğu için sayılmaz.) */
    /**
     * Gerçekten video/müzik ÇALIYOR mu? activePlaybackConfigurations duraklatılmış/boşta bekleyen
     * oynatıcıları da listelediği için kullanılmaz (ilk komutta açılan uygulama mikrofonu kalıcı
     * susturuyordu). isMusicActive yalnız o an ses üreten akışlar için true döner; Jülide'nin kendi
     * sesi bittikten sonraki 1,5 sn sayılmaz.
     */
    private fun medyaCaliyor(): Boolean {
        // Jülide kendi sessiz akışını medya kanalından çaldığı için isMusicActive hep true olur;
        // bu yüzden 'TV'den video/müzik sesi geliyor' durumu öndeki uygulamaya göre tahmin edilir.
        val p = aktifPaket ?: return false
        if (p == packageName) return false
        val n = p.lowercase()
        if (OYNATICI_PAKET_IPUCLARI.any { n.contains(it) }) return true
        val ad = try {
            Uygulamalar.liste(this, hepsi = true).firstOrNull { it.paket == p }?.ad?.let { Uygulamalar.normal(it) }
        } catch (_: Exception) { null } ?: return false
        return OYNATICI_AD_IPUCLARI.any { (" $ad ").contains(" $it ") }
    }

    private val OYNATICI_PAKET_IPUCLARI = listOf(
        "youtube", "netflix", "disney", "amazon.avod", "amazonvideo", "primevideo", "spotify", "music",
        "tvcenter", "livetv", "tvplayer", "exoplayer", "mxtech", "vlc", "kodi", "plex", "twitch",
        "blutv", "exxen", "gain", "tabii", "trt", "puhutv", "todtv", "digiturk", "dsmart", "tivibu", "beinconnect", "ssport",
    )
    private val OYNATICI_AD_IPUCLARI = listOf(
        "tod", "canli tv", "prime video", "youtube", "spotify", "netflix", "disney", "exxen", "blutv", "tabii", "gain",
    )

    /**
     * Gemini bağlantısı kapandı (oturum süresi doldu / ağ koptu): sohbet bitmediyse aynı bağlamla
     * sessizce yeniden bağlan. Mikrofon ve küre çalışmaya devam eder.
     */
    private fun yenidenBaglan() {
        if (durum != Durum.DINLIYOR || bekleyenKapat || yenidenBaglaniyor) return
        val y = uyari ?: return bitir()
        if (++yenidenDenemeler > 5) {
            hataGoster("Gemini bağlantısı tekrar tekrar koptu.")
            return
        }
        yenidenBaglaniyor = true
        val eski = live
        val tutamac = eski?.tutamac ?: bekleyenTutamac
        bekleyenTutamac = tutamac
        live = null
        eski?.kapat()
        oynatici?.temizle("Gemini bağlantısı yeniden kuruluyor")
        panel.durum("Yeniden bağlanıyor…")
        kapsam.launch {
            try {
                val talimat = withContext(Dispatchers.IO) { araclar.sistemTalimati() }
                val l = GeminiLive(this@AsistanServisi)
                l.tutamac = tutamac
                try {
                    withContext(Dispatchers.IO) { l.baglan(ayarlar.geminiAnahtari, y, talimat, araclar.bildirimler()) }
                } catch (e: Exception) {
                    if (tutamac == null) throw e
                    l.kapat()
                    // Tutamaç geçersizse temiz bir oturumla devam et.
                    val t = GeminiLive(this@AsistanServisi)
                    withContext(Dispatchers.IO) { t.baglan(ayarlar.geminiAnahtari, y, talimat, araclar.bildirimler()) }
                    live = t
                    bekleyenTutamac = null
                    return@launch
                }
                if (durum != Durum.DINLIYOR) {
                    l.kapat()
                    return@launch
                }
                live = l
                bekleyenTutamac = null
            } catch (e: Exception) {
                Log.w(ETIKET, "Yeniden bağlanılamadı: ${e.message}")
                yenidenBaglaniyor = false
                delay(2000L * yenidenDenemeler)
                yenidenBaglan()
                return@launch
            } finally {
                if (live != null) {
                    yenidenBaglaniyor = false
                    if (durum == Durum.DINLIYOR) panel.durum("Jülide dinliyor…")
                    kapsam.launch {
                        delay(60_000)
                        if (live != null) yenidenDenemeler = 0
                    }
                }
            }
        }
    }

    @Volatile private var sonraKurulacak: Guncelleme.Surum? = null

    /** Araç: sesli "güncelle" — oturum kapanınca kurulum başlar. */
    fun guncellemeSonraKur(s: Guncelleme.Surum) {
        sonraKurulacak = s
    }

    fun bitir() {
        taniBekleyen?.let { taniYaz(it) }
        olcumuYaz()
        sakaModu = false
        hizli.kapat()
        val oncekiDurum = durum
        synchronized(telefonTampon) { telefonTampon.clear() }
        if (oncekiDurum != Durum.BOSTA) telefon?.halGonder(false, false)
        durum = Durum.BOSTA
        yenidenBaglaniyor = false
        bekleyenTutamac = null
        mikrofon?.durdur()
        mikrofon = null
        uyandirma?.durdur()
        uyandirma = null
        sessizCikis?.durdur()
        sessizCikis = null
        synchronized(sonSesler) { sonSesler.clear() }
        tamponuGonder = false
        live?.kapat()
        live = null
        oynatici?.kapat()
        oynatici = null
        sesOdagiBirak()
        konusOdagiBirak()
        try {
            stopService(Intent(this, MikrofonServisi::class.java))
        } catch (_: Exception) {
        }
        if (::panel.isInitialized) {
            panel.numaralariGizle()
            panel.gizle()
        }
        if (::araclar.isInitialized) araclar.imlec.gizle()
        sonraKurulacak?.let { s ->
            sonraKurulacak = null
            ana.postDelayed({ guncellemeyiKur(s) }, 1500)
        }
        if (oturumSonuOynat && oncekiDurum != Durum.BOSTA) {
            oturumSonuOynat = false
            ana.postDelayed({ medyaTusuGonder(KeyEvent.KEYCODE_MEDIA_PLAY) }, 600)
        }
    }

    private fun hataGoster(m: String) {
        bitir()
        panel.goster("Hata: $m")
        ana.postDelayed({ if (durum == Durum.BOSTA) panel.gizle() }, 7000)
    }

    // ------------------------------------------------------------ ses odağı ve medya

    private fun sesOdagiAl() {
        val am = getSystemService(AudioManager::class.java)
        val istek = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener { }
            .build()
        am.requestAudioFocus(istek)
        odakIstegi = istek
    }

    private fun sesOdagiBirak() {
        val istek = odakIstegi ?: return
        getSystemService(AudioManager::class.java).abandonAudioFocusRequest(istek)
        odakIstegi = null
    }

    private fun konusOdagiAl() {
        if (konusOdagi != null) return
        sesOdagiBirak()
        val tur = if (konusurkenDuraklat) AudioManager.AUDIOFOCUS_GAIN_TRANSIENT else AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        val istek = AudioFocusRequest.Builder(tur)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener { }
            .build()
        getSystemService(AudioManager::class.java).requestAudioFocus(istek)
        konusOdagi = istek
    }

    private fun konusOdagiBirak() {
        val istek = konusOdagi ?: return
        getSystemService(AudioManager::class.java).abandonAudioFocusRequest(istek)
        konusOdagi = null
    }

    /** Araçlardan çağrılır. "Oynat" oturum bitince tekrar gönderilir (ses odağı geri dönünce). */
    fun medyaTusu(kod: Int) {
        medyaTusuGonder(kod)
    }

    private fun medyaTusuGonder(kod: Int) {
        val am = getSystemService(AudioManager::class.java)
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, kod))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, kod))
    }

    // ------------------------------------------------------------ GeminiLive.Dinleyici (arka plan iş parçacığı)

    override fun sesGeldi(pcm: ByteArray) {
        sonEtkinlik = SystemClock.elapsedRealtime()
        oynatici?.ekle(pcm)
        panel.durum("Konuşuyor…")
    }

    override fun kesildi() {
        oynatici?.temizle("Gemini cevabı kesti (sesi kullanıcı konuşması sandı)")
    }

    /** Aynı aracın aynı argümanla tur içinde döngüye girmesini engeller. */
    private val aracKorumasi = AracKorumasi()

    /** TANI: tur kimliği (logda kopmaları aynı tura bağlamak için). */
    private var taniTurNo = 0L
    private var sonTakilma = 0
    private var takilmaOynatici: Oynatici? = null

    /**
     * TANI: Gemini "tur bitti" dediğinde Jülide hâlâ konuşuyor olabilir. Çalar ölçümleri (boşalma, duraklatma,
     * yazma hataları) ancak o turun sesi BİTİNCE okunur; böylece bir turun kopması sonraki tura karışmaz.
     */
    override fun tani(ozet: String) {
        ana.post {
            taniBekleyen?.let { taniYaz(it) } // önceki tur hâlâ bekliyorsa (yeni cevap başladı) önce onu kapat
            taniTurNo++
            taniBekleyen = taniTurNo to ozet
            taniBaslangic = SystemClock.elapsedRealtime()
            taniKontrol()
        }
    }

    private var taniBekleyen: Pair<Long, String>? = null
    private var taniBaslangic = 0L
    private val taniDenetle = Runnable { taniKontrol() }

    private fun taniKontrol() {
        val b = taniBekleyen ?: return
        val oy = oynatici
        if (oy != null && oy.caliyor(600) && SystemClock.elapsedRealtime() - taniBaslangic < 90_000) {
            ana.removeCallbacks(taniDenetle)
            ana.postDelayed(taniDenetle, 300)
            return
        }
        taniYaz(b)
    }

    private fun taniYaz(b: Pair<Long, String>) {
        taniBekleyen = null
        ana.removeCallbacks(taniDenetle)
        val oy = oynatici
        val toplam = oy?.takilma() ?: 0
        if (oy !== takilmaOynatici) { takilmaOynatici = oy; sonTakilma = 0 }
        val fark = (toplam - sonTakilma).coerceAtLeast(0)
        sonTakilma = toplam
        val cal = oy?.taniOzeti() ?: "çalar yok"
        val m = "${b.second} · hoparlör boşalması $fark · $cal"
        Log.i(ETIKET, "TANI tur #${b.first}: $m")
        telefon?.durumGonder(m)
    }

    override fun turBitti() {
        oynatici?.turSonu()
        // Telefondan istenen sesli söyleme: gönderimden SONRA biten ilk model turu = söylendi
        if (SystemClock.elapsedRealtime() - soyleGonderim > 400) soyleBekleyen?.countDown()
        ana.post {
            olcModelTuru++; olcSon = SystemClock.elapsedRealtime()
            yeniTur = true
            aracKorumasi.sifirla()
            medyaSessizUyarisi = false
            // Cevaptan sonra 8 sn takip penceresi: video/canlı yayın açılmış olsa bile kullanıcı
            // hemen ikinci komutu verebilsin (TV sesi varken konuşma eşiği yükseltilir).
            konusmaPenceresiBitis = maxOf(konusmaPenceresiBitis, SystemClock.elapsedRealtime() + 8000)
            if (durum == Durum.DINLIYOR && !bekleyenKapat) panel.durum("Jülide dinliyor…")
            // Söz denetimi: döküm geç gelebilir, araç sonucu sonrası devam konuşması olabilir → 1,5 sn sonra bak
            denetimSayaci = aracSayaci
            ana.removeCallbacks(sozDenetimi)
            ana.postDelayed(sozDenetimi, 1500)
            val cevap = asistanMetin.toString().trim()
            if (cevap.isNotEmpty()) telefon?.durumGonder("Jülide: $cevap")
        }
    }

    override fun kullaniciMetni(t: String) {
        sonEtkinlik = SystemClock.elapsedRealtime()
        ana.post {
            if (yeniTur) {
                olcumuYaz()
                araclar.oynatmaKilidi.sifirla()   // kullanıcı yeni bir şey söyledi: "geri çık" gibi istekler serbest
                olcBas = SystemClock.elapsedRealtime(); olcSon = olcBas; olcIlkCevap = 0L; olcModelTuru = 0; olcHizli = false; olcIhlal = null
                kullaniciMetin.clear()
                asistanMetin.clear()
                yeniTur = false
                hizli.yeniTur()
                ana.removeCallbacks(sozDenetimi)
                turAraclari.clear()
                turDuzeltildi = false
            }
            kullaniciMetin.append(t)
            sonKullaniciSozu = kullaniciMetin.toString()
            // Uzun ekran görevi sürerken "dur / vazgeç": görev bir sonraki adımda bırakılır (ses akışı değişmez)
            if (araclar.gezginiDurdur(kullaniciMetin.toString())) panel.durum("Durduruluyor…")
            if (durum == Durum.DINLIYOR && !bekleyenKapat && !sakaModu) hizli.metin(kullaniciMetin.toString())
            panel.metin(kullaniciMetin.toString(), asistanMetin.toString())
            // "Sohbeti kapat" modelin aracı çağırmasına bırakılmaz: duyulduğu an kapanış başlar
            // (veda cümlesi bitince küre söner).
            if (kapatmaKomutuMu(kullaniciMetin.toString())) oturumuKapatIste()
        }
    }

    override fun asistanMetni(t: String) {
        sonEtkinlik = SystemClock.elapsedRealtime()
        ana.post {
            yeniTur = false
            if (olcBas > 0L && olcIlkCevap == 0L) olcIlkCevap = SystemClock.elapsedRealtime()
            asistanMetin.append(t)
            panel.metin(kullaniciMetin.toString(), asistanMetin.toString())
        }
    }

    override fun aracCagrisi(ad: String, args: JSONObject): JSONObject {
        aracSayaci++
        calisanArac.incrementAndGet()
        try {
            // Model az sayıda ÜST araç görür; korumalar, hızlı yol ve söz denetçisi eski (iç) adlarla çalışır
            val c = araclar.cevir(ad, args)
            if (c.ad == AracYonlendirici.GECERSIZ) return c.args
            if (c.ad != ad) Log.i(ETIKET, "TANI araç çevirisi: $ad → ${c.ad} ${c.args}")
            val sonuc = aracCagrisiIc(c.ad, c.args)
            aracKaydet(c.ad, sonuc)
            return AracYonlendirici.sonucuCevir(sonuc)
        } finally {
            calisanArac.decrementAndGet()
        }
    }

    private fun aracCagrisiIc(ad: String, args: JSONObject): JSONObject {
        Log.i(ETIKET, "TANI olay: araç $ad")
        sonEtkinlik = SystemClock.elapsedRealtime()
        aracKorumasi.denetle(ad, args)?.let {
            Log.w(ETIKET, "TANI araç tekrarı engellendi: $ad ${AracKorumasi.normal(args)}")
            return it
        }
        hizli.modelCagrisi(ad, args)?.let {
            sonEtkinlik = SystemClock.elapsedRealtime()
            return it
        }
        panel.durum("İşlem: ${ad.replace('_', ' ')}")
        val sonuc = araclar.calistir(ad, args)
        aracKorumasi.kaydet(ad, args, sonuc)
        sonEtkinlik = SystemClock.elapsedRealtime()
        return sonuc
    }

    override fun hata(mesaj: String) {
        ana.post {
            when {
                durum == Durum.BOSTA -> Unit
                durum == Durum.DINLIYOR && !bekleyenKapat -> yenidenBaglan()
                else -> hataGoster(mesaj)
            }
        }
    }

    override fun kapandi() {
        ana.post {
            when {
                durum == Durum.BOSTA -> Unit
                durum == Durum.DINLIYOR && !bekleyenKapat -> yenidenBaglan()
                else -> bitir()
            }
        }
    }
}
