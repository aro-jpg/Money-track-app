package com.example.mymoneytracker

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class TransactionStore(context: Context) {
    private val prefs = context.getSharedPreferences("money_data", Context.MODE_PRIVATE)

    fun all(): List<MoneyTransaction> {
        val arr = JSONArray(prefs.getString("items", "[]"))
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                MoneyTransaction(o.getLong("id"), o.getDouble("amount"), o.getString("type"),
                    o.optString("category", "Other"), o.optString("note", ""),
                    o.getLong("date"), o.optString("source", "Manual"))
            }.getOrNull()
        }.sortedByDescending { it.date }
    }

    fun add(t: MoneyTransaction): Boolean {
        val items = all().toMutableList()
        if (items.any { it.id == t.id }) return false
        items.add(t)
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().put("id", it.id).put("amount", it.amount).put("type", it.type)
                .put("category", it.category).put("note", it.note).put("date", it.date).put("source", it.source))
        }
        prefs.edit().putString("items", arr.toString()).apply()
        return true
    }
}
