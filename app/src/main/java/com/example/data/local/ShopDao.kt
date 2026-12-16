package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopDao {
    @Query("SELECT * FROM products ORDER BY id DESC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllProductsSnapshot(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()

    @Query("UPDATE products SET retailProfitPercent = :retailPct, updatedAt = :timestamp")
    suspend fun bulkUpdateRetailProfit(retailPct: Double, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE products SET wholesaleProfitPercent = :wholesalePct, updatedAt = :timestamp")
    suspend fun bulkUpdateWholesaleProfit(wholesalePct: Double, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE products SET retailProfitPercent = :retailPct, wholesaleProfitPercent = :wholesalePct, updatedAt = :timestamp")
    suspend fun bulkUpdateBothProfits(
        retailPct: Double,
        wholesalePct: Double,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("SELECT * FROM shop_settings WHERE id = 1 LIMIT 1")
    fun observeShopSettings(): Flow<ShopSettingsEntity?>

    @Query("SELECT * FROM shop_settings WHERE id = 1 LIMIT 1")
    suspend fun getShopSettingsSnapshot(): ShopSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopSettings(settings: ShopSettingsEntity)

    @Transaction
    suspend fun replaceAllData(settings: ShopSettingsEntity, products: List<ProductEntity>) {
        upsertShopSettings(settings.copy(id = 1))
        deleteAllProducts()
        if (products.isNotEmpty()) {
            insertProducts(products.map { it.copy(id = 0L) })
        }
    }
}
