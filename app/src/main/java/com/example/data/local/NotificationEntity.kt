package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val direction: String, // "SENT", "RECEIVED", or "INFO"
    val title: String,
    val message: String,
    val counterpartyLabel: String,
    val amountPaise: Long?,
    val transactionId: String? = null,
    val isRead: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)
