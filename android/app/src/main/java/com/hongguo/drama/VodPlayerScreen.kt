package com.hongguo.drama

import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

@OptIn(androidx.media3.common.util.UnstableApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun VodPlayerScreen(id: String, source: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var episodeUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var current by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var showEps by remember { mutableStateOf(false) }
    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    LaunchedEffect(id) {
        withContext(Dispatchers.Main) { loading = true }
        try {
            val d = withContext(Dispatchers.IO) { Api.vodDetail(id, source) }
            val urls = mutableListOf<String>()
            d?.optJSONArray("episodes")?.let { eps ->
                for (i in 0 until eps.length()) {
                    urls.add(eps.getJSONObject(i).optString("url"))
                }
            }
            episodeUrls = urls
        } catch (_: Exception) {}
        withContext(Dispatchers.Main) { loading = false }
    }

    DisposableEffect(Unit) {
        val p = ExoPlayer.Builder(context).build()
        exoPlayer = p
        onDispose { p.release(); exoPlayer = null }
    }

    LaunchedEffect(episodeUrls, current) {
        if (episodeUrls.isNotEmpty() && current < episodeUrls.size) {
            val url = episodeUrls[current]
            if (url.isNotEmpty()) {
                exoPlayer?.let { p ->
                    p.setMediaItem(MediaItem.fromUri(url))
                    p.prepare()
                    p.play()
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            loading -> LoadingBox(Modifier.fillMaxSize())
            episodeUrls.isEmpty() -> ErrorBox("播放源获取失败", onRetry = {}, Modifier.fillMaxSize())
            else -> {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "返回", tint = Color.White)
                    }
                    Text("第${current + 1}集 / ${episodeUrls.size}", color = Color.White, fontSize = 15.sp,
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = { showEps = true }) {
                        Text("选集", color = Color.White)
                    }
                }
            }
        }
    }

    if (showEps) {
        ModalBottomSheet(onDismissRequest = { showEps = false }, containerColor = Color(0xFF1A1A1A)) {
            Text("选集", color = Color.White, fontSize = 16.sp, modifier = Modifier.padding(16.dp))
            LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                itemsIndexed(episodeUrls) { idx, _ ->
                    Row(Modifier.fillMaxWidth().padding(12.dp)
                        .background(if (idx == current) Color(0xFFFF4757) else Color(0xFF2A2A2A),
                            androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        .clickable { current = idx; showEps = false }) {
                        Text("第${idx + 1}集", color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
