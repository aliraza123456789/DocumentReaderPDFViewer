package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.invoicemaker

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.pdf.alldocument.office.pdfreaderapp.core.database.InvoiceDocumentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object InvoicePdfGenerator {
    private const val PAGE_WIDTH = 595   // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842  // A4 height in points
    private const val MARGIN = 36f

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generatePdf(
        context: Context,
        document: InvoiceDocumentEntity,
        template: TemplateStyle
    ): File = withContext(Dispatchers.IO) {
        val items = runCatching {
            json.decodeFromString<List<InvoiceLineItem>>(document.lineItemsJson)
        }.getOrDefault(emptyList())

        val pdf = PdfDocument()
        val themeColorInt = parseColorSafe(document.customThemeColor ?: template.themeColor, 0xFF59C2BC.toInt())
        val textDarkInt = parseColorSafe(template.textBlackColor, 0xFF2C2D2F.toInt())
        val dividerInt = parseColorSafe(template.dividerColor, 0x33000000)

        val itemsPerFirstPage = 10
        val itemsPerNextPage = 18
        val chunks = mutableListOf<List<InvoiceLineItem>>()
        if (items.isEmpty()) {
            chunks.add(emptyList())
        } else {
            chunks.add(items.take(itemsPerFirstPage))
            var idx = itemsPerFirstPage
            while (idx < items.size) {
                chunks.add(items.subList(idx, (idx + itemsPerNextPage).coerceAtMost(items.size)))
                idx += itemsPerNextPage
            }
        }

        val totalPages = chunks.size
        chunks.forEachIndexed { pageIndex, pageItems ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdf.startPage(pageInfo)
            drawPage(
                context = context,
                canvas = page.canvas,
                document = document,
                template = template,
                pageItems = pageItems,
                pageNumber = pageIndex + 1,
                totalPages = totalPages,
                themeColor = themeColorInt,
                textDark = textDarkInt,
                dividerColor = dividerInt
            )
            pdf.finishPage(page)
        }

        val outFile = File(context.cacheDir, "${document.documentNumber.replace("[^A-Za-z0-9_-]".toRegex(), "_")}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        outFile
    }

    private fun drawPage(
        context: Context,
        canvas: Canvas,
        document: InvoiceDocumentEntity,
        template: TemplateStyle,
        pageItems: List<InvoiceLineItem>,
        pageNumber: Int,
        totalPages: Int,
        themeColor: Int,
        textDark: Int,
        dividerColor: Int
    ) {
        canvas.drawColor(Color.WHITE)
        val contentWidth = PAGE_WIDTH - 2 * MARGIN

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (template.style == 2 || template.style == 6 || template.style == 7) Color.WHITE else themeColor
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6E737B.toInt()
            textSize = 9f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerColor
            strokeWidth = 0.8f
        }
        val themePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColor
        }

        var y = MARGIN
        val docTitle = document.documentTitle.ifBlank { document.type.uppercase() }

        if (pageNumber == 1) {
            val logoBmp = decodeBitmapSafe(context, document.businessLogoPath)
            if (template.style == 2 || template.style == 6 || template.style == 7) {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, themePaint)
                var titleX = MARGIN
                if (logoBmp != null) {
                    canvas.drawBitmap(logoBmp, null, RectF(MARGIN, 24f, MARGIN + 48f, 72f), null)
                    titleX = MARGIN + 58f
                }
                canvas.drawText(docTitle, titleX, 56f, titlePaint)
                val numPaint = Paint(titlePaint).apply {
                    textSize = 11f
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("#${document.documentNumber}", PAGE_WIDTH - MARGIN, 52f, numPaint)
                y = 116f
            } else {
                var titleX = MARGIN
                if (logoBmp != null) {
                    canvas.drawBitmap(logoBmp, null, RectF(MARGIN, y - 4f, MARGIN + 40f, y + 36f), null)
                    titleX = MARGIN + 50f
                }
                canvas.drawText(docTitle, titleX, y + 20f, titlePaint)
                val numPaint = Paint(boldPaint).apply {
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("#${document.documentNumber}", PAGE_WIDTH - MARGIN, y + 18f, numPaint)
                y += 42f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, Paint().apply {
                    color = themeColor
                    strokeWidth = 2f
                })
                y += 16f
            }

            // Business & Client columns
            val colMid = MARGIN + contentWidth * 0.52f
            var yLeft = y
            var yRight = y

            canvas.drawText("FROM", MARGIN, yLeft, mutedPaint); yLeft += 14f
            canvas.drawText(document.businessName.ifBlank { "My Business" }, MARGIN, yLeft, boldPaint); yLeft += 14f
            if (document.businessEmail.isNotBlank()) { canvas.drawText(document.businessEmail, MARGIN, yLeft, bodyPaint); yLeft += 12f }
            if (document.businessPhone.isNotBlank()) { canvas.drawText(document.businessPhone, MARGIN, yLeft, bodyPaint); yLeft += 12f }
            if (document.businessAddress.isNotBlank()) { canvas.drawText(document.businessAddress, MARGIN, yLeft, bodyPaint); yLeft += 12f }
            if (document.businessWebsite.isNotBlank()) { canvas.drawText(document.businessWebsite, MARGIN, yLeft, bodyPaint); yLeft += 12f }
            val bizTax = listOf(document.businessTaxName, document.businessTaxNumber).filter { it.isNotBlank() }.joinToString(": ")
            if (bizTax.isNotBlank()) { canvas.drawText(bizTax, MARGIN, yLeft, bodyPaint); yLeft += 12f }
            if (document.businessLicenseNumber.isNotBlank()) { canvas.drawText("Lic: ${document.businessLicenseNumber}", MARGIN, yLeft, bodyPaint); yLeft += 12f }

            canvas.drawText("BILL TO", colMid, yRight, mutedPaint); yRight += 14f
            canvas.drawText(document.clientName.ifBlank { "Walk-in Client" }, colMid, yRight, boldPaint); yRight += 14f
            if (document.clientEmail.isNotBlank()) { canvas.drawText(document.clientEmail, colMid, yRight, bodyPaint); yRight += 12f }
            if (document.clientPhone.isNotBlank()) { canvas.drawText(document.clientPhone, colMid, yRight, bodyPaint); yRight += 12f }
            if (document.clientAddress.isNotBlank()) { canvas.drawText(document.clientAddress, colMid, yRight, bodyPaint); yRight += 12f }
            val clientTax = listOf(document.clientTaxName, document.clientTaxNumber).filter { it.isNotBlank() }.joinToString(": ")
            if (clientTax.isNotBlank()) { canvas.drawText(clientTax, colMid, yRight, bodyPaint); yRight += 12f }
            if (document.clientLicenseNumber.isNotBlank()) { canvas.drawText("Lic: ${document.clientLicenseNumber}", colMid, yRight, bodyPaint); yRight += 12f }
            if (document.clientShippingAddress.isNotBlank()) {
                yRight += 4f
                canvas.drawText("SHIP TO", colMid, yRight, mutedPaint); yRight += 12f
                canvas.drawText(document.clientShippingAddress, colMid, yRight, bodyPaint); yRight += 12f
            }

            y = maxOf(yLeft, yRight) + 12f
            canvas.drawText("Issue Date: ${InvoiceCalculator.formatDate(document.issueDateMillis)}", MARGIN, y, bodyPaint)
            canvas.drawText("Due Date: ${InvoiceCalculator.formatDate(document.dueDateMillis)}", colMid, y, bodyPaint)
            if (document.poNumber.isNotBlank()) {
                y += 13f
                canvas.drawText("P.O. #: ${document.poNumber}", MARGIN, y, bodyPaint)
            }
            y += 20f
        }

        // Table Header
        val headerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f)
        canvas.drawRect(headerRect, themePaint)
        val headerTextPaint = Paint(boldPaint).apply { color = Color.WHITE; textSize = 9.5f }
        val headerRightPaint = Paint(headerTextPaint).apply { textAlign = Paint.Align.RIGHT }

        val colDesc = MARGIN + 8f
        val colQty = MARGIN + contentWidth * 0.50f
        val colPrice = MARGIN + contentWidth * 0.68f
        val colTax = MARGIN + contentWidth * 0.80f
        val colTotal = PAGE_WIDTH - MARGIN - 8f

        canvas.drawText("ITEM", colDesc, y + 16f, headerTextPaint)
        canvas.drawText("QTY", colQty, y + 16f, headerRightPaint)
        canvas.drawText("PRICE", colPrice, y + 16f, headerRightPaint)
        canvas.drawText("TAX", colTax, y + 16f, headerRightPaint)
        canvas.drawText("AMOUNT", colTotal, y + 16f, headerRightPaint)
        y += 24f

        val rightBodyPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val highlightPaint = Paint().apply {
            color = parseColorSafe(template.item.chartHightLightColor, 0x1059C2BC)
        }

        pageItems.forEachIndexed { idx, item ->
            val subDesc = buildString {
                if (item.description.isNotBlank()) append(item.description)
                if (item.discountPercent > 0.0) {
                    if (isNotEmpty()) append(" â€¢ ")
                    append("Disc ${item.discountPercent.toString().removeSuffix(".0")}%")
                }
            }
            val rowH = if (subDesc.isNotBlank()) 34f else 24f
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, highlightPaint)
            }
            val lineTotal = item.quantity * item.unitPrice * (1.0 - item.discountPercent / 100.0)
            canvas.drawText(item.name, colDesc, y + 15f, boldPaint)
            if (subDesc.isNotBlank()) {
                canvas.drawText(subDesc.take(48), colDesc, y + 27f, mutedPaint)
            }
            val qtyText = item.quantity.toString().removeSuffix(".0") + if (item.unit.isNotBlank()) " ${item.unit}" else ""
            canvas.drawText(qtyText, colQty, y + 15f, rightBodyPaint)
            canvas.drawText(InvoiceCalculator.formatMoney(item.unitPrice, document.currencySymbol), colPrice, y + 15f, rightBodyPaint)
            canvas.drawText("${item.taxRate.toString().removeSuffix(".0")}%", colTax, y + 15f, rightBodyPaint)
            canvas.drawText(InvoiceCalculator.formatMoney(lineTotal, document.currencySymbol), colTotal, y + 15f, rightBodyPaint)
            y += rowH
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        }

        // Totals on last page
        if (pageNumber == totalPages) {
            y += 16f
            val labelX = MARGIN + contentWidth * 0.58f
            val valueX = PAGE_WIDTH - MARGIN - 8f

            fun drawSummaryRow(label: String, value: String, isTotal: Boolean = false) {
                val p = if (isTotal) boldPaint.apply { textSize = 12f } else bodyPaint
                val rp = Paint(p).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText(label, labelX, y, p)
                canvas.drawText(value, valueX, y, rp)
                y += if (isTotal) 20f else 16f
            }

            drawSummaryRow("Subtotal", InvoiceCalculator.formatMoney(document.subtotal, document.currencySymbol))
            if (document.discountAmount > 0.0) {
                drawSummaryRow("Discount", "-${InvoiceCalculator.formatMoney(document.discountAmount, document.currencySymbol)}")
            }
            if (document.taxAmount > 0.0) {
                drawSummaryRow(document.taxLabel, InvoiceCalculator.formatMoney(document.taxAmount, document.currencySymbol))
            }
            if (document.shippingAmount > 0.0) {
                drawSummaryRow("Shipping", InvoiceCalculator.formatMoney(document.shippingAmount, document.currencySymbol))
            }
            canvas.drawLine(labelX, y - 8f, PAGE_WIDTH - MARGIN, y - 8f, linePaint)
            drawSummaryRow("Total", InvoiceCalculator.formatMoney(document.totalAmount, document.currencySymbol), isTotal = true)
            if (document.paidAmount > 0.0) {
                drawSummaryRow("Paid", InvoiceCalculator.formatMoney(document.paidAmount, document.currencySymbol))
                drawSummaryRow("Balance Due", InvoiceCalculator.formatMoney(document.balanceDue, document.currencySymbol), isTotal = true)
            }

            if (document.paymentMethod.isNotBlank() || document.notes.isNotBlank() || document.terms.isNotBlank()) {
                y += 14f
                if (document.paymentMethod.isNotBlank()) {
                    canvas.drawText("Payment Method: ${document.paymentMethod}", MARGIN, y, bodyPaint)
                    y += 14f
                }
                if (document.notes.isNotBlank()) {
                    canvas.drawText("Notes: ${document.notes}", MARGIN, y, mutedPaint)
                    y += 14f
                }
                if (document.terms.isNotBlank()) {
                    canvas.drawText("Terms: ${document.terms}", MARGIN, y, mutedPaint)
                }
            }

            // Signature bitmap if present
            document.signaturePath?.let { path ->
                val file = File(path)
                if (file.exists()) {
                    BitmapFactory.decodeFile(path)?.let { bmp ->
                        val dest = RectF(PAGE_WIDTH - MARGIN - 120f, PAGE_HEIGHT - 120f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 65f)
                        canvas.drawBitmap(bmp, null, dest, null)
                        canvas.drawText("Authorized Signature", PAGE_WIDTH - MARGIN - 110f, PAGE_HEIGHT - 54f, mutedPaint)
                    }
                }
            }

            // Paid Stamp
            if (document.showPaidStamp) {
                canvas.save()
                canvas.rotate(-22f, PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
                val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xAA2E7D32.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                val stampText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xAA2E7D32.toInt()
                    textSize = 28f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val rect = RectF(PAGE_WIDTH / 2f - 65f, PAGE_HEIGHT / 2f - 24f, PAGE_WIDTH / 2f + 65f, PAGE_HEIGHT / 2f + 24f)
                canvas.drawRoundRect(rect, 8f, 8f, stampPaint)
                canvas.drawText("PAID", PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f + 10f, stampText)
                canvas.restore()
            }
        }

        // Footer
        val footerPaint = Paint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("Page $pageNumber of $totalPages", PAGE_WIDTH / 2f, PAGE_HEIGHT - 20f, footerPaint)
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Invoice PDF"))
    }

    fun printPdf(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun decodeBitmapSafe(context: Context, pathOrUri: String?): Bitmap? {
        if (pathOrUri.isNullOrBlank()) return null
        return runCatching {
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use {
                    BitmapFactory.decodeStream(it)
                }
            } else {
                val file = File(pathOrUri)
                if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
            }
        }.getOrNull()
    }

    private fun parseColorSafe(hex: String?, fallback: Int): Int {
        return try {
            if (hex.isNullOrBlank()) fallback else Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }
}

