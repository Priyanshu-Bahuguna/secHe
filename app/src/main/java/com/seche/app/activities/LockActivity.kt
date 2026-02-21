package com.seche.app.activities

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.seche.app.databinding.ActivityLockBinding
import com.seche.app.utils.AuthManager
import com.seche.app.utils.UnlockedAppsCache

class LockActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
    }

    private lateinit var binding: ActivityLockBinding
    private var targetPackage: String = ""
    private val enteredPin = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setShowWhenLocked(true)
        setTurnScreenOn(true)

        binding = ActivityLockBinding.inflate(layoutInflater)
        setContentView(binding.root)

        targetPackage = intent.getStringExtra(EXTRA_PACKAGE) ?: ""

        // Show app name and icon
        try {
            val pm = packageManager
            val info = pm.getApplicationInfo(targetPackage, 0)
            val appName = pm.getApplicationLabel(info).toString()
            val icon = pm.getApplicationIcon(targetPackage)
            binding.tvAppName.text = appName
            binding.ivAppIcon.setImageDrawable(icon)
        } catch (e: PackageManager.NameNotFoundException) {
            binding.tvAppName.text = targetPackage
        }

        setupNumpad()

        // Biometric option
        if (canUseBiometric()) {
            binding.btnBiometric.visibility = android.view.View.VISIBLE
            binding.btnBiometric.setOnClickListener { showBiometricPrompt() }
        }
    }

    private fun setupNumpad() {
        val buttons = listOf(
            binding.btn0, binding.btn1, binding.btn2, binding.btn3,
            binding.btn4, binding.btn5, binding.btn6, binding.btn7,
            binding.btn8, binding.btn9
        )
        val digits = listOf("0","1","2","3","4","5","6","7","8","9")

        buttons.forEachIndexed { i, btn ->
            btn.setOnClickListener {
                if (enteredPin.length < 8) {
                    enteredPin.append(digits[i])
                    updateDots()
                }
            }
        }

        binding.btnDelete.setOnClickListener {
            if (enteredPin.isNotEmpty()) {
                enteredPin.deleteCharAt(enteredPin.length - 1)
                updateDots()
            }
        }

        binding.btnConfirm.setOnClickListener {
            checkPin()
        }
    }

    private fun updateDots() {
        val filled = "● ".repeat(enteredPin.length)
        val empty = "○ ".repeat(maxOf(0, 4 - enteredPin.length))
        binding.tvPinDots.text = (filled + empty).trim()
    }

    private fun checkPin() {
        if (AuthManager.verifyPin(this, enteredPin.toString())) {
            UnlockedAppsCache.unlock(targetPackage)
            finish()
        } else {
            enteredPin.clear()
            updateDots()
            binding.tvPinDots.animate().translationX(20f).setDuration(50)
                .withEndAction {
                    binding.tvPinDots.animate().translationX(-20f).setDuration(50)
                        .withEndAction {
                            binding.tvPinDots.animate().translationX(0f).setDuration(50).start()
                        }.start()
                }.start()
            Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
        }
    }

    private fun canUseBiometric(): Boolean {
        val bm = BiometricManager.from(this)
        return bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun showBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    UnlockedAppsCache.unlock(targetPackage)
                    finish()
                }
                override fun onAuthenticationError(code: Int, msg: CharSequence) {
                    if (code != BiometricPrompt.ERROR_USER_CANCELED &&
                        code != BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                        Toast.makeText(this@LockActivity, "Auth error: $msg", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onAuthenticationFailed() {
                    Toast.makeText(this@LockActivity, "Authentication failed", Toast.LENGTH_SHORT).show()
                }
            })

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("secHe Unlock")
            .setSubtitle("Use biometric to unlock")
            .setNegativeButtonText("Use PIN")
            .build()

        prompt.authenticate(info)
    }

    // Prevent back button from bypassing lock
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onBackPressed() {
        // Do nothing - cannot bypass lock screen
    }
}
