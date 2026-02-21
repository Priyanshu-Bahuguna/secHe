package com.seche.app

import android.app.Application
import com.seche.app.db.AppDatabase

class SecHeApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
}
