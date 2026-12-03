package com.trd.phonepro.data

import android.content.Context
import android.os.Build
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale

class PhoneRepository(private val context: Context) {

    fun loadContacts(): List<ContactItem> {
        val list = mutableListOf<ContactItem>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.STARRED
        )

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val favIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)

            while (cursor.moveToNext()) {
                val id = if (idIdx >= 0) cursor.getString(idIdx) ?: "" else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "Unknown" else "Unknown"
                val number = if (numIdx >= 0) cursor.getString(numIdx) ?: "" else ""
                val isFav = if (favIdx >= 0) cursor.getInt(favIdx) == 1 else false
                if (number.isNotBlank()) {
                    list.add(ContactItem(id, name, number.trim(), isFav))
                }
            }
        }
        return list.distinctBy { "${it.name}|${it.phoneNumber}" }
    }

    fun loadRecentCalls(limit: Int = 50): List<CallLogItem> {
        val list = mutableListOf<CallLogItem>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )

        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
            val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
            val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
            val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)

            while (cursor.moveToNext() && list.size < limit) {
                val id = if (idIdx >= 0) cursor.getString(idIdx) ?: "" else ""
                val cachedName = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val number = if (numIdx >= 0) cursor.getString(numIdx) ?: "Unknown" else "Unknown"
                val rawType = if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE
                val dateVal = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                val durVal = if (durIdx >= 0) cursor.getLong(durIdx) else 0L

                val callType = when (rawType) {
                    CallLog.Calls.INCOMING_TYPE -> CallTypeLabel.INCOMING
                    CallLog.Calls.OUTGOING_TYPE -> CallTypeLabel.OUTGOING
                    CallLog.Calls.MISSED_TYPE -> CallTypeLabel.MISSED
                    else -> CallTypeLabel.OTHER
                }

                list.add(
                    CallLogItem(
                        id = id,
                        nameOrNumber = if (!cachedName.isNullOrBlank()) cachedName else number,
                        number = number,
                        type = callType,
                        timestampMillis = dateVal,
                        durationSec = durVal
                    )
                )
            }
        }
        return list
    }

    fun getAvailableSimAccounts(): List<SimAccountOption> {
        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            ?: return emptyList()
        val handles: List<PhoneAccountHandle> = try {
            telecomManager.callCapablePhoneAccounts ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }

        val subManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
        val activeSubs = try {
            subManager?.activeSubscriptionInfoList ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }

        return handles.mapIndexed { index, handle ->
            val matchedSub = activeSubs.firstOrNull { sub ->
                handle.id.contains(sub.subscriptionId.toString()) ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && handle.id.contains(sub.iccId ?: ""))
            }
            val label = matchedSub?.displayName?.toString()?.takeIf { it.isNotBlank() }
                ?: "SIM ${index + 1}"
            SimAccountOption(label = label, handle = handle)
        }
    }

    companion object {
        fun formatTimestamp(millis: Long): String {
            if (millis <= 0L) return ""
            val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
            return sdf.format(Date(millis))
        }

        fun formatDuration(seconds: Long): String {
            val mins = seconds / 60
            val secs = seconds % 60
            return String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
        }
    }
}
