package com.vx7.callguard.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vx7.callguard.core.telecom.CallController
import com.vx7.callguard.feature.monitoring.InCallActivity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class CallActionReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Access {
        fun controller(): CallController
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_CALL) ?: return
        val controller = EntryPointAccessors.fromApplication(context.applicationContext, Access::class.java).controller()
        when (intent.action) {
            ANSWER -> {
                controller.answer(id)
                context.startActivity(Intent(context, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            REJECT -> controller.reject(id)
        }
    }

    companion object {
        const val ANSWER = "com.vx7.callguard.ANSWER"
        const val REJECT = "com.vx7.callguard.REJECT"
        const val EXTRA_CALL = "call_id"
    }
}
