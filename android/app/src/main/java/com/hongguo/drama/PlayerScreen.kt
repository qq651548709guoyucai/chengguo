package com.hongguo.drama

import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.launch

@OptIn(androidx.media3.common.util.UnstableApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    seriesId: String,
    title: String,
    startIndex: Int,
    onBack: () -> Unit,
    onLoginRequired: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var episodes by remember { mutableStateOf<List<EpisodeItem>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(startIndex) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var showEpisodes by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var liked by remember { mutableStateOf(Store.isLiked(seriesId)) }
    var favorited by remember { mutableStateOf(Store.isFavorite(seriesId)) }
    var showLoginTip by remember { mutableStateOf(false) }

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    // 云端同步：先拉云端数据，只改对应字段，避免覆盖其他数据
    fun syncLikes() {
        if (!Store.isLoggedIn()) return
        scope.launch {
            try {
                val cloud = Api.getData()
                Api.syncData(cloud.copy(likedIds = Store.likedIds.toList()))
            } catch (_: Exception) {}
        }
    }
    fun syncFavorites() {
        if (!Store.isLoggedIn()) return
        scope.launch {
            try {
                val cloud = Api.getData()
                Api.syncData(cloud.copy(favorites = Store.favorites))
            } catch (_: Exception) {}
        }
    }

    // 加载选集
    LaunchedEffect(seriesId) {
        try {
            episodes = Api.episodes(seriesId)
            loading = false
        } catch (e: Exception) {
            error = e.message ?: "加载失败"
            loading = false
        }
    }

    // 切换剧集：游客限看前2集
    fun playEpisode(index: Int) {
        if (index < 0 || index >= episodes.size) return
        if (!Store.canPlay(index)) {
            showLoginTip = true
            return
        }
        currentIndex = index
        val epId = episodes[index].id
        exoPlayer?.let { p ->
            // 断点续播
            val prog = Store.getProgress(epId)
            val item = MediaItem.fromUri(Api.streamUrl(epId))
            p.setMediaItem(item)
            p.prepare()
            if (prog.position > 0) p.seekTo(prog.position)
            p.play()
        }
        // 同步本地进度记录（seriesId 关联）
        scope.launch {
            val p = Store.getProgress(epId)
            Store.setProgress(p.copy(episodeId = epId, seriesId = seriesId, updatedAt = System.currentTimeMillis()))
        }
    }

    // 创建 ExoPlayer
    DisposableEffect(Unit) {
        val p = ExoPlayer.Builder(context).build()
        exoPlayer = p
        onDispose {
            exoPlayer?.let { player ->
                // 保存当前进度
                if (episodes.isNotEmpty() && currentIndex < episodes.size) {
                    val epId = episodes[currentIndex].id
                    Store.setProgress(Store.getProgress(epId).copy(
                        episodeId = epId,
                        seriesId = seriesId,
                        position = player.currentPosition,
                        duration = player.duration.takeIf { it > 0 } ?: 0L,
                        updatedAt = System.currentTimeMillis(),
                    ))
                    // 登录后同步云端进度（合并，不覆盖收藏/点赞）
                    if (Store.isLoggedIn()) {
                        scope.launch {
                            try {
                                val cloud = Api.getData()
                                val prog = Store.getProgress(epId)
                                val merged = cloud.progress.toMutableMap()
                                merged[epId] = prog
                                Api.syncData(cloud.copy(progress = merged))
                            } catch (_: Exception) {}
                        }
                    }
                }
            }
            p.release()
            exoPlayer = null
        }
    }

    // 首集就绪后播放
    LaunchedEffect(episodes) {
        if (episodes.isNotEmpty()) playEpisode(currentIndex)
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            loading -> LoadingBox(Modifier.fillMaxSize())
            error.isNotEmpty() -> ErrorBox(error, onRetry = { /* 重试需重新进入 */ }, Modifier.fillMaxSize())
            else -> {
                // 视频画面
                if (episodes.isNotEmpty()) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = true
                                setShowFastForwardButton(true)
                                setShowRewindButton(true)
                                layoutParams = android.widget.FrameLayout.LayoutParams(
                                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(9f / 16f)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    // 上下滑动切集（阈值 100px）
                                    if (kotlin.math.abs(dragAmount) > 100f) {
                                        val next = if (dragAmount < 0) currentIndex + 1 else currentIndex - 1
                                        playEpisode(next)
                                    }
                                }
                            },
                    )
                }

                // 顶部标题栏
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "返回", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(title, color = Color.White, fontSize = 16.sp, maxLines = 1)
                        if (episodes.isNotEmpty()) {
                            Text("${episodes[currentIndex].title} · ${currentIndex + 1}/${episodes.size}",
                                color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }

                // 底部操作栏
                Row(
                    Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                        .background(Color(0x99000000)).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            liked = Store.toggleLike(seriesId)
                            syncLikes()
                        }) {
                        Icon(if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            "点赞", tint = if (liked) Color(0xFFFF4757) else Color.White)
                        Text(if (liked) "已赞" else "点赞", color = Color.White, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            favorited = Store.toggleFavorite(
                                SeriesItem(seriesId, title, "", "", episodes.size))
                            syncFavorites()
                        }) {
                        Icon(if (favorited) Icons.Default.Star else Icons.Default.StarBorder,
                            "收藏", tint = if (favorited) Color(0xFFFFD700) else Color.White)
                        Text(if (favorited) "已收藏" else "收藏", color = Color.White, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { showEpisodes = true }) {
                        Icon(Icons.Default.GridView, "选集", tint = Color.White)
                        Text("选集", color = Color.White, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { showComments = true }) {
                        Icon(Icons.Default.Comment, "评论", tint = Color.White)
                        Text("评论", color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    // 选集弹窗
    if (showEpisodes) {
        ModalBottomSheet(onDismissRequest = { showEpisodes = false },
            containerColor = Color(0xFF1A1A1A)) {
            Text("选集 · $title", color = Color.White, fontSize = 16.sp,
                modifier = Modifier.padding(16.dp))
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                itemsIndexed(episodes) { index, ep ->
                    val locked = !Store.canPlay(index)
                    val selected = index == currentIndex
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            .background(
                                if (selected) Color(0xFFFF4757) else Color(0xFF2A2A2A),
                                RoundedCornerShape(8.dp))
                            .clickable {
                                if (locked) { showLoginTip = true; showEpisodes = false }
                                else { playEpisode(index); showEpisodes = false }
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(ep.title, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        if (locked) Icon(Icons.Default.Lock, "登录解锁", tint = Color.Gray,
                            modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    // 评论弹窗
    if (showComments) {
        CommentsSheet(seriesId = seriesId, title = title, onDismiss = { showComments = false },
            onLoginRequired = { showComments = false; onLoginRequired() })
    }

    // 登录提示
    if (showLoginTip) {
        AlertDialog(
            onDismissRequest = { showLoginTip = false },
            title = { Text("登录后观看", color = Color.White) },
            text = { Text("游客只能观看前 2 集，登录后可观看全部剧集", color = Color.LightGray) },
            confirmButton = {
                TextButton(onClick = { showLoginTip = false; onLoginRequired() }) {
                    Text("去登录", color = Color(0xFFFF4757))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLoginTip = false }) { Text("取消", color = Color.Gray) }
            },
            containerColor = Color(0xFF1A1A1A),
        )
    }
}
