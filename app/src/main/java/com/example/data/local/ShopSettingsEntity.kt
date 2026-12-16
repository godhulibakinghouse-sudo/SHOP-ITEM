package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val shopName: String = "",
    val address: String = "",
    val phone: String = "",
    val logoBase64: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
