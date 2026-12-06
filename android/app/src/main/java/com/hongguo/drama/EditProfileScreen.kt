package com.hongguo.drama

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun EditProfileScreen(onBack: () -> Unit) {
    var user by remember { mutableStateOf(Store.getUser()) }
    var nickname by remember { mutableStateOf(user.nickname ?: "") }
    var avatar by remember { mutableStateOf(user.avatarEmoji) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun save() {
        scope.launch {
            loading = true
            try {
                val updated = Api.updateProfile(nickname.trim().ifEmpty { null }, avatar)
                Store.setUser(updated)
                message = "保存成功"
                onBack()
            } catch (e: Exception) {
                message = e.message ?: "保存失败"
            } finally {
                loading = false
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, "返回", tint = Color.White)
            }
            Spacer(Modifier.height(24.dp))
            Text("编辑资料", color = Color.White, fontSize = 22.sp)
            Spacer(Modifier.height(32.dp))

            Text("头像", color = Color.Gray, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            LazyRow {
                items(AVATARS) { a ->
                    Box(
                        Modifier.size(48.dp).padding(3.dp)
                            .background(
                                if (avatar == a) Color(0xFFFF4757) else Color(0xFF2A2A2A),
                                RoundedCornerShape(8.dp))
                            .clickable { avatar = a },
                        contentAlignment = Alignment.Center,
                    ) { Text(a, fontSize = 24.sp) }
                }
            }
            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = nickname, onValueChange = { nickname = it },
                label = { Text("名号") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = darkFieldColors(),
            )
            Spacer(Modifier.height(16.dp))
            if (message.isNotEmpty()) Text(message, color = Color(0xFFFF9800), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { save() }, enabled = !loading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4757)),
                shape = RoundedCornerShape(24.dp)) {
                Text("保存", fontSize = 16.sp)
            }
        }
    }
}
