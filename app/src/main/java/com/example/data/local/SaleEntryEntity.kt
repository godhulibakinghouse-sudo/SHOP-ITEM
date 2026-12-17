package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sale_entries")
data class SaleEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productName: String,
    val saleDate: String, // yyyy-MM-dd
    val quantitySold: Double? = null,
    val totalSaleAmount: Double,
    val customerOrNote: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
