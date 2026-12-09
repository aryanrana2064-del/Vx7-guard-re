package com.vx7.callguard.feature.about

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.vx7.callguard.BuildConfig
import com.vx7.callguard.core.common.*

@Composable
fun AboutScreen(onBack: () -> Unit) = Screen("About VX7", onBack) {
    item {
        SectionCard("VX7 CALL GUARD PRO") {
            InfoRow("Developer", "VX7")
            InfoRow("Version", BuildConfig.VERSION_NAME)
        }
    }
    item {
        SectionCard("Limitations") {
            Text("Detection uses only what public Android Telecom APIs expose to your phone. Remote-side conferences and their participants cannot be guaranteed to appear.")
        }
    }
}
