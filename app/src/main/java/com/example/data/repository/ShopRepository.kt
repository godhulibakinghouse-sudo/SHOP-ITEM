package com.example.data.repository

import com.example.data.backup.BackupManager
import com.example.data.backup.ShopBackupDto
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntryEntity
import com.example.data.local.SaleEntryEntity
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

    val purchasesFlow: Flow<List<PurchaseEntryEntity>> = dao.observeAllPurchases()

    val salesFlow: Flow<List<SaleEntryEntity>> = dao.observeAllSales()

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

    suspend fun savePurchase(entry: PurchaseEntryEntity): Long {
        return dao.insertPurchase(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deletePurchase(id: Long) {
        dao.deletePurchaseById(id)
    }

    suspend fun saveSale(entry: SaleEntryEntity): Long {
        return dao.insertSale(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteSale(id: Long) {
        dao.deleteSaleById(id)
    }

    suspend fun exportBackupJson(): String {
        val settings = dao.getShopSettingsSnapshot() ?: ShopSettingsEntity()
        val products = dao.getAllProductsSnapshot()
        val purchases = dao.getAllPurchasesSnapshot()
        val sales = dao.getAllSalesSnapshot()
        return backupManager.exportToJson(settings, products, purchases, sales)
    }

    fun parseBackupJson(json: String): Result<ShopBackupDto> {
        return backupManager.parseBackupJson(json)
    }

    suspend fun restoreBackup(dto: ShopBackupDto) {
        val now = System.currentTimeMillis()
        val settingsEntity = ShopSettingsEntity(
            id = 1,
            shopName = dto.shopSettings.shopName,
            address = dto.shopSettings.address,
            phone = dto.shopSettings.phone,
            logoBase64 = dto.shopSettings.logoBase64,
            updatedAt = now
        )
        val productEntities = dto.products.map {
            ProductEntity(
                code = it.code,
                name = it.name,
                imageBase64 = it.imageBase64,
                costPrice = it.costPrice,
                retailProfitPercent = it.retailProfitPercent,
                wholesaleProfitPercent = it.wholesaleProfitPercent,
                updatedAt = now
            )
        }
        val purchaseEntities = dto.purchases.map {
            PurchaseEntryEntity(
                productName = it.productName,
                supplierName = it.supplierName,
                purchaseDate = it.purchaseDate,
                quantity = it.quantity,
                unit = it.unit,
                unitPrice = it.unitPrice,
                totalCost = it.totalCost,
                note = it.note,
                updatedAt = now
            )
        }
        val saleEntities = dto.sales.map {
            SaleEntryEntity(
                productName = it.productName,
                saleDate = it.saleDate,
                quantitySold = it.quantitySold,
                totalSaleAmount = it.totalSaleAmount,
                customerOrNote = it.customerOrNote,
                updatedAt = now
            )
        }
        dao.replaceAllData(settingsEntity, productEntities, purchaseEntities, saleEntities)
    }

    fun defaultBackupFilename(): String = backupManager.defaultBackupFilename()
}
