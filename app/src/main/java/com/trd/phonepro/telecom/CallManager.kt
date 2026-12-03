package com.trd.phonepro.telecom

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.trd.phonepro.data.ActiveCallUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object CallManager {

    private var activeService: InCallService? = null
    private var currentCall: Call? = null
    private var timerJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    private val _callState = MutableStateFlow(ActiveCallUiState())
    val callState: StateFlow<ActiveCallUiState> = _callState.asStateFlow()

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            updateFromCall(call)
        }
    }

    fun attachService(service: InCallService) {
        activeService = service
    }

    fun detachService(service: InCallService) {
        if (activeService === service) {
            activeService = null
        }
    }

    fun onCallAdded(call: Call) {
        currentCall = call
        call.registerCallback(callCallback)
        updateFromCall(call)
    }

    fun onCallRemoved(call: Call) {
        call.unregisterCallback(callCallback)
        if (currentCall === call) {
            currentCall = null
            stopTimer()
            _callState.value = ActiveCallUiState(hasActiveCall = false)
        }
    }

    private fun updateFromCall(call: Call) {
        val state = call.state
        val handleAddress = call.details?.handle?.schemeSpecificPart ?: "Unknown"
        val callerName = call.details?.callerDisplayName?.takeIf { it.isNotBlank() } ?: handleAddress

        val isRinging = state == Call.STATE_RINGING
        val isActive = state == Call.STATE_ACTIVE

        if (isActive && timerJob == null) {
            startTimer()
        } else if (!isActive && state != Call.STATE_HOLDING) {
            stopTimer()
        }

        if (state == Call.STATE_DISCONNECTED) {
            stopTimer()
            _callState.value = ActiveCallUiState(hasActiveCall = false)
            return
        }

        _callState.value = _callState.value.copy(
            hasActiveCall = true,
            isIncomingRinging = isRinging,
            callerDisplay = callerName
        )
    }

    private fun startTimer() {
        timerJob?.cancel()
        var seconds = 0L
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
                seconds += 1L
                _callState.value = _callState.value.copy(elapsedSeconds = seconds)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun answerCall() {
        currentCall?.answer(0)
    }

    fun rejectOrHangupCall() {
        val call = currentCall ?: return
        if (call.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun toggleMute() {
        val service = activeService ?: return
        val nextMute = !_callState.value.isMuted
        service.setMuted(nextMute)
        _callState.value = _callState.value.copy(isMuted = nextMute)
    }

    fun toggleSpeaker() {
        val service = activeService ?: return
        val nextSpeaker = !_callState.value.isSpeakerOn
        val route = if (nextSpeaker) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        service.setAudioRoute(route)
        _callState.value = _callState.value.copy(
            isSpeakerOn = nextSpeaker,
            isBluetoothSelected = false
        )
    }

    fun toggleBluetoothAudio() {
        val service = activeService ?: return
        val nextBt = !_callState.value.isBluetoothSelected
        val route = if (nextBt) CallAudioState.ROUTE_BLUETOOTH else CallAudioState.ROUTE_EARPIECE
        service.setAudioRoute(route)
        _callState.value = _callState.value.copy(
            isBluetoothSelected = nextBt,
            isSpeakerOn = false
        )
    }

    fun placeCall(
        context: Context,
        phoneNumber: String,
        selectedSimHandle: PhoneAccountHandle?
    ) {
        val cleanNumber = phoneNumber.trim()
        if (cleanNumber.isEmpty()) return

        val uri = Uri.fromParts("tel", cleanNumber, null)
        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager

        if (telecomManager != null) {
            try {
                val extras = Bundle().apply {
                    if (selectedSimHandle != null) {
                        putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, selectedSimHandle)
                    }
                }
                telecomManager.placeCall(uri, extras)
                return
            } catch (_: SecurityException) {
                // Fallback to ACTION_DIAL if CALL_PHONE permission is not granted
            }
        }

        val dialIntent = Intent(Intent.ACTION_DIAL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(dialIntent)
    }

    fun isDefaultDialer(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecomManager?.defaultDialerPackage == context.packageName
        }
    }

    fun requestDefaultDialerRole(
        activity: Activity,
        roleLauncher: ActivityResultLauncher<IntentSenderRequest>?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = activity.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) && roleLauncher != null) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                roleLauncher.launch(IntentSenderRequest.Builder(intent).build())
                return
            }
        }

        @Suppress("DEPRECATION")
        val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
            putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, activity.packageName)
        }
        activity.startActivity(intent)
    }
}
