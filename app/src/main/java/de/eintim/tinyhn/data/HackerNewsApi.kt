package de.eintim.tinyhn.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class HackerNewsApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getTopStoryIds(): List<Long> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$BASE_URL/topstories.json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("Failed to fetch top stories: ${response.code}")
            val body = response.body?.string() ?: throw Exception("Empty response")
            json.decodeFromString<List<Long>>(body)
        }
    }

    suspend fun getStory(id: Long): HnStory? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$BASE_URL/item/$id.json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val body = response.body?.string() ?: return@withContext null
            if (body == "null") return@withContext null
            json.decodeFromString<HnStory>(body)
        }
    }

    companion object {
        private const val BASE_URL = "https://hacker-news.firebaseio.com/v0"
    }
}
