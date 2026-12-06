package com.hongguo.drama

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.hongguo.drama.ui.theme.DramaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        setContent {
            DramaTheme {
                AppNav()
            }
        }
    }
}

@Composable
fun AppNav() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "main") {
        composable("main") {
            MainScreen(
                onPlay = { seriesId, title, episodeIndex ->
                    navController.navigate("player/$seriesId/$title/$episodeIndex")
                },
                onOpenVod = { id, source -> navController.navigate("vodplay/$id/$source") },
                onLoginRequired = { navController.navigate("login") },
                onEditProfile = { navController.navigate("editprofile") },
            )
        }
        composable(
            "player/{seriesId}/{title}/{episodeIndex}",
            arguments = listOf(
                navArgument("seriesId") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType },
                navArgument("episodeIndex") { type = NavType.IntType },
            )
        ) { backStack ->
            PlayerScreen(
                seriesId = backStack.arguments?.getString("seriesId") ?: "",
                title = backStack.arguments?.getString("title") ?: "",
                startIndex = backStack.arguments?.getInt("episodeIndex") ?: 0,
                onBack = { navController.popBackStack() },
                onLoginRequired = { navController.navigate("login") },
            )
        }
        composable("login") {
            LoginScreen(
                onSuccess = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable("editprofile") {
            EditProfileScreen(onBack = { navController.popBackStack() })
        }
        composable(
            "vodplay/{id}/{source}",
            arguments = listOf(
                navArgument("id") { type = NavType.StringType },
                navArgument("source") { type = NavType.StringType },
            )
        ) { backStack ->
            VodPlayerScreen(
                id = backStack.arguments?.getString("id") ?: "",
                source = backStack.arguments?.getString("source") ?: "",
                onBack = { navController.popBackStack() },
            )
        }
    }
}

/** 主界面：底部 4 个 Tab（首页 / 搜索 / 影视 / 我的） */
@Composable
fun MainScreen(
    onPlay: (String, String, Int) -> Unit,
    onOpenVod: (String, String) -> Unit,
    onLoginRequired: () -> Unit,
    onEditProfile: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0A0A0A), tonalElevation = 0.dp) {
                val tabs = listOf("首页", "搜索", "影视", "我的")
                val icons = listOf(
                    Icons.Default.Home,
                    Icons.Default.Search,
                    Icons.Default.PlayArrow,
                    Icons.Default.Person,
                )
                tabs.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icons[index], contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFFFF4757),
                            selectedTextColor = Color(0xFFFF4757),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray,
                            indicatorColor = Color.Transparent,
                        ),
                    )
                }
            }
        },
        containerColor = Color.Black,
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> HomeScreen(onPlay = onPlay)
                1 -> SearchScreen(onPlay = onPlay)
                2 -> VodScreen(onOpenVod = onOpenVod)
                3 -> MineScreen(
                    onPlay = onPlay,
                    onLoginRequired = onLoginRequired,
                    onEditProfile = {
                        if (Store.isLoggedIn()) onEditProfile() else onLoginRequired()
                    },
                )
            }
        }
    }
}
