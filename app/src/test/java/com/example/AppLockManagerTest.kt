package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.security.AppLockManager
import com.example.data.security.PinCheckResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppLockManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AppLockManager.disableLock(context)
    }

    @Test
    fun `enable verify update and disable lock works securely`() {
        val t0 = 1_000_000L
        assertFalse(AppLockManager.loadState(context).isLockEnabled)

        AppLockManager.enableLock(context, pin = "2580", enableBiometric = true, nowMs = t0)
        val state = AppLockManager.loadState(context)
        assertTrue(state.isLockEnabled)
        assertTrue(state.isBiometricEnabled)
        assertTrue(state.hasBackupPin)

        // Ensure plaintext PIN is never persisted in SharedPreferences
        val rawPrefs = context.getSharedPreferences("loadwage_lock_prefs", Context.MODE_PRIVATE).all.values
        assertFalse(rawPrefs.any { it.toString() == "2580" })

        assertEquals(PinCheckResult.Success, AppLockManager.verifyPin(context, "2580", nowMs = t0 + 1000))
        assertTrue(AppLockManager.verifyPin(context, "1234", nowMs = t0 + 2000) is PinCheckResult.Wrong)

        // Update PIN
        AppLockManager.updatePin(context, "9876")
        assertTrue(AppLockManager.verifyPin(context, "2580", nowMs = t0 + 3000) is PinCheckResult.Wrong)
        assertEquals(PinCheckResult.Success, AppLockManager.verifyPin(context, "9876", nowMs = t0 + 4000))

        // Disable lock
        AppLockManager.disableLock(context)
        assertFalse(AppLockManager.loadState(context).isLockEnabled)
    }

    @Test
    fun `five wrong pin attempts trigger temporary lockout`() {
        val t0 = 5_000_000L
        AppLockManager.enableLock(context, pin = "4321", enableBiometric = false, nowMs = t0)

        repeat(4) { attempt ->
            val result = AppLockManager.verifyPin(context, "0000", nowMs = t0 + attempt * 100)
            assertTrue(result is PinCheckResult.Wrong)
        }
        val fifth = AppLockManager.verifyPin(context, "0000", nowMs = t0 + 500)
        assertTrue(fifth is PinCheckResult.LockedOut)

        // Even correct PIN is blocked during cooldown
        assertTrue(AppLockManager.verifyPin(context, "4321", nowMs = t0 + 2000) is PinCheckResult.LockedOut)
        // Allowed once 30s cooldown expires
        assertEquals(PinCheckResult.Success, AppLockManager.verifyPin(context, "4321", nowMs = t0 + 31_000))
    }

    @Test
    fun `inactivity timeout locks after 5 minutes`() {
        val t0 = 10_000_000L
        AppLockManager.enableLock(context, pin = "1122", enableBiometric = true, nowMs = t0)

        assertFalse(AppLockManager.shouldLockAfterInactivity(context, nowMs = t0 + 4 * 60 * 1000L))
        assertTrue(AppLockManager.shouldLockAfterInactivity(context, nowMs = t0 + 5 * 60 * 1000L))

        AppLockManager.recordActivity(context, nowMs = t0 + 5 * 60 * 1000L)
        assertFalse(AppLockManager.shouldLockAfterInactivity(context, nowMs = t0 + 6 * 60 * 1000L))
    }
}
