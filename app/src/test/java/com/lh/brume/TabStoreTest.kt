package com.lh.brume

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TabStoreTest {

    @Test
    fun ajouterRendLOngletActif() {
        val store = TabStore<String>()
        store.add("a")
        store.add("b")
        assertEquals("b", store.current)
        assertEquals(1, store.currentIndex)
    }

    @Test
    fun fermerLOngletActifSelectionneLeSuivant() {
        val store = TabStore<String>()
        listOf("a", "b", "c").forEach { store.add(it) }
        store.select("b")
        assertTrue(store.remove("b"))
        assertEquals("c", store.current)
        assertEquals(listOf("a", "c"), store.all)
    }

    @Test
    fun fermerLeDernierOngletActifSelectionneLePrecedent() {
        val store = TabStore<String>()
        listOf("a", "b", "c").forEach { store.add(it) }
        store.select("c")
        store.remove("c")
        assertEquals("b", store.current)
    }

    @Test
    fun fermerUnOngletAvantLActifDecaleLIndexSansChangerLActif() {
        val store = TabStore<String>()
        listOf("a", "b", "c").forEach { store.add(it) }
        store.select("c")
        assertFalse(store.remove("a"))
        assertEquals("c", store.current)
        assertEquals(1, store.currentIndex)
    }

    @Test
    fun fermerLeDernierOngletLaisseLeStoreVide() {
        val store = TabStore<String>()
        store.add("a")
        store.remove("a")
        assertEquals(0, store.size)
        assertNull(store.current)
        assertEquals(-1, store.currentIndex)
    }

    @Test
    fun selectionnerUnInconnuEstIgnore() {
        val store = TabStore<String>()
        store.add("a")
        assertFalse(store.select("z"))
        assertEquals("a", store.current)
    }

    @Test
    fun clearVideLeStore() {
        val store = TabStore<String>()
        store.add("a")
        store.add("b")
        store.clear()
        assertEquals(0, store.size)
        assertNull(store.current)
    }
}
