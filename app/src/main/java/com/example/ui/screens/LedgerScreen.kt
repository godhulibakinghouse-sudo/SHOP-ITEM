package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PurchaseEntryEntity
import com.example.data.local.SaleEntryEntity
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.LedgerFilterState
import com.example.ui.viewmodel.LedgerPeriodFilter
import com.example.ui.viewmodel.LedgerSummary
import com.example.util.FormatUtils

private enum class LedgerSubTab(val label: String) {
    PURCHASES("Purchases (Buy)"),
    SALES("Sales (Sell)")
}

@Composable
fun LedgerScreen(
    filterState: LedgerFilterState,
    summary: LedgerSummary,
    purchases: List<PurchaseEntryEntity>,
    sales: List<SaleEntryEntity>,
    productSuggestions: List<String>,
    supplierSuggestions: List<String>,
    onSelectPeriod: (LedgerPeriodFilter) -> Unit,
    onSetCustomRange: (String, String) -> Unit,
    onPurchaseSearchChange: (String) -> Unit,
    onSaleSearchChange: (String) -> Unit,
    onSavePurchase: (
        existingId: Long,
        productName: String,
        supplierName: String,
        purchaseDate: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        totalCost: Double,
        note: String
    ) -> Unit,
    onDeletePurchase: (Long) -> Unit,
    onSaveSale: (
        existingId: Long,
        productName: String,
        saleDate: String,
        quantitySold: Double?,
        totalSaleAmount: Double,
        customerOrNote: String
    ) -> Unit,
    onDeleteSale: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableStateOf(LedgerSubTab.PURCHASES) }
    var showPurchaseSheet by remember { mutableStateOf(false) }
    var editingPurchase by remember { mutableStateOf<PurchaseEntryEntity?>(null) }
    var purchaseToDelete by remember { mutableStateOf<PurchaseEntryEntity?>(null) }

    var showSaleSheet by remember { mutableStateOf(false) }
    var editingSale by remember { mutableStateOf<SaleEntryEntity?>(null) }
    var saleToDelete by remember { mutableStateOf<SaleEntryEntity?>(null) }

    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Period Filter + Summary Cards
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
                        text = "Summary Period",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LedgerPeriodFilter.entries.forEach { period ->
                            FilterChip(
                                selected = filterState.period == period,
                                onClick = { onSelectPeriod(period) },
                                label = { Text(period.label) },
                                modifier = Modifier.testTag("ledger_period_${period.name.lowercase()}")
                            )
                        }
                    }

                    if (filterState.period == LedgerPeriodFilter.CUSTOM) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = filterState.customStartDate,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("From") },
                                trailingIcon = {
                                    IconButton(onClick = { pickingStartDate = true }) {
                                        Icon(Icons.Default.CalendarToday, contentDescription = "Pick start date")
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { pickingStartDate = true }
                            )
                            OutlinedTextField(
                                value = filterState.customEndDate,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("To") },
                                trailingIcon = {
                                    IconButton(onClick = { pickingEndDate = true }) {
                                        Icon(Icons.Default.CalendarToday, contentDescription = "Pick end date")
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { pickingEndDate = true }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatCard(
                            title = "Total Purchase",
                            amount = FormatUtils.formatInr(summary.totalPurchases),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatCard(
                            title = "Total Sales",
                            amount = FormatUtils.formatInr(summary.totalSales),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val netPositive = summary.netDifference >= 0.0
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (netPositive) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Net Difference (Sales - Purchases)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (netPositive) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                )
                                Text(
                                    text = if (netPositive) "Net Surplus / Profit" else "Net Deficit / Stock Invested",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (netPositive) {
                                        MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                    }
                                )
                            }
                            Text(
                                text = (if (summary.netDifference < 0) "-" else "") +
                                    FormatUtils.formatInr(kotlin.math.abs(summary.netDifference)),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (netPositive) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. Sub-Tab Switcher + Add Action + Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SegmentedOptionRow(
                    options = listOf(
                        LedgerSubTab.PURCHASES to "Purchases (${purchases.size})",
                        LedgerSubTab.SALES to "Sales (${sales.size})"
                    ),
                    selected = activeSubTab,
                    onSelect = { activeSubTab = it },
                    testTagPrefix = "ledger_subtab"
                )

                if (activeSubTab == LedgerSubTab.PURCHASES) {
                    Button(
                        onClick = {
                            editingPurchase = null
                            showPurchaseSheet = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_purchase_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Purchase Entry", fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = filterState.purchaseSearch,
                        onValueChange = onPurchaseSearchChange,
                        label = { Text("Search Purchases") },
                        placeholder = { Text("Filter by product, supplier, or note...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search purchases") },
                        trailingIcon = {
                            if (filterState.purchaseSearch.isNotEmpty()) {
                                IconButton(onClick = { onPurchaseSearchChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("purchase_search_input")
                    )
                } else {
                    Button(
                        onClick = {
                            editingSale = null
                            showSaleSheet = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_sale_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0D7A5F),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Sale Amount", fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = filterState.saleSearch,
                        onValueChange = onSaleSearchChange,
                        label = { Text("Search Sales") },
                        placeholder = { Text("Filter by product or customer...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search sales") },
                        trailingIcon = {
                            if (filterState.saleSearch.isNotEmpty()) {
                                IconButton(onClick = { onSaleSearchChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sale_search_input")
                    )
                }
            }
        }

        // 3. History Cards
        if (activeSubTab == LedgerSubTab.PURCHASES) {
            if (purchases.isEmpty()) {
                item {
                    LedgerEmptyCard(
                        title = "No purchase entries for this period",
                        subtitle = "Tap \"Add Purchase Entry\" above to log stock bought from suppliers."
                    )
                }
            } else {
                items(purchases, key = { "p_${it.id}" }) { entry ->
                    PurchaseHistoryCard(
                        entry = entry,
                        onEdit = {
                            editingPurchase = entry
                            showPurchaseSheet = true
                        },
                        onDelete = { purchaseToDelete = entry }
                    )
                }
            }
        } else {
            if (sales.isEmpty()) {
                item {
                    LedgerEmptyCard(
                        title = "No sales recorded for this period",
                        subtitle = "Tap \"Record Sale Amount\" above to log product sales and track net difference."
                    )
                }
            } else {
                items(sales, key = { "s_${it.id}" }) { entry ->
                    SaleHistoryCard(
                        entry = entry,
                        onEdit = {
                            editingSale = entry
                            showSaleSheet = true
                        },
                        onDelete = { saleToDelete = entry }
                    )
                }
            }
        }
    }

    if (showPurchaseSheet) {
        PurchaseEntryBottomSheet(
            initialEntry = editingPurchase,
            productSuggestions = productSuggestions,
            supplierSuggestions = supplierSuggestions,
            onDismiss = { showPurchaseSheet = false },
            onSave = { id, prod, sup, date, qty, unit, unitP, tot, note ->
                onSavePurchase(id, prod, sup, date, qty, unit, unitP, tot, note)
                showPurchaseSheet = false
            }
        )
    }

    if (showSaleSheet) {
        SaleEntryBottomSheet(
            initialEntry = editingSale,
            productSuggestions = productSuggestions,
            onDismiss = { showSaleSheet = false },
            onSave = { id, prod, date, qty, tot, custNote ->
                onSaveSale(id, prod, date, qty, tot, custNote)
                showSaleSheet = false
            }
        )
    }

    purchaseToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { purchaseToDelete = null },
            title = { Text("Delete Purchase Entry?") },
            text = { Text("Remove \"${item.productName}\" (${FormatUtils.formatInr(item.totalCost)}) from purchase history?") },
            confirmButton = {
                Button(onClick = {
                    onDeletePurchase(item.id)
                    purchaseToDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { purchaseToDelete = null }) { Text("Cancel") }
            }
        )
    }

    saleToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { saleToDelete = null },
            title = { Text("Delete Sale Entry?") },
            text = { Text("Remove \"${item.productName}\" (${FormatUtils.formatInr(item.totalSaleAmount)}) from sales history?") },
            confirmButton = {
                Button(onClick = {
                    onDeleteSale(item.id)
                    saleToDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { saleToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (pickingStartDate) {
        LedgerDatePickerDialog(
            initialIsoDate = filterState.customStartDate,
            onDismiss = { pickingStartDate = false },
            onDateSelected = {
                onSetCustomRange(it, filterState.customEndDate)
                pickingStartDate = false
            }
        )
    }

    if (pickingEndDate) {
        LedgerDatePickerDialog(
            initialIsoDate = filterState.customEndDate,
            onDismiss = { pickingEndDate = false },
            onDateSelected = {
                onSetCustomRange(filterState.customStartDate, it)
                pickingEndDate = false
            }
        )
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    amount: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun PurchaseHistoryCard(
    entry: PurchaseEntryEntity,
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.productName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Supplier: ${entry.supplierName} • ${entry.purchaseDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit purchase",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete purchase",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${FormatUtils.formatPlainNumber(entry.quantity)} ${entry.unit} @ ${FormatUtils.formatInr(entry.unitPrice)}/${entry.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = FormatUtils.formatInr(entry.totalCost),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (entry.note.isNotBlank()) {
                Text(
                    text = "Note: ${entry.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SaleHistoryCard(
    entry: SaleEntryEntity,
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.productName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val qtyText = entry.quantitySold?.let { " • Qty: ${FormatUtils.formatPlainNumber(it)}" } ?: ""
                    Text(
                        text = "Date: ${entry.saleDate}$qtyText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit sale",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete sale",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.customerOrNote.ifBlank { "Direct Sale" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = FormatUtils.formatInr(entry.totalSaleAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun LedgerEmptyCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                modifier = Modifier.size(44.dp)
            )
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
