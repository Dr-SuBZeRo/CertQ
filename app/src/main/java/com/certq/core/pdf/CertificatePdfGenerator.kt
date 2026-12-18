package com.certq.core.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.certq.core.domain.model.CertificatePayload
import com.certq.core.domain.model.CertificateTemplateRegistry
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.DepartmentSnapshot
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.IssuanceConfigSnapshot
import com.certq.core.domain.model.LetterheadDesign
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SignatureMode
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class PdfGenerationRequest(
    val certificateNumber: String,
    val certificateType: CertificateType,
    val issuedAtMillis: Long,
    val paperSize: PdfPaperSize,
    val wordingText: String,
    val payload: CertificatePayload? = null,
    val patient: PatientSnapshot,
    val doctor: DoctorSnapshot,
    val institute: InstituteSnapshot,
    val department: DepartmentSnapshot?,
    val config: IssuanceConfigSnapshot,
    val watermarkText: String? = null,
)

interface PdfDocumentWriter : AutoCloseable {
    fun startPage(widthPt: Int, heightPt: Int, pageNumber: Int): Canvas
    fun finishCurrentPage()
    fun writeTo(out: java.io.OutputStream)
}

class AndroidPdfDocumentWriter : PdfDocumentWriter {
    private val document = PdfDocument()
    private var openPage: PdfDocument.Page? = null

    override fun startPage(widthPt: Int, heightPt: Int, pageNumber: Int): Canvas {
        val page = document.startPage(PdfDocument.PageInfo.Builder(widthPt, heightPt, pageNumber).create())
        openPage = page
        return page.canvas
    }

    override fun finishCurrentPage() {
        openPage?.let {
            document.finishPage(it)
            openPage = null
        }
    }

    override fun writeTo(out: java.io.OutputStream) {
        document.writeTo(out)
    }

    override fun close() {
        document.close()
    }
}

