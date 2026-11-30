package com.zuryat.chickens

import android.content.Context

const val LEVELS = 50

data class Entry(val ts: Long, val type: Int, val qty: Double, val money: Double, val note: String)

class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("zuryat", Context.MODE_PRIVATE)

    var price: String
        get() = p.getString("price", "") ?: ""
        set(v) { p.edit().putString("price", v).apply() }

    var chickens: String
        get() = p.getString("chickens", "") ?: ""
        set(v) { p.edit().putString("chickens", v).apply() }

    var sim: String
        get() = p.getString("sim", "") ?: ""
        set(v) { p.edit().putString("sim", v).apply() }

    var unlocked: Int
        get() = p.getInt("unlocked", 1)
        set(v) { p.edit().putInt("unlocked", v).apply() }

    fun stars(level: Int): Int = p.getInt("star_$level", 0)
    fun setStars(level: Int, s: Int) {
        if (s > stars(level)) p.edit().putInt("star_$level", s).apply()
    }
    fun totalStars(): Int = (1..LEVELS).sumOf { stars(it) }

    fun entries(): List<Entry> =
        (p.getString("entries", "") ?: "").lines().mapNotNull { l ->
            val a = l.split("|", limit = 5)
            if (a.size < 5) null else try {
                Entry(a[0].toLong(), a[1].toInt(), a[2].toDouble(), a[3].toDouble(), a[4])
            } catch (e: Exception) { null }
        }

    fun saveEntries(list: List<Entry>) {
        val s = list.joinToString("\n") {
            "${it.ts}|${it.type}|${it.qty}|${it.money}|${it.note.replace('|', ' ').replace('\n', ' ')}"
        }
        p.edit().putString("entries", s).apply()
    }

    fun history(): List<Pair<Long, String>> =
        (p.getString("history", "") ?: "").lines().mapNotNull { l ->
            val a = l.split("|", limit = 2)
            if (a.size < 2) null else a[0].toLongOrNull()?.let { it to a[1] }
        }

    fun addHistory(text: String) {
        val list = (listOf(System.currentTimeMillis() to text.replace('|', ' ').replace('\n', ' ')) + history()).take(30)
        p.edit().putString("history", list.joinToString("\n") { "${it.first}|${it.second}" }).apply()
    }

    fun clearHistory() { p.edit().remove("history").apply() }
}
