package com.vx7.callguard.core.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.Connection
import android.telecom.TelecomManager
import com.vx7.callguard.domain.model.*

/** Maps public android.telecom values to the domain model. Nothing is inferred beyond what Telecom reports. */
object TelecomMapper {

    @Suppress("DEPRECATION")
    fun state(call: Call): Int = if (Build.VERSION.SDK_INT >= 31) call.details.state else call.state

    fun phase(state: Int): CallPhase = when (state) {
        Call.STATE_NEW, Call.STATE_PULLING_CALL -> CallPhase.NEW
        Call.STATE_SELECT_PHONE_ACCOUNT -> CallPhase.SELECT_ACCOUNT
        Call.STATE_CONNECTING, Call.STATE_DIALING -> CallPhase.DIALING
        Call.STATE_RINGING -> CallPhase.RINGING
        Call.STATE_ACTIVE -> CallPhase.ACTIVE
        Call.STATE_HOLDING -> CallPhase.HOLDING
        Call.STATE_DISCONNECTING -> CallPhase.DISCONNECTING
        Call.STATE_DISCONNECTED -> CallPhase.DISCONNECTED
        else -> CallPhase.OTHER
    }

    fun snapshot(call: Call, id: String, idOf: (Call) -> String?, sim: SimRef?): CallSnapshot {
        val d = call.details
        val allowed = d.handlePresentation == TelecomManager.PRESENTATION_ALLOWED
        val number = if (allowed) d.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() } else null
        val availability = when {
            number != null -> NumberAvailability.AVAILABLE
            d.handlePresentation == TelecomManager.PRESENTATION_RESTRICTED -> NumberAvailability.RESTRICTED
            d.handlePresentation == TelecomManager.PRESENTATION_PAYPHONE -> NumberAvailability.PAYPHONE
            else -> NumberAvailability.NOT_PROVIDED
        }
        val networkName = d.callerDisplayName
            ?.takeIf { d.callerDisplayNamePresentation == TelecomManager.PRESENTATION_ALLOWED && it.isNotBlank() }
        val verification = if (Build.VERSION.SDK_INT >= 30) {
            when (d.callerNumberVerificationStatus) {
                Connection.VERIFICATION_STATUS_PASSED -> VerificationStatus.PASSED
                Connection.VERIFICATION_STATUS_FAILED -> VerificationStatus.FAILED
                else -> VerificationStatus.NOT_VERIFIED
            }
        } else VerificationStatus.NOT_SUPPORTED
        val direction = when (d.callDirection) {
            Call.Details.DIRECTION_INCOMING -> CallDirection.INCOMING
            Call.Details.DIRECTION_OUTGOING -> CallDirection.OUTGOING
            else -> CallDirection.UNKNOWN
        }
        return CallSnapshot(
            id = id,
            phase = phase(state(call)),
            direction = direction,
            parentId = call.parent?.let(idOf),
            childIds = call.children.mapNotNull(idOf),
            hasConferenceProperty = d.hasProperty(Call.Details.PROPERTY_CONFERENCE),
            hasGenericConferenceProperty = d.hasProperty(Call.Details.PROPERTY_GENERIC_CONFERENCE),
            number = number,
            numberAvailability = availability,
            networkName = networkName,
            verification = verification,
            simSlot = sim?.slot,
            simLabel = sim?.label,
            connectTime = d.connectTimeMillis,
            canHold = d.can(Call.Details.CAPABILITY_HOLD) || d.can(Call.Details.CAPABILITY_SUPPORT_HOLD),
            canMerge = d.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) || call.conferenceableCalls.isNotEmpty(),
            canSwap = d.can(Call.Details.CAPABILITY_SWAP_CONFERENCE),
            canSplit = d.can(Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE)
        )
    }

}
