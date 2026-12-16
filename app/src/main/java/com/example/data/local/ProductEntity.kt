package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.roundToLong

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val code: String,
    val name: String,
    val imageBase64: String = "",
    val costPrice: Double,
    val retailProfitPercent: Double,
    val wholesaleProfitPercent: Double,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val retailSellingPrice: Double
        get() = ((costPrice * (1.0 + retailProfitPercent / 100.0)) * 100.0).roundToLong() / 100.0

    val wholesaleSellingPrice: Double
        get() = ((costPrice * (1.0 + wholesaleProfitPercent / 100.0)) * 100.0).roundToLong() / 100.0

    val retailProfitAmount: Double
        get() = retailSellingPrice - costPrice

    val wholesaleProfitAmount: Double
        get() = wholesaleSellingPrice - costPrice
}
