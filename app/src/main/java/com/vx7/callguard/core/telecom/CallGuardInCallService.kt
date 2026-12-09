package com.vx7.callguard.core.telecom

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.vx7.callguard.feature.monitoring.InCallActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Bound by Android only while this app holds ROLE_DIALER and a call exists. */
@AndroidEntryPoint
class CallGuardInCallService : InCallService() {
    @Inject lateinit var controller: CallController

    override fun onCreate() {
        super.onCreate()
        controller.attach(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        controller.add(call)
        // Incoming calls surface through the full-screen notification instead.
        if (TelecomMapper.state(call) != Call.STATE_RINGING) showCallScreen()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        controller.remove(call)
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        controller.onAudio(audioState)
    }

    override fun onBringToForeground(showDialpad: Boolean) {
        super.onBringToForeground(showDialpad)
        showCallScreen()
    }

    override fun onDestroy() {
        controller.detach()
        super.onDestroy()
    }

    private fun showCallScreen() {
        startActivity(Intent(this, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
