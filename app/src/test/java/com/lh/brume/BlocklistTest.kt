package com.lh.brume

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlocklistTest {

    private val list = Blocklist.parse(sequenceOf("# commentaire", "", "doubleclick.net", "  Criteo.com  "))

    @Test
    fun bloqueLeDomaineExact() {
        assertTrue(list.isBlocked("doubleclick.net"))
    }

    @Test
    fun bloqueLesSousDomaines() {
        assertTrue(list.isBlocked("ad.doubleclick.net"))
        assertTrue(list.isBlocked("a.b.doubleclick.net"))
    }

    @Test
    fun ignoreLaCasse() {
        assertTrue(list.isBlocked("AD.DoubleClick.NET"))
        assertTrue(list.isBlocked("static.criteo.com"))
    }

    @Test
    fun neBloquePasUnDomaineQuiSeContente() {
        // "notdoubleclick.net" contient la chaîne, mais ce n'est pas un sous-domaine
        assertFalse(list.isBlocked("notdoubleclick.net"))
        assertFalse(list.isBlocked("example.com"))
    }

    @Test
    fun hoteVideOuNullNeSontJamaisBloques() {
        assertFalse(list.isBlocked(null))
        assertFalse(list.isBlocked(""))
    }

    @Test
    fun ignoreCommentairesEtLignesVides() {
        assertEquals(2, list.size)
    }
}
