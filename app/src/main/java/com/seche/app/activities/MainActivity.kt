package com.seche.app.activities

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.seche.app.SecHeApplication
import com.seche.app.adapters.LockedAppAdapter
import com.seche.app.databinding.ActivityMainBinding
import com.seche.app.services.AppLockService
import com.seche.app.utils.UsageStatsHelper
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: LockedAppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        observeLockedApps()
        startLockService()

        binding.fab.setOnClickListener {
            if (!UsageStatsHelper.hasUsagePermission(this)) {
                showUsagePermissionDialog()
            } else {
                startActivity(Intent(this, AppPickerActivity::class.java))
            }
        }

        if (!UsageStatsHelper.hasUsagePermission(this)) {
            showUsagePermissionDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        // Verify the user is authenticated to open secHe itself
        // (secHe is excluded from its own locking)
    }

    private fun setupRecyclerView() {
        adapter = LockedAppAdapter(packageManager) { pkg ->
            AlertDialog.Builder(this)
                .setTitle("Remove Lock")
                .setMessage("Remove this app from secHe protection?")
                .setPositiveButton("Remove") { _, _ ->
                    lifecycleScope.launch {
                        (application as SecHeApplication).database
                            .lockedAppDao().delete(pkg)
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        binding.rvLockedApps.layoutManager = LinearLayoutManager(this)
        binding.rvLockedApps.adapter = adapter
    }

    private fun observeLockedApps() {
        lifecycleScope.launch {
            (application as SecHeApplication).database
                .lockedAppDao().getLockedApps()
                .collectLatest { apps ->
                    adapter.submitList(apps)
                    binding.tvEmpty.visibility =
                        if (apps.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
                }
        }
    }

    private fun startLockService() {
        if (!AppLockService.isRunning) {
            startForegroundService(Intent(this, AppLockService::class.java))
        }
    }

    private fun showUsagePermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle("Permission Required")
            .setMessage("secHe needs Usage Access permission to monitor and lock apps. Please enable it for secHe in the next screen.")
            .setPositiveButton("Open Settings") { _, _ ->
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            .setNegativeButton("Cancel", null)
            .setCancelable(false)
            .show()
    }
}
