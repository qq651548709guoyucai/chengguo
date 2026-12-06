package com.hongguo.drama

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MineScreen(
    onPlay: (String, String, Int) -> Unit,
    onLoginRequired: () -> Unit,
    onEditProfile: () -> Unit,
) {
    var user by remember { mutableStateOf(Store.getUser()) }
    var tab by remember { mutableStateOf(0) } // 0=收藏 1=点赞 2=观看历史
    val loggedIn = Store.isLoggedIn()
    val favorites = Store.favorites

    // 观看历史：从本地进度里取（简单实现：用收藏+最近剧集）
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        // 用户卡片
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF141414)).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(Color(0xFF2A2A2A)),
                contentAlignment = Alignment.Center) {
                Text(if (loggedIn) user.avatarEmoji else "👤", fontSize = 32.sp)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                if (loggedIn) {
                    Text(user.displayName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("@${user.username}", color = Color.Gray, fontSize = 12.sp)
                } else {
                    Text("未登录", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("登录后解锁全部功能", color = Color.Gray, fontSize = 12.sp)
                }
            }
            if (loggedIn) {
                IconButton(onClick = onEditProfile) {
                    Icon(Icons.Default.Edit, "编辑资料", tint = Color.Gray)
                }
            } else {
                Button(onClick = onLoginRequired,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4757))) {
                    Text("登录")
                }
            }
        }

        // Tab
        TabRow(selectedTabIndex = tab, containerColor = Color(0xFF141414),
            contentColor = Color.White, indicatorColor = Color(0xFFFF4757)) {
            listOf("收藏", "点赞", "历史").forEachIndexed { index, label ->
                Tab(selected = tab == index, onClick = { tab = index },
                    text = { Text(label) }, selectedContentColor = Color(0xFFFF4757),
                    unselectedContentColor = Color.Gray)
            }
        }

        when (tab) {
            0 -> {
                if (favorites.isEmpty()) EmptyHint("还没有收藏的短剧")
                else LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(favorites) { item ->
                        DramaCard(item, onClick = { onPlay(item.id, item.title, 0) })
                    }
                }
            }
            1 -> {
                val liked = favorites.filter { Store.isLiked(it.id) }
                if (liked.isEmpty()) EmptyHint("还没有点赞的短剧")
                else LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(liked) { item ->
                        DramaCard(item, onClick = { onPlay(item.id, item.title, 0) })
                    }
                }
            }
            2 -> EmptyHint("观看记录会保存在本地")
        }

        // 退出登录
        if (loggedIn) {
            OutlinedButton(
                onClick = {
                    Store.clearToken(); Store.clearUser()
                    user = Store.getUser()
                },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray),
            ) { Text("退出登录") }
        }
    }
}

@Composable
fun EmptyHint(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = Color.Gray, fontSize = 14.sp)
    }
}
