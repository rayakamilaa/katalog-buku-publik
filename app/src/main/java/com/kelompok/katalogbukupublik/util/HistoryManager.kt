package com.kelompok.katalogbukupublik.util

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kelompok.katalogbukupublik.ScanHistoryItem

class HistoryManager(context: Context) {
    private val prefs = context.getSharedPreferences("biblio_history_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getScanHistory(): List<ScanHistoryItem> {
        val json = prefs.getString("scan_history", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ScanHistoryItem>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveScanHistory(items: List<ScanHistoryItem>) {
        val json = gson.toJson(items)
        prefs.edit().putString("scan_history", json).apply()
    }

    fun addScanHistoryItem(item: ScanHistoryItem): List<ScanHistoryItem> {
        val current = getScanHistory().toMutableList()
        current.removeAll { it.isbn == item.isbn }
        current.add(0, item)
        saveScanHistory(current)
        return current
    }

    fun clearScanHistory() {
        prefs.edit().remove("scan_history").apply()
    }

    fun getSearchHistory(): List<String> {
        val json = prefs.getString("search_history", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSearchQuery(query: String): List<String> {
        if (query.isBlank()) return getSearchHistory()
        val current = getSearchHistory().toMutableList()
        current.removeAll { it.equals(query.trim(), ignoreCase = true) }
        current.add(0, query.trim())
        val json = gson.toJson(current)
        prefs.edit().putString("search_history", json).apply()
        return current
    }

    fun clearSearchHistory() {
        prefs.edit().remove("search_history").apply()
    }
}
