package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PurchaseEntryEntity
import com.example.data.local.SaleEntryEntity
import com.example.ui.viewmodel.todayIsoDate
import com.example.util.FormatUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

private val UNIT_OPTIONS = listOf("pcs", "kg", "g", "packet", "box", "ltr", "dozen")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerDatePickerDialog(
    initialIsoDate: String,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    val initialMillis = remember(initialIsoDate) {
        runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.parse(initialIsoDate)?.time ?: System.currentTimeMillis()
        }.getOrElse { System.currentTimeMillis() }
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = pickerState.selectedDateMillis ?: initialMillis
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                onDateSelected(sdf.format(Date(millis)))
            }) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseEntryBottomSheet(
    initialEntry: PurchaseEntryEntity?,
    productSuggestions: List<String>,
    supplierSuggestions: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        productName: String,
        supplierName: String,
        purchaseDate: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        totalCost: Double,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var productName by remember { mutableStateOf(initialEntry?.productName ?: "") }
    var supplierName by remember { mutableStateOf(initialEntry?.supplierName ?: "") }
    var purchaseDate by remember { mutableStateOf(initialEntry?.purchaseDate ?: todayIsoDate()) }
    var quantityText by remember {
        mutableStateOf(initialEntry?.let { FormatUtils.formatPlainNumber(it.quantity) } ?: "1")
    }
    var selectedUnit by remember { mutableStateOf(initialEntry?.unit ?: "pcs") }
    var unitPriceText by remember {
        mutableStateOf(initialEntry?.let { FormatUtils.formatPlainNumber(it.unitPrice) } ?: "")
    }
    var totalCostText by remember {
        mutableStateOf(initialEntry?.let { FormatUtils.formatPlainNumber(it.totalCost) } ?: "")
    }
    var note by remember { mutableStateOf(initialEntry?.note ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val matchingProducts = remember(productName, productSuggestions) {
        val q = productName.trim().lowercase()
        if (q.isEmpty()) productSuggestions.take(6)
        else productSuggestions.filter { it.lowercase().contains(q) && !it.equals(productName.trim(), true) }.take(6)
    }

    val matchingSuppliers = remember(supplierName, supplierSuggestions) {
        val q = supplierName.trim().lowercase()
        if (q.isEmpty()) supplierSuggestions.take(5)
        else supplierSuggestions.filter { it.lowercase().contains(q) && !it.equals(supplierName.trim(), true) }.take(5)
    }

    fun recalcTotalFromQtyAndUnit(qtyStr: String, unitStr: String) {
        val q = qtyStr.toDoubleOrNull()
        val u = unitStr.toDoubleOrNull()
        if (q != null && u != null && q >= 0 && u >= 0) {
            val tot = ((q * u) * 100.0).roundToLong() / 100.0
            totalCostText = FormatUtils.formatPlainNumber(tot)
        }
    }

    fun recalcUnitFromQtyAndTotal(qtyStr: String, totStr: String) {
        val q = qtyStr.toDoubleOrNull()
        val t = totStr.toDoubleOrNull()
        if (q != null && t != null && q > 0 && t >= 0) {
            val u = ((t / q) * 100.0).roundToLong() / 100.0
            unitPriceText = FormatUtils.formatPlainNumber(u)
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (initialEntry == null) "Add Purchase Entry" else "Edit Purchase Entry",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = productName,
                onValueChange = { productName = it },
                label = { Text("Product Name *") },
                placeholder = { Text("Type or pick product name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("purchase_product_input")
            )

            if (matchingProducts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matchingProducts.forEach { s ->
                        SuggestionChip(
                            onClick = { productName = s },
                            label = { Text(s) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = supplierName,
                onValueChange = { supplierName = it },
                label = { Text("Supplier / Seller Name *") },
                placeholder = { Text("Who you bought from") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("purchase_supplier_input")
            )

            if (matchingSuppliers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matchingSuppliers.forEach { s ->
                        SuggestionChip(
                            onClick = { supplierName = s },
                            label = { Text(s) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = purchaseDate,
                onValueChange = {},
                readOnly = true,
                label = { Text("Purchase Date") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.CalendarToday, contentDescription = "Pick purchase date")
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .testTag("purchase_date_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        quantityText = cleaned
                        if (unitPriceText.isNotBlank()) {
                            recalcTotalFromQtyAndUnit(cleaned, unitPriceText)
                        } else if (totalCostText.isNotBlank()) {
                            recalcUnitFromQtyAndTotal(cleaned, totalCostText)
                        }
                    },
                    label = { Text("Quantity *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("purchase_qty_input")
                )

                OutlinedTextField(
                    value = selectedUnit,
                    onValueChange = { selectedUnit = it },
                    label = { Text("Unit") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("purchase_unit_input")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UNIT_OPTIONS.forEach { u ->
                    FilterChip(
                        selected = selectedUnit.equals(u, ignoreCase = true),
                        onClick = { selectedUnit = u },
                        label = { Text(u) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        unitPriceText = cleaned
                        recalcTotalFromQtyAndUnit(quantityText, cleaned)
                    },
                    label = { Text("Unit Cost (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("purchase_unit_price_input")
                )
                OutlinedTextField(
                    value = totalCostText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        totalCostText = cleaned
                        recalcUnitFromQtyAndTotal(quantityText, cleaned)
                    },
                    label = { Text("Total Cost (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("purchase_total_cost_input")
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("purchase_note_input")
            )

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(4.dp))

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
                        val qty = quantityText.toDoubleOrNull()
                        val tot = totalCostText.toDoubleOrNull()
                        val unitP = unitPriceText.toDoubleOrNull() ?: if (qty != null && qty > 0 && tot != null) tot / qty else 0.0
                        when {
                            productName.isBlank() -> validationError = "Product name is required."
                            supplierName.isBlank() -> validationError = "Supplier name is required."
                            qty == null || qty <= 0 -> validationError = "Enter a valid quantity."
                            tot == null || tot < 0 -> validationError = "Enter a valid total purchase cost."
                            else -> onSave(
                                initialEntry?.id ?: 0L,
                                productName,
                                supplierName,
                                purchaseDate,
                                qty,
                                selectedUnit,
                                ((unitP * 100.0).roundToLong() / 100.0),
                                ((tot * 100.0).roundToLong() / 100.0),
                                note
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_purchase_button")
                ) {
                    Text("Save Purchase")
                }
            }
        }
    }

    if (showDatePicker) {
        LedgerDatePickerDialog(
            initialIsoDate = purchaseDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                purchaseDate = it
                showDatePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaleEntryBottomSheet(
    initialEntry: SaleEntryEntity?,
    productSuggestions: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        productName: String,
        saleDate: String,
        quantitySold: Double?,
        totalSaleAmount: Double,
        customerOrNote: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var productName by remember { mutableStateOf(initialEntry?.productName ?: "") }
    var saleDate by remember { mutableStateOf(initialEntry?.saleDate ?: todayIsoDate()) }
    var quantityText by remember {
        mutableStateOf(initialEntry?.quantitySold?.let { FormatUtils.formatPlainNumber(it) } ?: "")
    }
    var totalSaleText by remember {
        mutableStateOf(initialEntry?.let { FormatUtils.formatPlainNumber(it.totalSaleAmount) } ?: "")
    }
    var customerOrNote by remember { mutableStateOf(initialEntry?.customerOrNote ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val matchingProducts = remember(productName, productSuggestions) {
        val q = productName.trim().lowercase()
        if (q.isEmpty()) productSuggestions.take(6)
        else productSuggestions.filter { it.lowercase().contains(q) && !it.equals(productName.trim(), true) }.take(6)
    }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (initialEntry == null) "Record Sale Entry" else "Edit Sale Entry",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = productName,
                onValueChange = { productName = it },
                label = { Text("Linked / Custom Product Name *") },
                placeholder = { Text("Select saved product or type custom") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sale_product_input")
            )

            if (matchingProducts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matchingProducts.forEach { s ->
                        SuggestionChip(
                            onClick = { productName = s },
                            label = { Text(s) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = saleDate,
                onValueChange = {},
                readOnly = true,
                label = { Text("Sale Date") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.CalendarToday, contentDescription = "Pick sale date")
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .testTag("sale_date_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Qty Sold (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sale_qty_input")
                )
                OutlinedTextField(
                    value = totalSaleText,
                    onValueChange = { totalSaleText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Total Sale (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sale_total_amount_input")
                )
            }

            OutlinedTextField(
                value = customerOrNote,
                onValueChange = { customerOrNote = it },
                label = { Text("Customer Name / Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sale_note_input")
            )

            validationError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(4.dp))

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
                        val total = totalSaleText.toDoubleOrNull()
                        val qty = quantityText.toDoubleOrNull()
                        when {
                            productName.isBlank() -> validationError = "Product name is required."
                            total == null || total < 0 -> validationError = "Enter a valid sale amount."
                            else -> onSave(
                                initialEntry?.id ?: 0L,
                                productName,
                                saleDate,
                                qty,
                                ((total * 100.0).roundToLong() / 100.0),
                                customerOrNote
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_sale_button")
                ) {
                    Text("Save Sale")
                }
            }
        }
    }

    if (showDatePicker) {
        LedgerDatePickerDialog(
            initialIsoDate = saleDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                saleDate = it
                showDatePicker = false
            }
        )
    }
}
