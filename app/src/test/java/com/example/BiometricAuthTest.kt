package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.security.BiometricAuthManager
import com.example.ui.WalletViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BiometricAuthTest {

    @Test
    fun testBiometricAvailabilityCheckRuns() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val isAvailable = BiometricAuthManager.isBiometricAvailable(context)
        assertNotNull(isAvailable)
    }

    @Test
    fun testSystemLockToggleAndLockUnlockState() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = WalletViewModel(app)

        viewModel.toggleBiometricEnabled(true)
        assertTrue(viewModel.isBiometricEnabled.value)

        viewModel.lockWallet()
        assertTrue(viewModel.isLocked.value)

        viewModel.unlockWallet()
        assertFalse(viewModel.isLocked.value)

        viewModel.toggleBiometricEnabled(false)
        assertFalse(viewModel.isBiometricEnabled.value)
        assertFalse(viewModel.isLocked.value)
    }

    @Test
    fun testAppSwitchStaysUnlockedWithin30SecondBuffer() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = WalletViewModel(app)

        viewModel.toggleBiometricEnabled(true)
        viewModel.unlockWallet()
        assertFalse(viewModel.isLocked.value)

        // User switches apps at t = 10_000ms while phone remains unlocked
        viewModel.onAppBackgrounded(elapsedRealtimeMs = 10_000L, isDeviceLockedOrScreenOff = false)
        assertFalse(viewModel.isLocked.value)

        // User returns 29.5 seconds later -> still unlocked
        viewModel.onAppForegrounded(elapsedRealtimeMs = 39_500L)
        assertFalse(viewModel.isLocked.value)
    }

    @Test
    fun testAppSwitchLocksAfter30SecondBufferExpires() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = WalletViewModel(app)

        viewModel.toggleBiometricEnabled(true)
        viewModel.unlockWallet()
        assertFalse(viewModel.isLocked.value)

        // User switches apps at t = 10_000ms while phone remains unlocked
        viewModel.onAppBackgrounded(elapsedRealtimeMs = 10_000L, isDeviceLockedOrScreenOff = false)
        assertFalse(viewModel.isLocked.value)

        // User returns 30 seconds later -> locked
        viewModel.onAppForegrounded(elapsedRealtimeMs = 40_000L)
        assertTrue(viewModel.isLocked.value)
    }

    @Test
    fun testPhoneLockBypasses30SecondBufferImmediately() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = WalletViewModel(app)

        viewModel.toggleBiometricEnabled(true)
        viewModel.unlockWallet()
        assertFalse(viewModel.isLocked.value)

        // User switches apps, then phone locks 2 seconds later via ACTION_SCREEN_OFF
        viewModel.onAppBackgrounded(elapsedRealtimeMs = 10_000L, isDeviceLockedOrScreenOff = false)
        viewModel.onDeviceLocked()
        assertTrue(viewModel.isLocked.value)

        // User unlocks phone and returns 5 seconds later -> still locked (must authenticate)
        viewModel.onAppForegrounded(elapsedRealtimeMs = 15_000L)
        assertTrue(viewModel.isLocked.value)
    }

    @Test
    fun testBackgroundedWhileDeviceLockedLocksImmediately() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = WalletViewModel(app)

        viewModel.toggleBiometricEnabled(true)
        viewModel.unlockWallet()
        assertFalse(viewModel.isLocked.value)

        viewModel.onAppBackgrounded(elapsedRealtimeMs = 10_000L, isDeviceLockedOrScreenOff = true)
        assertTrue(viewModel.isLocked.value)

        viewModel.onAppForegrounded(elapsedRealtimeMs = 12_000L)
        assertTrue(viewModel.isLocked.value)
    }
}
