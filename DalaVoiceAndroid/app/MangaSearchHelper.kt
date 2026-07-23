package com.Dalavoice.app

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class MangaSource(
    val name: String,
    val url: String,
    val language: String,
    val isOfficial: Boolean,
    val isFree: Boolean,
    val isOriginal: Boolean,
)

data class MangaResult(
    val title: String,
    val originalTitle: String,
    val type: String,
    val status: String,
    val description: String,
    val genres: List<String>,
    val sources: List<MangaSource>,
    val found: Boolean,
)

object MangaSearchHelper {

    fun findManga(
        query: String,
        onSuccess: (MangaResult) -> Unit,
        onError: (String) -> Unit,
    ) {
        Thread {
            try {
                val url = URL("${ServerHelper.SERVER_URL}/find-Manga")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 30000
                connection.readTimeout = 30000

                val body = "{\"query\": \"${query.replace("\"", "\\\"")}\"}"
                connection.outputStream.write(body.toByteArray())
                connection.outputStream.flush()

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val json = JSONObject(response)

                    if (!json.optBoolean("found", false)) {
                        onError("Манга не найдена")
                        return@Thread
                    }

                    val sourcesArray = json.getJSONArray("sources")
                    val sources = mutableListOf<MangaSource>()
                    for (i in 0 until sourcesArray.length()) {
                        val s = sourcesArray.getJSONObject(i)
                        sources.add(MangaSource(
                            name = s.optString("name"),
                            url = s.optString("url"),
                            language = s.optString("language", "en"),
                            isOfficial = s.optBoolean("is_official"),
                            isFree = s.optBoolean("is_free"),
                            isOriginal = s.optBoolean("is_original"),
                        ))
                    }

                    val genresArray = json.optJSONArray("genres") ?: JSONArray()
                    val genres = (0 until genresArray.length()).map { genresArray.getString(it) }

                    onSuccess(MangaResult(
                        title = json.optString("title"),
                        originalTitle = json.optString("original_title"),
                        type = json.optString("type"),
                        status = json.optString("status"),
                        description = json.optString("description"),
                        genres = genres,
                        sources = sources,
                        found = true,
                    ))
                } else {
                    onError("Ошибка сервера: $responseCode")
                }
                connection.disconnect()

            } catch (e: Exception) {
                Log.e("MangaSearch", "Ошибка: ${e.message}")
                onError(e.message ?: "Ошибка поиска")
            }
        }.start()
    }

    fun getPopular(
        genre: String = "action",
        onSuccess: (List<MangaResult>) -> Unit,
        onError: (String) -> Unit,
    ) {
        Thread {
            try {
                val url = URL("${ServerHelper.SERVER_URL}/popular-Manga")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.connectTimeout = 30000
                connection.readTimeout = 30000

                val body = "{\"genre\": \"$genre\"}"
                connection.outputStream.write(body.toByteArray())
                connection.outputStream.flush()

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val jsonArray = JSONArray(response)
                    val results = mutableListOf<MangaResult>()

                    for (i in 0 until jsonArray.length()) {
                        val item = jsonArray.getJSONObject(i)
                        results.add(MangaResult(
                            title = item.optString("title"),
                            originalTitle = "",
                            type = item.optString("type"),
                            status = "",
                            description = item.optString("description"),
                            genres = listOf(genre),
                            sources = listOf(MangaSource(
                                name = item.optString("source_name"),
                                url = item.optString("url"),
                                language = "en",
                                isOfficial = true,
                                isFree = item.optBoolean("is_free"),
                                isOriginal = false,
                            )),
                            found = true,
                        ))
                    }
                    onSuccess(results)
                } else {
                    onError("Ошибка: $responseCode")
                }
                connection.disconnect()

            } catch (e: Exception) {
                onError(e.message ?: "Ошибка")
            }
        }.start()
    }
}