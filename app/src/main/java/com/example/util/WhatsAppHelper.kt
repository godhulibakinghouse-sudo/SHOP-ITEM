package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

object WhatsAppHelper {

    fun formatBillMessage(snapshot: BillSnapshot): String {
        val shopName = snapshot.shopSettings.shopName.ifBlank { "My Shop" }
        val docLabel = if (snapshot.documentType == DocumentType.QUOTATION) "Quotation" else "Bill"
        val sb = StringBuilder()
        sb.appendLine("*$shopName* ($docLabel)")
        if (snapshot.shopSettings.phone.isNotBlank()) {
            sb.appendLine("Ph: ${snapshot.shopSettings.phone}")
        }
        sb.appendLine("Date: ${FormatUtils.formatDateOnly(snapshot.billDateMillis)} | Ref: ${snapshot.billReference}")
        if (snapshot.customerName.isNotBlank()) {
            sb.appendLine("Customer: ${snapshot.customerName}")
        }
        sb.appendLine("------------------------")
        snapshot.items.forEachIndexed { idx, item ->
            val unit = FormatUtils.formatInr(item.unitPrice(snapshot.priceMode))
            val total = FormatUtils.formatInr(item.lineTotal(snapshot.priceMode))
            sb.appendLine("${idx + 1}. ${item.product.name} (${item.quantity} x $unit) = $total")
        }
        sb.appendLine("------------------------")
        sb.appendLine("Subtotal: ${FormatUtils.formatInr(snapshot.subtotal)}")
        if (snapshot.discountAmount > 0.0) {
            sb.appendLine("Discount: -${FormatUtils.formatInr(snapshot.discountAmount)}")
        }
        sb.appendLine("*Grand Total: ${FormatUtils.formatInr(snapshot.grandTotal)}*")
        sb.append("Thank you for your business!")
        return sb.toString()
    }

    fun normalizeIndianWhatsAppDigits(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.isEmpty() -> ""
            digits.length == 10 -> "91$digits"
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun openWhatsAppWithBill(context: Context, snapshot: BillSnapshot): Result<Unit> {
        return runCatching {
            val message = formatBillMessage(snapshot)
            val encoded = URLEncoder.encode(message, "UTF-8")
            val phoneDigits = normalizeIndianWhatsAppDigits(snapshot.customerWhatsApp)
            val url = if (phoneDigits.isNotEmpty()) {
                "https://wa.me/$phoneDigits?text=$encoded"
            } else {
                "https://wa.me/?text=$encoded"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun shareReceiptFile(context: Context, uri: Uri, mimeType: String, caption: String): Result<Unit> {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Bill").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
