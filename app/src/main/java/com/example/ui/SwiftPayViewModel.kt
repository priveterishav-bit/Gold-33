package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ContactEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.SwiftPayDatabase
import com.example.data.local.TransactionEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.IconBoxStyle
import com.example.data.model.SelfAccount
import com.example.data.model.UpiPayee
import com.example.data.model.UserAccount
import com.example.data.repository.SwiftPayRepository
import com.example.util.SoundAndHaptics
import com.example.util.UpiQrParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

enum class PinPurpose {
    PAYMENT,
    CHECK_BALANCE
}

class SwiftPayViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SwiftPayDatabase.getInstance(application)
    private val prefs = UserPreferencesDataStore(application)
    private val repository = SwiftPayRepository(
        transactionDao = database.transactionDao(),
        contactDao = database.contactDao(),
        notificationDao = database.notificationDao(),
        prefs = prefs
    )

    val userAccount: StateFlow<UserAccount> = repository.userAccount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserAccount()
    )

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val contacts: StateFlow<List<ContactEntity>> = repository.contacts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val unreadNotificationCount: StateFlow<Int> = repository.notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val selfAccounts: List<SelfAccount> = repository.selfAccounts
    val sampleQrPayloads: List<String> = repository.sampleQrPayloads

    private val _activePayee = MutableStateFlow<UpiPayee?>(null)
    val activePayee: StateFlow<UpiPayee?> = _activePayee.asStateFlow()

    private val _activeAmountRupees = MutableStateFlow("")
    val activeAmountRupees: StateFlow<String> = _activeAmountRupees.asStateFlow()

    private val _activeNote = MutableStateFlow("")
    val activeNote: StateFlow<String> = _activeNote.asStateFlow()

    private val _pinPurpose = MutableStateFlow(PinPurpose.PAYMENT)
    val pinPurpose: StateFlow<PinPurpose> = _pinPurpose.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _activeReceipt = MutableStateFlow<TransactionEntity?>(null)
    val activeReceipt: StateFlow<TransactionEntity?> = _activeReceipt.asStateFlow()

    private val _balanceRevealed = MutableStateFlow(false)
    val balanceRevealed: StateFlow<Boolean> = _balanceRevealed.asStateFlow()

    private val _incomingPaymentReceived = MutableStateFlow(false)
    val incomingPaymentReceived: StateFlow<Boolean> = _incomingPaymentReceived.asStateFlow()

    private val _snackMessage = MutableStateFlow<String?>(null)
    val snackMessage: StateFlow<String?> = _snackMessage.asStateFlow()

    private val _isDecodingGallery = MutableStateFlow(false)
    val isDecodingGallery: StateFlow<Boolean> = _isDecodingGallery.asStateFlow()

    private var paymentJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureMinBalance()
        }
    }

    fun clearSnackMessage() {
        _snackMessage.value = null
    }

    fun showMessage(message: String) {
        _snackMessage.value = message
    }

    fun loginWithMobile(mobile: String, name: String) {
        viewModelScope.launch {
            repository.loginWithMobile(mobile = mobile, name = name)
        }
    }

    fun loginQuickDemo() {
        viewModelScope.launch {
            repository.loginWithMobile(
                mobile = "9876543210",
                name = UserPreferencesDataStore.DEFAULT_USER_NAME
            )
        }
    }

    fun updateUserName(newName: String) {
        viewModelScope.launch {
            repository.updateUserName(newName)
            _snackMessage.value = "Account holder name updated"
        }
    }

    fun addContact(
        name: String,
        upiId: String,
        note: String,
        onSuccess: (ContactEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.addContact(name = name, upiId = upiId, note = note)
            result.fold(
                onSuccess = { contact ->
                    _snackMessage.value = "Saved ${contact.name}"
                    onSuccess(contact)
                },
                onFailure = { err ->
                    onError(err.message ?: "Could not save contact")
                }
            )
        }
    }

    fun deleteContact(id: String) {
        viewModelScope.launch {
            repository.deleteContact(id)
        }
    }

    fun startPaymentToPayee(payee: UpiPayee) {
        _activePayee.value = payee
        _activeAmountRupees.value = payee.prefilledAmountPaise?.let { paise ->
            if (paise % 100L == 0L) (paise / 100L).toString()
            else String.format("%.2f", paise / 100.0)
        } ?: ""
        _activeNote.value = payee.note
    }

    fun startPaymentFromSavedContact(contact: ContactEntity) {
        startPaymentToPayee(
            UpiPayee(
                name = contact.name,
                bankingName = contact.name.uppercase(),
                upiId = contact.upiId,
                bankName = contact.bankName,
                bankShortCode = contact.bankShortCode,
                note = contact.note,
                isVerified = true
            )
        )
    }

    fun startSelfTransfer(account: SelfAccount) {
        startPaymentToPayee(
            UpiPayee(
                name = "Self (${account.bankName})",
                bankingName = userAccount.value.userName.uppercase(),
                upiId = account.upiId,
                bankName = account.bankName,
                bankShortCode = account.shortCode,
                note = "Self Account Transfer",
                isVerified = true
            )
        )
    }

    fun updateAmountInput(input: String) {
        val filtered = buildString {
            var hasDot = false
            var decimals = 0
            for (ch in input) {
                if (ch.isDigit()) {
                    if (hasDot) {
                        if (decimals < 2) {
                            append(ch)
                            decimals++
                        }
                    } else {
                        append(ch)
                    }
                } else if (ch == '.' && !hasDot) {
                    hasDot = true
                    if (isEmpty()) append('0')
                    append('.')
                }
            }
        }
        _activeAmountRupees.value = filtered.take(10)
    }

    fun addQuickAmount(rupeesToAdd: Long) {
        val currentRupees = _activeAmountRupees.value.toDoubleOrNull() ?: 0.0
        val updated = (currentRupees + rupeesToAdd).roundToLong()
        _activeAmountRupees.value = updated.toString()
    }

    fun updateNoteInput(note: String) {
        _activeNote.value = note.take(60)
    }

    fun activeAmountPaise(): Long {
        val dbl = _activeAmountRupees.value.toDoubleOrNull() ?: 0.0
        return (dbl * 100.0).roundToLong().coerceAtLeast(0L)
    }

    fun preparePinForPayment() {
        _pinPurpose.value = PinPurpose.PAYMENT
    }

    fun preparePinForBalanceCheck() {
        _pinPurpose.value = PinPurpose.CHECK_BALANCE
    }

    fun hideBalance() {
        _balanceRevealed.value = false
    }

    fun verifyPinAndProceed(
        enteredPin: String,
        context: Context,
        onBalanceVerified: () -> Unit,
        onPaymentSuccess: () -> Unit,
        onPinError: (String) -> Unit
    ) {
        if (_isProcessing.value) return
        val account = userAccount.value
        if (enteredPin != account.upiPin) {
            onPinError("Incorrect UPI PIN. Default sandbox PIN is ${account.upiPin}.")
            return
        }

        if (_pinPurpose.value == PinPurpose.CHECK_BALANCE) {
            SoundAndHaptics.triggerTapHaptic(context, account.hapticsEnabled)
            viewModelScope.launch {
                val restored = repository.ensureMinBalance()
                _balanceRevealed.value = true
                if (restored) {
                    _snackMessage.value = "Low balance detected — auto-top-up to ₹1,00,000.00"
                }
                onBalanceVerified()
            }
            return
        }

        val payee = _activePayee.value
        val amountPaise = activeAmountPaise()
        if (payee == null || amountPaise <= 0L) {
            onPinError("Invalid payee or amount.")
            return
        }
        if (amountPaise > UserPreferencesDataStore.DEFAULT_BALANCE_PAISE) {
            onPinError("Single payment limit is ₹1,00,000.00.")
            return
        }

        _isProcessing.value = true
        paymentJob?.cancel()
        paymentJob = viewModelScope.launch {
            try {
                delay(180L)
                val result = repository.executeOutgoingPayment(
                    payee = payee,
                    amountPaise = amountPaise,
                    note = _activeNote.value
                )
                result.fold(
                    onSuccess = { execResult ->
                        _activeReceipt.value = execResult.transaction
                        _isProcessing.value = false
                        if (execResult.autoRefilled) {
                            _snackMessage.value = "Auto-top-up applied: Balance restored to ₹1,00,000.00"
                        }
                        SoundAndHaptics.playPaymentSound(
                            context = context,
                            soundEnabled = account.soundEnabled,
                            hapticsEnabled = account.hapticsEnabled
                        )
                        onPaymentSuccess()
                    },
                    onFailure = { err ->
                        _isProcessing.value = false
                        onPinError(err.message ?: "Payment could not be completed")
                    }
                )
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun cancelProcessing() {
        paymentJob?.cancel()
        paymentJob = null
        _isProcessing.value = false
    }

    fun onScannerPaymentReceived(
        rawPayload: String,
        context: Context,
        onReceived: () -> Unit
    ) {
        if (_isProcessing.value) return
        val parsed = UpiQrParser.parseRawPayload(rawPayload) ?: return
        val account = userAccount.value
        val amountPaise = parsed.prefilledAmountPaise?.takeIf { it > 0L } ?: 250_000L
        viewModelScope.launch {
            val txn = repository.simulateIncomingTransfer(
                senderName = parsed.name,
                senderUpiId = parsed.upiId,
                senderBankName = parsed.bankName,
                amountPaise = amountPaise,
                note = parsed.note.ifBlank { "Incoming Scanner Payment" }
            )
            _incomingPaymentReceived.value = true
            _activeReceipt.value = txn
            SoundAndHaptics.playPaymentSound(
                context = context,
                soundEnabled = account.soundEnabled,
                hapticsEnabled = account.hapticsEnabled
            )
            onReceived()
        }
    }

    fun openReceiptForTransaction(txn: TransactionEntity) {
        _activeReceipt.value = txn
    }

    fun openNotificationReceipt(
        notification: NotificationEntity,
        onFound: () -> Unit
    ) {
        viewModelScope.launch {
            repository.markNotificationRead(notification.id)
            val txnId = notification.transactionId
            if (!txnId.isNullOrBlank()) {
                val txn = repository.getTransactionById(txnId)
                if (txn != null) {
                    _activeReceipt.value = txn
                    onFound()
                }
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.clearAllNotifications()
            _snackMessage.value = "All notifications cleared"
        }
    }

    fun decodeGalleryQr(
        context: Context,
        uri: Uri,
        onIncomingReceived: (String) -> Unit,
        onDecoded: (UpiPayee) -> Unit
    ) {
        viewModelScope.launch {
            _isDecodingGallery.value = true
            val raw = UpiQrParser.decodeQrFromUri(context, uri)
            _isDecodingGallery.value = false
            if (raw.isNullOrBlank()) {
                _snackMessage.value = "No readable QR code found in selected image."
                return@launch
            }
            if (UpiQrParser.isIncomingPaymentPayload(raw)) {
                onIncomingReceived(raw)
                return@launch
            }
            val parsed = UpiQrParser.parseRawPayload(raw)
            if (parsed == null) {
                _snackMessage.value = "QR scanned, but it is not a valid UPI payload."
                return@launch
            }
            onDecoded(parsed)
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            repository.setDarkTheme(!userAccount.value.isDarkTheme)
        }
    }

    fun toggleIconBoxStyle() {
        val next = if (userAccount.value.iconBoxStyle == IconBoxStyle.SOLID) {
            IconBoxStyle.OUTLINE
        } else {
            IconBoxStyle.SOLID
        }
        viewModelScope.launch {
            repository.setIconBoxStyle(next)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun toggleReceiveDetails() {
        viewModelScope.launch {
            repository.setShowReceiveDetails(!userAccount.value.showReceiveDetails)
        }
    }

    fun updatePin(newPin: String) {
        if (newPin.length == 4 && newPin.all { it.isDigit() }) {
            viewModelScope.launch {
                repository.updatePin(newPin)
                _snackMessage.value = "UPI PIN updated to $newPin"
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _balanceRevealed.value = false
            _incomingPaymentReceived.value = false
            repository.logout()
        }
    }
}
