package com.hongguo.drama

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * API 层 —— 完全复用现有红果服务端（与 iOS 端同一后台）
 * 所有请求走 http://47.100.207.19，token 用 x-token 头
 */
object Api {
    const val BASE = "http://47.100.207.19"
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    var token: String = ""
    var sharecode: String = "5EIGEKAGSI"

    class ApiException(val code: Int, message: String) : Exception(message)

    private fun get(path: String, query: Map<String, String> = emptyMap(), authed: Boolean = false): String {
        val builder = StringBuilder(BASE + path)
        if (query.isNotEmpty()) {
            builder.append("?")
            query.entries.forEachIndexed { idx, (k, v) ->
                if (idx > 0) builder.append("&")
                builder.append(URLEncoder.encode(k, "UTF-8")).append("=")
                    .append(URLEncoder.encode(v, "UTF-8"))
            }
        }
        val reqBuilder = Request.Builder().url(builder.toString())
        if (authed && token.isNotEmpty()) reqBuilder.header("x-token", token)
        val resp = client.newCall(reqBuilder.build()).execute()
        resp.use {
            val body = it.body?.string() ?: ""
            if (!it.isSuccessful) {
                var msg = "接口请求失败 (${it.code})"
                try {
                    val obj = JSONObject(body)
                    msg = obj.optString("error", obj.optString("message", msg))
                } catch (_: Exception) {}
                throw ApiException(it.code, msg)
            }
            return body
        }
    }

    private fun post(path: String, body: JSONObject, authed: Boolean = false): String {
        val jsonBody = RequestBody.create(
            "application/json; charset=utf-8".toMediaTypeOrNull(), body.toString())
        val reqBuilder = Request.Builder().url(BASE + path).post(jsonBody)
        if (authed && token.isNotEmpty()) reqBuilder.header("x-token", token)
        val resp = client.newCall(reqBuilder.build()).execute()
        resp.use {
            val text = it.body?.string() ?: ""
            if (!it.isSuccessful) {
                var msg = "请求失败 (${it.code})"
                try {
                    val obj = JSONObject(text)
                    msg = obj.optString("error", obj.optString("message", msg))
                } catch (_: Exception) {}
                throw ApiException(it.code, msg)
            }
            // 服务端业务错误可能藏在 200 的 JSON 里
            try {
                val obj = JSONObject(text)
                if (obj.has("error")) throw ApiException(it.code, obj.getString("error"))
            } catch (e: ApiException) { throw e } catch (_: Exception) {}
            return text
        }
    }

    private fun s(o: JSONObject, key: String): String =
        if (o.isNull(key)) "" else o.optString(key, "")

    private fun parseSeries(o: JSONObject) = SeriesItem(
        id = s(o, "id"),
        title = s(o, "title"),
        coverUrl = s(o, "coverUrl").ifEmpty { s(o, "cover") },
        description = s(o, "description"),
        episodeCount = o.optInt("episodeCount", 0),
    )

    // ==================== 内容 ====================

