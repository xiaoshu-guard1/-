package com.xiaoshu.guard.ui

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.xiaoshu.guard.data.AppDatabase

private data class Dest(val route: String, val icon: String, val label: String)

private val destinations = listOf(
    Dest("home", "⌂", "首页"),
    Dest("inbox", "✉", "信箱"),
    Dest("ledger", "▤", "账本"),
    Dest("settings", "⚙", "设置")
)

@Composable
fun AppNav(db: AppDatabase) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            nav.navigate(dest.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(dest.icon) },
                        label = { Text(dest.label, fontWeight = FontWeight.Medium) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "home") {
            composable("home") { HomeScreen(db, nav, padding) }
            composable("inbox") { InboxScreen(db, padding) }
            composable("ledger") { LedgerScreen(db, padding) }
            composable("settings") { SettingsScreen(padding) }
        }
    }
}
