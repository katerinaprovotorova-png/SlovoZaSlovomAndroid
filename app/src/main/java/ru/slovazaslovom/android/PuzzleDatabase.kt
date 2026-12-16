package ru.slovazaslovom.android

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONObject
import java.util.Locale

data class Puzzle(
    val id: Int, val mode: String, val category: String, val title: String,
    val clue: String, val answer: String, val hint: String, val theme: String,
    val difficulty: String, val solved: Boolean = false, val hintUsed: Boolean = false
)

class PuzzleDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "slovo_za_slovom.db", null, 4) {

    private val appContext = context.applicationContext

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE puzzles (
            id INTEGER PRIMARY KEY, mode TEXT NOT NULL, category TEXT NOT NULL,
            title TEXT NOT NULL, clue TEXT NOT NULL, answer TEXT NOT NULL,
            hint TEXT NOT NULL, theme TEXT NOT NULL, difficulty TEXT NOT NULL
        )""")
        db.execSQL("""CREATE TABLE progress (
            puzzle_id INTEGER PRIMARY KEY REFERENCES puzzles(id) ON DELETE CASCADE,
            solved INTEGER NOT NULL DEFAULT 0, hint_used INTEGER NOT NULL DEFAULT 0,
            attempts INTEGER NOT NULL DEFAULT 0, updated_at INTEGER NOT NULL DEFAULT 0
        )""")
        seed(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) seed(db)
        if (oldVersion < 4) db.delete("puzzles", "mode=?", arrayOf("SCANWORD"))
    }

    private fun seed(db: SQLiteDatabase) {
        val source = appContext.assets.open("puzzles.json").bufferedReader().use { it.readText() }
        val items = JSONObject(source).getJSONArray("puzzles")
        db.beginTransaction()
        try {
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                if (item.getString("mode") != "CROSSWORD") continue
                val values = ContentValues().apply {
                    put("id", item.getInt("id")); put("mode", "CROSSWORD")
                    put("category", item.getString("category")); put("title", item.getString("title"))
                    put("clue", item.getString("clue")); put("answer", normalize(item.getString("answer")))
                    put("hint", item.getString("hint")); put("theme", item.getString("theme"))
                    put("difficulty", item.getString("difficulty"))
                }
                val updated = db.update("puzzles", values, "id=?", arrayOf(item.getInt("id").toString()))
                if (updated == 0) db.insertOrThrow("puzzles", null, values)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun getPuzzles(mode: String): List<Puzzle> {
        val result = mutableListOf<Puzzle>()
        val sql = """SELECT p.*, COALESCE(pr.solved,0), COALESCE(pr.hint_used,0)
            FROM puzzles p LEFT JOIN progress pr ON pr.puzzle_id=p.id
            WHERE p.mode='CROSSWORD' ORDER BY p.id"""
        readableDatabase.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) result += Puzzle(
                c.getInt(0), c.getString(1), c.getString(2), c.getString(3),
                c.getString(4), c.getString(5), c.getString(6), c.getString(7),
                c.getString(8), c.getInt(9)==1, c.getInt(10)==1
            )
        }
        return result
    }

    fun recordAttempt(id: Int, correct: Boolean) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        val changed = db.update("progress", ContentValues().apply {
            if (correct) put("solved", 1)
            put("attempts", getAttempts(db, id) + 1)
            put("updated_at", now)
        }, "puzzle_id=?", arrayOf(id.toString()))
        if (changed == 0) {
            db.insertOrThrow("progress", null, ContentValues().apply {
                put("puzzle_id", id); put("solved", if (correct) 1 else 0)
                put("attempts", 1); put("updated_at", now)
            })
        }
    }

    private fun getAttempts(db: SQLiteDatabase, id: Int): Int =
        db.rawQuery("SELECT attempts FROM progress WHERE puzzle_id=?", arrayOf(id.toString())).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }

    fun markHintUsed(id: Int) {
        val db = writableDatabase
        val changed = db.update("progress", ContentValues().apply {
            put("hint_used", 1); put("updated_at", System.currentTimeMillis())
        }, "puzzle_id=?", arrayOf(id.toString()))
        if (changed == 0) db.insertOrThrow("progress", null, ContentValues().apply {
            put("puzzle_id", id); put("hint_used", 1)
            put("updated_at", System.currentTimeMillis())
        })
    }

    fun solvedCount(): Int = scalar("SELECT COUNT(*) FROM progress pr INNER JOIN puzzles p ON p.id=pr.puzzle_id WHERE pr.solved=1 AND p.mode='CROSSWORD'")
    fun totalCount(): Int = scalar("SELECT COUNT(*) FROM puzzles WHERE mode='CROSSWORD'")

    private fun scalar(sql: String): Int =
        readableDatabase.rawQuery(sql, null).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    companion object {
        fun normalize(value: String): String =
            value.trim().uppercase(Locale("ru")).replace("Ё","Е").replace(" ","").replace("-","")
    }
}
