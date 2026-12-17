package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.ShopBackupDto
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntryEntity
import com.example.data.local.SaleEntryEntity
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LedgerPeriodFilter(val label: String) {
    TODAY("Today"),
    THIS_MONTH("This Month"),
    ALL_TIME("All Time"),
    CUSTOM("Custom Range")
}

data class LedgerFilterState(
    val period: LedgerPeriodFilter = LedgerPeriodFilter.THIS_MONTH,
    val customStartDate: String = todayIsoDate(),
    val customEndDate: String = todayIsoDate(),
    val purchaseSearch: String = "",
    val saleSearch: String = ""
)

data class LedgerSummary(
    val totalPurchases: Double = 0.0,
    val totalSales: Double = 0.0
) {
    val netDifference: Double
        get() = totalSales - totalPurchases
}

fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun currentMonthPrefix(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

fun matchesDateFilter(isoDate: String, filter: LedgerFilterState): Boolean {
    return when (filter.period) {
        LedgerPeriodFilter.TODAY -> isoDate == todayIsoDate()
        LedgerPeriodFilter.THIS_MONTH -> isoDate.startsWith(currentMonthPrefix())
        LedgerPeriodFilter.ALL_TIME -> true
        LedgerPeriodFilter.CUSTOM -> {
            val start = filter.customStartDate.trim()
            val end = filter.customEndDate.trim()
            val afterStart = start.isEmpty() || isoDate >= start
            val beforeEnd = end.isEmpty() || isoDate <= end
            afterStart && beforeEnd
        }
    }
}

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

    val allPurchases: StateFlow<List<PurchaseEntryEntity>> = repository.purchasesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSales: StateFlow<List<SaleEntryEntity>> = repository.salesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    private val _ledgerFilter = MutableStateFlow(LedgerFilterState())
    val ledgerFilter: StateFlow<LedgerFilterState> = _ledgerFilter.asStateFlow()

    val filteredPurchases: StateFlow<List<PurchaseEntryEntity>> =
        combine(allPurchases, _ledgerFilter) { purchases, filter ->
            val q = filter.purchaseSearch.trim().lowercase()
            purchases.filter { entry ->
                matchesDateFilter(entry.purchaseDate, filter) &&
                    (q.isEmpty() ||
                        entry.productName.lowercase().contains(q) ||
                        entry.supplierName.lowercase().contains(q) ||
                        entry.note.lowercase().contains(q))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSales: StateFlow<List<SaleEntryEntity>> =
        combine(allSales, _ledgerFilter) { sales, filter ->
            val q = filter.saleSearch.trim().lowercase()
            sales.filter { entry ->
                matchesDateFilter(entry.saleDate, filter) &&
                    (q.isEmpty() ||
                        entry.productName.lowercase().contains(q) ||
                        entry.customerOrNote.lowercase().contains(q))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerSummary: StateFlow<LedgerSummary> =
        combine(allPurchases, allSales, _ledgerFilter) { purchases, sales, filter ->
            val totalP = purchases
                .filter { matchesDateFilter(it.purchaseDate, filter) }
                .sumOf { it.totalCost }
            val totalS = sales
                .filter { matchesDateFilter(it.saleDate, filter) }
                .sumOf { it.totalSaleAmount }
            LedgerSummary(totalPurchases = totalP, totalSales = totalS)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LedgerSummary())

    val productNameSuggestions: StateFlow<List<String>> =
        combine(allProducts, allPurchases, allSales) { products, purchases, sales ->
            (products.map { it.name } + purchases.map { it.productName } + sales.map { it.productName })
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supplierSuggestions: StateFlow<List<String>> =
        combine(allPurchases) { arr ->
            arr[0].map { it.supplierName.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pendingRestoreBackup = MutableStateFlow<ShopBackupDto?>(null)
    val pendingRestoreBackup: StateFlow<ShopBackupDto?> = _pendingRestoreBackup.asStateFlow()

    init {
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

    // --- Purchase & Sales Ledger Actions ---
    fun setLedgerPeriod(period: LedgerPeriodFilter) {
        _ledgerFilter.update { it.copy(period = period) }
    }

    fun setLedgerCustomRange(startDate: String, endDate: String) {
        _ledgerFilter.update { it.copy(customStartDate = startDate, customEndDate = endDate) }
    }

    fun setPurchaseSearch(query: String) {
        _ledgerFilter.update { it.copy(purchaseSearch = query) }
    }

    fun setSaleSearch(query: String) {
        _ledgerFilter.update { it.copy(saleSearch = query) }
    }

    fun savePurchase(
        existingId: Long = 0L,
        productName: String,
        supplierName: String,
        purchaseDate: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        totalCost: Double,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.savePurchase(
                PurchaseEntryEntity(
                    id = existingId,
                    productName = productName.trim(),
                    supplierName = supplierName.trim(),
                    purchaseDate = purchaseDate.trim().ifEmpty { todayIsoDate() },
                    quantity = quantity,
                    unit = unit.trim().ifEmpty { "pcs" },
                    unitPrice = unitPrice,
                    totalCost = totalCost,
                    note = note.trim()
                )
            )
            onComplete()
        }
    }

    fun deletePurchase(id: Long) {
        viewModelScope.launch {
            repository.deletePurchase(id)
        }
    }

    fun saveSale(
        existingId: Long = 0L,
        productName: String,
        saleDate: String,
        quantitySold: Double?,
        totalSaleAmount: Double,
        customerOrNote: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveSale(
                SaleEntryEntity(
                    id = existingId,
                    productName = productName.trim(),
                    saleDate = saleDate.trim().ifEmpty { todayIsoDate() },
                    quantitySold = quantitySold,
                    totalSaleAmount = totalSaleAmount,
                    customerOrNote = customerOrNote.trim()
                )
            )
            onComplete()
        }
    }

    fun deleteSale(id: Long) {
        viewModelScope.launch {
            repository.deleteSale(id)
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
