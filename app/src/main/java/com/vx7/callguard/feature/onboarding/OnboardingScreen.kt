package com.vx7.callguard.feature.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.vx7.callguard.core.common.Screen
import com.vx7.callguard.core.common.SectionCard
import androidx.compose.material3.Text

@Composable
fun OnboardingScreen(onContinue: () -> Unit) = Screen("Welcome") {
    item {
        SectionCard("What this app does") {
            Text("It watches the call states Android Telecom shows to the default phone app, and classifies conference evidence as CONFIRMED, POSSIBLE, NORMAL or UNKNOWN.")
        }
    }
    item {
        SectionCard("What it cannot do") {
            Text("If the other person adds someone on their phone, your device and carrier often receive no signal at all. NORMAL does not prove that nobody else is listening.")
        }
    }
    item {
        SectionCard("It becomes your phone app") {
            Text("Android gives call details only to the default dialer. You will use VX7 to dial, answer and end calls. You can switch back at any time in system settings.")
        }
    }
    item {
        SectionCard("Private by design") {
            Text("No internet permission, no recording, no microphone access, no location. Records stay on this phone.")
        }
    }
    item { Button(onContinue, Modifier.fillMaxWidth()) { Text("Set up permissions") } }
}
