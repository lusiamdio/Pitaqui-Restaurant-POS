package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.model.ReceiptData
import java.io.FileOutputStream

/**
 * Generates plain-text receipt suitable for sharing via WhatsApp, SMS, email, or Bluetooth printer apps.
 */
fun buildReceiptShareText(
    receipt: ReceiptData,
    currencyCode: String,
    lang: AppLanguage,
): String = buildString {
    appendLine(receipt.businessName.ifBlank { "Pitaqui OS" }.uppercase())
    val headerMeta = listOfNotNull(
        receipt.nif.takeIf { it.isNotBlank() && it != "—" }?.let { "${receipt.taxIdLabel}: $it" },
        receipt.branchName.takeIf { it.isNotBlank() },
    ).joinToString(" | ")
    if (headerMeta.isNotBlank()) appendLine(headerMeta)
    appendLine("--------------------------------")
    appendLine("${tr(lang, "Fatura-Recibo", "Receipt")}: ${receipt.orderNumber}")
    appendLine("${tr(lang, "Data", "Date")}: ${receipt.timestampLabel}")
    appendLine("${tr(lang, "Operador", "Cashier")}: ${receipt.cashierName}")
    val typeLine = receipt.orderType + if (receipt.tableName.isNotBlank()) " (${receipt.tableName})" else ""
    appendLine("${tr(lang, "Tipo", "Type")}: $typeLine")
    if (receipt.customerName.isNotBlank()) {
        appendLine("${tr(lang, "Cliente", "Customer")}: ${receipt.customerName}")
    }
    if (receipt.offlineRecorded) {
        appendLine(tr(lang, "[REGISTADO OFFLINE - PENDENTE SINCRONIZAÇÃO]", "[RECORDED OFFLINE - PENDING SYNC]"))
    }
    appendLine("--------------------------------")
    appendLine(receipt.itemsSummary)
    appendLine("--------------------------------")
    appendLine("${tr(lang, "Subtotal", "Subtotal")}: ${formatCurrency(receipt.subtotal, currencyCode)}")
    if (receipt.discount > 0.0) {
        appendLine("${tr(lang, "Desconto", "Discount")}: -${formatCurrency(receipt.discount, currencyCode)}")
    }
    appendLine("${receipt.taxLabel} (${formatRateLabel(receipt.taxRatePercent)}): ${formatCurrency(receipt.tax, currencyCode)}")
    if (receipt.serviceCharge > 0.0) {
        appendLine("${tr(lang, "Taxa Serviço", "Service Charge")} (${formatRateLabel(receipt.serviceChargeRatePercent)}): ${formatCurrency(receipt.serviceCharge, currencyCode)}")
    }
    if (receipt.deliveryFee > 0.0) {
        appendLine("${tr(lang, "Entrega", "Delivery")}: ${formatCurrency(receipt.deliveryFee, currencyCode)}")
    }
    appendLine("TOTAL: ${formatCurrency(receipt.total, currencyCode)}")
    appendLine("--------------------------------")
    appendLine("${tr(lang, "Pagamento", "Payment")}: ${formatPaymentMethodLabel(receipt.paymentMethod, lang)}")
    appendLine("${tr(lang, "Valor Pago", "Paid")}: ${formatCurrency(receipt.amountPaid, currencyCode)}")
    if (receipt.changeDue > 0.0) {
        appendLine("${tr(lang, "Troco", "Change")}: ${formatCurrency(receipt.changeDue, currencyCode)}")
    }
    appendLine()
    appendLine(tr(lang, "Obrigado pela preferência!", "Thank you for your visit!"))
}

fun shareReceiptText(
    context: Context,
    receipt: ReceiptData,
    currencyCode: String,
    lang: AppLanguage,
) {
    val text = buildReceiptShareText(receipt, currencyCode, lang)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${receipt.businessName} - ${receipt.orderNumber}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
        Intent.createChooser(intent, tr(lang, "Partilhar Recibo", "Share Receipt")),
    )
}

/**
 * Prints or exports an 80mm thermal-style PDF receipt via Android's native PrintManager.
 * Users can print to Wi-Fi/Bluetooth thermal printers or choose "Save as PDF" with zero extra permissions.
 */
fun printReceiptPdf(
    context: Context,
    receipt: ReceiptData,
    currencyCode: String,
    lang: AppLanguage,
) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val jobName = "Pitaqui_${receipt.orderNumber}"
    printManager.print(
        jobName,
        PitaquiReceiptPrintAdapter(receipt, currencyCode, lang),
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A6)
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
            .build(),
    )
}

