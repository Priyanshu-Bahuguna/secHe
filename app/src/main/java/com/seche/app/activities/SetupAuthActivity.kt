package com.seche.app.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.seche.app.databinding.ActivitySetupAuthBinding
import com.seche.app.utils.AuthManager

class SetupAuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySetupAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If already set up, go straight to main
        if (AuthManager.isSetupDone(this)) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        binding = ActivitySetupAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSetPin.setOnClickListener {
            val pin = binding.etPin.text.toString().trim()
            val confirm = binding.etPinConfirm.text.toString().trim()

            when {
                pin.length < 4 -> toast("PIN must be at least 4 digits")
                pin != confirm -> toast("PINs do not match")
                else -> {
                    AuthManager.savePin(this, pin)
                    toast("PIN set successfully!")
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
            }
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
