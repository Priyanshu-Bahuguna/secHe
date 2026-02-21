package com.seche.app.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.seche.app.R
import com.seche.app.SecHeApplication
import com.seche.app.activities.LockActivity
import com.seche.app.activities.MainActivity
import com.seche.app.utils.UnlockedAppsCache
import com.seche.app.utils.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AppLockService : LifecycleService() {

    companion object {
        const val CHANNEL_ID = "seche_lock_channel"
        const val NOTIF_ID = 1001
        private const val CHECK_INTERVAL = 400L
        var isRunning = false
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lockedPackages = setOf<String>()
    private var lastShownLockFor: String? = null

    private val checkRunnable = object : Runnable {
        override fun run() {
            checkForegroundApp()
            handler.postDelayed(this, CHECK_INTERVAL)
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())
        loadLockedApps()
        handler.post(checkRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        handler.removeCallbacks(checkRunnable)
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    private fun loadLockedApps() {
        val dao = (application as SecHeApplication).database.lockedAppDao()
        lifecycleScope.launch(Dispatchers.IO) {
            lockedPackages = dao.getLockedPackageNames().toSet()
        }
        // Reload every 5 seconds to pick up new additions
        handler.postDelayed({
            loadLockedApps()
        }, 5000)
    }

    private fun checkForegroundApp() {
        val fg = UsageStatsHelper.getForegroundPackage(this) ?: return
        // Skip secHe itself
        if (fg == packageName) {
            lastShownLockFor = null
            return
        }
        if (fg !in lockedPackages) {
            // App switched away from a locked app → re-lock it
            lastShownLockFor?.let { UnlockedAppsCache.lock(it) }
            lastShownLockFor = null
            return
        }
        // Locked app is foreground
        if (UnlockedAppsCache.isUnlocked(fg)) {
            lastShownLockFor = fg
            return
        }
        // Show lock screen if not already showing for this package
        if (lastShownLockFor != fg) {
            lastShownLockFor = fg
            showLockScreen(fg)
        }
    }

    private fun showLockScreen(packageName: String) {
        val intent = Intent(this, LockActivity::class.java).apply {
            putExtra(LockActivity.EXTRA_PACKAGE, packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "secHe Protection",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "App lock protection is active"
            setShowBadge(false)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("secHe Active")
            .setContentText("Your apps are protected")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }
}
