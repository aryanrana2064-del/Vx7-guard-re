package com.vx7.callguard.feature.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vx7.callguard.core.common.*
import com.vx7.callguard.core.notifications.AlertNotifier
import com.vx7.callguard.domain.model.*
import com.vx7.callguard.domain.repository.SettingsRepository
import com.vx7.callguard.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val notifier: AlertNotifier
) : ViewModel() {
    /** Null until the database has answered. */
    val settings = repository.settings.stateIn<AppSettings?>(viewModelScope, SharingStarted.Eagerly, null)

    fun update(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repository.update(change) }
    }

    fun channel(settings: AppSettings) = notifier.channelFor(settings)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { FilterChip(it == selected, { onSelect(it) }, { Text(label(it)) }) }
    }
}

@Composable
fun SettingsScreen(open: (String) -> Unit, model: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val s = model.settings.collectAsStateWithLifecycle().value ?: return
    Screen("Settings") {
        item {
            SectionCard("Alerts") {
                ToggleRow("Notifications", "Conference and multiple-call alerts", s.notificationsEnabled) { v -> model.update { it.copy(notificationsEnabled = v) } }
                ToggleRow("Call status changes", "Waiting, hold, resume and end", s.callStatusAlerts) { v -> model.update { it.copy(callStatusAlerts = v) } }
                ToggleRow("Silent mode", "Alerts without sound or vibration", s.silentMode) { v -> model.update { it.copy(silentMode = v) } }
                ToggleRow("Sound", "Play the alert sound", s.soundEnabled, !s.silentMode) { v -> model.update { it.copy(soundEnabled = v) } }
                ToggleRow("Vibration", "Vibrate on alerts", s.vibrationEnabled, !s.silentMode) { v -> model.update { it.copy(vibrationEnabled = v) } }
                Choices(VibrationStyle.entries, s.vibrationStyle, { Format.label(it.name) }) { v -> model.update { it.copy(vibrationStyle = v) } }
                TextButton({
                    context.startActivity(
                        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .putExtra(Settings.EXTRA_CHANNEL_ID, model.channel(s))
                    )
                }) { Text("Choose alert sound in system settings") }
            }
        }
        item {
            SectionCard("Appearance") {
                Choices(ThemeMode.entries, s.themeMode, { Format.label(it.name) }) { v -> model.update { it.copy(themeMode = v) } }
            }
        }
        item {
            SectionCard("Keep history for") {
                Choices(listOf(7, 30, 90, 365, 0), s.retentionDays, { if (it == 0) "Forever" else "$it days" }) { v -> model.update { it.copy(retentionDays = v) } }
                Note("Older records are deleted when the app starts and after each call.")
            }
        }
        item {
            SectionCard {
                NavRow(Icons.Outlined.Lock, "Privacy and security", "Lock, backup, delete") { open(Routes.PRIVACY) }
                NavRow(Icons.Outlined.Checklist, "Permission setup", "Phone role and permissions") { open(Routes.PERMISSIONS) }
                NavRow(Icons.Outlined.PhoneAndroid, "Device compatibility", "What this phone supports") { open(Routes.COMPATIBILITY) }
                NavRow(Icons.Outlined.MonitorHeart, "Diagnostics", "Monitoring health") { open(Routes.DIAGNOSTICS) }
                NavRow(Icons.Outlined.Info, "About VX7", "Version and limitations") { open(Routes.ABOUT) }
            }
        }
    }
}
