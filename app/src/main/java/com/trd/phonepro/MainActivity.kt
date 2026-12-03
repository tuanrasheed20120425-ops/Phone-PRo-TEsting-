package com.trd.phonepro

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.trd.phonepro.data.CallLogItem
import com.trd.phonepro.data.ContactItem
import com.trd.phonepro.data.PhoneRepository
import com.trd.phonepro.data.SimAccountOption
import com.trd.phonepro.telecom.CallManager
import com.trd.phonepro.ui.screens.DialerHomeScreen
import com.trd.phonepro.ui.theme.PhoneProTheme

class MainActivity : ComponentActivity() {

    private lateinit var repository: PhoneRepository
    private var roleRequestLauncher: ActivityResultLauncher<IntentSenderRequest>? = null

    private var contactsState = mutableStateOf<List<ContactItem>>(emptyList())
    private var recentCallsState = mutableStateOf<List<CallLogItem>>(emptyList())
    private var simAccountsState = mutableStateOf<List<SimAccountOption>>(emptyList())
    private var isDefaultDialerState = mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshDeviceData()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = PhoneRepository(this)

        roleRequestLauncher = registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) {
            isDefaultDialerState.value = CallManager.isDefaultDialer(this)
        }

        requestRequiredPermissions()
        refreshDeviceData()

        setContent {
            PhoneProTheme {
                val contacts by contactsState
                val recentCalls by recentCallsState
                val simAccounts by simAccountsState
                val isDefaultDialer by isDefaultDialerState
                val activeCallState by CallManager.callState.collectAsState()
                var selectedSimIndex by remember { mutableIntStateOf(0) }

                DialerHomeScreen(
                    contacts = contacts,
                    recentCalls = recentCalls,
                    simAccounts = simAccounts,
                    selectedSimIndex = selectedSimIndex,
                    onSelectSimIndex = { selectedSimIndex = it },
                    isDefaultDialer = isDefaultDialer,
                    onRequestDefaultDialer = {
                        CallManager.requestDefaultDialerRole(this, roleRequestLauncher)
                    },
                    onPlaceCall = { number ->
                        val chosenSim = simAccounts.getOrNull(selectedSimIndex)?.handle
                        CallManager.placeCall(this, number, chosenSim)
                    },
                    activeCallState = activeCallState,
                    onAnswerCall = { CallManager.answerCall() },
                    onHangupCall = { CallManager.rejectOrHangupCall() },
                    onToggleMute = { CallManager.toggleMute() },
                    onToggleSpeaker = { CallManager.toggleSpeaker() },
                    onToggleBluetooth = { CallManager.toggleBluetoothAudio() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDeviceData()
    }

    private fun requestRequiredPermissions() {
        val perms = mutableListOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    private fun refreshDeviceData() {
        isDefaultDialerState.value = CallManager.isDefaultDialer(this)
        contactsState.value = repository.loadContacts()
        recentCallsState.value = repository.loadRecentCalls()
        simAccountsState.value = repository.getAvailableSimAccounts()
    }
}