private class PitaquiReceiptPrintAdapter(
    private val receipt: ReceiptData,
    private val currencyCode: String,
    private val lang: AppLanguage,
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("receipt_${receipt.orderNumber}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        val pdf = PdfDocument()
        try {
            // 80mm thermal-proportioned width in PostScript points (~226pt wide, dynamic height)
            val width = 260
            val wrappedItems = wrapText(receipt.itemsSummary, 34)
            val estimatedHeight = 410 + (wrappedItems.size * 14)
            val pageInfo = PdfDocument.PageInfo.Builder(width, estimatedHeight, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 8.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 8.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.LEFT
            }
            val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 8.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.RIGHT
            }
            val boldLeft = Paint(leftPaint).apply {
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val boldRight = Paint(rightPaint).apply {
                textSize = 11f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val linePaint = Paint().apply {
                color = Color.BLACK
                strokeWidth = 0.8f
            }

            val cx = width / 2f
            val pad = 16f
            var y = 26f

            canvas.drawText(receipt.businessName.ifBlank { "Pitaqui OS" }.take(28), cx, y, titlePaint)
            y += 14f
            val headerMeta = listOfNotNull(
                receipt.nif.takeIf { it.isNotBlank() && it != "—" }?.let { "${receipt.taxIdLabel}: $it" },
                receipt.branchName.takeIf { it.isNotBlank() }?.take(22),
            ).joinToString(" | ")
            if (headerMeta.isNotBlank()) {
                canvas.drawText(headerMeta, cx, y, centerPaint)
                y += 12f
            }
            canvas.drawText("${receipt.orderNumber}  ${receipt.timestampLabel}", cx, y, centerPaint)
            y += 12f
            if (receipt.offlineRecorded) {
                canvas.drawText(tr(lang, "** REGISTADO OFFLINE **", "** RECORDED OFFLINE **"), cx, y, centerPaint)
                y += 12f
            }

            canvas.drawLine(pad, y, width - pad, y, linePaint)
            y += 14f

            fun drawRow(label: String, value: String) {
                canvas.drawText(label, pad, y, leftPaint)
                canvas.drawText(value, width - pad, y, rightPaint)
                y += 13f
            }

            drawRow(tr(lang, "Operador", "Cashier"), receipt.cashierName.take(20))
            val typeStr = receipt.orderType + if (receipt.tableName.isNotBlank()) " • ${receipt.tableName}" else ""
            drawRow(tr(lang, "Tipo", "Type"), typeStr.take(20))
            if (receipt.customerName.isNotBlank()) {
                drawRow(tr(lang, "Cliente", "Customer"), receipt.customerName.take(20))
            }

            y += 2f
            canvas.drawLine(pad, y, width - pad, y, linePaint)
            y += 14f

            wrappedItems.forEach { line ->
                canvas.drawText(line, pad, y, leftPaint)
                y += 13f
            }

            y += 2f
            canvas.drawLine(pad, y, width - pad, y, linePaint)
            y += 14f

            drawRow(tr(lang, "Subtotal", "Subtotal"), formatCurrency(receipt.subtotal, currencyCode))
            if (receipt.discount > 0.0) {
                drawRow(tr(lang, "Desconto", "Discount"), "-${formatCurrency(receipt.discount, currencyCode)}")
            }
            drawRow("${receipt.taxLabel} (${formatRateLabel(receipt.taxRatePercent)})", formatCurrency(receipt.tax, currencyCode))
            if (receipt.serviceCharge > 0.0) {
                drawRow(
                    "${tr(lang, "Serviço", "Service")} (${formatRateLabel(receipt.serviceChargeRatePercent)})",
                    formatCurrency(receipt.serviceCharge, currencyCode),
                )
            }
            if (receipt.deliveryFee > 0.0) {
                drawRow(tr(lang, "Entrega", "Delivery"), formatCurrency(receipt.deliveryFee, currencyCode))
            }

            y += 2f
            canvas.drawLine(pad, y, width - pad, y, linePaint)
            y += 18f

            canvas.drawText("TOTAL", pad, y, boldLeft)
            canvas.drawText(formatCurrency(receipt.total, currencyCode), width - pad, y, boldRight)
            y += 16f

            drawRow(tr(lang, "Pagamento", "Payment"), formatPaymentMethodLabel(receipt.paymentMethod, lang))
            drawRow(tr(lang, "Valor Pago", "Paid"), formatCurrency(receipt.amountPaid, currencyCode))
            if (receipt.changeDue > 0.0) {
                drawRow(tr(lang, "Troco", "Change"), formatCurrency(receipt.changeDue, currencyCode))
            }

            y += 12f
            canvas.drawLine(pad, y, width - pad, y, linePaint)
            y += 16f
            canvas.drawText(
                tr(lang, "Obrigado pela preferência!", "Thank you for your visit!"),
                cx,
                y,
                centerPaint,
            )

            pdf.finishPage(page)

            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            FileOutputStream(destination.fileDescriptor).use { out ->
                pdf.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.localizedMessage ?: "PDF generation failed")
        } finally {
            pdf.close()
        }
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val out = mutableListOf<String>()
        text.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
            var remaining = part
            while (remaining.length > maxChars) {
                val splitAt = remaining.lastIndexOf(' ', maxChars).takeIf { it > 0 } ?: maxChars
                out.add(remaining.substring(0, splitAt).trim())
                remaining = remaining.substring(splitAt).trim()
            }
            if (remaining.isNotEmpty()) out.add(remaining)
        }
        return out.ifEmpty { listOf("-") }
    }
}
