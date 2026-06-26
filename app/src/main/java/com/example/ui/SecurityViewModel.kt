package com.example.ui

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.PasswordEntry
import com.example.data.ScannedMessage
import com.example.data.SecurityRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppScreen {
    SETUP_PIN,
    UNLOCK_PIN,
    DASHBOARD,
    VAULT,
    SCANNER,
    HISTORY
}

class SecurityViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = SecurityRepository(database.securityDao())

    // App Navigation & Security state
    private val _currentScreen = MutableStateFlow(AppScreen.UNLOCK_PIN)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _isPinSetup = MutableStateFlow(false)
    val isPinSetup: StateFlow<Boolean> = _isPinSetup.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    // Real-time shields state
    private val _isSmsShieldActive = MutableStateFlow(true)
    val isSmsShieldActive: StateFlow<Boolean> = _isSmsShieldActive.asStateFlow()

    private val _isWebShieldActive = MutableStateFlow(true)
    val isWebShieldActive: StateFlow<Boolean> = _isWebShieldActive.asStateFlow()

    private val _isClipboardShieldActive = MutableStateFlow(false)
    val isClipboardShieldActive: StateFlow<Boolean> = _isClipboardShieldActive.asStateFlow()

    // Passwords management state
    val passwords: StateFlow<List<PasswordEntry>> = repository.allPasswords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _passwordSearchQuery = MutableStateFlow("")
    val passwordSearchQuery: StateFlow<String> = _passwordSearchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val filteredPasswords: StateFlow<List<PasswordEntry>> = combine(
        passwords,
        _passwordSearchQuery,
        _selectedCategory
    ) { list, query, category ->
        list.filter { entry ->
            val matchesQuery = query.isBlank() || entry.category.contains(query, ignoreCase = true)
            val matchesCategory = category == "All" || entry.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Scanner state
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanResult = MutableStateFlow<ScannedMessage?>(null)
    val scanResult: StateFlow<ScannedMessage?> = _scanResult.asStateFlow()

    val scanHistory: StateFlow<List<ScannedMessage>> = repository.allScannedMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        checkPinSetup()
        createNotificationChannel()
    }

    private fun checkPinSetup() {
        viewModelScope.launch {
            val setup = repository.isPinSetup()
            _isPinSetup.value = setup
            _currentScreen.value = if (setup) AppScreen.UNLOCK_PIN else AppScreen.SETUP_PIN
        }
    }

    // PIN Handlers
    fun handleSetupPin(pin: String, confirmPin: String) {
        if (pin.length < 4) {
            _pinError.value = "PIN must be at least 4 digits"
            return
        }
        if (pin != confirmPin) {
            _pinError.value = "PINs do not match"
            return
        }
        viewModelScope.launch {
            repository.setupPin(pin)
            _isPinSetup.value = true
            _isVaultUnlocked.value = true
            _pinError.value = null
            _currentScreen.value = AppScreen.DASHBOARD
        }
    }

    fun handleUnlockPin(pin: String) {
        viewModelScope.launch {
            val success = repository.verifyPin(pin)
            if (success) {
                _isVaultUnlocked.value = true
                _pinError.value = null
                _currentScreen.value = AppScreen.DASHBOARD
            } else {
                _pinError.value = "Incorrect PIN. Try again."
            }
        }
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
        _currentScreen.value = AppScreen.UNLOCK_PIN
    }

    fun setScreen(screen: AppScreen) {
        if (!isVaultUnlocked.value && (screen == AppScreen.VAULT)) {
            _currentScreen.value = AppScreen.UNLOCK_PIN
        } else {
            _currentScreen.value = screen
        }
    }

    // Toggle Shields
    fun toggleSmsShield() { _isSmsShieldActive.value = !_isSmsShieldActive.value }
    fun toggleWebShield() { _isWebShieldActive.value = !_isWebShieldActive.value }
    fun toggleClipboardShield() { _isClipboardShieldActive.value = !_isClipboardShieldActive.value }

    // Vault Handlers
    fun addPassword(title: String, username: String, pass: String, notes: String, category: String) {
        viewModelScope.launch {
            repository.insertPassword(title, username, pass, notes, category)
        }
    }

    fun deletePassword(entry: PasswordEntry) {
        viewModelScope.launch {
            repository.deletePassword(entry)
        }
    }

    fun setPasswordSearchQuery(query: String) { _passwordSearchQuery.value = query }
    fun setSelectedCategory(category: String) { _selectedCategory.value = category }

    // AI/Heuristic Scanner Handlers
    fun scanContent(text: String, apiKey: String) {
        viewModelScope.launch {
            _isScanning.value = true
            _scanResult.value = null
            val result = repository.scanMessageOrUrl(text, apiKey)
            _scanResult.value = result
            _isScanning.value = false
            
            // If threat level is High or Medium, trigger alert notification immediately!
            if (result.riskLevel == "HIGH" || result.riskLevel == "MEDIUM") {
                triggerNotification(
                    title = "🚨 Security Threat Blocked!",
                    content = "Detected suspicious ${result.category} message with ${result.riskLevel} risk level. Tap to view."
                )
            }
        }
    }

    fun deleteHistoryMessage(id: Int) {
        viewModelScope.launch {
            repository.deleteScannedMessageById(id)
        }
    }

    // Simulated Real-Time Threats
    fun simulateSuspiciousSms() {
        viewModelScope.launch {
            val sms = "URGENT: Your Chase bank account has been locked due to suspicious login attempts. Please click immediately to verify your identity: https://chase-security-update-verification.com/login"
            triggerNotification(
                title = "🚨 Phishing Scam Detected!",
                content = "Real-time shield blocked a suspicious SMS containing a fake banking URL."
            )
            // Save to database scan history
            repository.scanMessageOrUrl(sms, "")
        }
    }

    fun simulateSuspiciousSpam() {
        viewModelScope.launch {
            val spam = "CONGRATULATIONS! You have been selected as the grand prize winner of a 2026 Tesla Model S and ${'$'}500,000 cash. Reply with your SSN and credit card details to claim now!"
            triggerNotification(
                title = "🎁 Unsolicited Sweepstake Scam!",
                content = "Shield detected high-risk lottery/crypto fraud attempt. Action blocked."
            )
            repository.scanMessageOrUrl(spam, "")
        }
    }

    // System Notification Setup & Triggers
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val context = getApplication<Application>().applicationContext
            val name = "Security Shield Alerts"
            val descriptionText = "Notifications for real-time fraud, spam, and security threat detection"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel("security_alerts_channel", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun triggerNotification(title: String, content: String) {
        val context = getApplication<Application>().applicationContext
        val builder = NotificationCompat.Builder(context, "security_alerts_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }
}
