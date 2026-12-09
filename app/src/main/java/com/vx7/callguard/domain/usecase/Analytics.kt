package com.vx7.callguard.domain.usecase

import com.vx7.callguard.domain.model.*

data class AnalyticsSummary(
    val totalCalls: Int,
    val confirmed: Int,
    val possible: Int,
    val normal: Int,
    val unknown: Int,
    val multipleCallSessions: Int,
    val totalTalkMillis: Long,
    val averageTalkMillis: Long,
    val longestTalkMillis: Long
)

object Analytics {
    fun summarize(sessions: List<CallSession>, multipleCallSessions: Int): AnalyticsSummary {
        fun count(s: DetectionStatus) = sessions.count { it.detectionStatus == s }
        val talked = sessions.map { it.duration }.filter { it > 0 }
        return AnalyticsSummary(
            totalCalls = sessions.size,
            confirmed = count(DetectionStatus.CONFIRMED),
            possible = count(DetectionStatus.POSSIBLE),
            normal = count(DetectionStatus.NORMAL),
            unknown = count(DetectionStatus.UNKNOWN),
            multipleCallSessions = multipleCallSessions,
            totalTalkMillis = talked.sum(),
            averageTalkMillis = if (talked.isEmpty()) 0 else talked.sum() / talked.size,
            longestTalkMillis = talked.maxOrNull() ?: 0
        )
    }

    /** Sessions older than the returned time are purged; null keeps everything. */
    fun retentionCutoff(now: Long, retentionDays: Int): Long? =
        if (retentionDays <= 0) null else now - retentionDays * 86_400_000L
}
