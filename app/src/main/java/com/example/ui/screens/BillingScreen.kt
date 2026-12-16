package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.data.local.ShopSettingsEntity
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.BillingUiState
import com.example.util.BillLineItem
import com.example.util.DiscountType
import com.example.util.DocumentType
import com.example.util.FormatUtils
import com.example.util.PriceMode

@Composable
fun BillingScreen(
    billingState: BillingUiState,
    autocompleteMatches: List<ProductEntity>,
    shopSettings: ShopSettingsEntity,
    totalProductCount: Int,
    onSetDocumentType: (DocumentType) -> Unit,
    onSetPriceMode: (PriceMode) -> Unit,
    onSetCustomerName: (String) -> Unit,
    onSetCustomerWhatsApp: (String) -> Unit,
    onSetDiscountInput: (String) -> Unit,
    onSetDiscountType: (DiscountType) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onAddProduct: (ProductEntity) -> Unit,
    onUpdateItemQty: (Long, Int) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onClearBill: () -> Unit,
    onOpenPreview: () -> Unit,
    onDownloadPng: () -> Unit,
    onDownloadPdf: () -> Unit,
    onSendWhatsApp: () -> Unit,
    onNavigateToProducts: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingQtyItem by remember { mutableStateOf<BillLineItem?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Document & Price Mode Controls
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = shopSettings.shopName.ifBlank { "My Shop" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (billingState.items.isNotEmpty()) {
                            TextButton(
                                onClick = onClearBill,
                                modifier = Modifier.testTag("clear_bill_button")
                            ) {
                                Text("Clear Bill", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    SegmentedOptionRow(
                        options = listOf(
                            PriceMode.RETAIL to "Retail Price",
                            PriceMode.WHOLESALE to "Wholesale Price"
                        ),
                        selected = billingState.priceMode,
                        onSelect = onSetPriceMode,
                        testTagPrefix = "price_mode_toggle"
                    )

                    SegmentedOptionRow(
                        options = listOf(
                            DocumentType.BILL to "Bill / Invoice",
                            DocumentType.QUOTATION to "Quotation"
                        ),
                        selected = billingState.documentType,
                        onSelect = onSetDocumentType,
                        testTagPrefix = "doc_type_toggle"
                    )
                }
            }
        }

        // 2. Customer Info & Discount Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Customer & Discount",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = billingState.customerName,
                        onValueChange = onSetCustomerName,
                        label = { Text("Customer Name") },
                        placeholder = { Text("Walk-in Customer") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = billingState.customerWhatsApp,
                            onValueChange = onSetCustomerWhatsApp,
                            label = { Text("WhatsApp (+91)") },
                            placeholder = { Text("9876543210") },
                            prefix = { Text("+91 ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("customer_whatsapp_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = billingState.discountInputText,
                            onValueChange = onSetDiscountInput,
                            label = { Text("Discount") },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("discount_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    SegmentedOptionRow(
                        options = listOf(
                            DiscountType.FLAT to "₹ Flat Discount",
                            DiscountType.PERCENT to "% Percentage Discount"
                        ),
                        selected = billingState.discountType,
                        onSelect = onSetDiscountType,
                        testTagPrefix = "discount_type_toggle"
                    )
                }
            }
        }

        // 3. Prominent Live Autocomplete Product Search
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = billingState.searchQuery,
                    onValueChange = onSetSearchQuery,
                    label = { Text("Add Item to Bill") },
                    placeholder = { Text("Type product name or code...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Search products")
                    },
                    trailingIcon = {
                        if (billingState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSetSearchQuery("") },
                                modifier = Modifier.testTag("clear_bill_search")
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_product_search_input")
                )

                // Instant Floating Dropdown List
                AnimatedVisibility(visible = billingState.searchQuery.isNotBlank()) {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (autocompleteMatches.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (totalProductCount == 0) {
                                        "No products in catalogue yet."
                                    } else {
                                        "No matching products for \"${billingState.searchQuery}\""
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (totalProductCount == 0) {
                                    TextButton(onClick = onNavigateToProducts) {
                                        Text("Go to Products Tab to Add Items")
                                    }
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                autocompleteMatches.forEachIndexed { idx, product ->
                                    val activePrice = if (billingState.priceMode == PriceMode.RETAIL) {
                                        product.retailSellingPrice
                                    } else {
                                        product.wholesaleSellingPrice
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onAddProduct(product) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("autocomplete_item_${product.code}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ProductThumbnail(
                                            imageBase64 = product.imageBase64,
                                            productName = product.name,
                                            size = 44.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = product.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = product.code,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = MonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = FormatUtils.formatInr(activePrice),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    if (idx < autocompleteMatches.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Itemized Bill Section
        if (billingState.items.isEmpty()) {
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
                            imageVector = Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Your bill is empty",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (totalProductCount == 0) {
                                "Add products in the Products tab first, then search above to build a bill or quotation."
                            } else {
                                "Start typing a product name or code in the search box above to add items instantly."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (totalProductCount == 0) {
                            Button(
                                onClick = onNavigateToProducts,
                                modifier = Modifier.testTag("empty_bill_go_products")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Products")
                            }
                        }
                    }
                }
            }
        } else {
            items(billingState.items, key = { it.product.id }) { lineItem ->
                BillLineItemCard(
                    item = lineItem,
                    priceMode = billingState.priceMode,
                    onDecrement = { onUpdateItemQty(lineItem.product.id, lineItem.quantity - 1) },
                    onIncrement = { onUpdateItemQty(lineItem.product.id, lineItem.quantity + 1) },
                    onEditQty = { editingQtyItem = lineItem },
                    onRemove = { onRemoveItem(lineItem.product.id) }
                )
            }

            // 5. Totals & Offline Export / WhatsApp Actions
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal (${billingState.items.sumOf { it.quantity }} items)", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = FormatUtils.formatInr(billingState.subtotal),
                                style = MaterialTheme.typography.bodyLarge,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (billingState.discountAmount > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val discTag = if (billingState.discountType == DiscountType.PERCENT) {
                                    "Discount (${FormatUtils.formatPlainNumber(billingState.discountInputValue)}%)"
                                } else {
                                    "Discount"
                                }
                                Text(discTag, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "-${FormatUtils.formatInr(billingState.discountAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Grand Total",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = FormatUtils.formatInr(billingState.grandTotal),
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = onOpenPreview,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_customer_preview"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Customer Preview (Hide Cost)", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDownloadPng,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("bill_download_png"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PNG")
                            }
                            OutlinedButton(
                                onClick = onDownloadPdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("bill_download_pdf"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF")
                            }
                        }

                        Button(
                            onClick = onSendWhatsApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("bill_send_whatsapp"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0D7A5F),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send via WhatsApp", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    editingQtyItem?.let { item ->
        var qtyInput by remember(item.product.id) { mutableStateOf(item.quantity.toString()) }
        AlertDialog(
            onDismissRequest = { editingQtyItem = null },
            title = { Text("Update Quantity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.product.name, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = qtyInput.toIntOrNull() ?: item.quantity
                    onUpdateItemQty(item.product.id, parsed)
                    editingQtyItem = null
                }) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingQtyItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BillLineItemCard(
    item: BillLineItem,
    priceMode: PriceMode,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onEditQty: () -> Unit,
    onRemove: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProductThumbnail(
                    imageBase64 = item.product.imageBase64,
                    productName = item.product.name,
                    size = 48.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.product.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.product.code} • Rate: ${FormatUtils.formatInr(item.unitPrice(priceMode))}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_bill_item_${item.product.code}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove item",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("dec_qty_${item.product.code}")
                    ) {
                        IconButton(onClick = onDecrement) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease quantity",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clickable(onClick = onEditQty)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${item.quantity}",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("inc_qty_${item.product.code}")
                    ) {
                        IconButton(onClick = onIncrement) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase quantity",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = FormatUtils.formatInr(item.lineTotal(priceMode)),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
