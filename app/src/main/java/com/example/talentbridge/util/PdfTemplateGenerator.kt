package com.example.talentbridge.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.talentbridge.R
import com.example.talentbridge.DATA.LOCAL.PropertyEntity
import com.example.talentbridge.DATA.LOCAL.TransactionEntity
import com.example.talentbridge.DATA.LOCAL.WorkOrderEntity
import com.example.talentbridge.DATA.LOCAL.WorkOrderStatus
import com.example.talentbridge.models.EstimateDocumentData
import com.example.talentbridge.models.EstimateLineItem
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfTemplateGenerator(private val context: Context) {

    private val pageWidth = 612  // 8.5 inches at 72 dpi
    private val pageHeight = 792 // 11 inches at 72 dpi
    private val margin = 40f

    private val currency = NumberFormat.getCurrencyInstance(Locale.US)
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.US)

    // ------------------------------------------------------------------------
    // 1. RECEIPT FOR PAYMENT TEMPLATE
    // ------------------------------------------------------------------------
    fun generatePaymentReceipt(
        transaction: TransactionEntity,
        property: PropertyEntity,
        paymentMethod: String = "Electronic / Check",
        receivedBy: String = "Deseray Johnson"
    ): File {
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        var y = drawCompanyHeader(canvas, "RECEIPT FOR PAYMENT")

        // Payment Metadata Block
        y = drawSectionBanner(canvas, "Payment Information", y)
        y = drawKeyValueRow(canvas, "Transaction No:", "#${transaction.id}", y)
        y = drawKeyValueRow(canvas, "Date of Payment:", dateFormat.format(Date(transaction.dateEpochMillis)), y)
        y = drawKeyValueRow(canvas, "Property ID:", "#${property.id} (${property.name})", y)
        y = drawKeyValueRow(canvas, "Payment Amount:", currency.format(transaction.amount), y, boldValue = true)
        y = drawKeyValueRow(canvas, "Payment Method:", paymentMethod, y)
        y = drawKeyValueRow(canvas, "Payment For:", transaction.category, y)
        y = drawKeyValueRow(canvas, "Received By:", receivedBy, y)

        y += 16f

        // Tenant / Client Information Block
        y = drawSectionBanner(canvas, "Tenant / Client Information", y)
        y = drawKeyValueRow(canvas, "Tenant / Client Name:", property.tenantName.ifBlank { "N/A" }, y)
        y = drawKeyValueRow(canvas, "Address:", property.address, y)
        y = drawKeyValueRow(canvas, "Phone:", property.tenantPhone.ifBlank { "N/A" }, y)
        y = drawKeyValueRow(canvas, "Email:", property.tenantEmail.ifBlank { "N/A" }, y)

        y += 16f

        // Notes & Legal Disclaimer
        y = drawSectionBanner(canvas, "Notes", y)
        if (transaction.notes.isNotBlank()) {
            y = drawWrappedText(canvas, transaction.notes, margin, y, pageWidth - (margin * 2), 11f)
            y += 10f
        }
        val disclaimer = "This receipt will not include any late fees or balance that may still be owed. " +
                "This is simply a receipt of payment made. Please refer to your agreements or " +
                "your most recent invoice to view a new balance owed."
        y = drawWrappedText(canvas, disclaimer, margin, y, pageWidth - (margin * 2), 9.5f, Color.DKGRAY)

        // Footer Signature
        y += 36f
        drawKeyValueRow(canvas, "Property Management Solution By:", "Deseray Johnson", y, boldValue = true)

        pdf.finishPage(page)
        return savePdfFile(pdf, "Receipt_${transaction.id}_${System.currentTimeMillis()}.pdf")
    }

    // ------------------------------------------------------------------------
    // 2. WORK ORDER REQUEST TEMPLATE
    // ------------------------------------------------------------------------
    fun generateWorkOrderPdf(
        workOrder: WorkOrderEntity,
        property: PropertyEntity,
        categoryTag: String = "Repair"
    ): File {
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        var y = drawCompanyHeader(canvas, "WORK ORDER REQUEST")

        y = drawKeyValueRow(canvas, "Work Order No:", "#${workOrder.id}", y)
        y = drawKeyValueRow(canvas, "Date Reported:", dateFormat.format(Date(workOrder.createdAtMillis)), y)
        y = drawKeyValueRow(canvas, "Property ID:", "#${property.id} - ${property.name} (${property.address})", y)

        y += 12f
        y = drawSectionBanner(canvas, "Job Information", y)

        // Category Checkboxes matching your template
        val categories = listOf(
            "Preventative", "Repair", "Client Call", "Plumbing",
            "Move In / Move Out", "Vacant Property Check", "HVAC", "Electrical"
        )
        y = drawCheckboxGrid(canvas, categories, selectedItem = categoryTag, startY = y)

        y += 12f
        y = drawSectionBanner(canvas, "Job Description", y)
        y = drawWrappedText(canvas, workOrder.title, margin, y, pageWidth - (margin * 2), 12f, Color.BLACK, bold = true)
        y = drawWrappedText(canvas, workOrder.description, margin, y + 4f, pageWidth - (margin * 2), 11f)

        y += 20f
        y = drawSectionBanner(canvas, "Assignment & Status", y)
        y = drawKeyValueRow(canvas, "Employee Name:", workOrder.assignedEmployeeName, y)
        val scheduledStr = workOrder.scheduledStartMillis?.let { dateFormat.format(Date(it)) } ?: "Unscheduled"
        y = drawKeyValueRow(canvas, "Date Work Scheduled:", scheduledStr, y)

        val isCompleted = workOrder.status == WorkOrderStatus.COMPLETED
        y = drawCheckboxGrid(
            canvas,
            listOf("Job Completed", "More Work Required"),
            selectedItem = if (isCompleted) "Job Completed" else "More Work Required",
            startY = y + 6f
        )

        val est = workOrder.estimatedCost
        if (est > 0.0) {
            y += 10f
            y = drawKeyValueRow(canvas, "Estimate Sent for Approval:", currency.format(est), y, boldValue = true)
        }

        // Signature Line
        y += 40f
        drawSignatureLine(canvas, "Authorized / Technician Signature", margin, y, 240f)
        drawSignatureLine(canvas, "Date", 330f, y, 180f)

        pdf.finishPage(page)
        return savePdfFile(pdf, "WorkOrder_${workOrder.id}_${System.currentTimeMillis()}.pdf")
    }

    // ------------------------------------------------------------------------
    // 3. FENCE & PROJECT ESTIMATE TEMPLATE
    // ------------------------------------------------------------------------
    fun generateEstimatePdf(
        data: EstimateDocumentData,
        techBitmap: Bitmap? = null,
        clientBitmap: Bitmap? = null
    ): File {
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        val title = if (data.templateType.name == "FENCE_ESTIMATE") "FENCE ESTIMATE" else "PROJECT ESTIMATE"
        var y = drawCompanyHeader(canvas, title)

        // Client Details
        y = drawSectionBanner(canvas, "Estimate Submitted To", y)
        y = drawKeyValueRow(canvas, "Property ID:", data.propertyId, y)
        y = drawKeyValueRow(canvas, "Client Name:", data.clientName, y)
        y = drawKeyValueRow(canvas, "Address:", "${data.street}, ${data.cityStateZip}", y)
        y = drawKeyValueRow(canvas, "Mobile / Email:", "${data.phone}  |  ${data.email}", y)

        y += 12f
        y = drawSectionBanner(canvas, "Description of Work: ${data.jobName}", y)
        y = drawWrappedText(canvas, data.descriptionOfWork, margin, y, pageWidth - (margin * 2), 10.5f)
        y += 14f

        // Itemized Table (Material, Equipment Rentals, Installation, Misc)
        y = drawEstimateTable(canvas, data.lineItems, y)

        y += 16f
        val disclaimer = "I HEREBY estimate to furnish labor and materials in complete accordance with the above specifications. " +
                "ACCEPTANCE OF ESTIMATE: The above prices and specifications are satisfactory and are hereby accepted."
        y = drawWrappedText(canvas, disclaimer, margin, y, pageWidth - (margin * 2), 9.5f, Color.DKGRAY)

        y += 40f
        drawSignatureWithBitmap(canvas, "Technician Signature", techBitmap, margin, y, 220f)
        drawSignatureWithBitmap(canvas, "Client Acceptance Signature & Date", clientBitmap, 310f, y, 250f)

        pdf.finishPage(page)
        return savePdfFile(pdf, "Estimate_${System.currentTimeMillis()}.pdf")
    }

    // ------------------------------------------------------------------------
    // SHARE HELPER (Opens Android Share Sheet for Email / SMS / WhatsApp)
    // ------------------------------------------------------------------------
    fun sharePdf(file: File, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Document"))
    }

    // ========================================================================
    // DRAWING HELPERS
    // ========================================================================
    private fun drawCompanyHeader(canvas: Canvas, documentTitle: String): Float {
        try {
            val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.talent_bridge_logo)
            if (logoBitmap != null) {
                val scaledHeight = 65
                val scaledWidth = (logoBitmap.width * (scaledHeight.toFloat() / logoBitmap.height)).toInt()
                val destRect = Rect(margin.toInt(), 32, margin.toInt() + scaledWidth, 32 + scaledHeight)
                canvas.drawBitmap(logoBitmap, null, destRect, null)
            }
        } catch (_: Exception) {}

        val rightPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val rightX = pageWidth - margin
        canvas.drawText("Talent Bridge Solutions", rightX, 45f, rightPaint)
        canvas.drawText("8284 Twin Oaks Dr, Ste 1126", rightX, 58f, rightPaint)
        canvas.drawText("Colorado Springs, CO 80918", rightX, 71f, rightPaint)
        canvas.drawText("1 (800) 123-4567", rightX, 84f, rightPaint)

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0D3B66")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(documentTitle, margin, 122f, titlePaint)

        val linePaint = Paint().apply {
            color = Color.parseColor("#2E7D32")
            strokeWidth = 2f
        }
        canvas.drawLine(margin, 130f, pageWidth - margin, 130f, linePaint)
        return 150f
    }

    private fun drawSectionBanner(canvas: Canvas, title: String, y: Float): Float {
        val bgPaint = Paint().apply { color = Color.parseColor("#EEF3F8") }
        canvas.drawRect(margin, y - 14f, pageWidth - margin, y + 6f, bgPaint)

        val textPaint = Paint().apply {
            color = Color.parseColor("#0D3B66")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title, margin + 6f, y, textPaint)
        return y + 22f
    }

    private fun drawKeyValueRow(
        canvas: Canvas,
        label: String,
        value: String,
        y: Float,
        boldValue: Boolean = false
    ): Float {
        val labelPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, if (boldValue) Typeface.BOLD else Typeface.NORMAL)
        }
        canvas.drawText(label, margin + 6f, y, labelPaint)
        canvas.drawText(value, margin + 170f, y, valuePaint)
        return y + 18f
    }

    private fun drawCheckboxGrid(
        canvas: Canvas,
        items: List<String>,
        selectedItem: String,
        startY: Float
    ): Float {
        val boxPaint = Paint().apply {
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = 1.2f
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10.5f
        }
        var y = startY
        items.chunked(2).forEach { rowItems ->
            rowItems.forEachIndexed { colIndex, item ->
                val x = margin + 6f + (colIndex * 260f)
                canvas.drawRect(x, y - 10f, x + 11f, y + 1f, boxPaint)
                if (item.equals(selectedItem, ignoreCase = true)) {
                    canvas.drawText("✓", x + 1.5f, y, textPaint)
                }
                canvas.drawText(item, x + 18f, y, textPaint)
            }
            y += 20f
        }
        return y
    }

    private fun drawEstimateTable(
        canvas: Canvas,
        items: List<EstimateLineItem>,
        startY: Float
    ): Float {
        var y = drawSectionBanner(canvas, "Itemized Breakdown (Material / Equipment / Installation / Misc)", startY)
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10.5f
        }

        canvas.drawText("Category / Item", margin + 6f, y, headerPaint)
        canvas.drawText("Qty/Hrs", 340f, y, headerPaint)
        canvas.drawText("Rate", 410f, y, headerPaint)
        canvas.drawText("Total", 495f, y, headerPaint)
        y += 16f

        items.forEach { item ->
            canvas.drawText("${item.section}: ${item.description}", margin + 6f, y, rowPaint)
            canvas.drawText(item.quantityOrHours.toString(), 340f, y, rowPaint)
            canvas.drawText(currency.format(item.unitPriceOrRate), 410f, y, rowPaint)
            canvas.drawText(currency.format(item.total), 495f, y, rowPaint)
            y += 16f
        }

        val grandTotal = items.sumOf { it.total }
        y += 8f
        canvas.drawText("GRAND TOTAL: ${currency.format(grandTotal)}", 410f, y, headerPaint)
        return y + 16f
    }

    private fun drawSignatureLine(canvas: Canvas, label: String, x: Float, y: Float, width: Float) {
        val paint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 1f
            textSize = 9.5f
        }
        canvas.drawLine(x, y, x + width, y, paint)
        canvas.drawText(label, x, y + 13f, paint)
    }

    private fun drawSignatureWithBitmap(
        canvas: Canvas,
        label: String,
        signatureBitmap: Bitmap?,
        x: Float,
        lineY: Float,
        width: Float
    ) {
        if (signatureBitmap != null) {
            val sigHeight = 45
            val sigWidth = (signatureBitmap.width * (sigHeight.toFloat() / signatureBitmap.height))
                .toInt()
                .coerceAtMost(width.toInt())
            val destRect = Rect(
                x.toInt(),
                (lineY - sigHeight - 4).toInt(),
                x.toInt() + sigWidth,
                (lineY - 4).toInt()
            )
            canvas.drawBitmap(signatureBitmap, null, destRect, null)
        }

        val paint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 1f
            textSize = 9.5f
        }
        canvas.drawLine(x, lineY, x + width, lineY, paint)
        canvas.drawText(label, x, lineY + 13f, paint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        textSize: Float,
        color: Int = Color.BLACK,
        bold: Boolean = false
    ): Float {
        val paint = Paint().apply {
            this.color = color
            this.textSize = textSize
            this.typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        var y = startY
        var line = ""
        text.split(" ").forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth) {
                line = candidate
            } else {
                canvas.drawText(line, x + 6f, y, paint)
                y += textSize + 4f
                line = word
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, x + 6f, y, paint)
            y += textSize + 4f
        }
        return y
    }

    private fun savePdfFile(pdf: PdfDocument, fileName: String): File {
        val dir = File(context.filesDir, "generated_pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }
}
