package com.chao.mandarin.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chao.mandarin.R
import com.chao.mandarin.ui.chat.RolePlayScreen
import com.chao.mandarin.ui.customize.CustomizeTopicsScreen
import com.chao.mandarin.ui.dictionary.DictionaryScreen
import com.chao.mandarin.ui.guided.GuidedLessonScreen
import com.chao.mandarin.ui.home.HomeScreen
import com.chao.mandarin.ui.library.BookReaderScreen
import com.chao.mandarin.ui.library.LibraryScreen
import com.chao.mandarin.ui.practice.PracticeHubScreen
import com.chao.mandarin.ui.review.ReviewScreen
import com.chao.mandarin.ui.settings.SettingsScreen
import com.chao.mandarin.ui.summary.SessionSummaryScreen
import com.chao.mandarin.ui.theme.TalkieTerracotta
import com.chao.mandarin.ui.tonecamp.ToneCampScreen

private const val ROUTE_TONE_CAMP = "tone_camp"
private const val ROUTE_GUIDED = "guided/{lessonId}"
private const val ROUTE_CUSTOMIZE_TOPICS = "customize_topics"
private const val ROUTE_ROLEPLAY = "roleplay/{sessionId}"
private const val ROUTE_DICTIONARY = "dictionary"
private const val ROUTE_SESSION_SUMMARY = "summary/{sessionId}"
private const val ROUTE_BOOK_READER = "reader/{bookId}"

private enum class ChaoDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector
) {
    REVIEW("review", R.string.nav_review, Icons.Rounded.AutoStories),
    LIBRARY("library", R.string.nav_library, Icons.AutoMirrored.Rounded.MenuBook),
    HOME("home", R.string.nav_home, Icons.Rounded.Home),
    PRACTICE("practice", R.string.nav_practice, Icons.Rounded.Mic),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings)
}

@Composable
fun ChaoApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showBottomBar = currentRoute != ROUTE_TONE_CAMP &&
        currentRoute != ROUTE_CUSTOMIZE_TOPICS &&
        currentRoute != ROUTE_DICTIONARY &&
        currentRoute?.startsWith("guided/") != true &&
        currentRoute?.startsWith("roleplay/") != true &&
        currentRoute?.startsWith("summary/") != true &&
        currentRoute?.startsWith("reader/") != true

    val navigateToTab: (ChaoDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        ChaoDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest) },
                                icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TalkieTerracotta,
                                    selectedTextColor = TalkieTerracotta,
                                    indicatorColor = TalkieTerracotta.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ChaoDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(ChaoDestination.HOME.route) {
                HomeScreen(
                    onOpenSettings = { navigateToTab(ChaoDestination.SETTINGS) },
                    onOpenToneCamp = {
                        navController.navigate(ROUTE_TONE_CAMP) {
                            launchSingleTop = true
                        }
                    },
                    onOpenFirstLesson = {
                        navController.navigate("guided/hsk1_l1") {
                            launchSingleTop = true
                        }
                    },
                    onOpenRolePlay = {
                        navController.navigate(ROUTE_CUSTOMIZE_TOPICS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenDictionary = {
                        navController.navigate(ROUTE_DICTIONARY) {
                            launchSingleTop = true
                        }
                    },
                    onOpenLibrary = { navigateToTab(ChaoDestination.LIBRARY) }
                )
            }
            composable(ChaoDestination.LIBRARY.route) {
                LibraryScreen(
                    onOpenBook = { bookId ->
                        navController.navigate("reader/$bookId") {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(
                route = ROUTE_BOOK_READER,
                arguments = listOf(navArgument("bookId") { type = NavType.StringType })
            ) {
                BookReaderScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ChaoDestination.PRACTICE.route) {
                PracticeHubScreen(
                    onOpenToneCamp = {
                        navController.navigate(ROUTE_TONE_CAMP) {
                            launchSingleTop = true
                        }
                    },
                    onOpenLesson = { lessonId ->
                        navController.navigate("guided/$lessonId") {
                            launchSingleTop = true
                        }
                    },
                    onOpenCustomizeTopics = {
                        navController.navigate(ROUTE_CUSTOMIZE_TOPICS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenDictionary = {
                        navController.navigate(ROUTE_DICTIONARY) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(ROUTE_DICTIONARY) {
                DictionaryScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_TONE_CAMP) {
                ToneCampScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = ROUTE_GUIDED,
                arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
            ) {
                GuidedLessonScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_CUSTOMIZE_TOPICS) {
                CustomizeTopicsScreen(
                    onBack = { navController.popBackStack() },
                    onSessionReady = { sessionId ->
                        navController.navigate("roleplay/$sessionId") {
                            launchSingleTop = true
                        }
                    },
                    onOpenSummary = { sessionId ->
                        navController.navigate("summary/$sessionId") {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(
                route = ROUTE_ROLEPLAY,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) {
                RolePlayScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSummary = { sessionId ->
                        navController.navigate("summary/$sessionId") {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(
                route = ROUTE_SESSION_SUMMARY,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) {
                SessionSummaryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenToneCamp = {
                        navController.navigate(ROUTE_TONE_CAMP) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(ChaoDestination.REVIEW.route) {
                ReviewScreen(
                    onOpenDictionary = {
                        navController.navigate(ROUTE_DICTIONARY) {
                            launchSingleTop = true
                        }
                    },
                    onOpenToneCamp = {
                        navController.navigate(ROUTE_TONE_CAMP) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSessionSummary = { sessionId ->
                        navController.navigate("summary/$sessionId") {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(ChaoDestination.SETTINGS.route) {
                SettingsScreen()
            }
        }
    }
}
