package com.seche.app.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LockedAppDao {
    @Query("SELECT * FROM locked_apps WHERE isLocked = 1")
    fun getLockedApps(): Flow<List<LockedApp>>

    @Query("SELECT * FROM locked_apps WHERE isLocked = 1")
    suspend fun getLockedAppsList(): List<LockedApp>

    @Query("SELECT * FROM locked_apps WHERE packageName = :pkg LIMIT 1")
    suspend fun getByPackage(pkg: String): LockedApp?

    @Upsert
    suspend fun upsert(app: LockedApp)

    @Query("DELETE FROM locked_apps WHERE packageName = :pkg")
    suspend fun delete(pkg: String)

    @Query("SELECT packageName FROM locked_apps WHERE isLocked = 1")
    suspend fun getLockedPackageNames(): List<String>
}
