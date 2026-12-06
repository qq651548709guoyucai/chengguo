package com.hongguo.drama

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext

/** HEIC 封面加载：先直连，失败后自动切服务端代理（ffmpeg 转 jpeg） */
@Composable
fun CoverImage(
    url: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    var useProxy by remember(url) { mutableStateOf(false) }
    val finalUrl = if (useProxy && url.isNotEmpty()) Api.coverProxy(url) else url

    Box(modifier = modifier.background(Color(0xFF1A1A1A)), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(finalUrl)
                .crossfade(true)
                .listener(
                    onError = { _, _ ->
                        if (!useProxy && url.isNotEmpty()) useProxy = true
                    }
                )
                .build(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = contentScale,
        )
    }
}

/** 跑马灯公告 */
@Composable
fun MarqueeBar(config: MarqueeConfig, modifier: Modifier = Modifier) {
    if (!config.enabled || config.text.isEmpty()) return
    val infinite = rememberInfiniteTransition(label = "marquee")
    val offset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (20000 / config.speed.coerceAtLeast(1.0) * 60).toInt().coerceAtLeast(3000),
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "offset",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(Color.Black),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = config.text,
            color = runCatching { Color(android.graphics.Color.parseColor(config.fontColor)) }
                .getOrDefault(Color.White),
            fontSize = config.fontSize.sp.coerceAtLeast(11.sp),
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
    }
}

/** 剧集卡片（九宫格用） */
@Composable
fun DramaCard(
    item: SeriesItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick)
    ) {
        CoverImage(
            url = item.coverUrl,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 12f)
                .clip(RoundedCornerShape(8.dp)),
        )
        Text(
            text = item.title,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = "${item.episodeCount}集",
            color = Color.Gray,
            fontSize = 10.sp,
        )
    }
}

/** 通用加载/错误状态 */
@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Color(0xFFFF4757))
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFF4757))) {
            Text("重试")
        }
    }
}
