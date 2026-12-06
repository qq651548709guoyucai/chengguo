package com.hongguo.drama

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    seriesId: String,
    title: String,
    onDismiss: () -> Unit,
    onLoginRequired: () -> Unit,
) {
    var comments by remember { mutableStateOf<List<CommentItem>>(emptyList()) }
    var text by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<CommentItem?>(null) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            loading = true
            try { comments = Api.comments(seriesId) } catch (_: Exception) {}
            finally { loading = false }
        }
    }
    LaunchedEffect(seriesId) { load() }

    fun submit() {
        if (!Store.isLoggedIn()) { onLoginRequired(); return }
        if (text.isBlank()) return
        scope.launch {
            try {
                Api.postComment(seriesId, text.trim(), replyTo?.id ?: "")
                text = ""
                replyTo = null
                load()
            } catch (_: Exception) {}
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF141414)) {
        Column(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
            Text("评论 · $title", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

            if (replyTo != null) {
                Row(Modifier.fillMaxWidth().background(Color(0xFF1E1E1E)).padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("回复 @${replyTo!!.nickname}", color = Color(0xFFFF4757), fontSize = 12.sp,
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = { replyTo = null }) { Text("取消", color = Color.Gray, fontSize = 12.sp) }
                }
            }

            if (loading) {
                LoadingBox(Modifier.weight(1f).height(200.dp))
            } else if (comments.isEmpty()) {
                Box(Modifier.weight(1f).height(200.dp), contentAlignment = Alignment.Center) {
                    Text("还没有评论，来说两句吧", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                LazyColumn(Modifier.weight(1f).heightIn(max = 340.dp).padding(horizontal = 16.dp)) {
                    items(comments) { c ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF2A2A2A)),
                                contentAlignment = Alignment.Center) {
                                Text(c.avatar, fontSize = 18.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.nickname, color = Color(0xFFFF4757), fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium)
                                Text(
                                    if (c.replyTo.isNotEmpty()) "回复 @${c.replyTo}: ${c.content}" else c.content,
                                    color = Color.White, fontSize = 14.sp,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                                Text(
                                    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                                        .format(Date(c.createdAt)),
                                    color = Color.Gray, fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 4.dp).clickable { replyTo = c },
                                )
                            }
                        }
                    }
                }
            }

            // 输入框
            Row(Modifier.fillMaxWidth().background(Color(0xFF1E1E1E)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = text, onValueChange = { text = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(if (replyTo != null) "回复评论..." else "说点什么...", color = Color.Gray) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF2A2A2A), unfocusedContainerColor = Color(0xFF2A2A2A),
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        cursorColor = Color(0xFFFF4757), focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { submit() }, colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF4757))) { Text("发送") }
            }
        }
    }
}
