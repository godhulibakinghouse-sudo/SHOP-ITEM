package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.CustomerPreviewSheet
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ShopBillTheme
import com.example.ui.viewmodel.ShopBillViewModel
import com.example.util.PdfPrintHelper
import com.example.util.ReceiptRenderer
import com.example.util.WhatsAppHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppTab(
    val title: String,
    val headerTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    BILLING("Billing", "Billing & Quotation", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    PRODUCTS("Products", "Product List & Pricing", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    LEDGER("Buy & Sell", "Purchase & Sales Ledger", Icons.Filled.SwapHoriz, Icons.Outlined.SwapHoriz),
    SETTINGS("Settings", "Shop Settings & Backup", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShopBillTheme {
                ShopBillApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopBillApp(viewModel: ShopBillViewModel = viewModel()) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val inventorySearchQuery by viewModel.inventorySearchQuery.collectAsStateWithLifecycle()
    val shopSettings by viewModel.shopSettings.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val autocompleteMatches by viewModel.autocompleteMatches.collectAsStateWithLifecycle()
    val pendingRestoreBackup by viewModel.pendingRestoreBackup.collectAsStateWithLifecycle()

    val ledgerFilter by viewModel.ledgerFilter.collectAsStateWithLifecycle()
    val ledgerSummary by viewModel.ledgerSummary.collectAsStateWithLifecycle()
    val filteredPurchases by viewModel.filteredPurchases.collectAsStateWithLifecycle()
    val filteredSales by viewModel.filteredSales.collectAsStateWithLifecycle()
    val productSuggestions by viewModel.productNameSuggestions.collectAsStateWithLifecycle()
    val supplierSuggestions by viewModel.supplierSuggestions.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.BILLING) }
    var showCustomerPreview by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: throw IllegalStateException("Cannot write backup file")
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Full backup exported! You can upload it to Google Drive.")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Backup failed: ${err.message ?: "Unknown error"}")
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: throw IllegalStateException("Unable to read selected file")
                    }
                }.onSuccess { json ->
                    viewModel.inspectBackupJson(json).onFailure {
                        snackbarHostState.showSnackbar("Invalid backup JSON file.")
                    }
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Could not open file: ${err.message}")
                }
            }
        }
    }

    fun handleDownloadPng() {
        val snapshot = viewModel.buildBillSnapshot()
        if (snapshot.items.isEmpty()) return
        scope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                ReceiptRenderer.renderBillBitmap(snapshot)
            }
            val fileName = "${snapshot.billReference}.png"
            ReceiptRenderer.saveBitmapToPictures(context, bitmap, fileName)
                .onSuccess {
                    snackbarHostState.showSnackbar("Bill PNG saved to Pictures/ShopBill/$fileName")
                }
                .onFailure { err ->
                    snackbarHostState.showSnackbar("Could not save PNG: ${err.message}")
                }
            bitmap.recycle()
        }
    }

    fun handleSharePng() {
        val snapshot = viewModel.buildBillSnapshot()
        if (snapshot.items.isEmpty()) return
        scope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                ReceiptRenderer.renderBillBitmap(snapshot)
            }
            val fileName = "${snapshot.billReference}.png"
            val uri = ReceiptRenderer.saveBitmapToCacheAndGetUri(context, bitmap, fileName)
            bitmap.recycle()
            WhatsAppHelper.shareReceiptFile(
                context = context,
                uri = uri,
                mimeType = "image/png",
                caption = WhatsAppHelper.formatBillMessage(snapshot)
            ).onFailure {
                snackbarHostState.showSnackbar("No app available to share image.")
            }
        }
    }

    fun handleSavePdfToDownloads() {
        val snapshot = viewModel.buildBillSnapshot()
        if (snapshot.items.isEmpty()) return
        scope.launch {
            val fileName = "${snapshot.billReference}.pdf"
            PdfPrintHelper.savePdfToDownloads(context, snapshot, fileName)
                .onSuccess {
                    snackbarHostState.showSnackbar("Bill PDF saved to Downloads/ShopBill/$fileName")
                }
                .onFailure { err ->
                    snackbarHostState.showSnackbar("Could not save PDF: ${err.message}")
                }
        }
    }

    fun handlePrintOrSavePdf() {
        val snapshot = viewModel.buildBillSnapshot()
        if (snapshot.items.isEmpty()) return
        if (activity != null) {
            PdfPrintHelper.printOrSaveAsPdf(activity, snapshot)
        } else {
            handleSavePdfToDownloads()
        }
    }

    fun handleSendWhatsApp() {
        val snapshot = viewModel.buildBillSnapshot()
        if (snapshot.items.isEmpty()) return
        WhatsAppHelper.openWhatsAppWithBill(context, snapshot)
            .onSuccess {
                scope.launch {
                    snackbarHostState.showSnackbar("Opening WhatsApp! You can attach the downloaded PNG or PDF.")
                }
            }
            .onFailure {
                scope.launch {
                    snackbarHostState.showSnackbar("Could not open WhatsApp. You can still Share PNG directly.")
                }
            }
    }

    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = currentTab.headerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (!isWideScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.title
                                )
                            },
                            label = { Text(tab.title, maxLines = 1) },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isWideScreen) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.title
                                )
                            },
                            label = { Text(tab.title) },
                            modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (currentTab) {
                        AppTab.BILLING -> BillingScreen(
                            billingState = billingState,
                            autocompleteMatches = autocompleteMatches,
                            shopSettings = shopSettings,
                            totalProductCount = allProducts.size,
                            onSetDocumentType = viewModel::setDocumentType,
                            onSetPriceMode = viewModel::setPriceMode,
                            onSetCustomerName = viewModel::setCustomerName,
                            onSetCustomerWhatsApp = viewModel::setCustomerWhatsApp,
                            onSetDiscountInput = viewModel::setDiscountInputText,
                            onSetDiscountType = viewModel::setDiscountType,
                            onSetSearchQuery = viewModel::setBillSearchQuery,
                            onAddProduct = viewModel::addProductToBill,
                            onUpdateItemQty = viewModel::updateBillItemQty,
                            onRemoveItem = viewModel::removeBillItem,
                            onClearBill = viewModel::clearBill,
                            onOpenPreview = { showCustomerPreview = true },
                            onDownloadPng = ::handleDownloadPng,
                            onDownloadPdf = ::handlePrintOrSavePdf,
                            onSendWhatsApp = ::handleSendWhatsApp,
                            onNavigateToProducts = { currentTab = AppTab.PRODUCTS }
                        )

                        AppTab.PRODUCTS -> ProductsScreen(
                            products = filteredProducts,
                            totalProductCount = allProducts.size,
                            searchQuery = inventorySearchQuery,
                            onSearchQueryChange = viewModel::setInventorySearchQuery,
                            nextAutoProductCode = viewModel::nextAutoProductCode,
                            onSaveProduct = { id, code, name, img, cost, retailPct, wholesalePct ->
                                viewModel.saveProduct(
                                    existingId = id,
                                    code = code,
                                    name = name,
                                    imageBase64 = img,
                                    costPrice = cost,
                                    retailProfitPercent = retailPct,
                                    wholesaleProfitPercent = wholesalePct
                                ) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Saved \"$name\" to catalogue.")
                                    }
                                }
                            },
                            onDeleteProduct = { id ->
                                viewModel.deleteProduct(id)
                                scope.launch { snackbarHostState.showSnackbar("Product deleted.") }
                            },
                            onBulkUpdateProfit = { retailPct, wholesalePct ->
                                viewModel.bulkUpdateProfit(retailPct, wholesalePct) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Bulk profit percentages updated.")
                                    }
                                }
                            }
                        )

                        AppTab.LEDGER -> LedgerScreen(
                            filterState = ledgerFilter,
                            summary = ledgerSummary,
                            purchases = filteredPurchases,
                            sales = filteredSales,
                            productSuggestions = productSuggestions,
                            supplierSuggestions = supplierSuggestions,
                            onSelectPeriod = viewModel::setLedgerPeriod,
                            onSetCustomRange = viewModel::setLedgerCustomRange,
                            onPurchaseSearchChange = viewModel::setPurchaseSearch,
                            onSaleSearchChange = viewModel::setSaleSearch,
                            onSavePurchase = { id, prod, sup, date, qty, unit, unitP, tot, note ->
                                viewModel.savePurchase(
                                    existingId = id,
                                    productName = prod,
                                    supplierName = sup,
                                    purchaseDate = date,
                                    quantity = qty,
                                    unit = unit,
                                    unitPrice = unitP,
                                    totalCost = tot,
                                    note = note
                                ) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Purchase entry saved.")
                                    }
                                }
                            },
                            onDeletePurchase = { id ->
                                viewModel.deletePurchase(id)
                                scope.launch { snackbarHostState.showSnackbar("Purchase entry deleted.") }
                            },
                            onSaveSale = { id, prod, date, qty, tot, custNote ->
                                viewModel.saveSale(
                                    existingId = id,
                                    productName = prod,
                                    saleDate = date,
                                    quantitySold = qty,
                                    totalSaleAmount = tot,
                                    customerOrNote = custNote
                                ) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Sale entry saved.")
                                    }
                                }
                            },
                            onDeleteSale = { id ->
                                viewModel.deleteSale(id)
                                scope.launch { snackbarHostState.showSnackbar("Sale entry deleted.") }
                            }
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            shopSettings = shopSettings,
                            productCount = allProducts.size,
                            pendingRestoreBackup = pendingRestoreBackup,
                            onSaveShopSettings = { name, addr, phone, logo ->
                                viewModel.saveShopSettings(name, addr, phone, logo) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Shop branding saved!")
                                    }
                                }
                            },
                            onExportBackupClick = {
                                exportBackupLauncher.launch(viewModel.defaultBackupFilename())
                            },
                            onRestoreBackupClick = {
                                restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onConfirmRestore = {
                                viewModel.confirmRestoreBackup { restoredCount ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Restored shop settings and $restoredCount products!")
                                    }
                                }
                            },
                            onCancelRestore = viewModel::cancelRestoreBackup
                        )
                    }
                }
            }
        }
    }

    if (showCustomerPreview) {
        val snapshot = remember(billingState, shopSettings) { viewModel.buildBillSnapshot() }
        CustomerPreviewSheet(
            snapshot = snapshot,
            onDismiss = { showCustomerPreview = false },
            onDownloadPng = ::handleDownloadPng,
            onPrintOrPdf = ::handlePrintOrSavePdf,
            onSavePdfFile = ::handleSavePdfToDownloads,
            onSharePng = ::handleSharePng,
            onSendWhatsApp = ::handleSendWhatsApp
        )
    }
}
