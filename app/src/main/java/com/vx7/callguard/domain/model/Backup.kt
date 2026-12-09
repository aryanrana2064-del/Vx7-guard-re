package com.vx7.callguard.domain.model

data class BackupSession(val session: CallSession, val events: List<CallEvent>, val participants: List<Participant>)
