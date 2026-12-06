package com.hongguo.drama

import android.content.Context
import android.content.SharedPreferences

/**
 * 本地会话 & 数据缓存
 * token 与用户资料持久化，登录后 Api.token 全局生效
 */
object Store {
    private const val PREF = "cg_drama_prefs"
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        Api.token = getToken()
    }

    fun getToken(): String = prefs.getString("token", "") ?: ""
    fun setToken(token: String) {
        prefs.edit().putString("token", token).apply()
        Api.token = token
    }
    fun clearToken() {
        prefs.edit().remove("token").apply()
        Api.token = ""
    }

    fun getUser(): AccountUser = AccountUser(
        id = prefs.getString("user_id", "") ?: "",
        username = prefs.getString("username", "") ?: "",
        nickname = prefs.getString("nickname", null),
        avatar = prefs.getString("avatar", null),
        role = prefs.getString("role", "") ?: "",
        disabled = prefs.getBoolean("disabled", false),
    )

    fun setUser(u: AccountUser) {
        prefs.edit()
            .putString("user_id", u.id)
            .putString("username", u.username)
            .putString("nickname", u.nickname)
            .putString("avatar", u.avatar)
            .putString("role", u.role)
            .putBoolean("disabled", u.disabled)
            .apply()
    }

    fun clearUser() {
        prefs.edit().remove("user_id").remove("username").remove("nickname")
            .remove("avatar").remove("role").remove("disabled").apply()
    }

    fun isLoggedIn(): Boolean = getToken().isNotEmpty()

    // ---------- 本地收藏/点赞/进度（未登录也能用，登录后与云端合并） ----------

    var favorites: MutableList<SeriesItem>
        get() {
            val raw = prefs.getString("favorites", "[]") ?: "[]"
            return try {
                val arr = org.json.JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    SeriesItem(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        coverUrl = o.optString("coverUrl"),
                        description = o.optString("description"),
                        episodeCount = o.optInt("episodeCount"),
                    )
                }.toMutableList()
            } catch (_: Exception) { mutableListOf() }
        }
        set(value) {
            val arr = org.json.JSONArray()
            value.forEach {
                arr.put(org.json.JSONObject().put("id", it.id).put("title", it.title)
                    .put("coverUrl", it.coverUrl).put("description", it.description)
                    .put("episodeCount", it.episodeCount))
            }
            prefs.edit().putString("favorites", arr.toString()).apply()
        }

    var likedIds: MutableSet<String>
        get() = (prefs.getStringSet("likedIds", emptySet()) ?: emptySet()).toMutableSet()
        set(value) = prefs.edit().putStringSet("likedIds", value).apply()

    fun getProgress(episodeId: String): WatchProgress {
        val raw = prefs.getString("prog_$episodeId", "") ?: ""
        if (raw.isEmpty()) return WatchProgress(episodeId = episodeId)
        return try {
            val o = org.json.JSONObject(raw)
            WatchProgress(
                episodeId = o.optString("episodeId"),
                seriesId = o.optString("seriesId"),
                position = o.optLong("position"),
                duration = o.optLong("duration"),
                updatedAt = o.optLong("updatedAt"),
            )
        } catch (_: Exception) { WatchProgress(episodeId = episodeId) }
    }

    fun setProgress(p: WatchProgress) {
        val o = org.json.JSONObject().put("episodeId", p.episodeId)
            .put("seriesId", p.seriesId).put("position", p.position)
            .put("duration", p.duration).put("updatedAt", p.updatedAt)
        prefs.edit().putString("prog_${p.episodeId}", o.toString()).apply()
    }

    fun toggleFavorite(item: SeriesItem): Boolean {
        val list = favorites
        val exists = list.any { it.id == item.id }
        if (exists) list.removeAll { it.id == item.id } else list.add(item)
        favorites = list
        return !exists
    }

    fun isFavorite(id: String): Boolean = favorites.any { it.id == id }

    fun toggleLike(id: String): Boolean {
        val set = likedIds
        val exists = set.contains(id)
        if (exists) set.remove(id) else set.add(id)
        likedIds = set
        return !exists
    }

    fun isLiked(id: String): Boolean = likedIds.contains(id)

    /** 游客限看：免费集数（前2集），登录用户不限 */
    fun canPlay(episodeIndex: Int): Boolean {
        if (isLoggedIn()) return true
        return episodeIndex < 2
    }
}
