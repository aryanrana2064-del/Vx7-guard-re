package com.vx7.callguard.feature.monitoring

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vx7.callguard.core.common.CallGuardTheme
import com.vx7.callguard.core.permissions.Permissions
import com.vx7.callguard.domain.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@Composable
fun Keypad(onDigit: (Char) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("123", "456", "789", "*0#").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { digit ->
                    FilledTonalButton({ onDigit(digit) }, Modifier.size(width = 88.dp, height = 56.dp)) {
                        Text(digit.toString(), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

/** Handles ACTION_DIAL, which Android requires of an app that holds the dialer role. */
@AndroidEntryPoint
class DialerActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsRepository
    private var number by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        number = savedInstanceState?.getString(KEY) ?: numberFrom(intent)
        setContent {
            val prefs by settings.settings.collectAsStateWithLifecycle(null)
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) call() }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                result.data?.data?.let(::readPicked)
            }
            CallGuardTheme(prefs?.themeMode) {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(number, { number = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Phone number") })
                        Keypad { number += it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton({ number += "+" }) { Text("+") }
                            TextButton({ number = number.dropLast(1) }) { Text("Delete") }
                            TextButton({
                                picker.launch(Intent(Intent.ACTION_PICK).setType(ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE))
                            }) { Text("Contacts") }
                        }
                        Button(
                            {
                                if (Permissions.granted(this@DialerActivity, Manifest.permission.CALL_PHONE)) call()
                                else permission.launch(Manifest.permission.CALL_PHONE)
                            },
                            Modifier.fillMaxWidth(), enabled = number.isNotBlank()
                        ) { Text("Call") }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        numberFrom(intent).takeIf { it.isNotEmpty() }?.let { number = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY, number)
    }

    private fun numberFrom(intent: Intent?) = intent?.data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart.orEmpty()

    private fun readPicked(uri: Uri) {
        runCatching {
            contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use {
                if (it.moveToFirst()) number = it.getString(0)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun call() {
        if (number.isBlank()) return
        try {
            getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", number, null), Bundle())
        } catch (e: SecurityException) {
            Toast.makeText(this, "Android refused the call. Check permissions.", Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val KEY = "number"
    }
}
