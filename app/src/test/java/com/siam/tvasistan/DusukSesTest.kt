package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Test

class DusukSesTest {
    private var ses = 2
    private var sessiz = false
    private val d = DusukSes({ ses }, { sessiz }, { ses = it })

    @Test fun kisikkenYukselirSonraDoner() { d.basla(); assertEquals(5, ses); d.basla(); d.bitir(); assertEquals(2, ses) }
    @Test fun yeterliSeseDokunmaz() { ses = 12; d.basla(); assertEquals(12, ses); d.bitir(); assertEquals(12, ses) }
    @Test fun sessizeDokunmaz() {
        ses = 0; d.basla(); assertEquals(0, ses)
        ses = 3; sessiz = true; d.basla(); assertEquals(3, ses)
    }
    @Test fun kullanicininDegisikligiKalir() { d.basla(); ses = 8; d.bitir(); assertEquals(8, ses) }
    @Test fun sesIzniYoksaCokmez() {
        val x = DusukSes({ 2 }, { false }, { throw SecurityException() }); x.basla(); x.bitir()
    }
}
