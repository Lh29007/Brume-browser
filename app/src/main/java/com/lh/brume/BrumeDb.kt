package com.lh.brume

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Historique et favoris, stockés en SQLite.
 *
 * SQLite direct plutôt que Room : aucune dépendance ni génération de code supplémentaire,
 * donc un APK plus léger.
 */
class BrumeDb(context: Context) : SQLiteOpenHelper(context, NAME, null, VERSION) {

    data class Entry(val url: String, val title: String)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE history (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "url TEXT NOT NULL, " +
                "title TEXT NOT NULL DEFAULT '', " +
                "visited_at INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX idx_history_url ON history(url)")
        db.execSQL(
            "CREATE TABLE favorites (" +
                "url TEXT PRIMARY KEY, " +
                "title TEXT NOT NULL DEFAULT '', " +
                "added_at INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 : rien à migrer pour l'instant
    }

    /** Enregistre une visite. Une même page répétée d'affilée n'est comptée qu'une fois. */
    fun recordVisit(url: String, title: String) {
        val db = writableDatabase
        val last = db.rawQuery("SELECT url FROM history ORDER BY id DESC LIMIT 1", null).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
        if (last == url) return

        db.insert("history", null, ContentValues().apply {
            put("url", url)
            put("title", title)
            put("visited_at", System.currentTimeMillis())
        })
        // Limite la taille de l'historique
        db.execSQL(
            "DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY id DESC LIMIT ?)",
            arrayOf<Any>(MAX_HISTORY)
        )
    }

    /** Adresses déjà visitées qui contiennent le texte saisi, les plus récentes d'abord. */
    fun suggestions(query: String, limit: Int = 8): List<String> {
        val escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        val pattern = "%$escaped%"
        return readableDatabase.rawQuery(
            "SELECT url FROM history WHERE url LIKE ? ESCAPE '\\' OR title LIKE ? ESCAPE '\\' " +
                "GROUP BY url ORDER BY MAX(visited_at) DESC LIMIT ?",
            arrayOf(pattern, pattern, limit.toString())
        ).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0)) }
        }
    }

    fun history(limit: Int = 200): List<Entry> = entries(
        "SELECT url, title FROM history GROUP BY url ORDER BY MAX(visited_at) DESC LIMIT ?",
        arrayOf(limit.toString())
    )

    fun clearHistory() {
        writableDatabase.delete("history", null, null)
    }

    fun favorites(): List<Entry> = entries(
        "SELECT url, title FROM favorites ORDER BY added_at DESC",
        null
    )

    fun isFavorite(url: String): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM favorites WHERE url = ?", arrayOf(url)).use { it.moveToFirst() }

    /** Ajoute ou retire un favori. Retourne true si la page est désormais en favori. */
    fun toggleFavorite(url: String, title: String): Boolean {
        val db = writableDatabase
        if (isFavorite(url)) {
            db.delete("favorites", "url = ?", arrayOf(url))
            return false
        }
        db.insertWithOnConflict(
            "favorites", null,
            ContentValues().apply {
                put("url", url)
                put("title", title)
                put("added_at", System.currentTimeMillis())
            },
            SQLiteDatabase.CONFLICT_REPLACE
        )
        return true
    }

    private fun entries(sql: String, args: Array<String>?): List<Entry> =
        readableDatabase.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) add(Entry(c.getString(0), c.getString(1) ?: ""))
            }
        }

    companion object {
        private const val NAME = "brume.db"
        private const val VERSION = 1
        private const val MAX_HISTORY = 1000
    }
}
