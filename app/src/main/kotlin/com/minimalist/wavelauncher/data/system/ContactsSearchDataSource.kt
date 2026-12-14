package com.minimalist.wavelauncher.data.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.minimalist.wavelauncher.domain.model.ContactSearchItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactsSearchDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun searchContacts(query: String): List<ContactSearchItem> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return@withContext emptyList()

        val results = LinkedHashMap<Long, ContactSearchItem>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        val arg = "%${query.trim()}%"

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                arrayOf(arg, arg),
                "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val lookupIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext() && results.size < 8) {
                    val contactId = cursor.getLong(idIdx)
                    if (!results.containsKey(contactId)) {
                        val name = cursor.getString(nameIdx)?.trim().orEmpty()
                        if (name.isNotEmpty()) {
                            results[contactId] = ContactSearchItem(
                                id = contactId,
                                displayName = name,
                                lookupKey = cursor.getString(lookupIdx).orEmpty(),
                                phoneNumber = cursor.getString(numIdx)?.trim()
                            )
                        }
                    }
                }
            }
        }
        results.values.toList()
    }
}
