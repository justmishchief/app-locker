package com.mishu.applocker

import android.app.Activity
import android.content.Intent
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Bundle
import android.os.CancellationSignal
import android.text.InputType
import android.view.Gravity
import android.widget.*

class LockActivity : Activity() {
    private var cancel: CancellationSignal? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val input = EditText(this).apply {
            hint = "PIN or password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val unlock = Button(this).apply { text = "Unlock" }
        val finger = Button(this).apply { text = "Use fingerprint" }
        unlock.setOnClickListener {
            val wait = Store.waitSeconds(this)
            when {
                wait > 0 -> input.error = "Wait $wait s"
                Store.check(this, input.text.toString()) -> success()
                else -> { input.text.clear(); input.error = "Wrong" }
            }
        }
        finger.setOnClickListener { fingerprint() }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            addView(TextView(context).apply { text = "Locked"; textSize = 28f; gravity = Gravity.CENTER })
            addView(input); addView(unlock); addView(finger)
        })
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); intent = i }

    override fun onResume() { super.onResume(); fingerprint() }

    // Strong biometrics only, which leaves out basic camera face unlock
    private fun fingerprint() {
        cancel?.cancel()
        cancel = CancellationSignal()
        BiometricPrompt.Builder(this)
            .setTitle("Unlock with fingerprint")
            .setAllowedAuthenticators(Authenticators.BIOMETRIC_STRONG)
            .setNegativeButton("Use PIN or password", mainExecutor) { _, _ -> }
            .build()
            .authenticate(cancel!!, mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) = success()
            })
    }

    private fun success() {
        val pkg = intent.getStringExtra("pkg")
        if (pkg == packageName) {
            Store.mainOpen = true
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else LockService.unlocked = pkg
        finishAndRemoveTask()
    }

    @Deprecated("Back must not reveal the locked app")
    override fun onBackPressed() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finishAndRemoveTask()
    }

    override fun onStop() {
        super.onStop()
        cancel?.cancel()
        finishAndRemoveTask()
    }
}
