package com.example.data.repository

import com.example.data.local.ContactDao
import com.example.data.local.ContactEntity
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.IconBoxStyle
import com.example.data.model.SelfAccount
import com.example.data.model.TransactionType
import com.example.data.model.UpiPayee
import com.example.data.model.UserAccount
import com.example.util.IndianCurrencyFormatter
import com.example.util.UpiQrParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID
import kotlin.random.Random

data class PaymentExecutionResult(
    val transaction: TransactionEntity,
    val autoRefilled: Boolean
)

class SwiftPayRepository(
    private val transactionDao: TransactionDao,
    private val contactDao: ContactDao,
    private val notificationDao: NotificationDao,
    private val prefs: UserPreferencesDataStore
) {
    val userAccount: Flow<UserAccount> = prefs.userAccountFlow
    val transactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()
    val contacts: Flow<List<ContactEntity>> = contactDao.getAllContacts()
    val notifications: Flow<List<NotificationEntity>> = notificationDao.getAllNotifications()

    val selfAccounts = listOf(
        SelfAccount("sa1", "HDFC Bank", "•••• 4829", "upistudio.hdfc@okhdfcbank", "HDFC"),
        SelfAccount("sa2", "State Bank of India", "•••• 9104", "upistudio.sbi@oksbi", "SBI")
    )

    val sampleQrPayloads = listOf(
        "upi://pay?pa=chaipoint@okicici&pn=Chai%20Point%20Retail&mc=5812&am=180.00&tn=Ginger%20Chai%20Combo",
        "upi://pay?pa=bluetokai@ybl&pn=Blue%20Tokai%20Roasters&mc=5814&tn=Pour%20Over%20Coffee",
        "upi://pay?pa=kirana.store@oksbi&pn=Sharma%20Fresh%20Mart&mc=5411"
    )

    suspend fun loginWithMobile(mobile: String, name: String = UserPreferencesDataStore.DEFAULT_USER_NAME) {
        val cleanName = name.trim().ifBlank { UserPreferencesDataStore.DEFAULT_USER_NAME }
        val handlePrefix = cleanName.lowercase().filter { it.isLetterOrDigit() }.take(12).ifBlank { "upistudio" }
        prefs.loginUser(
            userName = cleanName,
            mobileNumber = mobile,
            upiId = "$handlePrefix@okhdfcbank",
            bankName = "HDFC Bank",
            maskedAccount = "•••• 4829"
        )
    }

    suspend fun addContact(name: String, upiId: String, note: String = ""): Result<ContactEntity> {
        val cleanName = name.trim()
        val cleanUpi = upiId.trim().lowercase()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a contact name"))
        }
        if (!cleanUpi.contains("@") || cleanUpi.contains(" ")) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. name@bank)"))
        }
        val bank = UpiQrParser.detectBankFromUpiId(cleanUpi)
        val entity = ContactEntity(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            upiId = cleanUpi,
            bankName = bank.bankName,
            bankShortCode = bank.shortCode,
            note = note.trim()
        )
        contactDao.insertContact(entity)
        return Result.success(entity)
    }

    suspend fun deleteContact(id: String) {
        contactDao.deleteContact(id)
    }

    suspend fun ensureMinBalance(): Boolean {
        val account = prefs.userAccountFlow.first()
        return if (account.balancePaise < UserPreferencesDataStore.LOW_BALANCE_THRESHOLD_PAISE) {
            prefs.resetWalletBalance()
            true
        } else {
            false
        }
    }

    suspend fun executeOutgoingPayment(
        payee: UpiPayee,
        amountPaise: Long,
        note: String
    ): Result<PaymentExecutionResult> {
        var account = prefs.userAccountFlow.first()
        if (amountPaise <= 0L) {
            return Result.failure(IllegalArgumentException("Enter a valid amount"))
        }
        if (amountPaise > UserPreferencesDataStore.DEFAULT_BALANCE_PAISE) {
            return Result.failure(IllegalArgumentException("Single payment limit is ₹1,00,000.00"))
        }

        var autoRefilled = false
        if (account.balancePaise < UserPreferencesDataStore.LOW_BALANCE_THRESHOLD_PAISE ||
            amountPaise > account.balancePaise
        ) {
            prefs.resetWalletBalance()
            account = account.copy(balancePaise = UserPreferencesDataStore.DEFAULT_BALANCE_PAISE)
            autoRefilled = true
        }

        val remaining = account.balancePaise - amountPaise
        val finalBalance = if (remaining < UserPreferencesDataStore.LOW_BALANCE_THRESHOLD_PAISE) {
            autoRefilled = true
            UserPreferencesDataStore.DEFAULT_BALANCE_PAISE
        } else {
            remaining
        }
        prefs.updateBalance(finalBalance)

        val now = System.currentTimeMillis()
        val txn = TransactionEntity(
            id = generateTxnId(),
            type = TransactionType.DEBIT.name,
            counterpartyName = payee.name,
            counterpartyBankingName = payee.bankingName,
            counterpartyUpiId = payee.upiId,
            counterpartyBankName = payee.bankName,
            accountLabel = "Debit Account",
            accountBankName = account.bankName,
            maskedAccountNumber = account.maskedAccountNumber,
            amountPaise = amountPaise,
            balanceAfterPaise = finalBalance,
            utrNumber = generateUtrNumber(),
            note = note.ifBlank { "UPI Payment" },
            timestampMillis = now
        )
        transactionDao.insertTransaction(txn)

        notificationDao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                direction = "SENT",
                title = "Payment Sent • ${IndianCurrencyFormatter.formatPaise(amountPaise)}",
                message = "Debited from ${account.bankName} (${account.maskedAccountNumber}) to ${payee.upiId}",
                counterpartyLabel = payee.name,
                amountPaise = amountPaise,
                transactionId = txn.id,
                isRead = false,
                timestampMillis = now
            )
        )

        return Result.success(PaymentExecutionResult(txn, autoRefilled))
    }

    suspend fun simulateIncomingTransfer(
        senderName: String = "Rohan Verma",
        senderUpiId: String = "rohan.verma@okicici",
        senderBankName: String = "ICICI Bank",
        amountPaise: Long = 250_000L,
        note: String = "Incoming UPI Transfer"
    ): TransactionEntity {
        val account = prefs.userAccountFlow.first()
        val creditedBalance = account.balancePaise + amountPaise
        val newBalance = if (creditedBalance < UserPreferencesDataStore.LOW_BALANCE_THRESHOLD_PAISE) {
            UserPreferencesDataStore.DEFAULT_BALANCE_PAISE
        } else {
            creditedBalance
        }
        prefs.updateBalance(newBalance)

        val now = System.currentTimeMillis()
        val txn = TransactionEntity(
            id = generateTxnId(),
            type = TransactionType.CREDIT.name,
            counterpartyName = senderName,
            counterpartyBankingName = senderName.uppercase(),
            counterpartyUpiId = senderUpiId,
            counterpartyBankName = senderBankName,
            accountLabel = "Credit Account",
            accountBankName = account.bankName,
            maskedAccountNumber = account.maskedAccountNumber,
            amountPaise = amountPaise,
            balanceAfterPaise = newBalance,
            utrNumber = generateUtrNumber(),
            note = note,
            timestampMillis = now
        )
        transactionDao.insertTransaction(txn)

        notificationDao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                direction = "RECEIVED",
                title = "Payment Received • ${IndianCurrencyFormatter.formatPaise(amountPaise)}",
                message = "Credited to ${account.bankName} (${account.maskedAccountNumber}) from $senderUpiId",
                counterpartyLabel = senderName,
                amountPaise = amountPaise,
                transactionId = txn.id,
                isRead = false,
                timestampMillis = now
            )
        )

        return txn
    }

    suspend fun getTransactionById(id: String): TransactionEntity? =
        transactionDao.getTransactionById(id)

    suspend fun markAllNotificationsRead() = notificationDao.markAllRead()
    suspend fun markNotificationRead(id: String) = notificationDao.markRead(id)
    suspend fun clearAllNotifications() = notificationDao.clearAll()

    suspend fun updateUserName(newName: String) = prefs.updateUserName(newName)
    suspend fun setDarkTheme(isDark: Boolean) = prefs.setDarkTheme(isDark)
    suspend fun setIconBoxStyle(style: IconBoxStyle) = prefs.setIconBoxStyle(style)
    suspend fun setSoundEnabled(enabled: Boolean) = prefs.setSoundEnabled(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)
    suspend fun setShowReceiveDetails(show: Boolean) = prefs.setShowReceiveDetails(show)
    suspend fun updatePin(newPin: String) = prefs.updatePin(newPin)
    suspend fun logout() = prefs.logout()

    private fun generateUtrNumber(): String {
        val firstDigit = Random.nextInt(4, 7)
        val remaining = buildString {
            repeat(11) { append(Random.nextInt(0, 10)) }
        }
        return "$firstDigit$remaining"
    }

    private fun generateTxnId(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = buildString {
            repeat(10) { append(chars[Random.nextInt(chars.length)]) }
        }
        return "TXN$suffix"
    }
}
