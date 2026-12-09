package com.vx7.callguard.feature.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vx7.callguard.core.common.*
import com.vx7.callguard.domain.repository.CallRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(repository: CallRepository) : ViewModel() {
    val history = repository.notifications().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun NotificationsScreen(onBack: () -> Unit, onSession: (Long) -> Unit, model: NotificationsViewModel = hiltViewModel()) {
    val history by model.history.collectAsStateWithLifecycle()
    Screen("Notifications", onBack) {
        if (history.isEmpty()) item { Note("No alerts yet.") }
        items(history.size, key = { history[it].id }) { i ->
            val n = history[i]
            Box(Modifier.clickable { n.sessionId?.let(onSession) }) {
                SectionCard(n.title) {
                    Text(n.message)
                    Note(Format.dateTime(n.timestamp))
                }
            }
        }
    }
}
