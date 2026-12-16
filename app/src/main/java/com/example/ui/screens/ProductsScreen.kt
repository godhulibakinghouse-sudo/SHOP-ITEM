package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.MonoFontFamily
import com.example.util.FormatUtils
import com.example.util.ImageUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@Composable
fun ProductsScreen(
    products: List<ProductEntity>,
    totalProductCount: Int,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    nextAutoProductCode: () -> String,
    onSaveProduct: (
        existingId: Long,
        code: String,
        name: String,
        imageBase64: String,
        costPrice: Double,
        retailProfitPercent: Double,
        wholesaleProfitPercent: Double
    ) -> Unit,
    onDeleteProduct: (Long) -> Unit,
    onBulkUpdateProfit: (Double?, Double?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showProductSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var productToDelete by remember { mutableStateOf<ProductEntity?>(null) }
    var showBulkProfitDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Search Inventory") },
                    placeholder = { Text("Search by product name or code...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_inventory_search")
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            editingProduct = null
                            showProductSheet = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_product_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Product")
                    }

                    OutlinedButton(
                        onClick = { showBulkProfitDialog = true },
                        enabled = totalProductCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bulk_update_profit_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Percent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bulk Profit %")
                    }
                }
            }
        }

        if (products.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (totalProductCount == 0) "No products added yet" else "No matching products",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (totalProductCount == 0) {
                                "Tap \"Add Product\" above to set cost price, retail & wholesale profit %, and product photos."
                            } else {
                                "Try a different product name or code."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "${products.size} ${if (products.size == 1) "product" else "products"} in catalogue",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(products, key = { it.id }) { product ->
                ProductInventoryCard(
                    product = product,
                    onEdit = {
                        editingProduct = product
                        showProductSheet = true
                    },
                    onDelete = { productToDelete = product }
                )
            }
        }
    }

    if (showProductSheet) {
        ProductEditorBottomSheet(
            initialProduct = editingProduct,
            defaultCode = editingProduct?.code ?: nextAutoProductCode(),
            onDismiss = { showProductSheet = false },
            onSave = { id, code, name, img, cost, retailPct, wholesalePct ->
                onSaveProduct(id, code, name, img, cost, retailPct, wholesalePct)
                showProductSheet = false
            }
        )
    }

    productToDelete?.let { prod ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Delete Product?") },
            text = { Text("Remove \"${prod.name}\" (${prod.code}) from your catalogue? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(prod.id)
                        productToDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_product")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBulkProfitDialog) {
        BulkProfitUpdateDialog(
            productCount = totalProductCount,
            onDismiss = { showBulkProfitDialog = false },
            onApply = { retailPct, wholesalePct ->
                onBulkUpdateProfit(retailPct, wholesalePct)
                showBulkProfitDialog = false
            }
        )
    }
}

@Composable
private fun ProductInventoryCard(
    product: ProductEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProductThumbnail(
                    imageBase64 = product.imageBase64,
                    productName = product.name,
                    size = 56.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = product.code,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Cost: ${FormatUtils.formatInr(product.costPrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_product_${product.code}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit ${product.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_product_${product.code}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete ${product.name}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "RETAIL (+${FormatUtils.formatPlainNumber(product.retailProfitPercent)}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = FormatUtils.formatInr(product.retailSellingPrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Profit: ${FormatUtils.formatInr(product.retailProfitAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "WHOLESALE (+${FormatUtils.formatPlainNumber(product.wholesaleProfitPercent)}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = FormatUtils.formatInr(product.wholesaleSellingPrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Profit: ${FormatUtils.formatInr(product.wholesaleProfitAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorBottomSheet(
    initialProduct: ProductEntity?,
    defaultCode: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        code: String,
        name: String,
        imageBase64: String,
        costPrice: Double,
        retailProfitPercent: Double,
        wholesaleProfitPercent: Double
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var code by remember { mutableStateOf(defaultCode) }
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var imageBase64 by remember { mutableStateOf(initialProduct?.imageBase64 ?: "") }
    var costText by remember {
        mutableStateOf(initialProduct?.let { FormatUtils.formatPlainNumber(it.costPrice) } ?: "")
    }
    var retailPctText by remember {
        mutableStateOf(initialProduct?.let { FormatUtils.formatPlainNumber(it.retailProfitPercent) } ?: "20")
    }
    var wholesalePctText by remember {
        mutableStateOf(initialProduct?.let { FormatUtils.formatPlainNumber(it.wholesaleProfitPercent) } ?: "10")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                ImageUtils.compressUriToBase64(context, uri, maxDimension = 200, quality = 80)
                    .onSuccess { b64 -> imageBase64 = b64 }
            }
        }
    }

    val costVal = costText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val retailPctVal = retailPctText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val wholesalePctVal = wholesalePctText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val calcRetail = ((costVal * (1.0 + retailPctVal / 100.0)) * 100.0).roundToLong() / 100.0
    val calcWholesale = ((costVal * (1.0 + wholesalePctVal / 100.0)) * 100.0).roundToLong() / 100.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialProduct == null) "Add New Product" else "Edit Product",
                style = MaterialTheme.typography.titleLarge
            )

            // Image Picker Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProductThumbnail(
                    imageBase64 = imageBase64,
                    productName = name.ifBlank { code },
                    size = 68.dp,
                    cornerRadius = 14.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("pick_product_image_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageBase64.isBlank()) "Upload Photo (200px)" else "Change Photo")
                    }
                    if (imageBase64.isNotBlank()) {
                        TextButton(onClick = { imageBase64 = "" }) {
                            Text("Remove Photo", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("product_code_input")
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Cost Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("product_cost_input")
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product Name") },
                placeholder = { Text("e.g., Basmati Rice 5kg") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = retailPctText,
                    onValueChange = { retailPctText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Retail Profit (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_retail_pct_input")
                )
                OutlinedTextField(
                    value = wholesalePctText,
                    onValueChange = { wholesalePctText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Wholesale Profit (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_wholesale_pct_input")
                )
            }

            // Real-time Selling Price Calculation Preview
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Retail Selling Price", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = FormatUtils.formatInr(calcRetail),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Profit: ${FormatUtils.formatInr(calcRetail - costVal)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wholesale Selling Price", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = FormatUtils.formatInr(calcWholesale),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Profit: ${FormatUtils.formatInr(calcWholesale - costVal)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            validationError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        when {
                            code.isBlank() -> validationError = "Product code is required."
                            name.isBlank() -> validationError = "Product name is required."
                            costText.toDoubleOrNull() == null -> validationError = "Enter a valid cost price."
                            else -> onSave(
                                initialProduct?.id ?: 0L,
                                code,
                                name,
                                imageBase64,
                                costVal,
                                retailPctVal,
                                wholesalePctVal
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_product_button")
                ) {
                    Text("Save Product")
                }
            }
        }
    }
}

@Composable
private fun BulkProfitUpdateDialog(
    productCount: Int,
    onDismiss: () -> Unit,
    onApply: (Double?, Double?) -> Unit
) {
    var retailInput by remember { mutableStateOf("") }
    var wholesaleInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bulk Update Profit %") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Update Retail and/or Wholesale profit percentage across all $productCount products. Leave a field blank to keep its existing percentage.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = retailInput,
                    onValueChange = { retailInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("New Retail Profit (%)") },
                    placeholder = { Text("Optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_retail_pct_input")
                )
                OutlinedTextField(
                    value = wholesaleInput,
                    onValueChange = { wholesaleInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("New Wholesale Profit (%)") },
                    placeholder = { Text("Optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_wholesale_pct_input")
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val r = retailInput.toDoubleOrNull()
                    val w = wholesaleInput.toDoubleOrNull()
                    if (r == null && w == null) {
                        errorMsg = "Enter at least one profit percentage."
                    } else {
                        onApply(r, w)
                    }
                },
                modifier = Modifier.testTag("confirm_bulk_profit_button")
            ) {
                Text("Apply to All")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
