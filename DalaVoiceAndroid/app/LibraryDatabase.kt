package com.Dalavoice.app

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// Простое хранилище без базы данных
// Сохраняем список манг в SharedPreferences как JSON
data class TitleEntity(
    val id: Long = System.currentTimeMillis(),
    val name: String,
    val sourceUrl: String,
    val coverUri: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

object LibraryStorage {

    private const val PREFS_NAME = "Manga_library"
    private const val KEY_TITLES = "titles"
    private val gson = Gson()

    // Получить все тайтлы
    fun getTitles(context: Context): List<TitleEntity> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_TITLES, null) ?: return emptyList()
        val type = object : TypeToken<List<TitleEntity>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    // Добавить тайтл
    fun addTitle(context: Context, title: TitleEntity) {
        val titles = getTitles(context).toMutableList()
        titles.add(0, title) // добавляем в начало
        saveTitles(context, titles)
    }

    // Удалить тайтл
    fun deleteTitle(context: Context, id: Long) {
        val titles = getTitles(context).filter { it.id != id }
        saveTitles(context, titles)
    }

    private fun saveTitles(context: Context, titles: List<TitleEntity>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_TITLES, gson.toJson(titles)).apply()
    }
}