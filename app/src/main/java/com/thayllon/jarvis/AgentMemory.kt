package com.thayllon.jarvis

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AgentMemory(context: Context) : SQLiteOpenHelper(context, "jarvis_memory.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE conversations(id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, body TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE memories(id INTEGER PRIMARY KEY AUTOINCREMENT, value TEXT NOT NULL UNIQUE, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE patterns(pattern TEXT PRIMARY KEY, uses INTEGER NOT NULL DEFAULT 0, last_used INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun addMessage(role: String, body: String) {
        if (body.isBlank()) return
        writableDatabase.insert("conversations", null, ContentValues().apply {
            put("role", role)
            put("body", body.take(6000))
            put("created_at", System.currentTimeMillis())
        })
        writableDatabase.execSQL("DELETE FROM conversations WHERE id NOT IN (SELECT id FROM conversations ORDER BY id DESC LIMIT 80)")
    }

    fun rememberExplicitly(text: String): Boolean {
        val normalized = text.trim()
        val marker = listOf("lembre que", "lembre-se que", "guarde que", "memorize que")
            .firstOrNull { normalized.lowercase().contains(it) } ?: return false
        val start = normalized.lowercase().indexOf(marker) + marker.length
        val value = normalized.substring(start).trim().trimEnd('.', '!', '?')
        if (value.isBlank()) return false
        writableDatabase.insertWithOnConflict("memories", null, ContentValues().apply {
            put("value", value.take(500))
            put("created_at", System.currentTimeMillis())
        }, SQLiteDatabase.CONFLICT_IGNORE)
        return true
    }

    fun recordPattern(command: String) {
        val q = command.lowercase()
        val pattern = when {
            "youtube" in q || "whatsapp" in q || "chrome" in q || "abrir " in q -> "abrir aplicativos"
            "pesquise" in q || "pesquisar" in q || "procure" in q -> "pesquisa"
            "arquivo" in q || "documento" in q || "pdf" in q -> "arquivos e documentos"
            "leia a tela" in q || "ler tela" in q -> "leitura de tela"
            else -> return
        }
        val db = writableDatabase
        val now = System.currentTimeMillis()
        val statement = db.compileStatement("UPDATE patterns SET uses=uses+1, last_used=? WHERE pattern=?")
        statement.bindLong(1, now)
        statement.bindString(2, pattern)
        val changed = statement.executeUpdateDelete()
        statement.close()
        if (changed == 0) db.insert("patterns", null, ContentValues().apply {
            put("pattern", pattern)
            put("uses", 1)
            put("last_used", now)
        })
    }

    fun clearAll() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("conversations", null, null)
            db.delete("memories", null, null)
            db.delete("patterns", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun contextForAi(): String {
        val db = readableDatabase
        val memories = mutableListOf<String>()
        db.rawQuery("SELECT value FROM memories ORDER BY id DESC LIMIT 20", null).use { c ->
            while (c.moveToNext()) memories.add(c.getString(0))
        }
        val patterns = mutableListOf<String>()
        db.rawQuery("SELECT pattern, uses FROM patterns ORDER BY uses DESC LIMIT 8", null).use { c ->
            while (c.moveToNext()) patterns.add("${c.getString(0)} (${c.getInt(1)} vezes)")
        }
        val recent = mutableListOf<String>()
        db.rawQuery("SELECT role, body FROM conversations ORDER BY id DESC LIMIT 8", null).use { c ->
            while (c.moveToNext()) recent.add("${c.getString(0)}: ${c.getString(1).take(500)}")
        }
        return buildString {
            if (memories.isNotEmpty()) append("Memórias explicitamente salvas pelo usuário:\n").append(memories.joinToString("\n")).append("\n")
            if (patterns.isNotEmpty()) append("Padrões de uso observados localmente (não são regras):\n").append(patterns.joinToString("\n")).append("\n")
            if (recent.isNotEmpty()) append("Contexto recente:\n").append(recent.reversed().joinToString("\n"))
        }.take(5000)
    }
}
