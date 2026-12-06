package com.hongguo.drama

// ==================== 数据模型（对齐服务端 & iOS 端） ====================

data class SeriesItem(
    val id: String = "",
    val title: String = "",
    val coverUrl: String = "",
    val description: String = "",
    val episodeCount: Int = 0,
)

data class EpisodeItem(
    val id: String = "",
    val title: String = "",
)

data class PlayStream(
    val codec: String? = null,
    val definition: String? = null,
    val url: String = "",
)

data class AccountUser(
    val id: String = "",
    val username: String = "",
    val nickname: String? = null,
    val avatar: String? = null,
    val role: String = "",
    val disabled: Boolean = false,
) {
    val displayName: String get() = nickname?.trim()?.takeIf { it.isNotEmpty() } ?: username
    val avatarEmoji: String get() = avatar?.trim()?.takeIf { it.isNotEmpty() } ?: "🙂"
}

data class WatchProgress(
    val episodeId: String = "",
    val seriesId: String = "",
    val position: Long = 0L,
    val duration: Long = 0L,
    val updatedAt: Long = 0L,
)

data class CloudData(
    val favorites: List<SeriesItem> = emptyList(),
    val likedIds: List<String> = emptyList(),
    val progress: Map<String, WatchProgress> = emptyMap(),
)

data class CommentItem(
    val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val avatar: String = "",
    val content: String = "",
    val createdAt: Long = 0L,
    val replyTo: String = "",
    val parentId: String = "",
)

data class Announcement(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val pinned: Boolean = false,
)

data class MarqueeConfig(
    val enabled: Boolean = false,
    val text: String = "",
    val speed: Double = 60.0,
    val fontSize: Double = 15.0,
    val fontColor: String = "#ffffff",
    val background: String = "#000000",
    val opacity: Double = 0.0,
)

data class VodItem(
    val id: String = "",
    val source: String = "",
    val title: String = "",
    val cover: String = "",
    val year: String = "",
    val area: String = "",
    val typeName: String = "",
    val remarks: String = "",
    val score: String = "",
    val actors: String = "",
    val director: String = "",
)

data class VodCategory(
    val key: String = "",
    val label: String = "",
)

// ==================== 动态页面模型 ====================

data class PageSection(
    val type: String = "",
    val title: String = "",
    val subtitle: String = "",
    val text: String = "",
    val action: String = "",
    val columns: Int = 3,
    val items: List<SectionItem> = emptyList(),
)

data class SectionItem(
    val title: String = "",
    val cover: String = "",
    val subtitle: String = "",
    val action: String = "",
)

data class DynamicPage(
    val id: String = "",
    val name: String = "",
    val sections: List<PageSection> = emptyList(),
)

data class DynamicPages(
    val version: Int = 0,
    val pages: List<DynamicPage> = emptyList(),
)
