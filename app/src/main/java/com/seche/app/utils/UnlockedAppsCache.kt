package com.seche.app.utils

object UnlockedAppsCache {
    private val unlockedApps = mutableSetOf<String>()

    fun isUnlocked(packageName: String) = unlockedApps.contains(packageName)
    fun unlock(packageName: String) = unlockedApps.add(packageName)
    fun lock(packageName: String) = unlockedApps.remove(packageName)
    fun lockAll() = unlockedApps.clear()
}
