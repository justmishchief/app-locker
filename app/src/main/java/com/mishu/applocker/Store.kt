package com.mishu.applocker

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object Store {
    var mainOpen = false

    private fun prefs(c: Context) = c.getSharedPreferences("lock", Context.MODE_PRIVATE)

    // The PIN or password is never saved as text, only as a salted hash
    private fun hash(secret: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(secret.toCharArray(), salt, 60000, 256)).encoded

    private fun enc(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)
    private fun dec(s: String) = Base64.decode(s, Base64.NO_WRAP)

    fun hasSecret(c: Context) = prefs(c).contains("hash")

    fun save(c: Context, secret: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs(c).edit().putString("salt", enc(salt)).putString("hash", enc(hash(secret, salt))).apply()
    }

    fun waitSeconds(c: Context) =
        ((prefs(c).getLong("until", 0) - System.currentTimeMillis() + 999) / 1000).coerceAtLeast(0)

    // Five wrong tries start a 30 second wait
    fun check(c: Context, secret: String): Boolean {
        val p = prefs(c)
        val ok = MessageDigest.isEqual(hash(secret, dec(p.getString("salt", "")!!)), dec(p.getString("hash", "")!!))
        val fails = if (ok) 0 else p.getInt("fails", 0) + 1
        val edit = p.edit().putInt("fails", fails % 5)
        if (fails >= 5) edit.putLong("until", System.currentTimeMillis() + 30000)
        edit.apply()
        return ok
    }

    fun locked(c: Context): Set<String> = prefs(c).getStringSet("apps", emptySet())!!.toSet()
    fun setLocked(c: Context, apps: Set<String>) = prefs(c).edit().putStringSet("apps", apps).apply()
}
