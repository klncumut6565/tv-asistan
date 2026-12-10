package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CihazTepkisiTest {
    @Test fun yalnizEylemdenSonrakilerGelir() {
        val t = CihazTepkisi()
        t.ekle(1_000, "bildirim", "Eski bildirim")
        t.ekle(2_100, "bildirim", "Devam etmek için giriş yapın")
        t.ekle(2_200, "uyari", "Bu içerik bölgenizde kullanılamıyor")
        assertEquals(listOf("bildirim: Devam etmek için giriş yapın", "uyari: Bu içerik bölgenizde kullanılamıyor"), t.sonrasi(2_000))
    }

    @Test fun tekrarVeKisaYazilarAtlanir() {
        val t = CihazTepkisi()
        t.ekle(10, "bildirim", "  ")
        t.ekle(11, "bildirim", "ok")
        t.ekle(12, "bildirim", "İnternet bağlantısı yok")
        t.ekle(13, "bildirim", "İnternet   bağlantısı yok")
        assertEquals(listOf("bildirim: İnternet bağlantısı yok"), t.sonrasi(0))
    }

    @Test fun enCokUcVeKapasite() {
        val t = CihazTepkisi(kapasite = 4)
        (1..6).forEach { t.ekle(it.toLong(), "bildirim", "Mesaj $it") }
        assertEquals(listOf("bildirim: Mesaj 4", "bildirim: Mesaj 5", "bildirim: Mesaj 6"), t.sonrasi(0))
    }

    @Test fun pencereSinifi() {
        assertTrue(CihazTepkisi.pencereUyarisiMi("android.app.AlertDialog"))
        assertTrue(CihazTepkisi.pencereUyarisiMi("androidx.appcompat.app.AppCompatDialog"))
        assertFalse(CihazTepkisi.pencereUyarisiMi("com.google.android.youtube.tv.MainActivity"))
        assertFalse(CihazTepkisi.pencereUyarisiMi(null))
    }
}