@Singleton
class CertificatePdfGenerator(
    private val writerFactory: () -> PdfDocumentWriter,
) {
    @Inject
    constructor() : this({ AndroidPdfDocumentWriter() })

    private val midnightBlue = Color.parseColor("#123B67")
    private val clinicalBlue = Color.parseColor("#1769AA")
    private val aquaAccent = Color.parseColor("#20A7CF")
    private val graphite = Color.parseColor("#1E293B")
    private val mutedGrey = Color.parseColor("#475569")
    private val borderGrey = Color.parseColor("#CBD5E1")

    fun generateToFile(request: PdfGenerationRequest, outputFile: File): Result<File> = runCatching {
        outputFile.parentFile?.mkdirs()
        val totalPages = renderDocument(request = request, writer = null, totalPages = 1)
        val writer = writerFactory()
        try {
            renderDocument(request = request, writer = writer, totalPages = totalPages)
            FileOutputStream(outputFile).use { out ->
                writer.writeTo(out)
            }
            outputFile
        } finally {
            writer.close()
        }
    }

    private fun renderDocument(
        request: PdfGenerationRequest,
        writer: PdfDocumentWriter?,
        totalPages: Int,
    ): Int {
        val width = request.paperSize.widthPt
        val height = request.paperSize.heightPt
        val marginX = if (request.paperSize == PdfPaperSize.A5) 26f else 42f
        val marginY = if (request.paperSize == PdfPaperSize.A5) 24f else 30f
        val contentWidth = (width - marginX * 2f).toInt().coerceAtLeast(100)
        val footerReservedHeight = 24f
        val bottomLimit = height - marginY - footerReservedHeight

        val scale = if (request.paperSize == PdfPaperSize.A5) 0.86f else 1.0f
        val instTitlePaint = makeTextPaint(15.0f * scale, midnightBlue, bold = true)
        val docTitlePaint = makeTextPaint(16.5f * scale, midnightBlue, bold = true)
        val certNoPaint = makeTextPaint(11.0f * scale, graphite, bold = true)
        val sectionHeadingPaint = makeTextPaint(11.5f * scale, midnightBlue, bold = true)
        val bodyPaint = makeTextPaint(maxOf(10.5f, 11.5f * scale), graphite, bold = false)
        val supportingPaint = makeTextPaint(9.5f * scale, mutedGrey, bold = false)
        val supportingBoldPaint = makeTextPaint(10.0f * scale, graphite, bold = true)
        val footerPaint = makeTextPaint(8.5f * scale, mutedGrey, bold = false)
        val linePaint = Paint().apply {
            color = borderGrey
            strokeWidth = 0.8f
            isAntiAlias = true
        }
        val headerRulePaint = Paint().apply {
            color = clinicalBlue
            strokeWidth = 1.2f
            isAntiAlias = true
        }

        val dummyCanvas = if (writer == null) Canvas() else null
        var pageNumber = 1
        var canvas: Canvas = writer?.startPage(width, height, pageNumber) ?: dummyCanvas!!
        var y = marginY

        fun finishCurrentPage() {
            if (writer != null) {
                val footerY = height - marginY - 12f
                canvas.drawLine(marginX, footerY - 6f, width - marginX, footerY - 6f, linePaint)
                val footerText = if (totalPages > 1) {
                    "CertQ Offline Record  ·  ${request.certificateNumber}  ·  Page $pageNumber of $totalPages"
                } else {
                    "CertQ Offline Record  ·  ${request.certificateNumber}"
                }
                val footerLayout = buildLayout(footerText, footerPaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
                canvas.save()
                canvas.translate(marginX, footerY)
                footerLayout.draw(canvas)
                canvas.restore()

                if (!request.watermarkText.isNullOrBlank()) {
                    drawWatermark(canvas, width.toFloat(), height.toFloat(), request.watermarkText)
                }
                writer.finishCurrentPage()
            }
        }

        fun startNewPage(continuationContext: String? = null) {
            finishCurrentPage()
            pageNumber += 1
            canvas = writer?.startPage(width, height, pageNumber) ?: dummyCanvas!!
            y = marginY
            val headerText = buildString {
                append(request.institute.name)
                append("  ·  Cert No: ${request.certificateNumber}")
                append("  ·  ${request.patient.title} ${request.patient.fullName}".trim())
                if (!continuationContext.isNullOrBlank()) {
                    append("  ($continuationContext)")
                }
            }
            val layout = buildLayout(headerText, footerPaint, contentWidth)
            if (writer != null) {
                canvas.save()
                canvas.translate(marginX, y)
                layout.draw(canvas)
                canvas.restore()
            }
            y += layout.height + 6f
            if (writer != null) {
                canvas.drawLine(marginX, y, width - marginX, y, linePaint)
            }
            y += 12f
        }

        fun ensureSpace(neededHeight: Float, continuationContext: String? = null) {
            if (y + neededHeight > bottomLimit) {
                startNewPage(continuationContext)
            }
        }

        // 1. Restrained Institute Letterhead
        y = drawHeaderBlock(
            canvas = canvas,
            drawContent = writer != null,
            request = request,
            marginX = marginX,
            width = width,
            contentWidth = contentWidth,
            yStart = y,
            instTitlePaint = instTitlePaint,
            supportingPaint = supportingPaint,
            headerRulePaint = headerRulePaint,
        )

        // 2. Formal Certificate Heading + Certificate Number
        val formalTitle = CertificateTemplateRegistry.getTemplate(request.certificateType).title
        val titleLayout = buildLayout(formalTitle, docTitlePaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
        val certNoLayout = buildLayout("Certificate No.: ${request.certificateNumber}", certNoPaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
        ensureSpace(titleLayout.height + certNoLayout.height + 10f)
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            titleLayout.draw(canvas)
            canvas.restore()
        }
        y += titleLayout.height + 2f
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            certNoLayout.draw(canvas)
            canvas.restore()
        }
        y += certNoLayout.height + 6f
        if (writer != null) {
            canvas.drawLine(marginX, y, width - marginX, y, linePaint)
        }
        y += 8f

        // 2b. Addressee (when provided) & Concise Patient Details
        val addresseeText = request.config.addressee?.trim()?.takeIf { it.isNotEmpty() }
            ?: request.payload?.addressee?.trim()?.takeIf { it.isNotEmpty() }
        if (addresseeText != null) {
            val addrLayout = buildLayout("To: $addresseeText", supportingBoldPaint, contentWidth)
            ensureSpace(addrLayout.height + 8f)
            if (writer != null) {
                canvas.save()
                canvas.translate(marginX, y)
                addrLayout.draw(canvas)
                canvas.restore()
            }
            y += addrLayout.height + 8f
        }

        val patientMetaParts = buildList {
            add("Patient: ${request.patient.title} ${request.patient.fullName}".trim())
            if (request.patient.dobOrAge.isNotBlank()) add(request.patient.dobOrAge)
            request.patient.gender?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.joinToString("  ·  ")
        val patientLineLayout = buildLayout(patientMetaParts, supportingPaint, contentWidth)
        ensureSpace(patientLineLayout.height + 10f)
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            patientLineLayout.draw(canvas)
            canvas.restore()
        }
        y += patientLineLayout.height + 4f

        // 3. Coherent Certification Statement (central content)
        val paragraphs = request.wordingText.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
        paragraphs.forEach { para ->
            drawWrappedLines(
                text = para,
                paint = bodyPaint,
                width = contentWidth,
                marginX = marginX,
                bottomLimit = bottomLimit,
                draw = writer != null,
                getCanvas = { canvas },
                getY = { y },
                setY = { y = it },
                onNewPage = { startNewPage() },
            )
            y += 4f
        }

        // 3b. Certificate-specific Key Facts Strip (concise summary)
        val facts = request.config.keyFacts.ifEmpty {
            request.payload?.let { p ->
                CertificateWordingRenderer.renderResult(
                    payload = p,
                    patient = request.patient,
                    institute = request.institute,
                    doctor = request.doctor,
                ).keyFacts
            } ?: emptyList()
        }
        if (facts.isNotEmpty()) {
            val factsText = facts.joinToString("  |  ") { "${it.first}: ${it.second}" }
            val factsLayout = buildLayout(factsText, supportingPaint, contentWidth)
            ensureSpace(factsLayout.height + 6f)
            if (writer != null) {
                canvas.save()
                canvas.translate(marginX, y)
                factsLayout.draw(canvas)
                canvas.restore()
            }
            y += factsLayout.height + 4f
        }

        // 4. Dedicated Identification Marks Section
        val marksHeadingLayout = buildLayout("Identification Marks:", sectionHeadingPaint, contentWidth)
        val marksBodyLayout = buildLayout(
            "1. ${request.patient.identificationMark1}\n2. ${request.patient.identificationMark2}",
            bodyPaint,
            contentWidth,
        )
        ensureSpace(marksHeadingLayout.height + marksBodyLayout.height + 12f)
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            marksHeadingLayout.draw(canvas)
            canvas.translate(0f, marksHeadingLayout.height + 4f)
            marksBodyLayout.draw(canvas)
            canvas.restore()
        }
        y += marksHeadingLayout.height + marksBodyLayout.height + 6f

        // 5. Doctor Signature, Credentials, Date/Place & Seal Block
        val issueDateStr = SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH).format(Date(request.issuedAtMillis))
        val doctorLines = buildList {
            add(request.doctor.fullName)
            add(request.doctor.qualification)
            if (!request.doctor.specialization.isNullOrBlank()) add(request.doctor.specialization)
            add("${request.doctor.medicalCouncil} · Reg. No.: ${request.doctor.registrationNumber}")
            if (!request.doctor.hprId.isNullOrBlank()) add("ABDM HPR ID: ${request.doctor.hprId}")
        }.joinToString("\n")
        val rightColWDoctor = (contentWidth * 0.52f).toInt()
        val doctorLayout = buildLayout(doctorLines, supportingPaint, rightColWDoctor)
        val sigTitleLayout = buildLayout("Signature of the Registered Medical Practitioner", supportingBoldPaint, rightColWDoctor)
        val sigAreaHeight = 30f * scale
        val sigBlockHeight = sigTitleLayout.height + sigAreaHeight + doctorLayout.height + 8f

        if (y + sigBlockHeight > bottomLimit) {
            startNewPage("Signature")
            val contextText = "Certificate No.: ${request.certificateNumber} — ${request.patient.title} ${request.patient.fullName}"
            drawWrappedLines(
                text = contextText,
                paint = supportingPaint,
                width = contentWidth,
                marginX = marginX,
                bottomLimit = bottomLimit,
                draw = writer != null,
                getCanvas = { canvas },
                getY = { y },
                setY = { y = it },
                onNewPage = { startNewPage() },
            )
            y += 12f
        }

        // Anchor signature cleanly near the bottom of the page when space permits
        val anchoredY = maxOf(y + 6f, bottomLimit - sigBlockHeight - 4f)
        if (writer != null) {
            drawSignatureAndSealBlock(
                canvas = canvas,
                request = request,
                issueDateStr = issueDateStr,
                sigTitleLayout = sigTitleLayout,
                doctorLayout = doctorLayout,
                marginX = marginX,
                width = width,
                contentWidth = contentWidth,
                yStart = anchoredY,
                sigAreaHeight = sigAreaHeight,
                supportingPaint = supportingPaint,
                supportingBoldPaint = supportingBoldPaint,
                linePaint = linePaint,
            )
        }

        finishCurrentPage()
        return pageNumber
    }

    private inline fun drawWrappedLines(
        text: String,
        paint: TextPaint,
        width: Int,
        marginX: Float,
        bottomLimit: Float,
        draw: Boolean,
        getCanvas: () -> Canvas,
        getY: () -> Float,
        setY: (Float) -> Unit,
        onNewPage: () -> Unit,
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val layout = buildLayout(clean, paint, width)
        var y = getY()
        if (y + layout.height <= bottomLimit) {
            if (draw) {
                val c = getCanvas()
                c.save()
                c.translate(marginX, y)
                layout.draw(c)
                c.restore()
            }
            setY(y + layout.height)
            return
        }
        for (lineIdx in 0 until layout.lineCount) {
            val lineStart = layout.getLineStart(lineIdx)
            val lineEnd = layout.getLineEnd(lineIdx)
            val lineText = clean.substring(lineStart, lineEnd).trimEnd()
            val singleLayout = buildLayout(lineText.ifEmpty { " " }, paint, width)
            y = getY()
            if (y + singleLayout.height + 2f > bottomLimit) {
                onNewPage()
                y = getY()
            }
            if (draw && lineText.isNotEmpty()) {
                val c = getCanvas()
                c.save()
                c.translate(marginX, y)
                singleLayout.draw(c)
                c.restore()
            }
            setY(y + singleLayout.height)
        }
    }

    private fun drawHeaderBlock(
        canvas: Canvas,
        drawContent: Boolean,
        request: PdfGenerationRequest,
        marginX: Float,
        width: Int,
        contentWidth: Int,
        yStart: Float,
        instTitlePaint: TextPaint,
        supportingPaint: TextPaint,
        headerRulePaint: Paint,
    ): Float {
        var y = yStart
        val design = LetterheadDesign.fromId(request.institute.letterheadId)
        val customHeaderBitmap = decodeSafeBitmap(request.config.headerAssetSnapshotPath, contentWidth, 96)
        if (customHeaderBitmap != null) {
            val destRect = fitAspectRect(
                srcW = customHeaderBitmap.width,
                srcH = customHeaderBitmap.height,
                boxLeft = marginX,
                boxTop = y,
                boxW = contentWidth.toFloat(),
                boxH = 84f,
            )
            if (drawContent) {
                canvas.drawBitmap(customHeaderBitmap, null, destRect, null)
            }
            val usedH = (destRect.bottom - y).coerceAtLeast(24f)
            customHeaderBitmap.recycle()
            y += usedH + 8f
            if (drawContent) canvas.drawLine(marginX, y, width - marginX, y, headerRulePaint)
            return y + 12f
        }

        val infoLines = buildInstituteInfoLines(request)
        val logoBitmap = decodeSafeBitmap(request.config.logoAssetSnapshotPath, 96, 96)

        return try {
            when (design) {
                LetterheadDesign.TRADITIONAL_MEDICAL -> {
                    val logoSize = 42f
                    if (logoBitmap != null) {
                        if (drawContent) {
                            val dest = fitAspectRect(
                                srcW = logoBitmap.width,
                                srcH = logoBitmap.height,
                                boxLeft = marginX + (contentWidth - logoSize) / 2f,
                                boxTop = y,
                                boxW = logoSize,
                                boxH = logoSize,
                            )
                            canvas.drawBitmap(logoBitmap, null, dest, null)
                        }
                        y += logoSize + 6f
                    }
                    val tradTitlePaint = makeTextPaint(instTitlePaint.textSize + 1.5f, midnightBlue, bold = true)
                    val titleLayout = buildLayout(request.institute.name, tradTitlePaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
                    val infoLayout = buildLayout(infoLines, supportingPaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX, y)
                        titleLayout.draw(canvas)
                        canvas.translate(0f, titleLayout.height + 3f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += titleLayout.height + infoLayout.height + 10f
                    if (drawContent) {
                        val doubleRule = Paint(headerRulePaint).apply { color = midnightBlue; strokeWidth = 1.4f }
                        val thinRule = Paint(headerRulePaint).apply { color = borderGrey; strokeWidth = 0.6f }
                        canvas.drawLine(marginX, y, width - marginX, y, doubleRule)
                        canvas.drawLine(marginX, y + 3f, width - marginX, y + 3f, thinRule)
                    }
                    y + 14f
                }

                LetterheadDesign.MINIMAL -> {
                    val logoSize = 40f
                    val hasLogo = logoBitmap != null
                    val logoOffset = if (hasLogo) 50f else 0f
                    if (logoBitmap != null && drawContent) {
                        val dest = fitAspectRect(
                            srcW = logoBitmap.width,
                            srcH = logoBitmap.height,
                            boxLeft = marginX,
                            boxTop = y,
                            boxW = logoSize,
                            boxH = logoSize,
                        )
                        canvas.drawBitmap(logoBitmap, null, dest, null)
                    }
                    val textWidth = (contentWidth - logoOffset).toInt().coerceAtLeast(80)
                    val minTitlePaint = makeTextPaint(instTitlePaint.textSize, graphite, bold = true)
                    val instNameLayout = buildLayout(request.institute.name, minTitlePaint, textWidth)
                    val infoLayout = buildLayout(infoLines, supportingPaint, textWidth)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y)
                        instNameLayout.draw(canvas)
                        canvas.translate(0f, instNameLayout.height + 2f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    val blockHeight = maxOf(if (hasLogo) logoSize else 0f, instNameLayout.height + infoLayout.height + 4f)
                    y += blockHeight + 8f
                    if (drawContent) {
                        val subtleRule = Paint(headerRulePaint).apply { color = borderGrey; strokeWidth = 0.6f }
                        canvas.drawLine(marginX, y, width - marginX, y, subtleRule)
                    }
                    y + 12f
                }

                LetterheadDesign.MODERN_MEDICAL -> {
                    val barOffset = 10f
                    val logoSize = 44f
                    val hasLogo = logoBitmap != null
                    val logoOffset = if (hasLogo) 54f else 0f
                    if (logoBitmap != null && drawContent) {
                        val dest = fitAspectRect(
                            srcW = logoBitmap.width,
                            srcH = logoBitmap.height,
                            boxLeft = marginX + barOffset,
                            boxTop = y,
                            boxW = logoSize,
                            boxH = logoSize,
                        )
                        canvas.drawBitmap(logoBitmap, null, dest, null)
                    }
                    val textWidth = (contentWidth - barOffset - logoOffset).toInt().coerceAtLeast(80)
                    val modTitlePaint = makeTextPaint(instTitlePaint.textSize, clinicalBlue, bold = true)
                    val instNameLayout = buildLayout(request.institute.name, modTitlePaint, textWidth)
                    val infoLayout = buildLayout(infoLines, supportingPaint, textWidth)
                    val blockHeight = maxOf(if (hasLogo) logoSize else 0f, instNameLayout.height + infoLayout.height + 4f)
                    if (drawContent) {
                        val accentBarPaint = Paint().apply { color = aquaAccent; isAntiAlias = true }
                        canvas.drawRect(marginX, y, marginX + 3.5f, y + blockHeight, accentBarPaint)
                        canvas.save()
                        canvas.translate(marginX + barOffset + logoOffset, y)
                        instNameLayout.draw(canvas)
                        canvas.translate(0f, instNameLayout.height + 2f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += blockHeight + 8f
                    if (drawContent) {
                        val aquaRule = Paint(headerRulePaint).apply { color = aquaAccent; strokeWidth = 1.0f }
                        canvas.drawLine(marginX, y, width - marginX, y, aquaRule)
                    }
                    y + 12f
                }

                LetterheadDesign.HOSPITAL_PROFESSIONAL -> {
                    if (drawContent) {
                        val topBarPaint = Paint().apply { color = midnightBlue; isAntiAlias = true }
                        canvas.drawRect(marginX, y, width - marginX, y + 2.5f, topBarPaint)
                    }
                    y += 8f
                    val logoSize = 46f
                    val hasLogo = logoBitmap != null
                    val logoOffset = if (hasLogo) 56f else 0f
                    if (logoBitmap != null && drawContent) {
                        val dest = fitAspectRect(
                            srcW = logoBitmap.width,
                            srcH = logoBitmap.height,
                            boxLeft = marginX,
                            boxTop = y,
                            boxW = logoSize,
                            boxH = logoSize,
                        )
                        canvas.drawBitmap(logoBitmap, null, dest, null)
                    }
                    val textWidth = (contentWidth - logoOffset).toInt().coerceAtLeast(80)
                    val hospTitlePaint = makeTextPaint(instTitlePaint.textSize, midnightBlue, bold = true)
                    val instNameLayout = buildLayout(request.institute.name.uppercase(Locale.ENGLISH), hospTitlePaint, textWidth)
                    val infoLayout = buildLayout(infoLines, supportingPaint, textWidth)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y)
                        instNameLayout.draw(canvas)
                        canvas.translate(0f, instNameLayout.height + 2f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    val blockHeight = maxOf(if (hasLogo) logoSize else 0f, instNameLayout.height + infoLayout.height + 4f)
                    y += blockHeight + 8f
                    if (drawContent) {
                        val primaryRule = Paint(headerRulePaint).apply { color = midnightBlue; strokeWidth = 1.4f }
                        val secondaryRule = Paint(headerRulePaint).apply { color = borderGrey; strokeWidth = 0.6f }
                        canvas.drawLine(marginX, y, width - marginX, y, primaryRule)
                        canvas.drawLine(marginX, y + 2.5f, width - marginX, y + 2.5f, secondaryRule)
                    }
                    y + 12f
                }

                LetterheadDesign.CLINICAL_BLUE -> {
                    val logoSize = 44f
                    val logoOffset = 54f
                    if (logoBitmap != null) {
                        if (drawContent) {
                            val dest = fitAspectRect(
                                srcW = logoBitmap.width,
                                srcH = logoBitmap.height,
                                boxLeft = marginX,
                                boxTop = y,
                                boxW = logoSize,
                                boxH = logoSize,
                            )
                            canvas.drawBitmap(logoBitmap, null, dest, null)
                        }
                    } else if (drawContent) {
                        val initials = request.institute.name
                            .split(Regex("\\s+"))
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.first().uppercaseChar().toString() }
                            .ifEmpty { "CQ" }
                        val monoBg = Paint().apply { color = midnightBlue; isAntiAlias = true }
                        canvas.drawRect(marginX, y, marginX + logoSize, y + logoSize, monoBg)
                        val monoTextPaint = makeTextPaint(16f, Color.WHITE, bold = true)
                        val bounds = Rect()
                        monoTextPaint.getTextBounds(initials, 0, initials.length, bounds)
                        canvas.drawText(
                            initials,
                            marginX + logoSize / 2f - bounds.width() / 2f,
                            y + logoSize / 2f + bounds.height() / 2f,
                            monoTextPaint,
                        )
                    }
                    val textWidth = (contentWidth - logoOffset).toInt().coerceAtLeast(80)
                    val instNameLayout = buildLayout(request.institute.name, instTitlePaint, textWidth)
                    val infoLayout = buildLayout(infoLines, supportingPaint, textWidth)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y)
                        instNameLayout.draw(canvas)
                        canvas.translate(0f, instNameLayout.height + 2f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    val blockHeight = maxOf(logoSize, instNameLayout.height + infoLayout.height + 4f)
                    y += blockHeight + 8f
                    if (drawContent) canvas.drawLine(marginX, y, width - marginX, y, headerRulePaint)
                    y + 12f
                }
            }
        } finally {
            logoBitmap?.recycle()
        }
    }

    private fun buildInstituteInfoLines(request: PdfGenerationRequest): String = buildList {
        add(request.institute.address)
        val contactLine = buildList {
            add("Contact: ${request.institute.contactNumber}")
            request.institute.email?.takeIf { it.isNotBlank() }?.let { add("Email: $it") }
            request.institute.website?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.joinToString("  ·  ")
        add(contactLine)
        request.department?.let { add("Department: ${it.name}") }
        val regExtras = listOfNotNull(
            request.institute.hfrId?.takeIf { it.isNotBlank() }?.let { "HFR ID: $it" },
            request.institute.ceaNumber?.takeIf { it.isNotBlank() }?.let { "CEA Reg: $it" },
        )
        if (regExtras.isNotEmpty()) add(regExtras.joinToString("  ·  "))
    }.joinToString("\n")

    private fun drawSignatureAndSealBlock(
        canvas: Canvas,
        request: PdfGenerationRequest,
        issueDateStr: String,
        sigTitleLayout: StaticLayout,
        doctorLayout: StaticLayout,
        marginX: Float,
        width: Int,
        contentWidth: Int,
        yStart: Float,
        sigAreaHeight: Float,
        supportingPaint: TextPaint,
        supportingBoldPaint: TextPaint,
        linePaint: Paint,
    ) {
        val leftColW = (contentWidth * 0.42f).toInt()
        val sealText = buildString {
            append("Date: $issueDateStr")
            request.config.place?.trim()?.takeIf { it.isNotEmpty() }?.let { append("\nPlace: $it") }
            append("\n\nOfficial Seal / Stamp")
        }
        val leftLayout = buildLayout(sealText, supportingBoldPaint, leftColW)
        canvas.save()
        canvas.translate(marginX, yStart + sigAreaHeight * 0.35f)
        leftLayout.draw(canvas)
        canvas.restore()

        val rightColW = doctorLayout.width.toFloat()
        val rightColX = width - marginX - rightColW

        canvas.save()
        canvas.translate(rightColX, yStart)
        sigTitleLayout.draw(canvas)
        canvas.restore()

        val sigTop = yStart + sigTitleLayout.height + 4f
        val mode = SignatureMode.entries.firstOrNull { it.name == request.doctor.signatureMode }
            ?: SignatureMode.MANUAL_PRINT_AND_SIGN

        val sigBitmap = if (mode == SignatureMode.DRAW || mode == SignatureMode.IMPORT_IMAGE) {
            decodeSafeBitmap(request.config.signatureAssetSnapshotPath, rightColW.toInt(), sigAreaHeight.toInt())
        } else {
            null
        }

        if (sigBitmap != null) {
            val dest = fitAspectRect(
                srcW = sigBitmap.width,
                srcH = sigBitmap.height,
                boxLeft = rightColX,
                boxTop = sigTop,
                boxW = rightColW,
                boxH = sigAreaHeight - 8f,
            )
            canvas.drawBitmap(sigBitmap, null, dest, null)
            sigBitmap.recycle()
        }

        val sigLineY = sigTop + sigAreaHeight - 4f
        canvas.drawLine(rightColX, sigLineY, width - marginX, sigLineY, linePaint)

        canvas.save()
        canvas.translate(rightColX, sigLineY + 6f)
        doctorLayout.draw(canvas)
        canvas.restore()
    }

    private fun fitAspectRect(
        srcW: Int,
        srcH: Int,
        boxLeft: Float,
        boxTop: Float,
        boxW: Float,
        boxH: Float,
    ): Rect {
        val safeW = srcW.coerceAtLeast(1).toFloat()
        val safeH = srcH.coerceAtLeast(1).toFloat()
        val scale = minOf(boxW / safeW, boxH / safeH)
        val drawW = safeW * scale
        val drawH = safeH * scale
        return Rect(
            boxLeft.toInt(),
            (boxTop + (boxH - drawH) / 2f).toInt(),
            (boxLeft + drawW).toInt(),
            (boxTop + (boxH + drawH) / 2f).toInt(),
        )
    }

    private fun drawWatermark(canvas: Canvas, width: Float, height: Float, text: String) {
        val paint = Paint().apply {
            color = Color.argb(45, 180, 35, 24)
            textSize = minOf(width, height) * 0.12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.save()
        canvas.rotate(-35f, width / 2f, height / 2f)
        canvas.drawText(text, width / 2f, height / 2f, paint)
        canvas.restore()
    }

    private fun decodeSafeBitmap(path: String?, maxW: Int, maxH: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
            var sample = 1
            while (opts.outWidth / sample > maxW * 2 || opts.outHeight / sample > maxH * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        }.getOrNull()
    }

    private fun makeTextPaint(sizePt: Float, textColor: Int, bold: Boolean): TextPaint =
        TextPaint().apply {
            color = textColor
            textSize = sizePt
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
        .setAlignment(alignment)
        .setLineSpacing(2.0f, 1.25f)
        .setIncludePad(false)
        .build()
}
