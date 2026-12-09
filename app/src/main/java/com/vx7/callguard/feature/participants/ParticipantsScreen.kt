package com.vx7.callguard.feature.participants

import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vx7.callguard.core.common.*
import com.vx7.callguard.domain.model.*
import com.vx7.callguard.domain.repository.CallRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ParticipantsViewModel @Inject constructor(repository: CallRepository) : ViewModel() {
    val participants = repository.allParticipants().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun ParticipantCard(p: Participant) {
    SectionCard(p.displayName ?: "Unknown participant") {
        InfoRow("Number", p.phoneNumber ?: "Not available")
        InfoRow("Number availability", Format.label(p.numberAvailability.name))
        InfoRow("Contact match", Format.label(p.contactMatch.name))
        InfoRow(
            "Network verification",
            when (p.verification) {
                VerificationStatus.PASSED -> "Passed"
                VerificationStatus.FAILED -> "Failed"
                VerificationStatus.NOT_VERIFIED -> "Not verified by network"
                VerificationStatus.NOT_SUPPORTED -> "Needs Android 11+"
            }
        )
        InfoRow("Source", p.infoSource)
        InfoRow("Country code", p.countryCode ?: "Not available")
        InfoRow("Operator / circle", "Not available")
        InfoRow("Location", "LOCATION UNAVAILABLE")
        if (p.phoneNumber != null) {
            Note("Numbers can be ported between operators, and a number series never shows where a person is now. No authorised operator or circle data source is included.")
        }
    }
}

@Composable
fun ParticipantsScreen(onBack: () -> Unit, model: ParticipantsViewModel = hiltViewModel()) {
    val participants by model.participants.collectAsStateWithLifecycle()
    Screen("Participant intelligence", onBack) {
        if (participants.isEmpty()) item { Note("No participants recorded yet.") }
        items(participants.size, key = { participants[it].id }) { ParticipantCard(participants[it]) }
    }
}
