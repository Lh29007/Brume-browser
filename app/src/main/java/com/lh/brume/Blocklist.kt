package com.lh.brume

/**
 * Liste de domaines à bloquer. Un domaine bloque aussi ses sous-domaines :
 * si "doubleclick.net" est listé, "ad.doubleclick.net" est bloqué.
 *
 * Pur Kotlin, sans Android : testé en JVM (src/test).
 */
class Blocklist(private val domains: Set<String>) {

    fun isBlocked(host: String?): Boolean {
        if (host.isNullOrEmpty()) return false
        var candidate = host.lowercase()
        while (true) {
            if (candidate in domains) return true
            val dot = candidate.indexOf('.')
            if (dot < 0) return false
            candidate = candidate.substring(dot + 1)
        }
    }

    val size: Int get() = domains.size

    companion object {
        /** Lit une liste de domaines : une entrée par ligne, lignes vides et « # » ignorées. */
        fun parse(lines: Sequence<String>): Blocklist {
            val domains = lines
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .toSet()
            return Blocklist(domains)
        }
    }
}
