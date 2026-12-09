package com.vx7.callguard.feature.onboarding

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.vx7.callguard.core.common.*
import com.vx7.callguard.core.permissions.Permissions

@Composable
fun PermissionSetupScreen(onDone: () -> Unit, onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val resumed = rememberOnResume { System.nanoTime() }
    val isDialer = remember(refresh, resumed) { Permissions.isDefaultDialer(context) }
    val granted = remember(refresh, resumed) { Permissions.runtime.associate { it.permission to Permissions.granted(context, it.permission) } }
    val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }

    Screen("Permission setup", onBack) {
        item {
            SectionCard("Default phone app (required for monitoring)") {
                InfoRow("Status", if (isDialer) "Active" else "Not set")
                if (!isDialer) {
                    if (Permissions.dialerRoleAvailable(context)) {
                        Button({ role.launch(Permissions.dialerRoleIntent(context)) }) { Text("Set VX7 as phone app") }
                    } else Note("This device does not offer the dialer role, so call monitoring is not supported here.")
                }
            }
        }
        items(Permissions.runtime.size) { index ->
            val info = Permissions.runtime[index]
            SectionCard(info.title) {
                Note(info.reason)
                InfoRow("Status", if (granted[info.permission] == true) "Granted" else "Not granted")
            }
        }
        item {
            Button({ request.launch(Permissions.runtime.map { it.permission }.toTypedArray()) }, Modifier.fillMaxWidth()) { Text("Grant permissions") }
        }
        item {
            OutlinedButton(
                { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) },
                Modifier.fillMaxWidth()
            ) { Text("Open app settings") }
        }
        item { TextButton(onDone, Modifier.fillMaxWidth()) { Text("Continue to dashboard") } }
    }
}
