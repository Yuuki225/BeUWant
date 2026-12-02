package com.beuwant.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.beuwant.app.BeUWantApplication
import com.beuwant.app.data.repository.AppEvent
import com.beuwant.app.ui.navigation.Destination
import com.beuwant.app.ui.navigation.Routes
import com.beuwant.app.ui.screens.focus.FocusScreen
import com.beuwant.app.ui.screens.home.HomeScreen
import com.beuwant.app.ui.screens.progress.ProgressScreen
import com.beuwant.app.ui.screens.schedule.ScheduleFormScreen
import com.beuwant.app.ui.screens.schedule.ScheduleScreen
import com.beuwant.app.ui.screens.settings.SettingsScreen
import com.beuwant.app.ui.screens.tasks.TaskFormScreen
import com.beuwant.app.ui.screens.tasks.TasksScreen
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

private fun NavHostController.navigateTab(destination: Destination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun BeUWantApp() {
    val container = (LocalContext.current.applicationContext as BeUWantApplication).container
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = Destination.entries.any { d -> currentDestination?.hierarchy?.any { it.route == d.route } == true }

    val snackbar = remember { SnackbarHostState() }
    var levelUp by remember { mutableStateOf<Int?>(null) }

    // XP feedback: a short snackbar for every reward, and a dialog when the level goes up.
    LaunchedEffect(container) {
        container.events.events.collectLatest { event ->
            when (event) {
                is AppEvent.XpGained -> {
                    if (event.newLevel != null) levelUp = event.newLevel
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar("+${event.xp} XP")
                }
                is AppEvent.Message -> {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(event.text)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Destination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                            onClick = { navController.navigateTab(destination) },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        // Short crossfades only: cheap on low-end GPUs and no sliding layers to keep alive.
        NavHost(
            navController = navController,
            startDestination = Destination.Home.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(tween(120)) },
            exitTransition = { fadeOut(tween(90)) },
            popEnterTransition = { fadeIn(tween(120)) },
            popExitTransition = { fadeOut(tween(90)) },
        ) {
            composable(Destination.Home.route) {
                HomeScreen(
                    onAddSchedule = { navController.navigate(Routes.scheduleForm(date = LocalDate.now())) },
                    onAddTask = { navController.navigate(Routes.taskForm()) },
                    onEditSchedule = { navController.navigate(Routes.scheduleForm(id = it)) },
                    onEditTask = { navController.navigate(Routes.taskForm(it)) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenTab = navController::navigateTab,
                )
            }
            composable(Destination.Schedule.route) {
                ScheduleScreen(
                    onAdd = { navController.navigate(Routes.scheduleForm(date = it)) },
                    onEdit = { navController.navigate(Routes.scheduleForm(id = it)) },
                )
            }
            composable(Destination.Tasks.route) {
                TasksScreen(
                    onAdd = { navController.navigate(Routes.taskForm()) },
                    onEdit = { navController.navigate(Routes.taskForm(it)) },
                )
            }
            composable(Destination.Focus.route) { FocusScreen() }
            composable(Destination.Progress.route) { ProgressScreen() }

            composable(
                Routes.SCHEDULE_FORM,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("date") { type = NavType.StringType; defaultValue = "" },
                    navArgument("task") { type = NavType.LongType; defaultValue = -1L },
                ),
            ) { entry ->
                val args = entry.arguments
                ScheduleFormScreen(
                    id = args?.getLong("id") ?: -1L,
                    date = args?.getString("date")?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                    taskId = args?.getLong("task") ?: -1L,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                Routes.TASK_FORM,
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { entry ->
                TaskFormScreen(
                    id = entry.arguments?.getLong("id") ?: -1L,
                    onBack = { navController.popBackStack() },
                    onPlan = { taskId -> navController.navigate(Routes.scheduleForm(date = LocalDate.now(), taskId = taskId)) },
                )
            }
            composable(Routes.SETTINGS) { SettingsScreen(onBack = { navController.popBackStack() }) }
        }
    }

    levelUp?.let { level ->
        AlertDialog(
            onDismissRequest = { levelUp = null },
            title = { Text("Level up!") },
            text = { Text("You reached level $level. Keep going, you're becoming who you want to be.") },
            confirmButton = { TextButton(onClick = { levelUp = null }) { Text("Nice!") } },
        )
    }
}
