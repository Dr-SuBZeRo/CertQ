package com.certq.core.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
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

data class PdfPageTrace(
    val pageNumber: Int,
    val widthPt: Int,
    val heightPt: Int,
    val headerBottomY: Float,
    val bodyStartY: Float,
    val bodyEndY: Float,
    val signatureTopY: Float?,
    val signatureBottomY: Float?,
    val footerTopY: Float,
    val hasContinuationHeader: Boolean,
)

data class PdfRenderTrace(
    val design: LetterheadDesign,
    val usedCustomHeader: Boolean,
    val usedLogo: Boolean,
    val logoAspectRect: Rect?,
    val bodyFontSizePt: Float,
    val pages: List<PdfPageTrace>,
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
    private val iceSurface = Color.parseColor("#EAF3F9")
    private val graphite = Color.parseColor("#263442")
    private val mutedGrey = Color.parseColor("#475569")
    private val borderGrey = Color.parseColor("#CBD5E1")

    fun generateToFile(request: PdfGenerationRequest, outputFile: File): Result<File> =
        generateToFileWithTrace(request, outputFile).map { it.first }

    fun generateToFileWithTrace(
        request: PdfGenerationRequest,
        outputFile: File,
    ): Result<Pair<File, PdfRenderTrace>> = runCatching {
        outputFile.parentFile?.mkdirs()
        val (totalPages, _) = renderDocument(request = request, writer = null, totalPages = 1)
        val writer = writerFactory()
        try {
            val (_, trace) = renderDocument(request = request, writer = writer, totalPages = totalPages)
            FileOutputStream(outputFile).use { out ->
                writer.writeTo(out)
            }
            outputFile to trace
        } finally {
            writer.close()
        }
    }

    private fun renderDocument(
        request: PdfGenerationRequest,
        writer: PdfDocumentWriter?,
        totalPages: Int,
    ): Pair<Int, PdfRenderTrace> {
        val design = LetterheadDesign.fromId(request.institute.letterheadId)
        val width = request.paperSize.widthPt
        val height = request.paperSize.heightPt
        val baseMarginX = if (request.paperSize == PdfPaperSize.A5) 28f else 42f
        val marginX = if (design == LetterheadDesign.MODERN_MEDICAL) baseMarginX + 6f else baseMarginX
        val marginY = if (request.paperSize == PdfPaperSize.A5) 22f else 24f
        val contentWidth = (width - marginX - baseMarginX).toInt().coerceAtLeast(100)
        val footerReservedHeight = 32f
        val bottomLimit = height - marginY - footerReservedHeight

        val scale = if (request.paperSize == PdfPaperSize.A5) 0.90f else 1.0f
        val bodyFontPt = maxOf(10.5f, 11.2f * scale)

        val instTitlePaint = makeTextPaint(14.5f * scale, midnightBlue, bold = true)
        val docTitlePaint = makeTextPaint(15.0f * scale, midnightBlue, bold = true)
        val certNoPaint = makeTextPaint(10.0f * scale, graphite, bold = true)
        val sectionHeadingPaint = makeTextPaint(11.0f * scale, midnightBlue, bold = true)
        val bodyPaint = makeTextPaint(bodyFontPt, graphite, bold = false)
        val supportingPaint = makeTextPaint(9.2f * scale, mutedGrey, bold = false)
        val supportingBoldPaint = makeTextPaint(9.6f * scale, graphite, bold = true)
        val footerPaint = makeTextPaint(8.2f * scale, mutedGrey, bold = false)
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

        val pageTraces = mutableListOf<PdfPageTrace>()
        var currentHeaderBottomY = y
        var currentBodyStartY = y
        var currentBodyEndY = y
        var currentSigTopY: Float? = null
        var currentSigBottomY: Float? = null
        var currentHasContHeader = false
        var usedCustomHeader = false
        var usedLogo = false
        var recordedLogoRect: Rect? = null

        if (writer != null) {
            drawPageFrame(
                canvas = canvas,
                design = design,
                width = width,
                height = height,
                baseMarginX = baseMarginX,
                marginY = marginY,
            )
        }

        fun finishCurrentPage() {
            val footerTopY = height - marginY - footerReservedHeight + 6f
            if (writer != null) {
                drawCoordinatedFooter(
                    canvas = canvas,
                    design = design,
                    request = request,
                    pageNumber = pageNumber,
                    totalPages = totalPages,
                    width = width,
                    baseMarginX = baseMarginX,
                    marginX = marginX,
                    footerTopY = footerTopY,
                    footerPaint = footerPaint,
                    supportingBoldPaint = supportingBoldPaint,
                    linePaint = linePaint,
                )
                if (!request.watermarkText.isNullOrBlank()) {
                    drawWatermark(canvas, width.toFloat(), height.toFloat(), request.watermarkText)
                }
                writer.finishCurrentPage()
            }
            pageTraces += PdfPageTrace(
                pageNumber = pageNumber,
                widthPt = width,
                heightPt = height,
                headerBottomY = currentHeaderBottomY,
                bodyStartY = currentBodyStartY,
                bodyEndY = currentBodyEndY,
                signatureTopY = currentSigTopY,
                signatureBottomY = currentSigBottomY,
                footerTopY = footerTopY,
                hasContinuationHeader = currentHasContHeader,
            )
        }

        fun startNewPage(continuationContext: String? = null) {
            finishCurrentPage()
            pageNumber += 1
            canvas = writer?.startPage(width, height, pageNumber) ?: dummyCanvas!!
            y = marginY
            currentSigTopY = null
            currentSigBottomY = null
            currentHasContHeader = true
            if (writer != null) {
                drawPageFrame(
                    canvas = canvas,
                    design = design,
                    width = width,
                    height = height,
                    baseMarginX = baseMarginX,
                    marginY = marginY,
                )
            }
            y = drawContinuationHeader(
                canvas = canvas,
                drawContent = writer != null,
                design = design,
                request = request,
                continuationContext = continuationContext,
                marginX = marginX,
                width = width,
                baseMarginX = baseMarginX,
                contentWidth = contentWidth,
                yStart = y,
                footerPaint = footerPaint,
                supportingBoldPaint = supportingBoldPaint,
                linePaint = linePaint,
            )
            currentHeaderBottomY = y
            currentBodyStartY = y
            currentBodyEndY = y
        }

        fun ensureSpace(neededHeight: Float, continuationContext: String? = null) {
            if (y + neededHeight > bottomLimit) {
                startNewPage(continuationContext)
            }
        }

        // Zone A: Header / Institutional Identity (custom header + logo + selected built-in design)
        val headerResult = drawHeaderBlock(
            canvas = canvas,
            drawContent = writer != null,
            design = design,
            request = request,
            baseMarginX = baseMarginX,
            marginX = marginX,
            width = width,
            contentWidth = contentWidth,
            yStart = y,
            scale = scale,
            instTitlePaint = instTitlePaint,
            supportingPaint = supportingPaint,
            headerRulePaint = headerRulePaint,
        )
        y = headerResult.bottomY
        usedCustomHeader = headerResult.usedCustomHeader
        usedLogo = headerResult.usedLogo
        recordedLogoRect = headerResult.logoRect
        currentHeaderBottomY = y

        // Zone B: Distinct Certificate Title & Reference Band
        val issueDateStr = SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH).format(Date(request.issuedAtMillis))
        y = drawTitleAndReferenceBand(
            canvas = canvas,
            drawContent = writer != null,
            design = design,
            request = request,
            issueDateStr = issueDateStr,
            marginX = marginX,
            contentWidth = contentWidth,
            yStart = y,
            docTitlePaint = docTitlePaint,
            certNoPaint = certNoPaint,
            linePaint = linePaint,
        )
        currentBodyStartY = y

        // Zone C1: Concise Patient Details & Optional Addressee
        val addresseeText = request.config.addressee?.trim()?.takeIf { it.isNotEmpty() }
            ?: request.payload?.addressee?.trim()?.takeIf { it.isNotEmpty() }
        if (addresseeText != null) {
            val addrLayout = buildLayout("To: $addresseeText", supportingBoldPaint, contentWidth)
            ensureSpace(addrLayout.height + 6f)
            if (writer != null) {
                canvas.save()
                canvas.translate(marginX, y)
                addrLayout.draw(canvas)
                canvas.restore()
            }
            y += addrLayout.height + 6f
        }

        val patientMetaParts = buildList {
            add("Patient: ${request.patient.title} ${request.patient.fullName}".trim())
            if (request.patient.dobOrAge.isNotBlank()) add(request.patient.dobOrAge)
            request.patient.gender?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.joinToString("  ·  ")
        val patientLineLayout = buildLayout(patientMetaParts, supportingBoldPaint, contentWidth)
        ensureSpace(patientLineLayout.height + 10f)
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            patientLineLayout.draw(canvas)
            canvas.restore()
        }
        y += patientLineLayout.height + 5f

        // Zone C2: Certification Wording Paragraphs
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

        // Zone C3: Key Facts Strip (restrained structured summary)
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
            val factsText = facts.joinToString("   ·   ") { "${it.first}: ${it.second}" }
            val factsLayout = buildLayout(factsText, supportingPaint, contentWidth)
            ensureSpace(factsLayout.height + 12f)
            if (writer != null) {
                val bandRect = RectF(marginX, y, marginX + contentWidth, y + factsLayout.height + 8f)
                val bandPaint = Paint().apply { color = iceSurface; isAntiAlias = true }
                canvas.drawRect(bandRect, bandPaint)
                canvas.save()
                canvas.translate(marginX + 6f, y + 4f)
                factsLayout.draw(canvas)
                canvas.restore()
            }
            y += factsLayout.height + 12f
        }

        // Zone C4: Identification Marks
        val marksHeadingLayout = buildLayout("Identification Marks:", sectionHeadingPaint, contentWidth)
        val marksBodyLayout = buildLayout(
            "1. ${request.patient.identificationMark1}\n2. ${request.patient.identificationMark2}",
            bodyPaint,
            contentWidth,
        )
        ensureSpace(marksHeadingLayout.height + marksBodyLayout.height + 10f)
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            marksHeadingLayout.draw(canvas)
            canvas.translate(0f, marksHeadingLayout.height + 3f)
            marksBodyLayout.draw(canvas)
            canvas.restore()
        }
        y += marksHeadingLayout.height + marksBodyLayout.height + 8f
        currentBodyEndY = y

        // Zone D: Doctor Signature & Institutional Seal Block
        val doctorLines = buildList {
            add(request.doctor.fullName)
            add(request.doctor.qualification)
            if (!request.doctor.specialization.isNullOrBlank()) add(request.doctor.specialization)
            add("${request.doctor.medicalCouncil} · Reg. No.: ${request.doctor.registrationNumber}")
            if (!request.doctor.hprId.isNullOrBlank()) add("ABDM HPR ID: ${request.doctor.hprId}")
        }.joinToString("\n")
        val rightColWDoctor = (contentWidth * 0.50f).toInt()
        val doctorLayout = buildLayout(doctorLines, supportingPaint, rightColWDoctor)
        val sigTitleLayout = buildLayout("Signature of the Registered Medical Practitioner", supportingBoldPaint, rightColWDoctor)
        val sigAreaHeight = 36f * scale
        val sigBlockHeight = sigTitleLayout.height + sigAreaHeight + doctorLayout.height + 12f

        if (y + sigBlockHeight > bottomLimit) {
            startNewPage("Signature & Seal")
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
                onNewPage = { startNewPage("Signature & Seal") },
            )
            currentBodyEndY = y
            y += 10f
        }

        val anchoredY = maxOf(y + 8f, bottomLimit - sigBlockHeight - 4f)
        currentSigTopY = anchoredY
        currentSigBottomY = anchoredY + sigBlockHeight
        if (writer != null) {
            drawSignatureAndSealBlock(
                canvas = canvas,
                request = request,
                issueDateStr = issueDateStr,
                sigTitleLayout = sigTitleLayout,
                doctorLayout = doctorLayout,
                marginX = marginX,
                width = width,
                baseMarginX = baseMarginX,
                contentWidth = contentWidth,
                yStart = anchoredY,
                sigAreaHeight = sigAreaHeight,
                supportingPaint = supportingPaint,
                supportingBoldPaint = supportingBoldPaint,
                linePaint = linePaint,
            )
        }

        finishCurrentPage()
        return pageNumber to PdfRenderTrace(
            design = design,
            usedCustomHeader = usedCustomHeader,
            usedLogo = usedLogo,
            logoAspectRect = recordedLogoRect,
            bodyFontSizePt = bodyFontPt,
            pages = pageTraces,
        )
    }

    private fun drawPageFrame(
        canvas: Canvas,
        design: LetterheadDesign,
        width: Int,
        height: Int,
        baseMarginX: Float,
        marginY: Float,
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        when (design) {
            LetterheadDesign.CLINICAL_BLUE -> {
                val topBar = Paint().apply { color = midnightBlue; isAntiAlias = true }
                canvas.drawRect(0f, 0f, w, 4.5f, topBar)
                val footerBand = Paint().apply { color = iceSurface; isAntiAlias = true }
                canvas.drawRect(0f, h - marginY - 32f, w, h, footerBand)
            }
            LetterheadDesign.HOSPITAL_PROFESSIONAL -> {
                val framePaint = Paint().apply {
                    color = borderGrey
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                    isAntiAlias = true
                }
                val inset = (baseMarginX * 0.45f).coerceAtLeast(12f)
                canvas.drawRect(inset, inset, w - inset, h - inset, framePaint)
                val barPaint = Paint().apply { color = midnightBlue; isAntiAlias = true }
                canvas.drawRect(inset, inset, w - inset, inset + 3f, barPaint)
                canvas.drawRect(inset, h - inset - 2.5f, w - inset, h - inset, barPaint)
            }
            LetterheadDesign.MINIMAL -> {
                val cornerPaint = Paint().apply {
                    color = borderGrey
                    strokeWidth = 1.0f
                    isAntiAlias = true
                }
                val c = (baseMarginX * 0.45f).coerceAtLeast(12f)
                val len = 14f
                // Top-left & top-right subtle corner motifs
                canvas.drawLine(c, c, c + len, c, cornerPaint)
                canvas.drawLine(c, c, c, c + len, cornerPaint)
                canvas.drawLine(w - c - len, c, w - c, c, cornerPaint)
                canvas.drawLine(w - c, c, w - c, c + len, cornerPaint)
                // Bottom-left & bottom-right
                canvas.drawLine(c, h - c, c + len, h - c, cornerPaint)
                canvas.drawLine(c, h - c - len, c, h - c, cornerPaint)
                canvas.drawLine(w - c - len, h - c, w - c, h - c, cornerPaint)
                canvas.drawLine(w - c, h - c - len, w - c, h - c, cornerPaint)
            }
            LetterheadDesign.MODERN_MEDICAL -> {
                val blueStrip = Paint().apply { color = clinicalBlue; isAntiAlias = true }
                val aquaStrip = Paint().apply { color = aquaAccent; isAntiAlias = true }
                canvas.drawRect(0f, 0f, 5f, h, blueStrip)
                canvas.drawRect(5f, 0f, 7.5f, h, aquaStrip)
            }
            LetterheadDesign.TRADITIONAL_MEDICAL -> {
                val outer = Paint().apply {
                    color = midnightBlue
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f
                    isAntiAlias = true
                }
                val inner = Paint().apply {
                    color = borderGrey
                    style = Paint.Style.STROKE
                    strokeWidth = 0.6f
                    isAntiAlias = true
                }
                val oInset = (baseMarginX * 0.42f).coerceAtLeast(12f)
                val iInset = oInset + 3.5f
                canvas.drawRect(oInset, oInset, w - oInset, h - oInset, outer)
                canvas.drawRect(iInset, iInset, w - iInset, h - iInset, inner)
            }
        }
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        drawContent: Boolean,
        design: LetterheadDesign,
        request: PdfGenerationRequest,
        continuationContext: String?,
        marginX: Float,
        width: Int,
        baseMarginX: Float,
        contentWidth: Int,
        yStart: Float,
        footerPaint: TextPaint,
        supportingBoldPaint: TextPaint,
        linePaint: Paint,
    ): Float {
        var y = yStart
        val title = buildString {
            append(request.institute.name)
            append("  ·  Cert No: ${request.certificateNumber}")
            append("  ·  ${request.patient.title} ${request.patient.fullName}".trim())
            if (!continuationContext.isNullOrBlank()) append("  ($continuationContext)")
        }
        val layout = buildLayout(title, if (design == LetterheadDesign.HOSPITAL_PROFESSIONAL) supportingBoldPaint else footerPaint, contentWidth)
        if (drawContent) {
            if (design == LetterheadDesign.CLINICAL_BLUE || design == LetterheadDesign.MODERN_MEDICAL) {
                val tint = Paint().apply { color = iceSurface; isAntiAlias = true }
                canvas.drawRect(marginX, y, width - baseMarginX, y + layout.height + 6f, tint)
            }
            canvas.save()
            canvas.translate(marginX, y + 3f)
            layout.draw(canvas)
            canvas.restore()
            val ruleColor = when (design) {
                LetterheadDesign.MODERN_MEDICAL -> aquaAccent
                LetterheadDesign.MINIMAL -> borderGrey
                else -> midnightBlue
            }
            val rule = Paint(linePaint).apply { color = ruleColor; strokeWidth = 1.0f }
            canvas.drawLine(marginX, y + layout.height + 8f, width - baseMarginX, y + layout.height + 8f, rule)
        }
        y += layout.height + 16f
        return y
    }

    private fun drawCoordinatedFooter(
        canvas: Canvas,
        design: LetterheadDesign,
        request: PdfGenerationRequest,
        pageNumber: Int,
        totalPages: Int,
        width: Int,
        baseMarginX: Float,
        marginX: Float,
        footerTopY: Float,
        footerPaint: TextPaint,
        supportingBoldPaint: TextPaint,
        linePaint: Paint,
    ) {
        val rightEdge = width - baseMarginX
        val ruleColor = when (design) {
            LetterheadDesign.MODERN_MEDICAL -> aquaAccent
            LetterheadDesign.MINIMAL -> borderGrey
            else -> midnightBlue
        }
        val rulePaint = Paint(linePaint).apply {
            color = ruleColor
            strokeWidth = if (design == LetterheadDesign.MINIMAL) 0.6f else 1.0f
        }
        canvas.drawLine(marginX, footerTopY, rightEdge, footerTopY, rulePaint)
        if (design == LetterheadDesign.TRADITIONAL_MEDICAL) {
            val thin = Paint(linePaint).apply { color = borderGrey; strokeWidth = 0.5f }
            canvas.drawLine(marginX, footerTopY + 2.5f, rightEdge, footerTopY + 2.5f, thin)
        }

        val leftText = "${request.institute.name}  ·  ${request.institute.contactNumber}"
        val rightText = "${request.certificateNumber}  ·  Page $pageNumber of $totalPages"
        val textY = footerTopY + 6f
        val leftW = ((rightEdge - marginX) * 0.58f).toInt().coerceAtLeast(60)
        val rightW = ((rightEdge - marginX) * 0.42f).toInt().coerceAtLeast(60)

        val leftLayout = buildLayout(leftText, footerPaint, leftW, Layout.Alignment.ALIGN_NORMAL)
        val rightLayout = buildLayout(
            rightText,
            if (design == LetterheadDesign.CLINICAL_BLUE || design == LetterheadDesign.HOSPITAL_PROFESSIONAL) supportingBoldPaint else footerPaint,
            rightW,
            Layout.Alignment.ALIGN_OPPOSITE,
        )

        canvas.save()
        canvas.translate(marginX, textY)
        leftLayout.draw(canvas)
        canvas.restore()

        canvas.save()
        canvas.translate(rightEdge - rightW, textY)
        rightLayout.draw(canvas)
        canvas.restore()
    }

    private data class HeaderRenderResult(
        val bottomY: Float,
        val usedCustomHeader: Boolean,
        val usedLogo: Boolean,
        val logoRect: Rect?,
    )

    private fun drawHeaderBlock(
        canvas: Canvas,
        drawContent: Boolean,
        design: LetterheadDesign,
        request: PdfGenerationRequest,
        baseMarginX: Float,
        marginX: Float,
        width: Int,
        contentWidth: Int,
        yStart: Float,
        scale: Float,
        instTitlePaint: TextPaint,
        supportingPaint: TextPaint,
        headerRulePaint: Paint,
    ): HeaderRenderResult {
        var y = yStart
        val rightEdge = width - baseMarginX
        val customHeaderBitmap = decodeSafeBitmap(request.config.headerAssetSnapshotPath, contentWidth, 80)
        val usedCustomHeader = customHeaderBitmap != null
        if (customHeaderBitmap != null) {
            val destRect = fitAspectRect(
                srcW = customHeaderBitmap.width,
                srcH = customHeaderBitmap.height,
                boxLeft = marginX,
                boxTop = y,
                boxW = contentWidth.toFloat(),
                boxH = 56f * scale,
            )
            if (drawContent) {
                canvas.drawBitmap(customHeaderBitmap, null, destRect, null)
            }
            val usedH = (destRect.bottom - y).coerceAtLeast(18f)
            customHeaderBitmap.recycle()
            y += usedH + 6f
        }

        val logoBitmap = decodeSafeBitmap(request.config.logoAssetSnapshotPath, 140, 100)
        val usedLogo = logoBitmap != null
        var recordedLogoRect: Rect? = null

        val infoLines = buildInstituteInfoLines(request)
        val regLines = buildInstituteRegLines(request)

        val endY = try {
            when (design) {
                LetterheadDesign.TRADITIONAL_MEDICAL -> {
                    if (logoBitmap != null) {
                        val logoBoxW = 68f * scale
                        val logoBoxH = 40f * scale
                        val dest = fitAspectRect(
                            srcW = logoBitmap.width,
                            srcH = logoBitmap.height,
                            boxLeft = marginX + (contentWidth - logoBoxW) / 2f,
                            boxTop = y,
                            boxW = logoBoxW,
                            boxH = logoBoxH,
                        )
                        // Center horizontally inside box
                        val wDiff = (logoBoxW - dest.width()) / 2f
                        val centered = Rect(
                            (dest.left + wDiff).toInt(),
                            dest.top,
                            (dest.right + wDiff).toInt(),
                            dest.bottom,
                        )
                        recordedLogoRect = centered
                        if (drawContent) canvas.drawBitmap(logoBitmap, null, centered, null)
                        y += logoBoxH + 4f
                    }
                    val tradTitlePaint = makeTextPaint(instTitlePaint.textSize + 1.5f, midnightBlue, bold = true)
                    val combinedInfo = if (regLines.isNotBlank()) "$infoLines\n$regLines" else infoLines
                    val titleLayout = buildLayout(request.institute.name, tradTitlePaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
                    val infoLayout = buildLayout(combinedInfo, supportingPaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX, y)
                        titleLayout.draw(canvas)
                        canvas.translate(0f, titleLayout.height + 2f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += titleLayout.height + infoLayout.height + 8f
                    if (drawContent) {
                        val doubleRule = Paint(headerRulePaint).apply { color = midnightBlue; strokeWidth = 1.4f }
                        val thinRule = Paint(headerRulePaint).apply { color = borderGrey; strokeWidth = 0.6f }
                        canvas.drawLine(marginX, y, rightEdge, y, doubleRule)
                        canvas.drawLine(marginX, y + 3f, rightEdge, y + 3f, thinRule)
                    }
                    y + 10f
                }

                LetterheadDesign.MINIMAL -> {
                    val logoBoxW = 54f * scale
                    val logoBoxH = 40f * scale
                    val logoOffset = if (logoBitmap != null) logoBoxW + 10f else 0f
                    if (logoBitmap != null) {
                        val dest = fitAspectRect(logoBitmap.width, logoBitmap.height, marginX, y, logoBoxW, logoBoxH)
                        recordedLogoRect = dest
                        if (drawContent) canvas.drawBitmap(logoBitmap, null, dest, null)
                    }
                    val textWidth = (contentWidth - logoOffset).toInt().coerceAtLeast(80)
                    val combinedInfo = if (regLines.isNotBlank()) "$infoLines\n$regLines" else infoLines
                    val minTitlePaint = makeTextPaint(instTitlePaint.textSize, graphite, bold = true)
                    val instNameLayout = buildLayout(request.institute.name, minTitlePaint, textWidth)
                    val infoLayout = buildLayout(combinedInfo, supportingPaint, textWidth)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y)
                        instNameLayout.draw(canvas)
                        canvas.translate(0f, instNameLayout.height + 2f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    val blockHeight = maxOf(if (logoBitmap != null) logoBoxH else 0f, instNameLayout.height + infoLayout.height + 4f)
                    y += blockHeight + 6f
                    if (drawContent) {
                        val subtleRule = Paint(headerRulePaint).apply { color = borderGrey; strokeWidth = 0.6f }
                        canvas.drawLine(marginX, y, rightEdge, y, subtleRule)
                    }
                    y + 10f
                }

                LetterheadDesign.MODERN_MEDICAL -> {
                    val barOffset = 10f
                    val logoBoxW = 58f * scale
                    val logoBoxH = 42f * scale
                    val logoOffset = if (logoBitmap != null) logoBoxW + 10f else 0f
                    if (logoBitmap != null) {
                        val dest = fitAspectRect(logoBitmap.width, logoBitmap.height, marginX + barOffset, y + 4f, logoBoxW, logoBoxH)
                        recordedLogoRect = dest
                        if (drawContent) canvas.drawBitmap(logoBitmap, null, dest, null)
                    }
                    val textWidth = (contentWidth - barOffset - logoOffset - 8f).toInt().coerceAtLeast(80)
                    val combinedInfo = if (regLines.isNotBlank()) "$infoLines\n$regLines" else infoLines
                    val modTitlePaint = makeTextPaint(instTitlePaint.textSize, clinicalBlue, bold = true)
                    val instNameLayout = buildLayout(request.institute.name, modTitlePaint, textWidth)
                    val infoLayout = buildLayout(combinedInfo, supportingPaint, textWidth)
                    val blockHeight = maxOf(if (logoBitmap != null) logoBoxH + 8f else 0f, instNameLayout.height + infoLayout.height + 10f)
                    if (drawContent) {
                        val bgPaint = Paint().apply { color = iceSurface; isAntiAlias = true }
                        canvas.drawRect(marginX, y, rightEdge, y + blockHeight, bgPaint)
                        val accentBarPaint = Paint().apply { color = aquaAccent; isAntiAlias = true }
                        canvas.drawRect(marginX, y, marginX + 4f, y + blockHeight, accentBarPaint)
                        canvas.save()
                        canvas.translate(marginX + barOffset + logoOffset, y + 4f)
                        instNameLayout.draw(canvas)
                        canvas.translate(0f, instNameLayout.height + 2f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += blockHeight + 6f
                    if (drawContent) {
                        val aquaRule = Paint(headerRulePaint).apply { color = aquaAccent; strokeWidth = 1.0f }
                        canvas.drawLine(marginX, y, rightEdge, y, aquaRule)
                    }
                    y + 10f
                }

                LetterheadDesign.HOSPITAL_PROFESSIONAL -> {
                    val logoBoxW = 58f * scale
                    val logoBoxH = 44f * scale
                    val logoOffset = if (logoBitmap != null) logoBoxW + 10f else 0f
                    if (logoBitmap != null) {
                        val dest = fitAspectRect(logoBitmap.width, logoBitmap.height, marginX + 2f, y + 2f, logoBoxW - 4f, logoBoxH - 4f)
                        recordedLogoRect = dest
                        if (drawContent) {
                            val boxBg = Paint().apply { color = iceSurface; isAntiAlias = true }
                            val boxStroke = Paint().apply { color = borderGrey; style = Paint.Style.STROKE; strokeWidth = 0.7f; isAntiAlias = true }
                            canvas.drawRect(marginX, y, marginX + logoBoxW, y + logoBoxH, boxBg)
                            canvas.drawRect(marginX, y, marginX + logoBoxW, y + logoBoxH, boxStroke)
                            canvas.drawBitmap(logoBitmap, null, dest, null)
                        }
                    }
                    val remainingW = (contentWidth - logoOffset).toInt().coerceAtLeast(100)
                    val useTwoCols = remainingW >= 340 && regLines.isNotBlank()
                    val leftTextW = if (useTwoCols) (remainingW * 0.62f).toInt() else remainingW
                    val rightTextW = (remainingW - leftTextW - 8).coerceAtLeast(80)

                    val hospTitlePaint = makeTextPaint(instTitlePaint.textSize, midnightBlue, bold = true)
                    val instNameLayout = buildLayout(request.institute.name.uppercase(Locale.ENGLISH), hospTitlePaint, leftTextW)
                    val leftInfoLayout = buildLayout(if (useTwoCols) infoLines else if (regLines.isNotBlank()) "$infoLines\n$regLines" else infoLines, supportingPaint, leftTextW)
                    val rightRegLayout = if (useTwoCols) buildLayout(regLines, supportingPaint, rightTextW, Layout.Alignment.ALIGN_OPPOSITE) else null

                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y)
                        instNameLayout.draw(canvas)
                        canvas.translate(0f, instNameLayout.height + 2f)
                        leftInfoLayout.draw(canvas)
                        canvas.restore()
                        if (rightRegLayout != null) {
                            canvas.save()
                            canvas.translate(rightEdge - rightTextW, y + 2f)
                            rightRegLayout.draw(canvas)
                            canvas.restore()
                        }
                    }
                    val textH = maxOf(instNameLayout.height + leftInfoLayout.height + 4f, rightRegLayout?.height?.toFloat() ?: 0f)
                    val blockHeight = maxOf(if (logoBitmap != null) logoBoxH else 0f, textH)
                    y += blockHeight + 8f
                    if (drawContent) {
                        val primaryRule = Paint(headerRulePaint).apply { color = midnightBlue; strokeWidth = 1.4f }
                        val secondaryRule = Paint(headerRulePaint).apply { color = borderGrey; strokeWidth = 0.6f }
                        canvas.drawLine(marginX, y, rightEdge, y, primaryRule)
                        canvas.drawLine(marginX, y + 2.5f, rightEdge, y + 2.5f, secondaryRule)
                    }
                    y + 10f
                }

                LetterheadDesign.CLINICAL_BLUE -> {
                    val logoBoxW = 58f * scale
                    val logoBoxH = 42f * scale
                    val logoOffset = if (logoBitmap != null) logoBoxW + 10f else 0f
                    if (logoBitmap != null) {
                        val dest = fitAspectRect(logoBitmap.width, logoBitmap.height, marginX + 2f, y + 4f, logoBoxW - 4f, logoBoxH - 4f)
                        recordedLogoRect = dest
                        if (drawContent) {
                            canvas.drawBitmap(logoBitmap, null, dest, null)
                        }
                    }
                    val textWidth = (contentWidth - logoOffset - 8f).toInt().coerceAtLeast(80)
                    val combinedInfo = if (regLines.isNotBlank()) "$infoLines\n$regLines" else infoLines
                    val instNameLayout = buildLayout(request.institute.name, instTitlePaint, textWidth)
                    val infoLayout = buildLayout(combinedInfo, supportingPaint, textWidth)
                    val blockHeight = maxOf(if (logoBitmap != null) logoBoxH + 4f else 0f, instNameLayout.height + infoLayout.height + 8f)
                    if (drawContent) {
                        val headerTint = Paint().apply { color = iceSurface; isAntiAlias = true }
                        canvas.drawRect(0f, 4.5f, width.toFloat(), y + blockHeight + 4f, headerTint)
                        if (logoBitmap != null && recordedLogoRect != null) {
                            canvas.drawBitmap(logoBitmap, null, recordedLogoRect, null)
                        }
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y + 2f)
                        instNameLayout.draw(canvas)
                        canvas.translate(0f, instNameLayout.height + 2f)
                        infoLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += blockHeight + 6f
                    if (drawContent) canvas.drawLine(marginX, y, rightEdge, y, headerRulePaint)
                    y + 10f
                }
            }
        } finally {
            logoBitmap?.recycle()
        }

        return HeaderRenderResult(
            bottomY = endY,
            usedCustomHeader = usedCustomHeader,
            usedLogo = usedLogo,
            logoRect = recordedLogoRect,
        )
    }

    private fun drawTitleAndReferenceBand(
        canvas: Canvas,
        drawContent: Boolean,
        design: LetterheadDesign,
        request: PdfGenerationRequest,
        issueDateStr: String,
        marginX: Float,
        contentWidth: Int,
        yStart: Float,
        docTitlePaint: TextPaint,
        certNoPaint: TextPaint,
        linePaint: Paint,
    ): Float {
        var y = yStart
        val formalTitle = CertificateTemplateRegistry.getTemplate(request.certificateType).title
        val refLine = buildList {
            add("Certificate No.: ${request.certificateNumber}")
            add("Date: $issueDateStr")
            request.config.place?.trim()?.takeIf { it.isNotEmpty() }?.let { add("Place: $it") }
        }.joinToString("   ·   ")

        val titleLayout = buildLayout(formalTitle, docTitlePaint, contentWidth - 12, Layout.Alignment.ALIGN_CENTER)
        val refLayout = buildLayout(refLine, certNoPaint, contentWidth - 12, Layout.Alignment.ALIGN_CENTER)
        val bandH = titleLayout.height + refLayout.height + 8f

        if (drawContent) {
            if (design != LetterheadDesign.MINIMAL) {
                val bandBg = Paint().apply { color = iceSurface; isAntiAlias = true }
                canvas.drawRect(marginX, y, marginX + contentWidth, y + bandH, bandBg)
            }
            val border = Paint(linePaint).apply {
                color = if (design == LetterheadDesign.MODERN_MEDICAL) aquaAccent else borderGrey
                strokeWidth = 0.8f
            }
            canvas.drawLine(marginX, y, marginX + contentWidth, y, border)
            canvas.drawLine(marginX, y + bandH, marginX + contentWidth, y + bandH, border)
            canvas.save()
            canvas.translate(marginX + 6f, y + 3f)
            titleLayout.draw(canvas)
            canvas.translate(0f, titleLayout.height + 2f)
            refLayout.draw(canvas)
            canvas.restore()
        }
        y += bandH + 6f
        return y
    }

    private fun buildInstituteInfoLines(request: PdfGenerationRequest): String = buildList {
        add(request.institute.address)
        val contactLine = buildList {
            add("Contact: ${request.institute.contactNumber}")
            request.institute.email?.takeIf { it.isNotBlank() }?.let { add("Email: $it") }
            request.institute.website?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.joinToString("  ·  ")
        add(contactLine)
    }.joinToString("\n")

    private fun buildInstituteRegLines(request: PdfGenerationRequest): String = buildList {
        request.department?.let { add("Department: ${it.name}") }
        val regExtras = listOfNotNull(
            request.institute.hfrId?.takeIf { it.isNotBlank() }?.let { "HFR ID: $it" },
            request.institute.ceaNumber?.takeIf { it.isNotBlank() }?.let { "CEA Reg: $it" },
        )
        if (regExtras.isNotEmpty()) add(regExtras.joinToString("  ·  "))
    }.joinToString("  ·  ")

    private fun drawSignatureAndSealBlock(
        canvas: Canvas,
        request: PdfGenerationRequest,
        issueDateStr: String,
        sigTitleLayout: StaticLayout,
        doctorLayout: StaticLayout,
        marginX: Float,
        width: Int,
        baseMarginX: Float,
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
        }
        val leftLayout = buildLayout(sealText, supportingBoldPaint, leftColW)
        canvas.save()
        canvas.translate(marginX, yStart)
        leftLayout.draw(canvas)
        canvas.restore()

        val sealBoxTop = yStart + leftLayout.height + 6f
        val sealBoxW = minOf(leftColW.toFloat() * 0.88f, 150f)
        val sealBoxH = 40f
        val sealStroke = Paint(linePaint).apply {
            color = borderGrey
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        }
        canvas.drawRect(marginX, sealBoxTop, marginX + sealBoxW, sealBoxTop + sealBoxH, sealStroke)
        val sealLabel = buildLayout("Official Seal / Stamp", supportingPaint, sealBoxW.toInt() - 8, Layout.Alignment.ALIGN_CENTER)
        canvas.save()
        canvas.translate(marginX + 4f, sealBoxTop + (sealBoxH - sealLabel.height) / 2f)
        sealLabel.draw(canvas)
        canvas.restore()

        val rightColW = doctorLayout.width.toFloat()
        val rightEdge = width - baseMarginX
        val rightColX = rightEdge - rightColW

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
        canvas.drawLine(rightColX, sigLineY, rightEdge, sigLineY, linePaint)

        canvas.save()
        canvas.translate(rightColX, sigLineY + 5f)
        doctorLayout.draw(canvas)
        canvas.restore()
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

        val lineCount = layout.lineCount
        var startLine = 0
        while (startLine < lineCount) {
            y = getY()
            val available = (bottomLimit - y).toInt()
            if (available < paint.textSize * 1.4f) {
                onNewPage()
                continue
            }
            var endLine = startLine
            while (endLine < lineCount) {
                val sliceHeight = layout.getLineBottom(endLine) - layout.getLineTop(startLine)
                if (sliceHeight <= available) {
                    endLine++
                } else {
                    break
                }
            }
            if (endLine == startLine) {
                onNewPage()
                continue
            }
            val startChar = layout.getLineStart(startLine)
            val endChar = layout.getLineEnd(endLine - 1)
            val sliceText = clean.substring(startChar, endChar).trimEnd()
            if (sliceText.isNotEmpty()) {
                val sliceLayout = buildLayout(sliceText, paint, width)
                if (draw) {
                    val c = getCanvas()
                    c.save()
                    c.translate(marginX, y)
                    sliceLayout.draw(c)
                    c.restore()
                }
                setY(y + sliceLayout.height)
            }
            startLine = endLine
            if (startLine < lineCount) {
                onNewPage()
            }
        }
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

    private fun decodeSafeBitmap(path: String?, reqWidth: Int, reqHeight: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile || file.length() < 8L) return null
        return runCatching {
            val header = ByteArray(8)
            file.inputStream().use { input ->
                val read = input.read(header)
                if (read < 3) return null
            }
            if (!InstituteMediaAssetManager.isPngBytes(header) && !InstituteMediaAssetManager.isJpegBytes(header)) {
                return null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return null
            var inSampleSize = 1
            while (srcW / (inSampleSize * 2) >= reqWidth && srcH / (inSampleSize * 2) >= reqHeight) {
                inSampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun makeTextPaint(sizePt: Float, colorInt: Int, bold: Boolean): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePt
            color = colorInt
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    ): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.04f)
            .setIncludePad(false)
            .build()
}
