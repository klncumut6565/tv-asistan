package com.siam.tvasistan.arastirma

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * API-Football (api-sports.io, resmî; ücretsiz plan günde 100 istek) — canlı skor kaynağı.
 * 1. AŞAMA: yalnız anahtar kurulumunda GERÇEK veriyle denetim raporu (3 istek). Canlı skor aracı 2. aşamada, ayrı onayla.
 * Anahtar repoda/APK'da YOK; telefondan şifreli kurulumla gelir, TV'de Keystore ile saklanır (Ayarlar.futbolAnahtari).
 * Ayrıştırma saf Kotlin (birim testli); ağ yalnız [kontrol] içinde.
 */
object FutbolApi {
    private const val TABAN = "https://v3.football.api-sports.io"

    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    /** API'nin "errors" alanı: boş dizi/nesne ise null, değilse okunur metin ("plan: Free plans do not have access…"). */
    fun hatalar(j: JSONObject): String? {
        val e = j.opt("errors") ?: return null
        val parcalar = when (e) {
            is JSONObject -> e.keys().asSequence().map { k -> "$k: ${e.optString(k)}" }.toList()
            is JSONArray -> (0 until e.length()).map { e.opt(it).toString() }
            else -> listOf(e.toString())
        }.filter { it.isNotBlank() }
        return parcalar.takeIf { it.isNotEmpty() }?.joinToString("; ")
    }

    /** /status → "Plan Free · bugün 3/100 istek" ya da null. */
    fun durumOzeti(j: JSONObject): String? {
        val r = j.optJSONObject("response") ?: return null
        val plan = r.optJSONObject("subscription")?.optString("plan").orEmpty()
        val istek = r.optJSONObject("requests")
        val kullanilan = istek?.optInt("current", -1) ?: -1
        val sinir = istek?.optInt("limit_day", -1) ?: -1
        if (plan.isBlank() && sinir < 0) return null
        return "Plan ${plan.ifBlank { "?" }} · bugün $kullanilan/$sinir istek"
    }

    /** /leagues?country=Turkey&current=true → "Süper Lig (203, 2026)" listesi (yalnız lig adı ve güncel sezon). */
    fun turkLigleri(j: JSONObject): List<String> {
        val r = j.optJSONArray("response") ?: return emptyList()
        return (0 until r.length()).mapNotNull { i ->
            val o = r.optJSONObject(i) ?: return@mapNotNull null
            val lig = o.optJSONObject("league") ?: return@mapNotNull null
            val sezon = o.optJSONArray("seasons")?.let { s ->
                (0 until s.length()).mapNotNull { s.optJSONObject(it) }.firstOrNull { it.optBoolean("current") }?.optInt("year")
            }
            "${lig.optString("name")} (${lig.optInt("id")}${sezon?.let { ", $it" } ?: ""})"
        }
    }

    /** /fixtures?live=all → Türkiye'deki canlı maçlar: "Çorum FK 0–4 Amed SK (88')". */
    fun turkCanliMaclar(j: JSONObject): List<String> {
        val r = j.optJSONArray("response") ?: return emptyList()
        return (0 until r.length()).mapNotNull { i ->
            val o = r.optJSONObject(i) ?: return@mapNotNull null
            if (o.optJSONObject("league")?.optString("country") != "Turkey") return@mapNotNull null
            val ev = o.optJSONObject("teams")?.optJSONObject("home")?.optString("name").orEmpty()
            val dep = o.optJSONObject("teams")?.optJSONObject("away")?.optString("name").orEmpty()
            val g = o.optJSONObject("goals")
            val dk = o.optJSONObject("fixture")?.optJSONObject("status")?.let { s ->
                if (s.isNull("elapsed")) s.optString("short") else "${s.optInt("elapsed")}'"
            }.orEmpty()
            "$ev ${g?.optInt("home") ?: "?"}–${g?.optInt("away") ?: "?"} $dep ($dk)"
        }
    }

    /** Anahtar geçerli mi (true/false) ya da denenemedi (null), ve kullanıcıya gösterilecek rapor. */
    data class Kontrol(val gecerli: Boolean?, val rapor: String)

    /** Rapor metnini üç yanıttan kurar (saf; test edilir). */
    fun raporKur(durum: JSONObject?, ligler: JSONObject?, canli: JSONObject?): Kontrol {
        if (durum == null) return Kontrol(null, "API-Football'a ulaşılamadı; anahtar kaydedildi ama denenemedi.")
        hatalar(durum)?.let { return Kontrol(false, "API-Football anahtarı kabul etmedi: $it") }
        val satirlar = mutableListOf("Anahtar geçerli ve TV'ye kaydedildi. ${durumOzeti(durum) ?: ""}".trim())
        satirlar += when {
            ligler == null -> "Ligler: sorgulanamadı."
            hatalar(ligler) != null -> "Ligler: ${hatalar(ligler)}"
            else -> turkLigleri(ligler).let { l -> if (l.isEmpty()) "Türkiye ligleri: bulunamadı." else "Türkiye ligleri: ${l.take(6).joinToString(", ")}" }
        }
        satirlar += when {
            canli == null -> "Canlı maçlar: sorgulanamadı."
            hatalar(canli) != null -> "Canlı maçlar: ${hatalar(canli)}"
            else -> turkCanliMaclar(canli).let { l ->
                if (l.isEmpty()) "Şu an Türkiye'de canlı maç yok (ya da ücretsiz planda görünmüyor)." else "Canlı: ${l.take(5).joinToString(" · ")}"
            }
        }
        return Kontrol(true, satirlar.joinToString("\n"))
    }

    private fun getir(anahtar: String, yol: String): JSONObject? = try {
        http.newCall(Request.Builder().url("$TABAN$yol").header("x-apisports-key", anahtar).build()).execute().use { r ->
            if (!r.isSuccessful) JSONObject().put("errors", JSONObject().put("http", "HTTP ${r.code}"))
            else JSONObject(r.body?.string().orEmpty())
        }
    } catch (_: Exception) { null }

    /** Kurulumda GERÇEK veriyle denetim (3 istek: status, Türkiye ligleri, canlı maçlar). Ağ iş parçacığında çağrılır. */
    fun kontrol(anahtar: String): Kontrol {
        val durum = getir(anahtar, "/status")
        if (durum == null || hatalar(durum) != null) return raporKur(durum, null, null)
        return raporKur(durum, getir(anahtar, "/leagues?country=Turkey&current=true"), getir(anahtar, "/fixtures?live=all"))
    }
}
