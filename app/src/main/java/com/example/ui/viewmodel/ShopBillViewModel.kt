package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.ShopBackupDto
import com.example.data.local.ProductEntity
import com.example.data.local.ShopDatabase
import com.example.data.local.ShopSettingsEntity
import com.example.data.repository.ShopRepository
import com.example.util.BillLineItem
import com.example.util.BillSnapshot
import com.example.util.DiscountType
import com.example.util.DocumentType
import com.example.util.FormatUtils
import com.example.util.PriceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BillingUiState(
    val documentType: DocumentType = DocumentType.BILL,
    val priceMode: PriceMode = PriceMode.RETAIL,
    val customerName: String = "",
    val customerWhatsApp: String = "",
    val discountInputText: String = "",
    val discountType: DiscountType = DiscountType.FLAT,
    val searchQuery: String = "",
    val items: List<BillLineItem> = emptyList(),
    val billReference: String = BillSnapshot.generateBillRef()
) {
    val discountInputValue: Double
        get() = discountInputText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val subtotal: Double
        get() = items.sumOf { it.lineTotal(priceMode) }

    val discountAmount: Double
        get() {
            val raw = when (discountType) {
                DiscountType.FLAT -> discountInputValue
                DiscountType.PERCENT -> subtotal * (discountInputValue / 100.0)
            }
            return raw.coerceIn(0.0, subtotal)
        }

    val grandTotal: Double
        get() = (subtotal - discountAmount).coerceAtLeast(0.0)
}

class ShopBillViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = ShopDatabase.getInstance(application).shopDao()
    private val repository = ShopRepository(dao)

    val allProducts: StateFlow<List<ProductEntity>> = repository.productsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shopSettings: StateFlow<ShopSettingsEntity> = repository.shopSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettingsEntity())

    private val _inventorySearchQuery = MutableStateFlow("")
    val inventorySearchQuery: StateFlow<String> = _inventorySearchQuery.asStateFlow()

    val filteredProducts: StateFlow<List<ProductEntity>> =
        combine(allProducts, _inventorySearchQuery) { products, query ->
            val q = query.trim().lowercase()
            if (q.isEmpty()) products
            else products.filter {
                it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _billingState = MutableStateFlow(BillingUiState())
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    val autocompleteMatches: StateFlow<List<ProductEntity>> =
        combine(allProducts, _billingState) { products, state ->
            val q = state.searchQuery.trim().lowercase()
            if (q.isEmpty()) emptyList()
            else products.filter {
                it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
            }.take(8)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pendingRestoreBackup = MutableStateFlow<ShopBackupDto?>(null)
    val pendingRestoreBackup: StateFlow<ShopBackupDto?> = _pendingRestoreBackup.asStateFlow()

    init {
        // Keep active bill items synchronized with updated product details
        viewModelScope.launch {
            allProducts.collect { latestProducts ->
                val byId = latestProducts.associateBy { it.id }
                _billingState.update { current ->
                    if (current.items.isEmpty()) current
                    else {
                        val synced = current.items.mapNotNull { line ->
                            byId[line.product.id]?.let { updated -> line.copy(product = updated) }
                        }
                        current.copy(items = synced)
                    }
                }
            }
        }
    }

    // --- Billing Actions ---
    fun setDocumentType(type: DocumentType) {
        _billingState.update { it.copy(documentType = type) }
    }

    fun setPriceMode(mode: PriceMode) {
        _billingState.update { it.copy(priceMode = mode) }
    }

    fun setCustomerName(name: String) {
        _billingState.update { it.copy(customerName = name) }
    }

    fun setCustomerWhatsApp(phone: String) {
        _billingState.update { it.copy(customerWhatsApp = phone) }
    }

    fun setDiscountInputText(text: String) {
        val cleaned = text.filter { it.isDigit() || it == '.' }
        _billingState.update { it.copy(discountInputText = cleaned) }
    }

    fun setDiscountType(type: DiscountType) {
        _billingState.update { it.copy(discountType = type) }
    }

    fun setBillSearchQuery(query: String) {
        _billingState.update { it.copy(searchQuery = query) }
    }

    fun addProductToBill(product: ProductEntity) {
        _billingState.update { state ->
            val existingIdx = state.items.indexOfFirst { it.product.id == product.id }
            val updatedItems = if (existingIdx >= 0) {
                state.items.mapIndexed { index, item ->
                    if (index == existingIdx) item.copy(quantity = item.quantity + 1) else item
                }
            } else {
                state.items + BillLineItem(product = product, quantity = 1)
            }
            state.copy(items = updatedItems, searchQuery = "")
        }
    }

    fun updateBillItemQty(productId: Long, newQty: Int) {
        _billingState.update { state ->
            val updated = if (newQty <= 0) {
                state.items.filterNot { it.product.id == productId }
            } else {
                state.items.map { item ->
                    if (item.product.id == productId) item.copy(quantity = newQty) else item
                }
            }
            state.copy(items = updated)
        }
    }

    fun removeBillItem(productId: Long) {
        _billingState.update { state ->
            state.copy(items = state.items.filterNot { it.product.id == productId })
        }
    }

    fun clearBill() {
        _billingState.value = BillingUiState(
            documentType = _billingState.value.documentType,
            priceMode = _billingState.value.priceMode
        )
    }

    fun buildBillSnapshot(): BillSnapshot {
        val b = _billingState.value
        return BillSnapshot(
            shopSettings = shopSettings.value,
            documentType = b.documentType,
            priceMode = b.priceMode,
            customerName = b.customerName.trim(),
            customerWhatsApp = b.customerWhatsApp.trim(),
            items = b.items,
            discountInput = b.discountInputValue,
            discountType = b.discountType,
            billDateMillis = System.currentTimeMillis(),
            billReference = b.billReference
        )
    }

    // --- Inventory Actions ---
    fun setInventorySearchQuery(query: String) {
        _inventorySearchQuery.value = query
    }

    fun nextAutoProductCode(): String = FormatUtils.nextProductCode(allProducts.value)

    fun saveProduct(
        existingId: Long = 0L,
        code: String,
        name: String,
        imageBase64: String,
        costPrice: Double,
        retailProfitPercent: Double,
        wholesaleProfitPercent: Double,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveProduct(
                ProductEntity(
                    id = existingId,
                    code = code.trim(),
                    name = name.trim(),
                    imageBase64 = imageBase64,
                    costPrice = costPrice,
                    retailProfitPercent = retailProfitPercent,
                    wholesaleProfitPercent = wholesaleProfitPercent
                )
            )
            onComplete()
        }
    }

    fun deleteProduct(id: Long) {
        viewModelScope.launch {
            repository.deleteProduct(id)
        }
    }

    fun bulkUpdateProfit(
        retailProfitPercent: Double?,
        wholesaleProfitPercent: Double?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.bulkUpdateProfit(retailProfitPercent, wholesaleProfitPercent)
            onComplete()
        }
    }

    // --- Shop Settings & Backup Actions ---
    fun saveShopSettings(
        shopName: String,
        address: String,
        phone: String,
        logoBase64: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveShopSettings(
                ShopSettingsEntity(
                    id = 1,
                    shopName = shopName.trim(),
                    address = address.trim(),
                    phone = phone.trim(),
                    logoBase64 = logoBase64
                )
            )
            onSaved()
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun defaultBackupFilename(): String = repository.defaultBackupFilename()

    fun inspectBackupJson(json: String): Result<ShopBackupDto> {
        val res = repository.parseBackupJson(json)
        res.onSuccess { dto -> _pendingRestoreBackup.value = dto }
        return res
    }

    fun confirmRestoreBackup(onRestored: (Int) -> Unit) {
        val dto = _pendingRestoreBackup.value ?: return
        viewModelScope.launch {
            repository.restoreBackup(dto)
            _pendingRestoreBackup.value = null
            onRestored(dto.products.size)
        }
    }

    fun cancelRestoreBackup() {
        _pendingRestoreBackup.value = null
    }
}
