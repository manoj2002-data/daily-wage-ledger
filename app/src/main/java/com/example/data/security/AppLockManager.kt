package com.example.data.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class AppLockState(
    val isLockEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val hasBackupPin: Boolean = false,
)

/**
 * Manages optional device-local app lock preferences and salted PBKDF2 hashing for
 * the 4-digit backup PIN. Plaintext PINs are never persisted.
 */
object AppLockManager {
    private const val PREFS_NAME = "loadwage_lock_prefs"
    private const val KEY_LOCK_ENABLED = "biometric_lock_enabled"
    private const val KEY_BIOMETRIC_ENABLED = "biometric_sensor_enabled"
    private const val KEY_PIN_HASH = "backup_pin_hash"
    private const val KEY_PIN_SALT = "backup_pin_salt"
    private const val KEY_LAST_ACTIVE_MS = "last_active_at_ms"
    private const val KEY_FAILED_ATTEMPTS = "pin_failed_attempts"
    private const val KEY_LOCKOUT_UNTIL_MS = "pin_lockout_until_ms"

    private const val PBKDF2_ITERATIONS = 10_000
    private const val HASH_BITS = 256
    private const val SALT_BYTES = 16
    private const val MAX_FAILED_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 30_000L

    const val INACTIVITY_TIMEOUT_MS = 5L * 60L * 1000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadState(context: Context): AppLockState {
        val p = prefs(context)
        val hasPin = !p.getString(KEY_PIN_HASH, null).isNullOrEmpty() &&
            !p.getString(KEY_PIN_SALT, null).isNullOrEmpty()
        return AppLockState(
            isLockEnabled = p.getBoolean(KEY_LOCK_ENABLED, false) && hasPin,
            isBiometricEnabled = p.getBoolean(KEY_BIOMETRIC_ENABLED, false),
            hasBackupPin = hasPin,
        )
    }

    fun isValidPin(pin: String): Boolean =
        pin.length == 4 && pin.all { it in '0'..'9' }

    fun enableLock(
        context: Context,
        pin: String,
        enableBiometric: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        require(isValidPin(pin)) { "PIN must be exactly 4 digits" }
        val (saltB64, hashB64) = hashPin(pin)
        prefs(context).edit()
            .putString(KEY_PIN_SALT, saltB64)
            .putString(KEY_PIN_HASH, hashB64)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .putBoolean(KEY_BIOMETRIC_ENABLED, enableBiometric)
            .putLong(KEY_LAST_ACTIVE_MS, nowMs)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
            .apply()
    }

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_BIOMETRIC_ENABLED, enabled)
            .apply()
    }

    fun updatePin(context: Context, newPin: String) {
        require(isValidPin(newPin)) { "PIN must be exactly 4 digits" }
        val (saltB64, hashB64) = hashPin(newPin)
        prefs(context).edit()
            .putString(KEY_PIN_SALT, saltB64)
            .putString(KEY_PIN_HASH, hashB64)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
            .apply()
    }

    fun disableLock(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL_MS)
            .apply()
    }

    fun verifyPin(
        context: Context,
        candidatePin: String,
        nowMs: Long = System.currentTimeMillis(),
    ): PinCheckResult {
        val p = prefs(context)
        val lockoutUntil = p.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        if (lockoutUntil > nowMs) {
            val remainingSec = ((lockoutUntil - nowMs) + 999L) / 1000L
            return PinCheckResult.LockedOut(remainingSec.toInt())
        }

        val saltB64 = p.getString(KEY_PIN_SALT, null) ?: return PinCheckResult.Wrong(0)
        val savedHashB64 = p.getString(KEY_PIN_HASH, null) ?: return PinCheckResult.Wrong(0)

        if (!isValidPin(candidatePin)) {
            return recordFailedAttempt(context, nowMs)
        }

        val saltBytes = try {
            Base64.decode(saltB64, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            return PinCheckResult.Wrong(0)
        }
        val expectedHash = try {
            Base64.decode(savedHashB64, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            return PinCheckResult.Wrong(0)
        }

        val actualHash = deriveKey(candidatePin, saltBytes)
        return if (MessageDigest.isEqual(expectedHash, actualHash)) {
            p.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
                .putLong(KEY_LAST_ACTIVE_MS, nowMs)
                .apply()
            PinCheckResult.Success
        } else {
            recordFailedAttempt(context, nowMs)
        }
    }

    private fun recordFailedAttempt(context: Context, nowMs: Long): PinCheckResult {
        val p = prefs(context)
        val attempts = p.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        return if (attempts >= MAX_FAILED_ATTEMPTS) {
            val lockoutUntil = nowMs + LOCKOUT_DURATION_MS
            p.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL_MS, lockoutUntil)
                .apply()
            PinCheckResult.LockedOut((LOCKOUT_DURATION_MS / 1000L).toInt())
        } else {
            p.edit()
                .putInt(KEY_FAILED_ATTEMPTS, attempts)
                .apply()
            PinCheckResult.Wrong(MAX_FAILED_ATTEMPTS - attempts)
        }
    }

    fun getLockoutRemainingSeconds(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val lockoutUntil = prefs(context).getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        return if (lockoutUntil > nowMs) {
            (((lockoutUntil - nowMs) + 999L) / 1000L).toInt()
        } else {
            0
        }
    }

    fun recordActivity(context: Context, nowMs: Long = System.currentTimeMillis()) {
        prefs(context).edit()
            .putLong(KEY_LAST_ACTIVE_MS, nowMs)
            .apply()
    }

    fun clearLockout(context: Context) {
        prefs(context).edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
            .apply()
    }

    fun shouldLockAfterInactivity(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val state = loadState(context)
        if (!state.isLockEnabled) return false
        val lastActive = prefs(context).getLong(KEY_LAST_ACTIVE_MS, 0L)
        if (lastActive <= 0L) return true
        val elapsed = nowMs - lastActive
        return elapsed < 0L || elapsed >= INACTIVITY_TIMEOUT_MS
    }

    private fun hashPin(pin: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = deriveKey(pin, salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP) to
            Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    private fun deriveKey(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

sealed class PinCheckResult {
    data object Success : PinCheckResult()
    data class Wrong(val attemptsLeft: Int) : PinCheckResult()
    data class LockedOut(val secondsRemaining: Int) : PinCheckResult()
}
