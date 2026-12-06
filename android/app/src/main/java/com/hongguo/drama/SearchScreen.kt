package com.hongguo.drama

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(onPlay: (String, String, Int) -> Unit) {
    var query by remember { mutableStateOf("") }
    var words by remember { mutableStateOf<List<String>>(emptyList()) }
    var results by remember { mutableStateOf<List<SeriesItem>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try { words = Api.hot().first } catch (_: Exception) {}
    }

    fun doSearch(kw: String) {
        if (kw.isBlank()) return
        query = kw
        scope.launch {
            loading = true
            searched = true
            try { results = Api.search(kw) }
            catch (_: Exception) { results = emptyList() }
            finally { loading = false }
        }
    }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            placeholder = { Text("搜索短剧", color = Color.Gray) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { doSearch(query) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFFFF4757), unfocusedBorderColor = Color(0xFF333333),
                cursorColor = Color(0xFFFF4757),
            ),
            shape = RoundedCornerShape(24.dp),
        )

        if (!searched) {
            Text("🔥 热搜榜", color = Color.White, fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                words.forEachIndexed { index, word ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${index + 1}",
                            color = if (index < 3) Color(0xFFFF4757) else Color.Gray,
                            fontSize = 16.sp,
                            modifier = Modifier.width(28.dp),
                        )
                        Text(word, color = Color.White, fontSize = 14.sp,
                            modifier = Modifier.weight(1f).clickable { doSearch(word) })
                    }
                }
            }
        } else {
            when {
                loading -> LoadingBox(Modifier.weight(1f))
                results.isEmpty() -> ErrorBox("没有找到相关短剧", onRetry = { doSearch(query) },
                    modifier = Modifier.weight(1f))
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(results) { item ->
                        DramaCard(item = item, onClick = { onPlay(item.id, item.title, 0) })
                    }
                }
            }
        }
    }
}
