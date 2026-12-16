package com.example.util

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfPrintHelper {

    private const val PAGE_WIDTH = 595 // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842

    fun printOrSaveAsPdf(activity: Activity, snapshot: BillSnapshot) {
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "${snapshot.shopSettings.shopName.ifBlank { "ShopBill" }}_${snapshot.billReference}"
        val adapter = object : PrintDocumentAdapter() {
            private var pdfDocument: PrintedPdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                pdfDocument = PrintedPdfDocument(activity, newAttributes)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = pdfDocument ?: return
                try {
                    drawSnapshotToPdfDocument(doc, snapshot, PAGE_WIDTH, PAGE_HEIGHT)
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                    pdfDocument = null
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    suspend fun savePdfToDownloads(
        context: Context,
        snapshot: BillSnapshot,
        fileName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            try {
                drawSnapshotToPdfDocument(doc, snapshot, PAGE_WIDTH, PAGE_HEIGHT)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ShopBill")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("Could not create PDF entry")
                    resolver.openOutputStream(uri)?.use { out ->
                        doc.writeTo(out)
                    } ?: throw IllegalStateException("Could not open PDF stream")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    uri
                } else {
                    val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
                    val file = File(dir, fileName)
                    FileOutputStream(file).use { out -> doc.writeTo(out) }
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            } finally {
                doc.close()
            }
        }
    }

    private fun drawSnapshotToPdfDocument(
        doc: PdfDocument,
        snapshot: BillSnapshot,
        pageW: Int,
        pageH: Int
    ) {
        val margin = 36f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
        }
        val bodyBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = TextPaint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = TextPaint(bodyBold).apply { textAlign = Paint.Align.RIGHT }
        val divider = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val accent = Paint().apply { color = Color.parseColor("#0F4E5F") }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = margin

        // Header on first page
        canvas.drawRect(0f, 0f, pageW.toFloat(), 8f, accent)
        y = 32f
        val logo = ImageUtils.decodeBase64ToBitmap(snapshot.shopSettings.logoBase64)
        var xStart = margin
        if (logo != null) {
            val rect = RectF(margin, y, margin + 52f, y + 52f)
            canvas.drawBitmap(logo, null, rect, null)
            xStart = margin + 64f
        }
        val shopName = snapshot.shopSettings.shopName.ifBlank { "My Shop" }
        canvas.drawText(shopName, xStart, y + 18f, titlePaint)
        var hy = y + 34f
        if (snapshot.shopSettings.address.isNotBlank()) {
            canvas.drawText(snapshot.shopSettings.address, xStart, hy, subPaint)
            hy += 14f
        }
        if (snapshot.shopSettings.phone.isNotBlank()) {
            canvas.drawText("Phone / WhatsApp: ${snapshot.shopSettings.phone}", xStart, hy, subPaint)
            hy += 14f
        }

        val docTitle = if (snapshot.documentType == DocumentType.QUOTATION) "QUOTATION" else "BILL / INVOICE"
        val docBadge = TextPaint(bodyBold).apply {
            color = Color.parseColor("#0F4E5F")
            textAlign = Paint.Align.RIGHT
            textSize = 13f
        }
        canvas.drawText(docTitle, pageW - margin, y + 18f, docBadge)
        canvas.drawText(FormatUtils.formatDateOnly(snapshot.billDateMillis), pageW - margin, y + 34f, TextPaint(subPaint).apply { textAlign = Paint.Align.RIGHT })
        canvas.drawText(snapshot.billReference, pageW - margin, y + 48f, TextPaint(subPaint).apply { textAlign = Paint.Align.RIGHT })

        y = maxOf(y + 62f, hy + 10f)
        canvas.drawLine(margin, y, pageW - margin, y, divider)
        y += 18f

        val cust = snapshot.customerName.ifBlank { "Walk-in Customer" }
        canvas.drawText("Billed To: $cust", margin, y, bodyBold)
        if (snapshot.customerWhatsApp.isNotBlank()) {
            canvas.drawText("WhatsApp: ${snapshot.customerWhatsApp}", margin, y + 14f, subPaint)
        }
        canvas.drawText("Pricing: ${snapshot.priceMode.label}", pageW - margin, y, TextPaint(subPaint).apply { textAlign = Paint.Align.RIGHT })
        y += 30f

        fun drawTableHeader(atY: Float): Float {
            canvas.drawRect(margin, atY, pageW - margin, atY + 22f, accent)
            val th = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val thRight = TextPaint(th).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText("PRODUCT", margin + 8f, atY + 15f, th)
            canvas.drawText("QTY", pageW - margin - 170f, atY + 15f, thRight)
            canvas.drawText("PRICE", pageW - margin - 90f, atY + 15f, thRight)
            canvas.drawText("TOTAL", pageW - margin - 8f, atY + 15f, thRight)
            return atY + 30f
        }

        y = drawTableHeader(y)

        snapshot.items.forEach { item ->
            val nameLayout = StaticLayout.Builder
                .obtain(item.product.name, 0, item.product.name.length, bodyBold, 250)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            val rowH = maxOf(34f, nameLayout.height + 18f)

            if (y + rowH > pageH - 120f) {
                doc.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = drawTableHeader(margin)
            }

            val thumb = ImageUtils.decodeBase64ToBitmap(item.product.imageBase64)
            var nameX = margin + 4f
            if (thumb != null) {
                val tRect = RectF(margin + 4f, y, margin + 28f, y + 24f)
                canvas.drawBitmap(thumb, null, tRect, null)
                nameX = margin + 34f
            }

            canvas.save()
            canvas.translate(nameX, y)
            nameLayout.draw(canvas)
            canvas.restore()
            canvas.drawText(item.product.code, nameX, y + nameLayout.height + 10f, TextPaint(subPaint).apply { textSize = 9f })

            canvas.drawText("${item.quantity}", pageW - margin - 170f, y + 14f, rightBold)
            canvas.drawText(FormatUtils.formatInr(item.unitPrice(snapshot.priceMode)), pageW - margin - 90f, y + 14f, rightPaint)
            canvas.drawText(FormatUtils.formatInr(item.lineTotal(snapshot.priceMode)), pageW - margin - 8f, y + 14f, rightBold)

            y += rowH
            canvas.drawLine(margin, y, pageW - margin, y, divider)
            y += 8f
        }

        // Totals
        if (y + 100f > pageH - margin) {
            doc.finishPage(page)
            pageNum++
            pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            page = doc.startPage(pageInfo)
            canvas = page.canvas
            y = margin
        }

        y += 12f
        val sumLabelX = pageW - margin - 210f
        canvas.drawText("Subtotal", sumLabelX, y, subPaint)
        canvas.drawText(FormatUtils.formatInr(snapshot.subtotal), pageW - margin - 8f, y, rightPaint)
        y += 18f

        if (snapshot.discountAmount > 0.0) {
            val dLabel = if (snapshot.discountType == DiscountType.PERCENT) {
                "Discount (${FormatUtils.formatPlainNumber(snapshot.discountInput)}%)"
            } else {
                "Discount"
            }
            canvas.drawText(dLabel, sumLabelX, y, subPaint)
            canvas.drawText("-${FormatUtils.formatInr(snapshot.discountAmount)}", pageW - margin - 8f, y, rightPaint)
            y += 18f
        }

        canvas.drawRect(sumLabelX - 10f, y - 4f, pageW - margin, y + 24f, accent)
        val whiteBold = TextPaint(bodyBold).apply {
            color = Color.WHITE
            textSize = 12f
        }
        val whiteRight = TextPaint(whiteBold).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Grand Total", sumLabelX, y + 14f, whiteBold)
        canvas.drawText(FormatUtils.formatInr(snapshot.grandTotal), pageW - margin - 8f, y + 14f, whiteRight)

        doc.finishPage(page)
    }
}
