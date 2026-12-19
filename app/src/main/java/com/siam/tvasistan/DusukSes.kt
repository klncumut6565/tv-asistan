package com.siam.tvasistan

/**
 * TV sesi çok kısıkken (1-4) Jülide duyulmuyordu: konuşurken ses [KONUSMA]'ya çıkar, susunca eski haline döner.
 * Sessizde (0/mute) dokunmaz. Kullanıcı o sırada sesi değiştirdiyse onun ayarı kalır. Android'siz, birim testli.
 */
class DusukSes(private val oku: () -> Int, private val sessizMi: () -> Boolean, private val yaz: (Int) -> Unit) {
    companion object { const val KONUSMA = 5 }
    private var onceki: Int? = null

    @Synchronized fun basla() {
        if (onceki != null) return
        try {
            val v = oku()
            if (sessizMi() || v !in 1 until KONUSMA) return
            yaz(KONUSMA)
            if (oku() == KONUSMA) onceki = v
        } catch (_: Exception) { }
    }

    @Synchronized fun bitir() {
        val v = onceki ?: return
        onceki = null
        try { if (!sessizMi() && oku() == KONUSMA) yaz(v) } catch (_: Exception) { }
    }
}
