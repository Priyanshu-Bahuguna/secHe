package com.seche.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.seche.app.services.AppLockService
import com.seche.app.utils.AuthManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (AuthManager.isSetupDone(context)) {
                val serviceIntent = Intent(context, AppLockService::class.java)
                context.startForegroundService(serviceIntent)
            }
        }
    }
}
