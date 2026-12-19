package com.cl0udly.r34client

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Post(
    val id: Long,
    val tags: List<String>,
    val previewUrl: String?,
    val fileUrl: String?,
    val rating: Int,
    val score: Double?,
)

object R34Settings {
    var apiKey: String? = null
    var userId: String? = null
}

object Rule34Client {
    const val BASE_URL = "https://rule34.xxx/index.php"
    private var lastCall: Long = 0

    fun throttle() {
        val now = System.currentTimeMillis()
        val wait = 1000L - (now - lastCall)
        if (wait > 0) {
            try {
                Thread.sleep(wait)
            } catch (_: InterruptedException) {
            }
        }
        lastCall = System.currentTimeMillis()
    }

    private fun encode(value: String): String {
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }

    fun fetchPosts(query: String, excludeTags: String?, limit: Int, pid: Long?): List<Post> {
        throttle()
        val params = mutableListOf<String>()
        params.add("page=dapi")
        params.add("s=post")
        params.add("q=index")
        params.add("json=1")
        val q = query.trim()
        if (q.isNotEmpty()) params.add("tags=" + encode(q))
        params.add("limit=" + limit)
        if (pid != null) params.add("pid=" + pid)
        val apiKey = R34Settings.apiKey
        if (apiKey != null && apiKey.isNotBlank()) params.add("api_key=" + encode(apiKey))
        val userId = R34Settings.userId
        if (userId != null && userId.isNotBlank()) params.add("user_id=" + encode(userId))
        val url = BASE_URL + "?" + params.joinToString("&")
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; rule34-client/1.0)")
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        val text = try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            return emptyList()
        }
        val trimmed = text.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val arr = try {
            JSONArray(trimmed)
        } catch (e: Exception) {
            return emptyList()
        }
        val posts = ArrayList<Post>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.optLong("id")
            val tags = obj.optString("tags").split(" ").filter { it.isNotBlank() }
            val previewUrl = obj.optString("preview_url").takeIf { it.isNotEmpty() }
            val fileUrl = obj.optString("file_url").takeIf { it.isNotEmpty() }
            val rating = obj.optInt("rating")
            val score = obj.optString("score").toDoubleOrNull()
            posts.add(Post(id, tags, previewUrl, fileUrl, rating, score))
        }
        return posts
    }

    fun filterExclude(posts: List<Post>, excludeTags: String?): List<Post> {
        val ex = excludeTags?.trim()?.split(" ")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        if (ex.isEmpty()) return posts
        return posts.filter { p -> ex.none { it -> p.tags.contains(it) } }
    }
}
