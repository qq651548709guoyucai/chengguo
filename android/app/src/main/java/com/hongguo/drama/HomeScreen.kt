package com.hongguo.drama

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(onPlay: (String, String, Int) -> Unit) {
    val categories = listOf("real" to "真人剧", "short" to "短剧", "drama" to "热播")
    var selectedType by remember { mutableStateOf("real") }
    var items by remember { mutableStateOf<List<SeriesItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var marquee by remember { mutableStateOf(MarqueeConfig()) }
    var announcements by remember { mutableStateOf<List<Announcement>>(emptyList()) }
    var showAnnouncement by remember { mutableStateOf<Announcement?>(null) }
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    fun load() {
        scope.launch {
            loading = true
            error = ""
            try {
                items = Api.feed(selectedType)
            } catch (e: Exception) {
                error = e.message ?: "加载失败"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        launch {
            try { marquee = Api.marquee() } catch (_: Exception) {}
        }
        launch {
            try {
                announcements = Api.announcements()
                announcements.firstOrNull { it.pinned || it.title.isNotEmpty() }?.let {
                    showAnnouncement = it
                }
            } catch (_: Exception) {}
        }
    }
    LaunchedEffect(selectedType) { load() }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        // 顶部标题 + 分类
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("熬夜看短剧", color = Color(0xFFFF4757), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        ) {
            categories.forEach { (key, label) ->
                FilterChip(
                    selected = selectedType == key,
                    onClick = { selectedType = key },
                    label = { Text(label) },
                    modifier = Modifier.padding(end = 8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFF4757),
                        selectedLabelColor = Color.White,
                        containerColor = Color(0xFF1A1A1A),
                        labelColor = Color.Gray,
                    ),
                )
            }
        }
        MarqueeBar(config = marquee, modifier = Modifier.padding(top = 6.dp))

        when {
            loading -> LoadingBox(Modifier.weight(1f))
            error.isNotEmpty() -> ErrorBox(error, onRetry = { load() }, modifier = Modifier.weight(1f))
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = gridState,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items) { item ->
                    DramaCard(item = item, onClick = { onPlay(item.id, item.title, 0) })
                }
            }
        }
    }

    // 公告弹窗
    showAnnouncement?.let { ann ->
        Dialog(onDismissRequest = { showAnnouncement = null }) {
            Column(
                Modifier.fillMaxWidth().background(Color(0xFF1A1A1A))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(ann.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text(ann.content, color = Color.LightGray, fontSize = 14.sp)
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { showAnnouncement = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4757)),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("知道了") }
            }
        }
    }
}
