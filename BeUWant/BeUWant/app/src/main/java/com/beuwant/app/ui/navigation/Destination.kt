package com.beuwant.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.graphics.vector.ImageVector

/** The five primary bottom-navigation destinations. */
enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Rounded.Home),
    Schedule("schedule", "Schedule", Icons.Rounded.DateRange),
    Tasks("tasks", "Tasks", Icons.Rounded.CheckCircle),
    Focus("focus", "Focus", Icons.Rounded.PlayArrow),
    Progress("progress", "Progress", Icons.Rounded.Star),
}
