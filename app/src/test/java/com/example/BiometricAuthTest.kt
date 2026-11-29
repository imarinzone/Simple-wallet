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
}
