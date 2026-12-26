package com.siam.tvasistan

import android.content.Context

/** Kalıcı ayarlar (yalnızca bu TV'de saklanır). */
class Ayarlar(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("tv_asistan", Context.MODE_PRIVATE)

    /** Kullanıcının kendi Gemini API anahtarı (aistudio.google.com). APK'da/repoda YOKTUR. */
    var geminiAnahtari: String
        get() {
            p.getString("gemini_sifreli", null)?.let { s -> Kasa.coz(s)?.let { return it } }
            val eski = p.getString("gemini_anahtari", "") ?: ""
            if (eski.isNotBlank()) geminiAnahtari = eski // düz metinden şifreliye taşı
            return eski
        }
        set(v) {
            val k = v.trim()
            val sifreli = if (k.isBlank()) null else Kasa.sifrele(k)
            val e = p.edit()
            if (sifreli != null) e.putString("gemini_sifreli", sifreli).remove("gemini_anahtari")
            else e.remove("gemini_sifreli").putString("gemini_anahtari", k) // Keystore çalışmıyorsa son çare
            e.apply()
        }

    /**
     * API-Football anahtarı (canlı skor). Yalnız Keystore ile ŞİFRELİ saklanır (Gemini'deki düz metin yedeği YOK);
     * repoda/APK'da yok, telefondan şifreli karekod kurulumuyla gelir. Boş = canlı skor kapalı.
     */
    var futbolAnahtari: String
        get() = p.getString("futbol_sifreli", null)?.let { Kasa.coz(it) }.orEmpty()
        set(v) {
            val k = v.trim()
            val sifreli = if (k.isBlank()) null else Kasa.sifrele(k)
            if (sifreli != null) p.edit().putString("futbol_sifreli", sifreli).apply() else p.edit().remove("futbol_sifreli").apply()
        }

    var uzakEtag: String?
        get() = p.getString("uzak_etag", null)
        set(v) = p.edit().putString("uzak_etag", v).apply()

    /** Son başarıyla indirilen uzaktan ayar dosyası (internet yoksa bu kullanılır). */
    var uzakAyar: String?
        get() = p.getString("uzak_ayar", null)
        set(v) = p.edit().putString("uzak_ayar", v).apply()

    /** Öğrenilmiş tetik tuşu (KeyEvent kodu). -1 = varsayılan tuşlar. */
    var tetikTusu: Int
        get() = p.getInt("tetik", -1)
        set(v) = p.edit().putInt("tetik", v).apply()

    /** true iken basılan ilk tuş tetik tuşu olarak kaydedilir. */
    var tusOgrenme: Boolean
        get() = p.getBoolean("tus_ogrenme", false)
        set(v) = p.edit().putBoolean("tus_ogrenme", v).apply()

    /** Jülide'nin görmeyeceği/açmayacağı (pasif) uygulamaların paket adları. */
    var pasifUygulamalar: Set<String>
        get() = HashSet(p.getStringSet("pasif_uygulamalar", emptySet()) ?: emptySet())
        set(v) = p.edit().putStringSet("pasif_uygulamalar", HashSet(v)).apply()

    /** Yeni sürüm çıkınca otomatik indir ve kurulum onayını göster. */
    var otomatikGuncelleme: Boolean
        get() = p.getBoolean("oto_guncelleme", true)
        set(v) = p.edit().putBoolean("oto_guncelleme", v).apply()

    /** Telefon mikrofonu (Vercel sayfası) — varsayılan kapalı; ayar ekranındaki onay kutusundan açılır. */
    var telefonAktif: Boolean
        get() = p.getBoolean("telefon_aktif", false)
        set(v) = p.edit().putBoolean("telefon_aktif", v).apply()

    /** Telefon sayfasına girilecek eşleştirme kodu (ilk istekte üretilir). */
    var telefonKodu: String
        get() = p.getString("telefon_kodu", null) ?: TelefonKoprusu.yeniKod().also { telefonKodu = it }
        set(v) = p.edit().putString("telefon_kodu", v).apply()

    /**
     * "Jülide" uyandırma kelimesi. VARSAYILAN KAPALI: bu TV'nin dahili mikrofonu ses vermiyor, ses yalnız
     * kumandanın Asistan tuşuyla geliyor; sürekli dinleme ancak USB mikrofon takılınca anlamlı.
     * Kullanıcı ayar ekranındaki onay kutusundan açar.
     */
    /** Kullanıcının söylediği kanal adı → kanal numarası eşlemesi (ör. "atv" → "4"). JSON nesnesi. */
    /** TV+ kutusunun bağlı olduğu giriş ("HDMI 2"); boş = kutu yok. */
    var kutuGirisi: String
        get() = p.getString("kutu_girisi", "") ?: ""
        set(v) = p.edit().putString("kutu_girisi", v).apply()

    /** Ekranda TV+ kutusu mu var (Jülide kutu girişine geçince açılır, TV yayınına dönünce kapanır). */
    var kutuEtkin: Boolean
        get() = p.getBoolean("kutu_etkin", false)
        set(v) = p.edit().putBoolean("kutu_etkin", v).apply()

    /** Kutu girişi açıkken ön planda görünen paket (HDMI görüntüleyici); kutunun hâlâ ekranda olduğunu anlamak için. */
    var kutuPaketi: String
        get() = p.getString("kutu_paketi", "") ?: ""
        set(v) = p.edit().putString("kutu_paketi", v).apply()

    /** TV+ kutusundaki kanal numaraları (TV'nin anten kanallarından AYRI). */
    var kutuKanalHaritasi: Map<String, String>
        get() = try {
            val j = org.json.JSONObject(p.getString("kutu_kanal_haritasi", "{}") ?: "{}")
            j.keys().asSequence().associateWith { j.getString(it) }
        } catch (_: Exception) { emptyMap() }
        set(v) = p.edit().putString("kutu_kanal_haritasi", org.json.JSONObject(v).toString()).apply()

    /** TV+ kutusu kısayolları: ad → tuş dizisi metni ("sol*5, yukari*3, sag, tamam"). */
    var kutuKisayollari: Map<String, String>
        get() = try {
            val j = org.json.JSONObject(p.getString("kutu_kisayollari", "{}") ?: "{}")
            j.keys().asSequence().associateWith { j.getString(it) }
        } catch (_: Exception) { emptyMap() }
        set(v) = p.edit().putString("kutu_kisayollari", org.json.JSONObject(v).toString()).apply()

    /** Kanal anahtarı → TV'nin kanal adresi (content://android.media.tv/channel/<id>); arka planda öğrenilir. Gizli değil. */
    var kanalAdresleri: Map<String, String>
        get() = try {
            val j = org.json.JSONObject(p.getString("kanal_adresleri", "{}") ?: "{}")
            j.keys().asSequence().associateWith { j.getString(it) }
        } catch (_: Exception) { emptyMap() }
        set(v) = p.edit().putString("kanal_adresleri", org.json.JSONObject(v).toString()).apply()

    var kanalHaritasi: Map<String, String>
        get() = try {
            val j = org.json.JSONObject(p.getString("kanal_haritasi", "{}") ?: "{}")
            j.keys().asSequence().associateWith { j.getString(it) }
        } catch (_: Exception) { emptyMap() }
        set(v) = p.edit().putString("kanal_haritasi", org.json.JSONObject(v).toString()).apply()

    /** Jülide'nin kalıcı belleği (kullanıcının açıkça kaydettirdiği bilgiler, JSON). Bkz. Bellek. */
    var bellekJson: String
        get() {
            p.getString("bellek_sifreli", null)?.let { s -> Kasa.coz(s)?.let { return it } }
            val eski = p.getString("bellek", "[]") ?: "[]"
            if (eski != "[]") bellekJson = eski // düz metinden şifreliye taşı
            return eski
        }
        set(v) {
            val sifreli = Kasa.sifrele(v)
            val e = p.edit()
            if (sifreli != null) e.putString("bellek_sifreli", sifreli).remove("bellek")
            else e.remove("bellek_sifreli").putString("bellek", v) // Keystore çalışmıyorsa son çare
            e.apply()
        }

    /** Google sonuç sayfasında kumandanın aşağı/yukarı tuşları sonuçlar arasında gezinsin, orta tuş açsın. */
    var googleTusGezinme: Boolean
        get() = p.getBoolean("google_tus_gezinme", true)
        set(v) = p.edit().putBoolean("google_tus_gezinme", v).apply()

    /** Android'in varsayılan tarayıcısı yapılan paket (yeniden denememek için). */
    var varsayilanTarayici: String?
        get() = p.getString("varsayilan_tarayici", null)
        set(v) = p.edit().putString("varsayilan_tarayici", v).apply()

    /** Kalabalık modu: Jülide yalnız kumanda tuşundan ya da "Jülide" dendikten sonra dinler. */
    var kalabalikModu: Boolean
        get() = p.getBoolean("kalabalik_modu", false)
        set(v) = p.edit().putBoolean("kalabalik_modu", v).apply()

    /** Telefon sayfasından seçilen Jülide sesi (boş = uzaktan ayardaki ses). Uzak ayardan ÖNCELİKLİDİR. */
    var sesTercihi: String
        get() = p.getString("ses_tercihi", "") ?: ""
        set(v) = p.edit().putString("ses_tercihi", v).apply()

    /** YouTube "Kim izliyor?" ekranında seçilecek profil adı (ilk başarılı seçimde öğrenilir; boşsa ilk kişisel profil). */
    var youtubeProfili: String
        get() = p.getString("youtube_profili", "") ?: ""
        set(v) = p.edit().putString("youtube_profili", v.take(60)).apply()

    /** Prime Video "Kim izliyor?" profili (YouTube'dan ayrı). Hiç kaydedilmediyse eskisi gibi ortak kayda bakılır. */
    var primeProfili: String
        get() = p.getString("prime_profili", "").orEmpty().ifBlank { youtubeProfili }
        set(v) = p.edit().putString("prime_profili", v.take(60)).apply()

    /** TV+ "Kim izliyor?" profili (Prime/YouTube'dan ayrı). Varsayılan "Admin" (kullanıcının ana profili, 26.12.2026). */
    var tvplusProfili: String
        get() = p.getString("tvplus_profili", null) ?: "Admin"
        set(v) = p.edit().putString("tvplus_profili", v.take(60)).apply()

    /** Duygu uyumu tercihi: -1 = uzaktan ayar, 0 = kapalı, 1 = açık. */
    var duyguTercihi: Int
        get() = p.getInt("duygu_tercihi", -1)
        set(v) = p.edit().putInt("duygu_tercihi", v).apply()

    var uyandirmaAktif: Boolean
        get() = p.getBoolean("uyandirma_aktif", false)
        set(v) = p.edit().putBoolean("uyandirma_aktif", v).apply()
}
