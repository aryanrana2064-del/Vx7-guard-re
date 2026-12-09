package com.vx7.callguard.core.telecom

import android.Manifest
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import com.vx7.callguard.core.permissions.Permissions
import com.vx7.callguard.domain.model.ContactMatch
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactLookup @Inject constructor(@ApplicationContext private val context: Context) {
    fun lookup(number: String?): Pair<ContactMatch, String?> {
        if (number == null) return ContactMatch.NO_NUMBER to null
        if (!Permissions.granted(context, Manifest.permission.READ_CONTACTS)) return ContactMatch.PERMISSION_MISSING to null
        val name = runCatching {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull()
        return if (name != null) ContactMatch.MATCHED to name else ContactMatch.NOT_FOUND to null
    }
}
