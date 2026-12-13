package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Test

/** Şaka modu YALNIZ açık istekle açılır; sıradan sohbet ve "tekrar dene" gibi istekler AÇMAZ (13.12.2026 vakası). */
class SakaModuTest {
    @Test fun acmasiGerekenler() {
        listOf(
            "Şaka modunu aç", "Jülide şaka modunu açar mısın", "şaka moduna geç",
            "Söylediklerimi tekrarla", "dediklerimi tekrar et", "ne dersem aynen tekrar et", "beni taklit et",
            "Söylediklerimi tekrarla: hu hu ben bir hayaletim",
        ).forEach { assertEquals(it, true, SakaModu.istendiMi(it)) }
    }

    @Test fun acmamasiGerekenler() {
        listOf(
            "nasılsın", "sohbet edelim", "bunu tekrar et", "tekrar dene", "son komutu tekrar et", "bir daha söyle",
            "sesi tekrar aç", "şaka yap", "bana bir şaka anlat", "şaka modunu kapat", "şaka modundan çık", "YouTube'u aç", "",
        ).forEach { assertEquals(it, false, SakaModu.istendiMi(it)) }
    }
}
