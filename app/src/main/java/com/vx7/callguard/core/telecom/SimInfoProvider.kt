package com.vx7.callguard.core.telecom

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.vx7.callguard.core.permissions.Permissions
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class SimRef(val slot: Int?, val label: String?)

data class SimCard(val slot: Int, val displayName: String, val carrier: String, val countryIso: String)

data class CallAccount(val handle: PhoneAccountHandle, val label: String)

/** Information about the device owner's SIMs only. Requires READ_PHONE_STATE. */
@Singleton
class SimInfoProvider @Inject constructor(@ApplicationContext private val context: Context) {
    private val telecom get() = context.getSystemService(TelecomManager::class.java)
    private val subscriptions get() = context.getSystemService(SubscriptionManager::class.java)
    private val allowed get() = Permissions.granted(context, Manifest.permission.READ_PHONE_STATE)

    @SuppressLint("MissingPermission")
    fun activeSims(): List<SimCard> {
        if (!allowed) return emptyList()
        return runCatching {
            subscriptions.activeSubscriptionInfoList.orEmpty().map {
                SimCard(it.simSlotIndex + 1, it.displayName?.toString().orEmpty(), it.carrierName?.toString().orEmpty(), it.countryIso.orEmpty().uppercase())
            }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun accounts(): List<CallAccount> {
        if (!allowed) return emptyList()
        return runCatching {
            telecom.callCapablePhoneAccounts.map { CallAccount(it, telecom.getPhoneAccount(it)?.label?.toString() ?: "SIM") }
        }.getOrDefault(emptyList())
    }

    /** Slot mapping uses a public API available from Android 11; earlier versions report the label only. */
    @SuppressLint("MissingPermission")
    fun resolve(handle: PhoneAccountHandle?): SimRef? {
        if (handle == null || !allowed) return null
        return runCatching {
            val account = telecom.getPhoneAccount(handle)
            var slot: Int? = null
            if (Build.VERSION.SDK_INT >= 30 && account != null) {
                val subId = context.getSystemService(TelephonyManager::class.java).getSubscriptionId(handle)
                slot = subscriptions.getActiveSubscriptionInfo(subId)?.simSlotIndex?.plus(1)
            }
            SimRef(slot, account?.label?.toString())
        }.getOrNull()
    }
}
