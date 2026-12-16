package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReceiptRenderer {

    fun renderBillBitmap(snapshot: BillSnapshot): Bitmap {
        val width = 1080
        val pad = 56f
        val contentWidth = width - pad * 2

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 26f
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 28f
        }
        val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 26f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.RIGHT
        }
        val monoBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F4E5F")
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 2f
        }

        val shopName = snapshot.shopSettings.shopName.ifBlank { "My Shop" }
        val address = snapshot.shopSettings.address.trim()
        val phone = snapshot.shopSettings.phone.trim()

        // Pre-measure height dynamically
        var yMeasure = 70f
        yMeasure += 110f // shop header block
        if (address.isNotBlank()) yMeasure += 36f
        if (phone.isNotBlank()) yMeasure += 36f
        yMeasure += 48f // divider + spacing
        yMeasure += 130f // customer & doc info box
        yMeasure += 64f // table header
        snapshot.items.forEach { item ->
            val nameLayout = StaticLayout.Builder
                .obtain(item.product.name, 0, item.product.name.length, bodyBoldPaint, 420)
                .build()
            val rowH = maxOf(88f, nameLayout.height + 42f)
            yMeasure += rowH + 16f
        }
        yMeasure += 260f // totals + footer
        val height = yMeasure.toInt().coerceAtLeast(800)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        // Top accent bar
        canvas.drawRect(0f, 0f, width.toFloat(), 18f, accentPaint)

        var y = 64f
        val logoBitmap = ImageUtils.decodeBase64ToBitmap(snapshot.shopSettings.logoBase64)
        var textStartX = pad
        if (logoBitmap != null) {
            val logoSize = 112f
            val logoRect = RectF(pad, y, pad + logoSize, y + logoSize)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
            canvas.drawRoundRect(logoRect, 20f, 20f, bgPaint)
            canvas.drawBitmap(logoBitmap, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
            textStartX = pad + logoSize + 28f
        }

        canvas.drawText(shopName, textStartX, y + 42f, titlePaint)
        var headerTextY = y + 80f
        if (address.isNotBlank()) {
            canvas.drawText(address.take(62), textStartX, headerTextY, subtitlePaint)
            headerTextY += 36f
        }
        if (phone.isNotBlank()) {
            canvas.drawText("Ph / WhatsApp: $phone", textStartX, headerTextY, subtitlePaint)
            headerTextY += 36f
        }

        // Document badge on top right
        val badgeText = if (snapshot.documentType == DocumentType.QUOTATION) "QUOTATION" else "INVOICE / BILL"
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6F4F1") }
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F4E5F")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val badgeRect = RectF(width - pad - 220f, y, width - pad, y + 48f)
        canvas.drawRoundRect(badgeRect, 12f, 12f, badgePaint)
        canvas.drawText(badgeText, badgeRect.centerX(), badgeRect.centerY() + 8f, badgeTextPaint)

        y = maxOf(y + 124f, headerTextY + 16f)
        canvas.drawLine(pad, y, width - pad, y, dividerPaint)
        y += 28f

        // Customer & Meta card
        val metaRect = RectF(pad, y, width - pad, y + 110f)
        val metaBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        canvas.drawRoundRect(metaRect, 16f, 16f, metaBg)

        val custDisplay = snapshot.customerName.ifBlank { "Walk-in Customer" }
        canvas.drawText("CUSTOMER", pad + 24f, y + 34f, labelPaint)
        canvas.drawText(custDisplay.take(32), pad + 24f, y + 68f, bodyBoldPaint)
        if (snapshot.customerWhatsApp.isNotBlank()) {
            canvas.drawText("WhatsApp: ${snapshot.customerWhatsApp}", pad + 24f, y + 98f, subtitlePaint)
        }

        val rightAlignLabel = TextPaint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightAlignBody = TextPaint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("DATE & REF", width - pad - 24f, y + 34f, rightAlignLabel)
        canvas.drawText(FormatUtils.formatDateOnly(snapshot.billDateMillis), width - pad - 24f, y + 68f, rightAlignBody)
        canvas.drawText("${snapshot.billReference} • ${snapshot.priceMode.label}", width - pad - 24f, y + 98f, rightAlignBody)

        y += 138f

        // Table Header
        val thRect = RectF(pad, y, width - pad, y + 48f)
        val thBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F4E5F") }
        canvas.drawRoundRect(thRect, 10f, 10f, thBg)

        val thTextLeft = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val thTextRight = TextPaint(thTextLeft).apply { textAlign = Paint.Align.RIGHT }
        val thTextCenter = TextPaint(thTextLeft).apply { textAlign = Paint.Align.CENTER }

        canvas.drawText("ITEM", pad + 18f, y + 32f, thTextLeft)
        canvas.drawText("QTY", pad + 560f, y + 32f, thTextCenter)
        canvas.drawText("RATE", pad + 735f, y + 32f, thTextRight)
        canvas.drawText("TOTAL", width - pad - 18f, y + 32f, thTextRight)

        y += 62f

        // Items
        snapshot.items.forEach { item ->
            val nameLayout = StaticLayout.Builder
                .obtain(item.product.name, 0, item.product.name.length, bodyBoldPaint, 400)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            val rowH = maxOf(84f, nameLayout.height + 40f)

            val thumbBitmap = ImageUtils.decodeBase64ToBitmap(item.product.imageBase64)
            val thumbSize = 64f
            val thumbRect = RectF(pad + 10f, y + 6f, pad + 10f + thumbSize, y + 6f + thumbSize)
            val thumbBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
            canvas.drawRoundRect(thumbRect, 10f, 10f, thumbBg)
            if (thumbBitmap != null) {
                canvas.drawBitmap(thumbBitmap, null, thumbRect, Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                val pPaint = TextPaint(labelPaint).apply {
                    textAlign = Paint.Align.CENTER
                    textSize = 20f
                }
                val initials = item.product.name.take(2).uppercase()
                canvas.drawText(initials, thumbRect.centerX(), thumbRect.centerY() + 7f, pPaint)
            }

            canvas.save()
            canvas.translate(pad + 92f, y + 8f)
            nameLayout.draw(canvas)
            canvas.restore()

            canvas.drawText(item.product.code, pad + 92f, y + 16f + nameLayout.height + 18f, subtitlePaint)

            val qtyPaint = TextPaint(bodyBoldPaint).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText("${item.quantity}", pad + 560f, y + 40f, qtyPaint)

            val unitRate = FormatUtils.formatInr(item.unitPrice(snapshot.priceMode))
            val lineTotal = FormatUtils.formatInr(item.lineTotal(snapshot.priceMode))
            canvas.drawText(unitRate, pad + 735f, y + 40f, monoPaint)
            canvas.drawText(lineTotal, width - pad - 18f, y + 40f, monoBoldPaint)

            y += rowH
            canvas.drawLine(pad, y, width - pad, y, dividerPaint)
            y += 14f
        }

        // Totals Block
        y += 14f
        val totalsLeftX = width - pad - 440f
        canvas.drawText("Subtotal", totalsLeftX, y + 28f, subtitlePaint)
        canvas.drawText(FormatUtils.formatInr(snapshot.subtotal), width - pad - 18f, y + 28f, monoPaint)
        y += 42f

        if (snapshot.discountAmount > 0.0) {
            val discLabel = if (snapshot.discountType == DiscountType.PERCENT) {
                "Discount (${FormatUtils.formatPlainNumber(snapshot.discountInput)}%)"
            } else {
                "Discount"
            }
            val discPaint = TextPaint(monoPaint).apply { color = Color.parseColor("#B45309") }
            canvas.drawText(discLabel, totalsLeftX, y + 28f, subtitlePaint)
            canvas.drawText("-${FormatUtils.formatInr(snapshot.discountAmount)}", width - pad - 18f, y + 28f, discPaint)
            y += 44f
        }

        val grandRect = RectF(totalsLeftX - 20f, y + 4f, width - pad, y + 74f)
        canvas.drawRoundRect(grandRect, 14f, 14f, accentPaint)
        val grandLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val grandValuePaint = TextPaint(grandLabelPaint).apply {
            textSize = 32f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Grand Total", totalsLeftX, y + 49f, grandLabelPaint)
        canvas.drawText(FormatUtils.formatInr(snapshot.grandTotal), width - pad - 18f, y + 50f, grandValuePaint)

        y += 116f
        val footerPaint = TextPaint(subtitlePaint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 22f
        }
        canvas.drawText("Thank you for your business!", width / 2f, y, footerPaint)

        return bitmap
    }

    suspend fun saveBitmapToPictures(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ShopBill")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create MediaStore entry")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: throw IllegalStateException("Could not open output stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                saveBitmapToCacheAndGetUri(context, bitmap, fileName)
            }
        }
    }

    suspend fun saveBitmapToCacheAndGetUri(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
