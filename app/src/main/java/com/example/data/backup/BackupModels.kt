package com.example.data.backup

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ShopBackupDto(
    val version: Int = 1,
    val exportedAt: String,
    val shopSettings: ShopSettingsBackupDto,
    val products: List<ProductBackupDto>
)

@JsonClass(generateAdapter = true)
data class ShopSettingsBackupDto(
    val shopName: String = "",
    val address: String = "",
    val phone: String = "",
    val logoBase64: String = ""
)

@JsonClass(generateAdapter = true)
data class ProductBackupDto(
    val code: String,
    val name: String,
    val imageBase64: String = "",
    val costPrice: Double,
    val retailProfitPercent: Double,
    val wholesaleProfitPercent: Double
)
