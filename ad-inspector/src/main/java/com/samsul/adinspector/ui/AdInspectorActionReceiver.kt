package com.samsul.adinspector.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.samsul.adinspector.AdInspector

internal class AdInspectorActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_RESET) {
            AdInspector.reset()
        }
    }

    companion object {
        const val ACTION_RESET = "com.samsul.adinspector.ACTION_RESET"
    }
}
