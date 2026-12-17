package com.example.data.backup

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ShopBackupDto(
    val version: Int = 1,
    val exportedAt: String,
    val shopSettings: ShopSettingsBackupDto,
    val products: List<ProductBackupDto>,
    val purchases: List<PurchaseBackupDto> = emptyList(),
    val sales: List<SaleBackupDto> = emptyList()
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

@JsonClass(generateAdapter = true)
data class PurchaseBackupDto(
    val productName: String,
    val supplierName: String = "",
    val purchaseDate: String,
    val quantity: Double,
    val unit: String = "pcs",
    val unitPrice: Double,
    val totalCost: Double,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class SaleBackupDto(
    val productName: String,
    val saleDate: String,
    val quantitySold: Double? = null,
    val totalSaleAmount: Double,
    val customerOrNote: String = ""
)
