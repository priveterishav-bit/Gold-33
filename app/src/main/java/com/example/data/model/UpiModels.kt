package com.example.data.model

enum class TransactionType {
    DEBIT,
    CREDIT
}

enum class IconBoxStyle {
    SOLID,
    OUTLINE
}

data class UpiPayee(
    val name: String,
    val bankingName: String,
    val upiId: String,
    val bankName: String,
    val bankShortCode: String,
    val merchantCode: String = "",
    val prefilledAmountPaise: Long? = null,
    val note: String = "",
    val isVerified: Boolean = true
)

data class UserAccount(
    val userName: String = "Upi studio",
    val mobileNumber: String = "",
    val upiId: String = "upistudio@okhdfcbank",
    val bankName: String = "HDFC Bank",
    val maskedAccountNumber: String = "•••• 4829",
    val balancePaise: Long = 10_000_000L, // ₹1,00,000.00
    val upiPin: String = "1234",
    val isLoggedIn: Boolean = false,
    val isDarkTheme: Boolean = false,
    val iconBoxStyle: IconBoxStyle = IconBoxStyle.SOLID,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showReceiveDetails: Boolean = false
)

data class QuickContact(
    val id: String,
    val name: String,
    val mobileNumber: String,
    val upiId: String,
    val bankName: String,
    val bankShortCode: String,
    val note: String = ""
)

data class SelfAccount(
    val id: String,
    val bankName: String,
    val maskedAccountNumber: String,
    val upiId: String,
    val shortCode: String
)

data class NotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String
)
