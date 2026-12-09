package com.vx7.callguard

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vx7.callguard.core.common.CallGuardTheme
import com.vx7.callguard.core.security.AppLock
import com.vx7.callguard.feature.privacy.LockScreen
import com.vx7.callguard.feature.settings.SettingsViewModel
import com.vx7.callguard.feature.splash.SplashScreen
import com.vx7.callguard.navigation.CallGuardNavHost
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val settingsModel: SettingsViewModel by viewModels()
    private var unlocked by mutableStateOf(false)
    private var requestedSession by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readIntent(intent)
        setContent {
            val settings by settingsModel.settings.collectAsStateWithLifecycle()
            val current = settings
            CallGuardTheme(current?.themeMode) {
                if (current == null) {
                    SplashScreen()
                } else {
                    LaunchedEffect(current.biometricLock) {
                        if (current.biometricLock) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                    val startOnboarding = remember { !current.onboardingDone }
                    Box {
                        // The lock is drawn over the content so pending file pickers survive re-locking.
                        CallGuardNavHost(startOnboarding, requestedSession) { requestedSession = null }
                        if (current.biometricLock && !unlocked) {
                            LockScreen { AppLock.authenticate(this@MainActivity) { unlocked = true } }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) unlocked = false
    }

    private fun readIntent(intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_SESSION, 0L) ?: 0L
        if (id > 0) requestedSession = id
    }

    companion object {
        const val EXTRA_SESSION = "session_id"
    }
}
