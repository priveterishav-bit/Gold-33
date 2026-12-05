package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String, // "DEBIT" or "CREDIT"
    val counterpartyName: String,
    val counterpartyBankingName: String,
    val counterpartyUpiId: String,
    val counterpartyBankName: String,
    val accountLabel: String, // "Debit Account" or "Credit Account"
    val accountBankName: String,
    val maskedAccountNumber: String,
    val amountPaise: Long,
    val balanceAfterPaise: Long,
    val utrNumber: String,
    val note: String,
    val timestampMillis: Long
)
