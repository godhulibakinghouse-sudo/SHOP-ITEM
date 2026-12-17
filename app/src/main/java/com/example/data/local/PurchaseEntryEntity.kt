package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "purchase_entries")
data class PurchaseEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productName: String,
    val supplierName: String,
    val purchaseDate: String, // yyyy-MM-dd
    val quantity: Double,
    val unit: String,
    val unitPrice: Double,
    val totalCost: Double,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
