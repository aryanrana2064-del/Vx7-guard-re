package com.vx7.callguard.feature.privacy

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vx7.callguard.core.common.*
import com.vx7.callguard.core.security.AppLock
import com.vx7.callguard.core.security.BackupCodec
import com.vx7.callguard.domain.repository.CallRepository
import com.vx7.callguard.feature.settings.SettingsViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class PrivacyViewModel @Inject constructor(
    private val repository: CallRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {
    val message = MutableStateFlow<String?>(null)

    private fun run(failure: String, task: suspend () -> String) {
        viewModelScope.launch {
            message.value = "Working…"
            message.value = try {
                withContext(Dispatchers.IO) { task() }
            } catch (e: Exception) {
                "$failure (${e.javaClass.simpleName})"
            }
        }
    }

    fun export(uri: Uri, passphrase: String) = run("Backup failed") {
        val bytes = BackupCodec.encrypt(repository.exportBackup(), passphrase.toCharArray())
        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
        "Encrypted backup saved"
    }

    fun restore(uri: Uri, passphrase: String) = run("Restore failed. Check the passphrase and file") {
        val bytes = checkNotNull(context.contentResolver.openInputStream(uri)).use { it.readBytes() }
        "Restored ${repository.importBackup(BackupCodec.decrypt(bytes, passphrase.toCharArray()))} call(s)"
    }

    fun deleteAll() = run("Delete failed") {
        repository.deleteAll()
        "All call records deleted"
    }
}

@Composable
fun LockScreen(unlock: () -> Unit) {
    LaunchedEffect(Unit) { unlock() }
    Surface(Modifier.fillMaxSize()) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.Lock, null, Modifier.size(48.dp))
            Spacer(Modifier.height(16.dp))
            Button(unlock) { Text("Unlock") }
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit, model: PrivacyViewModel = hiltViewModel(), settingsModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val settings by settingsModel.settings.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    var passphrase by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && passphrase.length >= 8) model.export(uri, passphrase)
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && passphrase.length >= 8) model.restore(uri, passphrase)
    }

    Screen("Privacy and security", onBack) {
        item {
            SectionCard("App lock") {
                val available = AppLock.available(context)
                ToggleRow(
                    "Biometric or screen lock",
                    if (available) "Ask before showing records" else "Set up a screen lock on this phone first",
                    settings?.biometricLock == true, available
                ) { v -> settingsModel.update { it.copy(biometricLock = v) } }
            }
        }
        item {
            SectionCard("Encrypted backup") {
                OutlinedTextField(
                    passphrase, { passphrase = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Passphrase (8 characters or more)") }, visualTransformation = PasswordVisualTransformation()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ save.launch("vx7-callguard-backup.vx7") }, enabled = passphrase.length >= 8) { Text("Back up") }
                    OutlinedButton({ load.launch(arrayOf("*/*")) }, enabled = passphrase.length >= 8) { Text("Restore") }
                }
                Note("A forgotten passphrase cannot be recovered. Alert history is not included.")
                message?.let { Text(it) }
            }
        }
        item {
            SectionCard("What stays private") {
                Note("No internet permission. No recording or microphone permission. No location permission. Android cloud backup is disabled. Names and numbers are encrypted with an Android Keystore key; times and classifications are stored in the app's private database.")
            }
        }
        item { OutlinedButton({ confirmDelete = true }, Modifier.fillMaxWidth()) { Text("Delete all call records") } }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete all records?") },
            text = { Text("Calls, events, participants and alert history will be removed from this phone.") },
            confirmButton = { TextButton({ confirmDelete = false; model.deleteAll() }) { Text("Delete") } },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } }
        )
    }
}
