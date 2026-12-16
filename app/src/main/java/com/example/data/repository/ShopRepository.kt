package com.example.data.repository

import com.example.data.backup.BackupManager
import com.example.data.backup.ShopBackupDto
import com.example.data.local.ProductEntity
import com.example.data.local.ShopDao
import com.example.data.local.ShopSettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ShopRepository(
    private val dao: ShopDao,
    private val backupManager: BackupManager = BackupManager()
) {
    val productsFlow: Flow<List<ProductEntity>> = dao.observeAllProducts()

    val shopSettingsFlow: Flow<ShopSettingsEntity> = dao.observeShopSettings()
        .map { it ?: ShopSettingsEntity() }

    suspend fun saveProduct(product: ProductEntity): Long {
        return dao.insertProduct(product.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProduct(id: Long) {
        dao.deleteProductById(id)
    }

    suspend fun bulkUpdateProfit(
        retailProfitPercent: Double?,
        wholesaleProfitPercent: Double?
    ) {
        val now = System.currentTimeMillis()
        when {
            retailProfitPercent != null && wholesaleProfitPercent != null -> {
                dao.bulkUpdateBothProfits(retailProfitPercent, wholesaleProfitPercent, now)
            }
            retailProfitPercent != null -> {
                dao.bulkUpdateRetailProfit(retailProfitPercent, now)
            }
            wholesaleProfitPercent != null -> {
                dao.bulkUpdateWholesaleProfit(wholesaleProfitPercent, now)
            }
        }
    }

    suspend fun saveShopSettings(settings: ShopSettingsEntity) {
        dao.upsertShopSettings(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    suspend fun exportBackupJson(): String {
        val settings = dao.getShopSettingsSnapshot() ?: ShopSettingsEntity()
        val products = dao.getAllProductsSnapshot()
        return backupManager.exportToJson(settings, products)
    }

    fun parseBackupJson(json: String): Result<ShopBackupDto> {
        return backupManager.parseBackupJson(json)
    }

    suspend fun restoreBackup(dto: ShopBackupDto) {
        val settingsEntity = ShopSettingsEntity(
            id = 1,
            shopName = dto.shopSettings.shopName,
            address = dto.shopSettings.address,
            phone = dto.shopSettings.phone,
            logoBase64 = dto.shopSettings.logoBase64,
            updatedAt = System.currentTimeMillis()
        )
        val productEntities = dto.products.map {
            ProductEntity(
                code = it.code,
                name = it.name,
                imageBase64 = it.imageBase64,
                costPrice = it.costPrice,
                retailProfitPercent = it.retailProfitPercent,
                wholesaleProfitPercent = it.wholesaleProfitPercent,
                updatedAt = System.currentTimeMillis()
            )
        }
        dao.replaceAllData(settingsEntity, productEntities)
    }

    fun defaultBackupFilename(): String = backupManager.defaultBackupFilename()
}
