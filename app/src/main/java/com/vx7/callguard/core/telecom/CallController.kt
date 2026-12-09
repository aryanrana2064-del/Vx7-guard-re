package com.vx7.callguard.core.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.PhoneAccountHandle
import android.telecom.VideoProfile
import com.vx7.callguard.core.notifications.IncomingCallNotifier
import com.vx7.callguard.domain.model.CallPhase
import com.vx7.callguard.domain.model.CallSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class AudioStatus(val muted: Boolean = false, val speaker: Boolean = false, val bluetoothActive: Boolean = false)

/** Holds the live Telecom Call objects and performs user actions on them. Main thread only. */
@Singleton
class CallController @Inject constructor(
    private val monitor: CallMonitor,
    private val sims: SimInfoProvider,
    private val incoming: IncomingCallNotifier
) {
    private val tracked = LinkedHashMap<Call, String>()
    private val simCache = HashMap<PhoneAccountHandle, SimRef?>()
    private var service: InCallService? = null
    private val mutableAudio = MutableStateFlow(AudioStatus())
    val audio: StateFlow<AudioStatus> = mutableAudio

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = publish()
        override fun onDetailsChanged(call: Call, details: Call.Details) = publish()
        override fun onParentChanged(call: Call, parent: Call?) = publish()
        override fun onChildrenChanged(call: Call, children: List<Call>) = publish()
        override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: List<Call>) = publish()
        override fun onCallDestroyed(call: Call) = remove(call)
    }

    fun attach(inCallService: InCallService) {
        service = inCallService
        monitor.setServiceConnected(true)
    }

    fun detach() {
        tracked.keys.toList().forEach { it.unregisterCallback(callback) }
        tracked.clear()
        simCache.clear()
        publish()
        service = null
        monitor.setServiceConnected(false)
    }

    fun add(call: Call) {
        if (call in tracked) return
        tracked[call] = UUID.randomUUID().toString()
        call.registerCallback(callback)
        publish()
    }

    fun remove(call: Call) {
        if (tracked.remove(call) == null) return
        call.unregisterCallback(callback)
        publish()
    }

    private fun publish() {
        val snapshot = tracked.entries.map { (call, id) ->
            val handle = call.details.accountHandle
            val sim = handle?.let { simCache.getOrPut(it) { sims.resolve(it) } }
            TelecomMapper.snapshot(call, id, { tracked[it] }, sim)
        }
        monitor.onSnapshot(snapshot)
        incoming.update(snapshot.firstOrNull { it.phase == CallPhase.RINGING })
    }

    private fun find(id: String): Call? = tracked.entries.firstOrNull { it.value == id }?.key

    fun answer(id: String) { find(id)?.answer(VideoProfile.STATE_AUDIO_ONLY) }
    fun reject(id: String) { find(id)?.reject(false, null) }
    fun hangUp(id: String) { find(id)?.disconnect() }
    fun hold(id: String) { find(id)?.hold() }
    fun unhold(id: String) { find(id)?.unhold() }

    fun merge(call: CallSnapshot) {
        val target = find(call.id) ?: return
        val other = target.conferenceableCalls.firstOrNull()
        if (other != null) target.conference(other) else target.mergeConference()
    }

    fun swap(id: String) { find(id)?.swapConference() }
    fun split(id: String) { find(id)?.splitFromConference() }
    fun selectAccount(id: String, handle: PhoneAccountHandle) { find(id)?.phoneAccountSelected(handle, false) }

    fun dtmf(id: String, digit: Char) {
        find(id)?.let {
            it.playDtmfTone(digit)
            it.stopDtmfTone()
        }
    }

    @Suppress("DEPRECATION")
    fun setMuted(muted: Boolean) { service?.setMuted(muted) }

    @Suppress("DEPRECATION")
    fun setSpeaker(on: Boolean) {
        service?.setAudioRoute(if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE)
    }

    @Suppress("DEPRECATION")
    fun onAudio(state: CallAudioState) {
        mutableAudio.value = AudioStatus(
            muted = state.isMuted,
            speaker = state.route == CallAudioState.ROUTE_SPEAKER,
            bluetoothActive = state.route == CallAudioState.ROUTE_BLUETOOTH
        )
    }
}
