package com.example.data.backup

import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntryEntity
import com.example.data.local.ShopSettingsEntity
import com.example.data.local.SaleEntryEntity
import com.squareup.moshi.Moshi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupManager {
    private val moshi: Moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(ShopBackupDto::class.java).indent("  ")

    fun exportToJson(
        settings: ShopSettingsEntity,
        products: List<ProductEntity>,
        purchases: List<PurchaseEntryEntity> = emptyList(),
        sales: List<SaleEntryEntity> = emptyList()
    ): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val dto = ShopBackupDto(
            version = 2,
            exportedAt = timestamp,
            shopSettings = ShopSettingsBackupDto(
                shopName = settings.shopName,
                address = settings.address,
                phone = settings.phone,
                logoBase64 = settings.logoBase64
            ),
            products = products.map {
                ProductBackupDto(
                    code = it.code,
                    name = it.name,
                    imageBase64 = it.imageBase64,
                    costPrice = it.costPrice,
                    retailProfitPercent = it.retailProfitPercent,
                    wholesaleProfitPercent = it.wholesaleProfitPercent
                )
            },
            purchases = purchases.map {
                PurchaseBackupDto(
                    productName = it.productName,
                    supplierName = it.supplierName,
                    purchaseDate = it.purchaseDate,
                    quantity = it.quantity,
                    unit = it.unit,
                    unitPrice = it.unitPrice,
                    totalCost = it.totalCost,
                    note = it.note
                )
            },
            sales = sales.map {
                SaleBackupDto(
                    productName = it.productName,
                    saleDate = it.saleDate,
                    quantitySold = it.quantitySold,
                    totalSaleAmount = it.totalSaleAmount,
                    customerOrNote = it.customerOrNote
                )
            }
        )
        return adapter.toJson(dto)
    }

    fun parseBackupJson(json: String): Result<ShopBackupDto> {
        return runCatching {
            val parsed = adapter.fromJson(json)
                ?: throw IllegalArgumentException("Invalid or empty JSON backup file.")
            require(parsed.version >= 1) { "Unsupported backup version." }
            parsed
        }
    }

    fun defaultBackupFilename(): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "Shop_Backup_$dateStr.json"
    }
}
