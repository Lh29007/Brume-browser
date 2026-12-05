package com.lh.brume

/**
 * Liste ordonnée des onglets et de l'onglet actif.
 *
 * Ne dépend pas d'Android : la logique est testée en JVM (src/test).
 */
class TabStore<T> {

    private val items = mutableListOf<T>()
    private var index = -1

    val size: Int get() = items.size
    val all: List<T> get() = items.toList()
    val current: T? get() = items.getOrNull(index)
    val currentIndex: Int get() = index

    /** Ajoute un élément à la fin et le rend actif. */
    fun add(item: T) {
        items.add(item)
        index = items.lastIndex
    }

    /** Rend actif un élément déjà présent. Retourne false s'il est inconnu. */
    fun select(item: T): Boolean {
        val i = items.indexOf(item)
        if (i < 0) return false
        index = i
        return true
    }

    /**
     * Retire un élément. Si c'était l'élément actif, le voisin (suivant, sinon précédent)
     * devient actif. Retourne true si l'élément retiré était actif.
     */
    fun remove(item: T): Boolean {
        val i = items.indexOf(item)
        if (i < 0) return false
        val wasCurrent = i == index
        items.removeAt(i)
        index = when {
            items.isEmpty() -> -1
            wasCurrent -> i.coerceAtMost(items.lastIndex)
            i < index -> index - 1
            else -> index
        }
        return wasCurrent
    }

    fun clear() {
        items.clear()
        index = -1
    }
}
