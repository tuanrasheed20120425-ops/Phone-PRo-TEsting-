package com.trd.phonepro.data

import android.telecom.PhoneAccountHandle

data class ContactItem(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val isFavorite: Boolean = false
)

enum class CallTypeLabel {
    INCOMING,
    OUTGOING,
    MISSED,
    OTHER
}

data class CallLogItem(
    val id: String,
    val nameOrNumber: String,
    val number: String,
    val type: CallTypeLabel,
    val timestampMillis: Long,
    val durationSec: Long
)

data class SimAccountOption(
    val label: String,
    val handle: PhoneAccountHandle
)

data class ActiveCallUiState(
    val hasActiveCall: Boolean = false,
    val isIncomingRinging: Boolean = false,
    val callerDisplay: String = "",
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isBluetoothSelected: Boolean = false,
    val elapsedSeconds: Long = 0L
)
