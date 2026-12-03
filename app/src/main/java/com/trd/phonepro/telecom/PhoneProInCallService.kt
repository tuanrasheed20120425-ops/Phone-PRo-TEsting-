package com.trd.phonepro.telecom

import android.telecom.Call
import android.telecom.InCallService

class PhoneProInCallService : InCallService() {

    override fun onCreate() {
        super.onCreate()
        CallManager.attachService(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.onCallRemoved(call)
    }

    override fun onDestroy() {
        CallManager.detachService(this)
        super.onDestroy()
    }
}
