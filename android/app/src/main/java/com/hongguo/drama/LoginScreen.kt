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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

val AVATARS = listOf("🙂", "😎", "😜", "🤠", "🦊", "🐱", "🐶", "🐼", "🦁", "🐯", "👑", "⭐", "🔥", "💎", "🌈", "🍀")

@Composable
fun LoginScreen(onSuccess: () -> Unit, onBack: () -> Unit) {
    var isRegister by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf(AVATARS[0]) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun submit() {
        if (username.isBlank() || password.isBlank()) {
            message = "请填写账号和密码"; return
        }
        scope.launch {
            loading = true
            message = ""
            try {
                val (token, user) = if (isRegister)
                    Api.register(username.trim(), password, nickname.trim().ifEmpty { null }, avatar)
                else
                    Api.login(username.trim(), password)
                Store.setToken(token)
                Store.setUser(user)
                // 登录后拉取云端数据到本地
                try {
                    val cloud = Api.getData()
                    Store.favorites = cloud.favorites.toMutableList()
                    Store.likedIds = cloud.likedIds.toMutableSet()
                } catch (_: Exception) {}
                onSuccess()
            } catch (e: Exception) {
                message = e.message ?: "操作失败"
            } finally {
                loading = false
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
                Icon(Icons.Default.ArrowBack, "返回", tint = Color.White)
            }
            Spacer(Modifier.height(40.dp))
            Text("熬夜看短剧", color = Color(0xFFFF4757), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(if (isRegister) "注册账号" else "登录账号", color = Color.Gray, fontSize = 14.sp)
            Spacer(Modifier.height(32.dp))

            OutlinedTextField(
                value = username, onValueChange = { username = it },
                label = { Text("账号") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = darkFieldColors(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("密码") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                colors = darkFieldColors(),
            )

            if (isRegister) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = nickname, onValueChange = { nickname = it },
                    label = { Text("名号（选填）") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkFieldColors(),
                )
                Spacer(Modifier.height(12.dp))
                Text("选择头像", color = Color.Gray, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Start))
                Spacer(Modifier.height(6.dp))
                LazyRow {
                    items(AVATARS) { a ->
                        Box(
                            Modifier.size(44.dp).padding(3.dp)
                                .background(
                                    if (avatar == a) Color(0xFFFF4757) else Color(0xFF2A2A2A),
                                    RoundedCornerShape(8.dp))
                                .clickable { avatar = a },
                            contentAlignment = Alignment.Center,
                        ) { Text(a, fontSize = 22.sp) }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            if (message.isNotEmpty()) {
                Text(message, color = Color(0xFFFF9800), fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { submit() }, enabled = !loading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4757)),
                shape = RoundedCornerShape(24.dp),
            ) {
                if (loading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                else Text(if (isRegister) "注册" else "登录", fontSize = 16.sp)
            }
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = { isRegister = !isRegister; message = "" }) {
                Text(if (isRegister) "已有账号？去登录" else "没有账号？去注册",
                    color = Color(0xFFFF4757))
            }
        }
    }
}

@Composable
fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    focusedBorderColor = Color(0xFFFF4757), unfocusedBorderColor = Color(0xFF333333),
    focusedLabelColor = Color(0xFFFF4757), unfocusedLabelColor = Color.Gray,
    cursorColor = Color(0xFFFF4757),
)
