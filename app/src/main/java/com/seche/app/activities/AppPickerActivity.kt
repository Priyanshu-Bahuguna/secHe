package com.seche.app.activities

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.seche.app.SecHeApplication
import com.seche.app.adapters.AppPickerAdapter
import com.seche.app.db.LockedApp
import com.seche.app.databinding.ActivityAppPickerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppPickerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppPickerBinding
    private lateinit var adapter: AppPickerAdapter
    private var allApps: List<AppInfo> = emptyList()

    data class AppInfo(
        val packageName: String,
        val appName: String,
        var isLocked: Boolean
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = AppPickerAdapter(packageManager) { pkg, isLocked ->
            toggleApp(pkg, isLocked)
        }
        binding.rvApps.layoutManager = LinearLayoutManager(this)
        binding.rvApps.adapter = adapter

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().lowercase()
                adapter.submitList(allApps.filter { it.appName.lowercase().contains(query) })
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        loadApps()
    }

    private fun loadApps() {
        lifecycleScope.launch {
            val dao = (application as SecHeApplication).database.lockedAppDao()
            val lockedPkgs = withContext(Dispatchers.IO) { dao.getLockedPackageNames().toSet() }

            allApps = withContext(Dispatchers.IO) {
                val pm = packageManager
                pm.getInstalledApplications(0)
                    .filter { app ->
                        app.packageName != packageName &&  // exclude secHe
                        (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || // user apps
                        pm.getLaunchIntentForPackage(app.packageName) != null // launchable system
                    }
                    .map { app ->
                        AppInfo(
                            packageName = app.packageName,
                            appName = pm.getApplicationLabel(app).toString(),
                            isLocked = app.packageName in lockedPkgs
                        )
                    }
                    .sortedBy { it.appName }
            }
            adapter.submitList(allApps.toList())
        }
    }

    private fun toggleApp(packageName: String, lock: Boolean) {
        val dao = (application as SecHeApplication).database.lockedAppDao()
        lifecycleScope.launch(Dispatchers.IO) {
            if (lock) {
                val appName = allApps.find { it.packageName == packageName }?.appName ?: packageName
                dao.upsert(LockedApp(packageName, appName, true))
            } else {
                dao.delete(packageName)
            }
        }
    }
}