    suspend fun feed(type: String = "real"): List<SeriesItem> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("/api/feed", mapOf("type" to type))).optJSONArray("items")
            ?: JSONArray()
        (0 until arr.length()).map { parseSeries(arr.getJSONObject(it)) }
    }

    suspend fun hot(): Pair<List<String>, List<SeriesItem>> = withContext(Dispatchers.IO) {
        val obj = JSONObject(get("/api/hot"))
        val words = obj.optJSONArray("words")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it) }
        } ?: emptyList()
        val items = obj.optJSONArray("items")?.let { arr ->
            (0 until arr.length()).map { parseSeries(arr.getJSONObject(it)) }
        } ?: emptyList()
        words to items
    }

    suspend fun search(kw: String): List<SeriesItem> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("/api/search", mapOf("q" to kw, "source" to "all")))
            .optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map { parseSeries(arr.getJSONObject(it)) }
    }

    suspend fun episodes(seriesId: String): List<EpisodeItem> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("/api/episodes/$seriesId")).optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            EpisodeItem(id = s(o, "id"), title = s(o, "title"))
        }
    }

    suspend fun play(episodeId: String): List<PlayStream> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("/api/play/$episodeId")).optJSONArray("streams") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            PlayStream(
                codec = if (o.isNull("codec")) null else o.optString("codec"),
                definition = if (o.isNull("definition")) null else o.optString("definition"),
                url = s(o, "url"),
            )
        }
    }

    /** 服务端解密后的标准 MP4 流地址（ExoPlayer 可直接播，支持 Range） */
    fun streamUrl(episodeId: String): String = "$BASE/api/stream/$episodeId"

    /** HEIC 封面代理（加载失败时的兜底，服务端需支持 /api/cover） */
    fun coverProxy(url: String): String =
        "$BASE/api/cover?url=${URLEncoder.encode(url, "UTF-8")}"

    // ==================== 账号 ====================

    suspend fun login(username: String, password: String): Pair<String, AccountUser> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("username", username).put("password", password)
            val obj = JSONObject(post("/api/auth/login", body))
            val tk = s(obj, "token")
            val u = obj.optJSONObject("user")
            val user = if (u != null) parseUser(u) else AccountUser(username = username)
            tk to user
        }

    suspend fun register(
        username: String, password: String, nickname: String? = null, avatar: String? = null
    ): Pair<String, AccountUser> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("username", username).put("password", password)
        if (!nickname.isNullOrEmpty()) body.put("nickname", nickname)
        if (!avatar.isNullOrEmpty()) body.put("avatar", avatar)
        val obj = JSONObject(post("/api/auth/register", body))
        val tk = s(obj, "token")
        val u = obj.optJSONObject("user")
        val user = if (u != null) parseUser(u) else AccountUser(username = username)
        tk to user
    }

    suspend fun me(): AccountUser = withContext(Dispatchers.IO) {
        val obj = JSONObject(get("/api/auth/me", authed = true))
        parseUser(obj.optJSONObject("user") ?: JSONObject())
    }

    suspend fun updateProfile(nickname: String?, avatar: String?): AccountUser =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
            if (!nickname.isNullOrEmpty()) body.put("nickname", nickname)
            if (!avatar.isNullOrEmpty()) body.put("avatar", avatar)
            val obj = JSONObject(post("/api/auth/profile", body, authed = true))
            parseUser(obj.optJSONObject("user") ?: obj)
        }

    suspend fun changePassword(old: String, newPwd: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("oldPassword", old).put("newPassword", newPwd)
        post("/api/auth/change-password", body, authed = true)
    }

    private fun parseUser(o: JSONObject) = AccountUser(
        id = s(o, "id"),
        username = s(o, "username"),
        nickname = if (o.isNull("nickname")) null else o.optString("nickname"),
        avatar = if (o.isNull("avatar")) null else o.optString("avatar"),
        role = s(o, "role"),
        disabled = o.optBoolean("disabled", false),
    )

    // ==================== 云端数据 ====================

    suspend fun getData(): CloudData = withContext(Dispatchers.IO) {
        val obj = JSONObject(get("/api/data", authed = true))
        val data = obj.optJSONObject("data") ?: JSONObject()
        val favs = data.optJSONArray("favorites")?.let { arr ->
            (0 until arr.length()).map { parseSeries(arr.getJSONObject(it)) }
        } ?: emptyList()
        val likes = data.optJSONArray("likedIds")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it) }
        } ?: emptyList()
        val progressObj = data.optJSONObject("progress") ?: JSONObject()
        val progress = mutableMapOf<String, WatchProgress>()
        progressObj.keys().forEach { key ->
            val p = progressObj.optJSONObject(key) ?: return@forEach
            progress[key] = WatchProgress(
                episodeId = s(p, "episodeId"),
                seriesId = s(p, "seriesId"),
                position = p.optLong("position", 0L),
                duration = p.optLong("duration", 0L),
                updatedAt = p.optLong("updatedAt", 0L),
            )
        }
        CloudData(favs, likes, progress)
    }

    suspend fun syncData(data: CloudData) = withContext(Dispatchers.IO) {
        val payload = JSONObject()
        val favArr = JSONArray()
        data.favorites.forEach {
            favArr.put(JSONObject().put("id", it.id).put("title", it.title)
                .put("coverUrl", it.coverUrl).put("description", it.description)
                .put("episodeCount", it.episodeCount))
        }
        payload.put("favorites", favArr)
        val likeArr = JSONArray()
        data.likedIds.forEach { likeArr.put(it) }
        payload.put("likedIds", likeArr)
        val progObj = JSONObject()
        data.progress.forEach { (k, p) ->
            progObj.put(k, JSONObject().put("episodeId", p.episodeId)
                .put("seriesId", p.seriesId).put("position", p.position)
                .put("duration", p.duration).put("updatedAt", p.updatedAt))
        }
        payload.put("progress", progObj)
        val body = JSONObject().put("data", payload)
        post("/api/data", body, authed = true)
    }

    // ==================== 评论 ====================

    suspend fun comments(seriesId: String): List<CommentItem> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("/api/comments", mapOf("seriesId" to seriesId), authed = true))
            .optJSONArray("comments") ?: JSONArray()
        (0 until arr.length()).map { parseComment(arr.getJSONObject(it)) }
    }

    suspend fun postComment(seriesId: String, text: String, parentId: String = "") =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("seriesId", seriesId).put("text", text)
            if (parentId.isNotEmpty()) body.put("parentId", parentId)
            post("/api/comments", body, authed = true)
        }

    suspend fun deleteComment(id: String) = withContext(Dispatchers.IO) {
        post("/api/comments/delete", JSONObject().put("id", id), authed = true)
    }

    private fun parseComment(o: JSONObject) = CommentItem(
        id = s(o, "id"),
        userId = s(o, "userId"),
        nickname = s(o, "nickname").ifEmpty { s(o, "username") },
        avatar = s(o, "avatar").ifEmpty { "🙂" },
        content = s(o, "text"),
        createdAt = o.optLong("createdAt", 0L),
        replyTo = s(o, "replyTo"),
        parentId = s(o, "parentId"),
    )

    // ==================== 配置 ====================

    suspend fun announcements(): List<Announcement> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("/api/announcements")).optJSONArray("announcements") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Announcement(
                id = s(o, "id"), title = s(o, "title"), content = s(o, "content"),
                pinned = o.optBoolean("pinned", false),
            )
        }
    }

    suspend fun marquee(): MarqueeConfig = withContext(Dispatchers.IO) {
        val o = JSONObject(get("/api/marquee"))
        MarqueeConfig(
            enabled = o.optBoolean("enabled", false),
            text = s(o, "text"),
            speed = o.optDouble("speed", 60.0),
            fontSize = o.optDouble("fontSize", 15.0),
            fontColor = s(o, "fontColor").ifEmpty { "#ffffff" },
            background = s(o, "background").ifEmpty { "#000000" },
            opacity = o.optDouble("opacity", 0.0),
        )
    }

    suspend fun pages(): DynamicPages = withContext(Dispatchers.IO) {
        val obj = JSONObject(get("/api/pages"))
        val pagesArr = obj.optJSONArray("pages") ?: JSONArray()
        val pages = (0 until pagesArr.length()).map { pi ->
            val po = pagesArr.getJSONObject(pi)
            val secArr = po.optJSONArray("sections") ?: JSONArray()
            val sections = (0 until secArr.length()).map { si ->
                val so = secArr.getJSONObject(si)
                val itemArr = so.optJSONArray("items") ?: JSONArray()
                val items = (0 until itemArr.length()).map { ii ->
                    val io = itemArr.getJSONObject(ii)
                    SectionItem(
                        title = s(io, "title"), cover = s(io, "cover"),
                        subtitle = s(io, "subtitle"), action = s(io, "action"),
                    )
                }
                PageSection(
                    type = s(so, "type"), title = s(so, "title"), subtitle = s(so, "subtitle"),
                    text = s(so, "text"), action = s(so, "action"),
                    columns = so.optInt("columns", 3), items = items,
                )
            }
            DynamicPage(id = s(po, "id"), name = s(po, "name"), sections = sections)
        }
        DynamicPages(obj.optInt("version", 0), pages)
    }

    // ==================== 影视 ====================

    suspend fun vodCategories(): List<VodCategory> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("/api/vod/categories")).optJSONArray("categories") ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            VodCategory(key = s(o, "key"), label = s(o, "label"))
        }
    }

    suspend fun vodList(category: String, page: Int = 1): List<VodItem> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("/api/vod/list", mapOf("category" to category, "page" to page.toString())))
            .optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).map { parseVod(arr.getJSONObject(it)) }
    }

    suspend fun vodDetail(id: String, source: String = ""): JSONObject? = withContext(Dispatchers.IO) {
        val q = mutableMapOf("id" to id)
        if (source.isNotEmpty()) q["source"] = source
        val obj = JSONObject(get("/api/vod/detail", q))
        if (obj.has("error")) null else obj
    }

    suspend fun vodPlayUrl(id: String, source: String, epIndex: Int): String = withContext(Dispatchers.IO) {
        val q = mapOf("id" to id, "source" to source, "ep" to epIndex.toString())
        val obj = JSONObject(get("/api/vodseg", q))
        s(obj, "url").ifEmpty { s(obj, "playUrl") }
    }

    private fun parseVod(o: JSONObject) = VodItem(
        id = s(o, "id"), source = s(o, "source"), title = s(o, "title"),
        cover = s(o, "cover"), year = s(o, "year"), area = s(o, "area"),
        typeName = s(o, "typeName"), remarks = s(o, "remarks"), score = s(o, "score"),
        actors = s(o, "actors"), director = s(o, "director"),
    )
}
