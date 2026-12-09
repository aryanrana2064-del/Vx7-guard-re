package com.vx7.callguard.feature.analytics

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vx7.callguard.core.common.*
import com.vx7.callguard.domain.repository.CallRepository
import com.vx7.callguard.domain.usecase.Analytics
import com.vx7.callguard.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(repository: CallRepository) : ViewModel() {
    private val sharing = SharingStarted.WhileSubscribed(5000)
    val summary = combine(repository.sessions(), repository.multipleCallSessionCount()) { s, m -> Analytics.summarize(s, m) }
        .stateIn(viewModelScope, sharing, Analytics.summarize(emptyList(), 0))
    val recent = repository.recentEvents(10).stateIn(viewModelScope, sharing, emptyList())
}

@Composable
private fun Share(label: String, count: Int, total: Int) {
    InfoRow(label, count.toString())
    LinearProgressIndicator(progress = { if (total == 0) 0f else count.toFloat() / total }, modifier = Modifier.fillMaxWidth())
}

@Composable
fun AnalyticsScreen(open: (String) -> Unit, model: AnalyticsViewModel = hiltViewModel()) {
    val s by model.summary.collectAsStateWithLifecycle()
    val recent by model.recent.collectAsStateWithLifecycle()
    Screen("Analytics") {
        item {
            SectionCard("Detection results") {
                InfoRow("Monitored calls", s.totalCalls.toString())
                Share("Confirmed conference", s.confirmed, s.totalCalls)
                Share("Possible conference", s.possible, s.totalCalls)
                Share("Normal", s.normal, s.totalCalls)
                Share("Unknown", s.unknown, s.totalCalls)
                Share("With multiple calls", s.multipleCallSessions, s.totalCalls)
            }
        }
        item {
            SectionCard("Duration") {
                InfoRow("Total talk time", Format.duration(s.totalTalkMillis))
                InfoRow("Average", Format.duration(s.averageTalkMillis))
                InfoRow("Longest", Format.duration(s.longestTalkMillis))
            }
        }
        item { OutlinedButton({ open(Routes.DIAGNOSTICS) }, Modifier.fillMaxWidth()) { Text("Monitoring health") } }
        item {
            SectionCard("Recent activity") {
                if (recent.isEmpty()) Note("Nothing recorded yet.")
                recent.forEach {
                    Text(it.event.description)
                    Note(Format.dateTime(it.event.timestamp))
                }
            }
        }
    }
}
