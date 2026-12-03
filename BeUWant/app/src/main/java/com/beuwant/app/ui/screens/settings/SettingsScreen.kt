package com.beuwant.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.beuwant.app.ui.appViewModel
import com.beuwant.app.ui.components.*

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val vm = appViewModel { SettingsViewModel(it) }
    val cfg = vm.config

    Column(Modifier.fillMaxSize().imePadding()) {
        BackHeader("Settings", onBack = { vm.saveName(); onBack() })
        if (!vm.loaded) { LoadingBox(); return@Column }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AppCard {
                Text("Profile", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                AppTextField(vm.name, vm::updateName, "Your name")
                TextButton(onClick = vm::saveName, modifier = Modifier.align(Alignment.End)) { Text("Save name") }
            }

            AppCard {
                Text("Focus timer (minutes)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Stepper("Focus", cfg.focusMin, { vm.adjust(focus = -5) }, { vm.adjust(focus = 5) })
                Stepper("Short break", cfg.shortMin, { vm.adjust(short = -1) }, { vm.adjust(short = 1) })
                Stepper("Long break", cfg.longMin, { vm.adjust(long = -5) }, { vm.adjust(long = 5) })
                Text(
                    "Changes apply to the next session you start.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AppCard {
                Text("About", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Be u Want works fully offline. Everything you enter stays on this device. " +
                        "Reminders use Android's battery-friendly alarms, so they may arrive a little after the exact time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(onClick = onMinus, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)) { Text("−") }
        Text("$value", Modifier.width(56.dp), style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        OutlinedButton(onClick = onPlus, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)) { Text("+") }
    }
}
