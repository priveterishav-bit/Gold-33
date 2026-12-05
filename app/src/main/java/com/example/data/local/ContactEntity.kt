package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val upiId: String,
    val bankName: String,
    val bankShortCode: String,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
