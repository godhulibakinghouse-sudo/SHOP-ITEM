package com.example.util

import com.example.data.local.ProductEntity
import com.example.data.local.ShopSettingsEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class PriceMode(val label: String) {
    RETAIL("Retail Price"),
    WHOLESALE("Wholesale Price")
}

enum class DiscountType(val label: String) {
    FLAT("₹"),
    PERCENT("%")
}

enum class DocumentType(val label: String) {
    BILL("Bill / Invoice"),
    QUOTATION("Quotation / Estimate")
}

data class BillLineItem(
    val product: ProductEntity,
    val quantity: Int
) {
    fun unitPrice(mode: PriceMode): Double = when (mode) {
        PriceMode.RETAIL -> product.retailSellingPrice
        PriceMode.WHOLESALE -> product.wholesaleSellingPrice
    }

    fun lineTotal(mode: PriceMode): Double =
        ((unitPrice(mode) * quantity) * 100.0).roundToLong() / 100.0
}

data class BillSnapshot(
    val shopSettings: ShopSettingsEntity,
    val documentType: DocumentType,
    val priceMode: PriceMode,
    val customerName: String,
    val customerWhatsApp: String,
    val items: List<BillLineItem>,
    val discountInput: Double,
    val discountType: DiscountType,
    val billDateMillis: Long = System.currentTimeMillis(),
    val billReference: String = generateBillRef()
) {
    val subtotal: Double
        get() = ((items.sumOf { it.lineTotal(priceMode) }) * 100.0).roundToLong() / 100.0

    val discountAmount: Double
        get() {
            val raw = when (discountType) {
                DiscountType.FLAT -> discountInput
                DiscountType.PERCENT -> subtotal * (discountInput / 100.0)
            }
            val clamped = raw.coerceIn(0.0, subtotal)
            return (clamped * 100.0).roundToLong() / 100.0
        }

    val grandTotal: Double
        get() = ((subtotal - discountAmount).coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0

    companion object {
        fun generateBillRef(): String {
            val stamp = SimpleDateFormat("yyMMdd-HHmm", Locale.US).format(Date())
            return "INV-$stamp"
        }
    }
}

object FormatUtils {
    private val inrFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
    }

    fun formatInr(amount: Double): String {
        val rounded = (amount * 100.0).roundToLong() / 100.0
        return inrFormat.format(rounded)
    }

    fun formatPlainNumber(amount: Double): String {
        val rounded = (amount * 100.0).roundToLong() / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded)
        }
    }

    fun formatDateTime(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))
    }

    fun nextProductCode(existingProducts: List<ProductEntity>): String {
        val maxNum = existingProducts.mapNotNull { prod ->
            val match = Regex("^PRD-(\\d+)$", RegexOption.IGNORE_CASE).find(prod.code.trim())
            match?.groupValues?.getOrNull(1)?.toIntOrNull()
        }.maxOrNull() ?: existingProducts.size
        val next = (maxNum + 1).coerceAtLeast(1)
        return String.format(Locale.US, "PRD-%03d", next)
    }
}
