package com.siam.tvasistan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoogleGezginiTest {
    @Test fun citeAdresi() {
        assertEquals("https://tr.wikipedia.org/wiki/Kemal_Sunal", GoogleGezgini.citedenAdres("https://tr.wikipedia.org › wiki › Kemal_Sunal"))
        assertEquals("https://www.imdb.com", GoogleGezgini.citedenAdres("www.imdb.com"))
        assertNull(GoogleGezgini.citedenAdres("https://www.sozcu.com.tr › 2026 › gundem › ..."))
        assertNull(GoogleGezgini.citedenAdres("Kemal Sunal - Vikipedi"))
    }

    @Test fun kokAlanAdi() {
        assertEquals("wikipedia.org", GoogleGezgini.kokAlan("m.tr.wikipedia.org"))
        assertEquals("ornek.com.tr", GoogleGezgini.kokAlan("www.ornek.com.tr"))
        assertEquals("imdb.com", GoogleGezgini.kokAlan("www.imdb.com"))
        assertNull(GoogleGezgini.kokAlan("localhost"))
    }

    @Test fun adresCubugundanAlanAdi() {
        assertEquals("tr.wikipedia.org", GoogleGezgini.adrestenHost("https://tr.wikipedia.org/wiki/Kemal_Sunal"))
        assertEquals("ornek.com", GoogleGezgini.adrestenHost("ornek.com/film?x=1"))
        assertNull(GoogleGezgini.adrestenHost("Google'da ara ya da adres yaz"))
        assertNull(GoogleGezgini.adrestenHost(""))
    }
}
