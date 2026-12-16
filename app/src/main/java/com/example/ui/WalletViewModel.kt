package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppUpdateInfo
import com.example.data.AppUpdateService
import com.example.data.CardEntity
import com.example.data.SharedImageHelper
import com.example.data.StackEntity
import com.example.data.StackPurpose
import com.example.data.StackRailSide
import com.example.data.WalletRepository
import com.example.security.BiometricAuthManager
import com.example.security.HapticSensitivity
import com.example.security.HapticsHelper
import com.example.ui.screens.ThemeMode
import com.example.ui.theme.PixelAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SharedCardImage(
    val requestId: Long,
    val bitmap: Bitmap
)

enum class AppScreen {
    WALLET_HOME,
    SCAN_CAMERA,
    SCAN_NFC,
    SYNC_BACKUP,
    SETTINGS
}

class WalletViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    val repository = WalletRepository(database.cardDao(), database.stackDao())
    val haptics = HapticsHelper(application)
    private val prefs = application.getSharedPreferences("wallet_security_prefs", Context.MODE_PRIVATE)

    val cards: StateFlow<List<CardEntity>> = repository.allCards
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val stacks: StateFlow<List<StackEntity>> = repository.allStacks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = listOf(StackEntity(id = 1L, name = "Personal", iconKey = StackPurpose.WALLET.key, sortOrder = 0))
        )

    private val _activeStackId = MutableStateFlow(prefs.getLong("pref_active_stack_id", 1L))
    val activeStackId: StateFlow<Long> = _activeStackId.asStateFlow()

    private val _stackRailSide = MutableStateFlow(
        try {
            StackRailSide.valueOf(prefs.getString("pref_stack_rail_side", StackRailSide.LEFT.name) ?: StackRailSide.LEFT.name)
        } catch (_: Exception) {
            StackRailSide.LEFT
        }
    )
    val stackRailSide: StateFlow<StackRailSide> = _stackRailSide.asStateFlow()

    private val _currentScreen = MutableStateFlow(AppScreen.WALLET_HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    // Biometric login is automatically enabled when the device has fingerprint/screen lock set,
    // unless the user has explicitly turned it off in Settings.
    private val initialBiometricEnabled: Boolean = if (prefs.contains("pref_biometric_enabled")) {
        prefs.getBoolean("pref_biometric_enabled", false)
    } else {
        BiometricAuthManager.isBiometricAvailable(application)
    }

    private val _isBiometricEnabled = MutableStateFlow(initialBiometricEnabled)
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _isLocked = MutableStateFlow(initialBiometricEnabled)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private var backgroundedAtElapsedMs: Long? = null
    private var lockedByDeviceScreenOff: Boolean = false

    private val _themeMode = MutableStateFlow(
        try {
            ThemeMode.valueOf(prefs.getString("pref_theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        } catch (e: Exception) {
            ThemeMode.SYSTEM
        }
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _pixelAccent = MutableStateFlow(
        try {
            PixelAccentColor.valueOf(prefs.getString("pref_pixel_accent", PixelAccentColor.BLUE.name) ?: PixelAccentColor.BLUE.name)
        } catch (e: Exception) {
            PixelAccentColor.BLUE
        }
    )
    val pixelAccent: StateFlow<PixelAccentColor> = _pixelAccent.asStateFlow()

    private val _isHapticsEnabled = MutableStateFlow(prefs.getBoolean("pref_haptics_enabled", true))
    val isHapticsEnabled: StateFlow<Boolean> = _isHapticsEnabled.asStateFlow()

    private val initialHapticSensitivity: HapticSensitivity = try {
        HapticSensitivity.valueOf(
            prefs.getString("pref_haptic_sensitivity", HapticSensitivity.MEDIUM.name)
                ?: HapticSensitivity.MEDIUM.name
        )
    } catch (_: Exception) {
        HapticSensitivity.MEDIUM
    }

    private val initialHapticLevel: Int = if (prefs.contains("pref_haptic_level")) {
        HapticsHelper.clampLevel(prefs.getInt("pref_haptic_level", HapticsHelper.DEFAULT_HAPTIC_LEVEL))
    } else {
        HapticsHelper.sensitivityToLevel(initialHapticSensitivity)
    }

    private val _hapticLevel = MutableStateFlow(initialHapticLevel)
    val hapticLevel: StateFlow<Int> = _hapticLevel.asStateFlow()

    private val _hapticSensitivity = MutableStateFlow(HapticsHelper.levelToSensitivity(initialHapticLevel))
    val hapticSensitivity: StateFlow<HapticSensitivity> = _hapticSensitivity.asStateFlow()

    private val _scannedPhysicalCard = MutableStateFlow<CardEntity?>(null)
    val scannedPhysicalCard: StateFlow<CardEntity?> = _scannedPhysicalCard.asStateFlow()

    private val _pendingSharedImage = MutableStateFlow<SharedCardImage?>(null)
    val pendingSharedImage: StateFlow<SharedCardImage?> = _pendingSharedImage.asStateFlow()

    // Setting Flag: Fetch actual card artwork from the internet (default false / turned off as requested)
    private val _isOnlineCardArtEnabled = MutableStateFlow(prefs.getBoolean("pref_online_card_art", false))
    val isOnlineCardArtEnabled: StateFlow<Boolean> = _isOnlineCardArtEnabled.asStateFlow()

    private val _selectedCardForEdit = MutableStateFlow<CardEntity?>(null)
    val selectedCardForEdit: StateFlow<CardEntity?> = _selectedCardForEdit.asStateFlow()

    // ================= APP UPDATES MANAGEMENT =================
    private val _autoCheckUpdates = MutableStateFlow(prefs.getBoolean("pref_auto_check_updates", true))
    val autoCheckUpdates: StateFlow<Boolean> = _autoCheckUpdates.asStateFlow()

    private val _appUpdateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val appUpdateInfo: StateFlow<AppUpdateInfo?> = _appUpdateInfo.asStateFlow()

    private val _isCheckingForUpdates = MutableStateFlow(false)
    val isCheckingForUpdates: StateFlow<Boolean> = _isCheckingForUpdates.asStateFlow()

    private val _updateStatusMessage = MutableStateFlow<String?>(null)
    val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

    private val _showUpdatePromptOnLaunch = MutableStateFlow(false)
    val showUpdatePromptOnLaunch: StateFlow<Boolean> = _showUpdatePromptOnLaunch.asStateFlow()

    init {
        haptics.hapticLevel = _hapticLevel.value
        if (prefs.contains("pref_master_pin")) {
            prefs.edit().remove("pref_master_pin").apply()
        }

        viewModelScope.launch {
            val defaultId = repository.ensureDefaultStack()
            if (_activeStackId.value <= 0L) {
                _activeStackId.value = defaultId
            }
        }

        // Check for updates automatically on app launch if enabled
        if (_autoCheckUpdates.value) {
            viewModelScope.launch {
                val lastDismissedCode = prefs.getInt("pref_dismissed_update_version", 0)
                val info = AppUpdateService.checkForUpdates()
                _appUpdateInfo.value = info
                if (info.isUpdateAvailable && info.latestVersionCode > lastDismissedCode) {
                    _showUpdatePromptOnLaunch.value = true
                }
            }
        }
    }

    fun checkForAppUpdates(manual: Boolean = true, forceAvailable: Boolean? = null) {
        viewModelScope.launch {
            _isCheckingForUpdates.value = true
            _updateStatusMessage.value = null
            try {
                val info = AppUpdateService.checkForUpdates(forceAvailableForTest = forceAvailable)
                _appUpdateInfo.value = info
                if (info.isUpdateAvailable) {
                    _showUpdatePromptOnLaunch.value = true
                    _updateStatusMessage.value = "New update v${info.latestVersionName} available!"
                    haptics.success()
                } else {
                    _updateStatusMessage.value = "You are up to date! (v${info.currentVersionName})"
                    haptics.cardSelect()
                }
            } catch (_: Exception) {
                _updateStatusMessage.value = "Unable to check for updates right now"
            } finally {
                _isCheckingForUpdates.value = false
            }
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        _autoCheckUpdates.value = enabled
        prefs.edit().putBoolean("pref_auto_check_updates", enabled).apply()
        haptics.cardSelect()
    }

    fun dismissUpdatePrompt(rememberDismissed: Boolean = false) {
        _showUpdatePromptOnLaunch.value = false
        if (rememberDismissed) {
            _appUpdateInfo.value?.latestVersionCode?.let { code ->
                prefs.edit().putInt("pref_dismissed_update_version", code).apply()
            }
        }
    }

    fun onPhysicalNfcCardScanned(card: CardEntity) {
        _scannedPhysicalCard.value = card
        _isLocked.value = false
    }

    fun dismissPhysicalNfcCardPrompt() {
        _scannedPhysicalCard.value = null
    }

    fun onSharedImageReceived(
        context: Context,
        uri: Uri,
        onDecodeFailed: () -> Unit = {}
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val decodedBitmap = withContext(Dispatchers.IO) {
                SharedImageHelper.decodeBitmapSafely(appContext, uri)
            }
            if (decodedBitmap != null) {
                _pendingSharedImage.value = SharedCardImage(
                    requestId = System.nanoTime(),
                    bitmap = decodedBitmap
                )
                _selectedCardForEdit.value = null
                _scannedPhysicalCard.value = null
                _currentScreen.value = AppScreen.SCAN_CAMERA
                haptics.cardSelect()
            } else {
                onDecodeFailed()
            }
        }
    }

    fun clearPendingSharedImage(requestId: Long? = null) {
        if (requestId == null || _pendingSharedImage.value?.requestId == requestId) {
            _pendingSharedImage.value = null
        }
    }


    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.SCAN_CAMERA) {
            _pendingSharedImage.value = null
        }
        _currentScreen.value = screen
    }

    fun unlockWallet() {
        _isLocked.value = false
        backgroundedAtElapsedMs = null
        lockedByDeviceScreenOff = false
    }

    fun lockWallet() {
        if (_isBiometricEnabled.value) {
            _isLocked.value = true
        }
    }

    /**
     * Called when the activity moves to the background (e.g. user switched apps or opened Photo Picker).
     * If the phone itself is locked or screen is off, locks immediately with zero buffer;
     * otherwise records the monotonic timestamp for the 30-second unlock grace period.
     */
    fun onAppBackgrounded(elapsedRealtimeMs: Long, isDeviceLockedOrScreenOff: Boolean) {
        if (!_isBiometricEnabled.value) return
        if (isDeviceLockedOrScreenOff) {
            onDeviceLocked()
        } else if (!_isLocked.value && backgroundedAtElapsedMs == null) {
            backgroundedAtElapsedMs = elapsedRealtimeMs
        }
    }

    /**
     * Called immediately when the device screen turns off or the phone locks,
     * bypassing the 30-second app-switch buffer.
     */
    fun onDeviceLocked() {
        if (!_isBiometricEnabled.value) return
        lockedByDeviceScreenOff = true
        backgroundedAtElapsedMs = null
        lockWallet()
    }

    /**
     * Called when returning to One Wallet. Keeps the app unlocked if returning within
     * [UNLOCK_GRACE_PERIOD_MS] (30s) and the phone was not locked in the meantime.
     */
    fun onAppForegrounded(elapsedRealtimeMs: Long) {
        if (!_isBiometricEnabled.value) {
            _isLocked.value = false
            backgroundedAtElapsedMs = null
            lockedByDeviceScreenOff = false
            return
        }
        if (lockedByDeviceScreenOff) {
            lockWallet()
        } else {
            val bgTime = backgroundedAtElapsedMs
            if (bgTime != null && (elapsedRealtimeMs - bgTime) >= UNLOCK_GRACE_PERIOD_MS) {
                lockWallet()
            }
        }
        backgroundedAtElapsedMs = null
    }

    fun saveCard(card: CardEntity) {
        viewModelScope.launch {
            val targetStack = if (card.stackId > 0L) card.stackId else _activeStackId.value
            repository.saveCard(card.copy(stackId = targetStack))
            _pendingSharedImage.value = null
            _currentScreen.value = AppScreen.WALLET_HOME
        }
    }

    fun deleteCard(card: CardEntity) {
        viewModelScope.launch {
            repository.deleteCard(card)
        }
    }

    fun reorderCards(reorderedList: List<CardEntity>) {
        viewModelScope.launch {
            repository.updateSlotIndices(reorderedList)
        }
    }

    fun selectStack(stackId: Long) {
        _activeStackId.value = stackId
        prefs.edit().putLong("pref_active_stack_id", stackId).apply()
    }

    fun toggleStackRailSide() {
        val next = if (_stackRailSide.value == StackRailSide.LEFT) StackRailSide.RIGHT else StackRailSide.LEFT
        _stackRailSide.value = next
        prefs.edit().putString("pref_stack_rail_side", next.name).apply()
    }

    fun createStack(name: String, iconKey: String, selectAfterCreate: Boolean = true, cardToMove: CardEntity? = null) {
        viewModelScope.launch {
            val newId = repository.createStack(name, iconKey)
            if (cardToMove != null) {
                repository.moveCardToStack(cardToMove, newId)
            }
            if (selectAfterCreate) {
                selectStack(newId)
            }
            haptics.success()
        }
    }

    fun renameStack(stack: StackEntity, newName: String, iconKey: String) {
        viewModelScope.launch {
            repository.renameStack(stack, newName, iconKey)
            haptics.success()
        }
    }

    fun deleteStack(stack: StackEntity) {
        viewModelScope.launch {
            val fallbackId = repository.deleteStackAndMoveCards(stack)
            if (_activeStackId.value == stack.id) {
                selectStack(fallbackId)
            }
            haptics.cardSelect()
        }
    }

    fun moveCardToStack(card: CardEntity, targetStackId: Long, switchToTargetStack: Boolean = false) {
        viewModelScope.launch {
            repository.moveCardToStack(card, targetStackId)
            if (switchToTargetStack) {
                selectStack(targetStackId)
            }
            haptics.success()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("pref_theme_mode", mode.name).apply()
    }

    fun setPixelAccent(accent: PixelAccentColor) {
        _pixelAccent.value = accent
        prefs.edit().putString("pref_pixel_accent", accent.name).apply()
    }

    fun toggleBiometricEnabled(enabled: Boolean) {
        _isBiometricEnabled.value = enabled
        prefs.edit().putBoolean("pref_biometric_enabled", enabled).apply()
        if (!enabled) {
            _isLocked.value = false
            backgroundedAtElapsedMs = null
            lockedByDeviceScreenOff = false
        }
    }

    companion object {
        const val UNLOCK_GRACE_PERIOD_MS = 30_000L
    }

    fun toggleHaptics(enabled: Boolean) {
        _isHapticsEnabled.value = enabled
        prefs.edit().putBoolean("pref_haptics_enabled", enabled).apply()
    }

    fun setHapticLevel(level: Int) {
        val clamped = HapticsHelper.clampLevel(level)
        val mappedSensitivity = HapticsHelper.levelToSensitivity(clamped)
        _hapticLevel.value = clamped
        _hapticSensitivity.value = mappedSensitivity
        haptics.hapticLevel = clamped
        prefs.edit()
            .putInt("pref_haptic_level", clamped)
            .putString("pref_haptic_sensitivity", mappedSensitivity.name)
            .apply()
        haptics.cardSelect()
    }

    fun setHapticSensitivity(sensitivity: HapticSensitivity) {
        setHapticLevel(HapticsHelper.sensitivityToLevel(sensitivity))
    }

    fun toggleOnlineCardArt(enabled: Boolean) {
        _isOnlineCardArtEnabled.value = enabled
        prefs.edit().putBoolean("pref_online_card_art", enabled).apply()
    }

    fun openCardEdit(card: CardEntity) {
        _selectedCardForEdit.value = card
    }

    fun closeCardEdit() {
        _selectedCardForEdit.value = null
    }

    fun updateCard(updatedCard: CardEntity) {
        viewModelScope.launch {
            repository.saveCard(updatedCard)
            if (_selectedCardForEdit.value?.id == updatedCard.id) {
                _selectedCardForEdit.value = null
            }
            haptics.success()
        }
    }
}
