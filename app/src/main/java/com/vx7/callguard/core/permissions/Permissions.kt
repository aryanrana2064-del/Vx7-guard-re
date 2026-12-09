package com.vx7.callguard.core.permissions

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat

data class PermissionInfo(val permission: String, val title: String, val reason: String)

object Permissions {
    val runtime: List<PermissionInfo> = buildList {
        add(PermissionInfo(Manifest.permission.READ_PHONE_STATE, "Phone state", "Identify the SIM used for a call and list your SIMs."))
        add(PermissionInfo(Manifest.permission.CALL_PHONE, "Place calls", "Needed by the dialer to start calls."))
        add(PermissionInfo(Manifest.permission.READ_CONTACTS, "Contacts (optional)", "Show saved names for numbers. Contacts never leave the device."))
        if (Build.VERSION.SDK_INT >= 33) {
            add(PermissionInfo(Manifest.permission.POST_NOTIFICATIONS, "Notifications", "Incoming call and conference alerts."))
        }
    }

    fun granted(context: Context, permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun isDefaultDialer(context: Context): Boolean =
        context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER)

    fun dialerRoleAvailable(context: Context): Boolean =
        context.getSystemService(RoleManager::class.java).isRoleAvailable(RoleManager.ROLE_DIALER)

    fun dialerRoleIntent(context: Context): Intent =
        context.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_DIALER)

    fun notificationsAllowed(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    fun ignoringBatteryOptimizations(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
}
