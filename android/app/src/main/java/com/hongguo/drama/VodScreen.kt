package com.hongguo.drama

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun VodScreen(onOpenVod: (String, String) -> Unit) {
    var categories by remember { mutableStateOf<List<VodCategory>>(emptyList()) }
    var selectedCat by remember { mutableStateOf("movie") }
    var items by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var detail by remember { mutableStateOf<JSONObject?>(null) }
    var detailTitle by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            categories = Api.vodCategories()
        } catch (_: Exception) {}
    }

    fun loadList() {
        scope.launch {
            loading = true
            try { items = Api.vodList(selectedCat) } catch (_: Exception) { items = emptyList() }
            finally { loading = false }
        }
    }
    LaunchedEffect(selectedCat) { loadList() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize()) {
            Text("影视", color = Color(0xFFFF4757), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                val cats = categories.ifEmpty { listOf(VodCategory("movie", "电影"), VodCategory("tv", "电视剧")) }
                cats.forEach { cat ->
                    FilterChip(
                        selected = selectedCat == cat.key,
                        onClick = { selectedCat = cat.key },
                        label = { Text(cat.label) },
                        modifier = Modifier.padding(end = 8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFF4757), selectedLabelColor = Color.White,
                            containerColor = Color(0xFF1A1A1A), labelColor = Color.Gray),
                    )
                }
            }

            when {
                loading -> LoadingBox(Modifier.weight(1f))
                items.isEmpty() -> ErrorBox("暂无影视资源", onRetry = { loadList() }, Modifier.weight(1f))
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(items) { v ->
                        Column(Modifier.clickableNoRipple {
                            detailTitle = v.title
                            scope.launch {
                                try { detail = Api.vodDetail(v.id, v.source) } catch (_: Exception) {}
                            }
                        }) {
                            CoverImage(v.cover, Modifier.fillMaxWidth().aspectRatio(16f / 10f)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)))
                            Text(v.title, color = Color.White, fontSize = 13.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                            Text(v.remarks.ifEmpty { v.year }, color = Color.Gray, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 详情弹窗
        detail?.let { d ->
            val eps = d.optJSONArray("episodes")
            val epList = mutableListOf<Pair<String, String>>() // title -> url
            if (eps != null) {
                for (i in 0 until eps.length()) {
                    val o = eps.getJSONObject(i)
                    epList.add(o.optString("name") to o.optString("url"))
                }
            }
            androidx.compose.ui.window.Dialog(onDismissRequest = { detail = null }) {
                Column(Modifier.fillMaxWidth().background(Color(0xFF1A1A1A)).padding(20.dp)) {
                    Text(detailTitle, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("共 ${epList.size} 集", color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        itemsIndexed(epList) { idx, ep ->
                            Row(Modifier.fillMaxWidth().clickableNoRipple {
                                val id = d.optString("id")
                                val src = d.optString("source")
                                if (id.isNotEmpty()) onOpenVod(id, src)
                                detail = null
                            }.padding(12.dp)) {
                                Text("第${idx + 1}集 ${ep.first}", color = Color.White, fontSize = 14.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { detail = null }, modifier = Modifier.align(Alignment.End)) {
                        Text("关闭", color = Color(0xFFFF4757))
                    }
                }
            }
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)
