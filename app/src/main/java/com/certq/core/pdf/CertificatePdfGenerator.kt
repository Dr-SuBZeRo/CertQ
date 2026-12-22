package com.certq.core.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import com.certq.core.domain.model.CertificatePayload
import com.certq.core.domain.model.CertificateTemplateRegistry
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.CertificateWordingResult
import com.certq.core.domain.model.DepartmentSnapshot
import com.certq.core.domain.model.DoctorNameFormatter
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.FitnessDecision
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.IssuanceConfigSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.LetterheadDesign
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveBasis
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.NumberToWordsFormatter
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.model.StyledParagraph
import com.certq.core.domain.model.TravelDecision
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.domain.validation.PatientAgeCalculator
import com.certq.core.domain.validation.PatientAgeDisplay
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
    val assetBaseDir: File? = null,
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
    val boldSpansApplied: Int = 0,
    val vectorIconsDrawn: Int = 0,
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
        val (totalPages, measureTrace) = renderDocument(
            request = request,
            writer = null,
            totalPages = 1,
            onePageSurplus = 0f,
        )
        val onePageSurplus = if (totalPages == 1) {
            val p1 = measureTrace.pages.first()
            val sigBottom = p1.signatureBottomY ?: p1.bodyEndY
            (p1.footerTopY - 6f - sigBottom).coerceAtLeast(0f)
        } else {
            0f
        }
        val writer = writerFactory()
        try {
            val (_, trace) = renderDocument(
                request = request,
                writer = writer,
                totalPages = totalPages,
                onePageSurplus = onePageSurplus,
            )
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
        onePageSurplus: Float = 0f,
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
        var boldSpansApplied = 0
        var vectorIconsDrawn = 0

        val topLead = if (onePageSurplus > 0f) minOf(onePageSurplus * 0.08f, 12f) else 0f
        val sectionExtra = if (onePageSurplus > 0f) minOf(onePageSurplus * 0.08f, 10f) else 0f
        val sigGap = 8f + if (onePageSurplus > 0f) minOf(onePageSurplus * 0.12f, 20f) else 0f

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
        vectorIconsDrawn += headerResult.vectorIconsDrawn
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
        y += topLead

        // Zone C1: Concise Patient Details & Optional Addressee
        val renderedWording = request.payload?.let { p ->
            CertificateWordingRenderer.renderResult(
                payload = p,
                patient = request.patient,
                institute = request.institute,
                doctor = request.doctor,
            )
        }
        val styledParagraphs = renderedWording?.styledParagraphs.orEmpty()

        val addresseeText = request.config.addressee?.trim()?.takeIf { it.isNotEmpty() }
            ?: request.payload?.addressee?.trim()?.takeIf { it.isNotEmpty() }
        if (addresseeText != null) {
            val addrLayout = buildLayout("To: $addresseeText", supportingBoldPaint, contentWidth)
            val addrH = measureLayoutHeight(addrLayout, supportingBoldPaint)
            ensureSpace(addrH + 6f)
            if (writer != null) {
                canvas.save()
                canvas.translate(marginX, y)
                addrLayout.draw(canvas)
                canvas.restore()
            }
            y += addrH + 6f
        }

        // Zone C1: Structured Patient Details Table (DOB rendered as completed age at issue date)
        val issueLocalDate = Instant.ofEpochMilli(request.issuedAtMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val patientFullLabel = "${request.patient.title} ${request.patient.fullName}".trim()
        val patientRows = buildPatientDetailsRows(request.patient, issueLocalDate)
        drawPdfTable(
            rows = patientRows,
            labelPaint = supportingBoldPaint,
            valuePaint = supportingPaint,
            linePaint = linePaint,
            headerBgColor = iceSurface,
            marginX = marginX,
            contentWidth = contentWidth,
            bottomLimit = bottomLimit,
            draw = writer != null,
            getCanvas = { canvas },
            getY = { y },
            setY = { y = it },
            onNewPage = { startNewPage("Patient Details") },
        )
        y += 5f + sectionExtra

        // Zone C2: Certification Wording Paragraphs with Clinical Typography
        val paragraphs = request.wordingText.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
        paragraphs.forEach { para ->
            val (styledPara, spanCount) = buildStyledParagraph(para, styledParagraphs, patientFullLabel)
            boldSpansApplied += spanCount
            drawWrappedLines(
                text = styledPara,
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
        y += 3f + sectionExtra

        // Zone C3: Certificate-Specific Details Table
        val specRows = buildCertificateSpecificRows(request, renderedWording)
        if (specRows.isNotEmpty()) {
            drawPdfTable(
                rows = specRows,
                labelPaint = supportingBoldPaint,
                valuePaint = supportingPaint,
                linePaint = linePaint,
                headerBgColor = null,
                marginX = marginX,
                contentWidth = contentWidth,
                bottomLimit = bottomLimit,
                draw = writer != null,
                getCanvas = { canvas },
                getY = { y },
                setY = { y = it },
                onNewPage = { startNewPage("Certificate Details") },
            )
            y += 5f + sectionExtra
        }

        // Zone C4: Identification Marks (compact two-row presentation)
        val mark1 = request.patient.identificationMark1.trim()
        val mark2 = request.patient.identificationMark2.trim()
        if (mark1.isNotEmpty() || mark2.isNotEmpty()) {
            val marksText = buildString {
                if (mark1.isNotEmpty()) append("1. $mark1")
                if (mark2.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append("2. $mark2")
                }
            }
            val marksHeadingLayout = buildLayout("Identification Marks:", supportingBoldPaint, contentWidth)
            val marksBodyLayout = buildLayout(marksText, supportingPaint, contentWidth)
            val marksHeadingH = measureLayoutHeight(marksHeadingLayout, supportingBoldPaint)
            val marksBodyH = measureLayoutHeight(marksBodyLayout, supportingPaint)
            ensureSpace(marksHeadingH + marksBodyH + 6f)
            if (writer != null) {
                canvas.save()
                canvas.translate(marginX, y)
                marksHeadingLayout.draw(canvas)
                canvas.translate(0f, marksHeadingH + 2f)
                marksBodyLayout.draw(canvas)
                canvas.restore()
            }
            y += marksHeadingH + marksBodyH + 4f
        }

        // Zone C5: Date and Place (below Identification Marks)
        val datePlaceText = buildString {
            append("Date: $issueDateStr")
            request.config.place?.trim()?.takeIf { it.isNotEmpty() }?.let { append("    ·    Place: $it") }
        }
        val datePlaceLayout = buildLayout(datePlaceText, supportingBoldPaint, contentWidth)
        val datePlaceH = measureLayoutHeight(datePlaceLayout, supportingBoldPaint)
        ensureSpace(datePlaceH + 6f)
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            datePlaceLayout.draw(canvas)
            canvas.restore()
        }
        y += datePlaceH + 4f
        currentBodyEndY = y

        // Zone D: Doctor Signature & Institutional Seal Block (content-aware placement)
        val doctorSpannable = SpannableStringBuilder().apply {
            val formattedDocName = DoctorNameFormatter.formatDisplayName(request.doctor.fullName)
            val line1 = "$formattedDocName, ${request.doctor.qualification}".trim().trimEnd(',')
            append(line1)
            setSpan(StyleSpan(Typeface.BOLD), 0, line1.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(midnightBlue), 0, line1.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            boldSpansApplied++
            request.doctor.specialization?.trim()?.takeIf { it.isNotEmpty() }?.let { spec ->
                append("\n$spec")
            }
            if (request.department != null) {
                append("\nDepartment of ${request.department.name.trim()}")
            }
            append("\n${request.doctor.medicalCouncil}")
            append("\nReg. No.: ${request.doctor.registrationNumber}")
            if (!request.doctor.hprId.isNullOrBlank()) {
                append("\nABDM HPR ID: ${request.doctor.hprId.trim()}")
            }
        }
        val rightColWDoctor = (contentWidth * 0.56f).toInt()
        val doctorInfoPaint = makeTextPaint(8.8f * scale, mutedGrey, bold = false)
        val doctorLayout = buildLayout(doctorSpannable, doctorInfoPaint, rightColWDoctor)
        val sigTitlePaint = makeTextPaint(8.8f * scale, graphite, bold = true)
        val sigTitleLayout = buildLayout("Signature of the Registered Medical Practitioner", sigTitlePaint, rightColWDoctor)
        val sigAreaHeight = 36f * scale
        val sigRightHeight = measureLayoutHeight(sigTitleLayout, sigTitlePaint) + sigAreaHeight + measureLayoutHeight(doctorLayout, doctorInfoPaint) + 8f
        val sealBoxH = 44f * scale
        val sigLeftHeight = (supportingBoldPaint.textSize * 2.6f) + sealBoxH + 8f
        val sigBlockHeight = maxOf(sigRightHeight, sigLeftHeight)

        if (y + sigGap + sigBlockHeight > bottomLimit) {
            startNewPage("Signature & Seal")
            val contextText = "Certificate No.: ${request.certificateNumber} — $patientFullLabel"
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

        val sigStartY = y + if (currentHasContHeader) 8f else sigGap
        currentSigTopY = sigStartY
        currentSigBottomY = sigStartY + sigBlockHeight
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
                yStart = sigStartY,
                sigAreaHeight = sigAreaHeight,
                sealBoxH = sealBoxH,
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
            boldSpansApplied = boldSpansApplied,
            vectorIconsDrawn = vectorIconsDrawn,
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
        val vectorIconsDrawn: Int,
    )

    private enum class InfoIconType {
        LOCATION,
        PHONE,
        EMAIL,
        GLOBE,
        REGISTRATION,
    }

    private data class InfoSegment(
        val icon: InfoIconType,
        val text: String,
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
        val customHeaderBitmap = decodeSafeBitmap(request.config.headerAssetSnapshotPath, contentWidth, 80, request.assetBaseDir)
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

        val logoBitmap = decodeSafeBitmap(request.config.logoAssetSnapshotPath, 220, 160, request.assetBaseDir)
        val usedLogo = logoBitmap != null
        var recordedLogoRect: Rect? = null
        var iconsDrawn = 0

        val isA5 = request.paperSize == PdfPaperSize.A5
        val largeLogoW = if (isA5) 68f else 86f
        val largeLogoH = if (isA5) 48f else 60f
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val infoRows = buildInstituteInfoRows(request)
        val regSegments = buildInstituteRegSegments(request)

        val endY = try {
            when (design) {
                LetterheadDesign.TRADITIONAL_MEDICAL -> {
                    if (logoBitmap != null) {
                        val logoBoxW = if (isA5) 78f else 96f
                        val logoBoxH = if (isA5) 50f else 62f
                        val dest = fitAspectRect(
                            srcW = logoBitmap.width,
                            srcH = logoBitmap.height,
                            boxLeft = marginX + (contentWidth - logoBoxW) / 2f,
                            boxTop = y,
                            boxW = logoBoxW,
                            boxH = logoBoxH,
                        )
                        val wDiff = (logoBoxW - dest.width()) / 2f
                        val centered = Rect(
                            (dest.left + wDiff).toInt(),
                            dest.top,
                            (dest.right + wDiff).toInt(),
                            dest.bottom,
                        )
                        recordedLogoRect = centered
                        if (drawContent) canvas.drawBitmap(logoBitmap, null, centered, bitmapPaint)
                        y += logoBoxH + 5f
                    }
                    val tradTitlePaint = makeTextPaint(instTitlePaint.textSize + 1.5f, midnightBlue, bold = true)
                    val titleLayout = buildLayout(request.institute.name, tradTitlePaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX, y)
                        titleLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += titleLayout.height + 4f
                    val allRows = if (regSegments.isNotEmpty()) infoRows + listOf(regSegments) else infoRows
                    val (infoBottomY, drawnCount) = drawVectorInfoRows(
                        canvas = canvas,
                        drawContent = drawContent,
                        rows = allRows,
                        paint = supportingPaint,
                        iconColor = midnightBlue,
                        startX = marginX,
                        maxWidth = contentWidth.toFloat(),
                        yStart = y,
                        centered = true,
                    )
                    iconsDrawn += drawnCount
                    y = infoBottomY + 6f
                    if (drawContent) {
                        val doubleRule = Paint(headerRulePaint).apply { color = midnightBlue; strokeWidth = 1.4f }
                        val thinRule = Paint(headerRulePaint).apply { color = borderGrey; strokeWidth = 0.6f }
                        canvas.drawLine(marginX, y, rightEdge, y, doubleRule)
                        canvas.drawLine(marginX, y + 3f, rightEdge, y + 3f, thinRule)
                    }
                    y + 10f
                }

                LetterheadDesign.MINIMAL -> {
                    val logoBoxW = if (isA5) 68f else 86f
                    val logoBoxH = if (isA5) 50f else 62f
                    val logoOffset = if (logoBitmap != null) logoBoxW + 12f else 0f
                    if (logoBitmap != null) {
                        val dest = fitAspectRect(logoBitmap.width, logoBitmap.height, marginX, y, logoBoxW, logoBoxH)
                        recordedLogoRect = dest
                        if (drawContent) canvas.drawBitmap(logoBitmap, null, dest, bitmapPaint)
                    }
                    val textWidth = (contentWidth - logoOffset).toInt().coerceAtLeast(80)
                    val minTitlePaint = makeTextPaint(instTitlePaint.textSize, graphite, bold = true)
                    val instNameLayout = buildLayout(request.institute.name, minTitlePaint, textWidth)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y)
                        instNameLayout.draw(canvas)
                        canvas.restore()
                    }
                    val allRows = if (regSegments.isNotEmpty()) infoRows + listOf(regSegments) else infoRows
                    val (infoBottomY, drawnCount) = drawVectorInfoRows(
                        canvas = canvas,
                        drawContent = drawContent,
                        rows = allRows,
                        paint = supportingPaint,
                        iconColor = graphite,
                        startX = marginX + logoOffset,
                        maxWidth = textWidth.toFloat(),
                        yStart = y + instNameLayout.height + 3f,
                        centered = false,
                    )
                    iconsDrawn += drawnCount
                    val blockHeight = maxOf(if (logoBitmap != null) logoBoxH else 0f, infoBottomY - y + 2f)
                    y += blockHeight + 6f
                    if (drawContent) {
                        val subtleRule = Paint(headerRulePaint).apply { color = borderGrey; strokeWidth = 0.6f }
                        canvas.drawLine(marginX, y, rightEdge, y, subtleRule)
                    }
                    y + 10f
                }

                LetterheadDesign.MODERN_MEDICAL -> {
                    val barOffset = 10f
                    val logoOffset = if (logoBitmap != null) largeLogoW + 12f else 0f
                    val textWidth = (contentWidth - barOffset - logoOffset - 8f).toInt().coerceAtLeast(80)
                    val modTitlePaint = makeTextPaint(instTitlePaint.textSize, clinicalBlue, bold = true)
                    val instNameLayout = buildLayout(request.institute.name, modTitlePaint, textWidth)
                    val allRows = if (regSegments.isNotEmpty()) infoRows + listOf(regSegments) else infoRows
                    val (measuredInfoBottomY, _) = drawVectorInfoRows(
                        canvas = canvas,
                        drawContent = false,
                        rows = allRows,
                        paint = supportingPaint,
                        iconColor = clinicalBlue,
                        startX = marginX + barOffset + logoOffset,
                        maxWidth = textWidth.toFloat(),
                        yStart = y + 4f + instNameLayout.height + 3f,
                        centered = false,
                    )
                    val textHeight = (measuredInfoBottomY - y) + 4f
                    val blockHeight = maxOf(if (logoBitmap != null) largeLogoH + 10f else 0f, textHeight)
                    if (logoBitmap != null) {
                        val dest = fitAspectRect(
                            logoBitmap.width,
                            logoBitmap.height,
                            marginX + barOffset,
                            y + (blockHeight - largeLogoH) / 2f,
                            largeLogoW,
                            largeLogoH,
                        )
                        recordedLogoRect = dest
                        if (drawContent) {
                            val bgPaint = Paint().apply { color = iceSurface; isAntiAlias = true }
                            canvas.drawRect(marginX, y, rightEdge, y + blockHeight, bgPaint)
                            val accentBarPaint = Paint().apply { color = aquaAccent; isAntiAlias = true }
                            canvas.drawRect(marginX, y, marginX + 4f, y + blockHeight, accentBarPaint)
                            canvas.drawBitmap(logoBitmap, null, dest, bitmapPaint)
                        }
                    } else if (drawContent) {
                        val bgPaint = Paint().apply { color = iceSurface; isAntiAlias = true }
                        canvas.drawRect(marginX, y, rightEdge, y + blockHeight, bgPaint)
                        val accentBarPaint = Paint().apply { color = aquaAccent; isAntiAlias = true }
                        canvas.drawRect(marginX, y, marginX + 4f, y + blockHeight, accentBarPaint)
                    }
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX + barOffset + logoOffset, y + 4f)
                        instNameLayout.draw(canvas)
                        canvas.restore()
                    }
                    val (_, drawnCount) = drawVectorInfoRows(
                        canvas = canvas,
                        drawContent = drawContent,
                        rows = allRows,
                        paint = supportingPaint,
                        iconColor = clinicalBlue,
                        startX = marginX + barOffset + logoOffset,
                        maxWidth = textWidth.toFloat(),
                        yStart = y + 4f + instNameLayout.height + 3f,
                        centered = false,
                    )
                    iconsDrawn += drawnCount
                    y += blockHeight + 6f
                    if (drawContent) {
                        val aquaRule = Paint(headerRulePaint).apply { color = aquaAccent; strokeWidth = 1.0f }
                        canvas.drawLine(marginX, y, rightEdge, y, aquaRule)
                    }
                    y + 10f
                }

                LetterheadDesign.HOSPITAL_PROFESSIONAL -> {
                    val logoOffset = if (logoBitmap != null) largeLogoW + 12f else 0f
                    if (logoBitmap != null) {
                        val dest = fitAspectRect(logoBitmap.width, logoBitmap.height, marginX, y, largeLogoW, largeLogoH)
                        recordedLogoRect = dest
                        if (drawContent) {
                            canvas.drawBitmap(logoBitmap, null, dest, bitmapPaint)
                        }
                    }
                    val remainingW = (contentWidth - logoOffset).toInt().coerceAtLeast(100)
                    val useTwoCols = remainingW >= 340 && regSegments.isNotEmpty()
                    val leftTextW = if (useTwoCols) (remainingW * 0.64f).toInt() else remainingW
                    val rightTextW = (remainingW - leftTextW - 10).coerceAtLeast(80)

                    val hospTitlePaint = makeTextPaint(instTitlePaint.textSize, midnightBlue, bold = true)
                    val instNameLayout = buildLayout(request.institute.name.uppercase(Locale.ENGLISH), hospTitlePaint, leftTextW)
                    if (drawContent) {
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y)
                        instNameLayout.draw(canvas)
                        canvas.restore()
                    }
                    val leftRows = if (useTwoCols || regSegments.isEmpty()) infoRows else infoRows + listOf(regSegments)
                    val (leftBottomY, leftIcons) = drawVectorInfoRows(
                        canvas = canvas,
                        drawContent = drawContent,
                        rows = leftRows,
                        paint = supportingPaint,
                        iconColor = midnightBlue,
                        startX = marginX + logoOffset,
                        maxWidth = leftTextW.toFloat(),
                        yStart = y + instNameLayout.height + 3f,
                        centered = false,
                    )
                    iconsDrawn += leftIcons
                    var rightBottomY = y
                    if (useTwoCols) {
                        val (rbY, rightIcons) = drawVectorInfoRows(
                            canvas = canvas,
                            drawContent = drawContent,
                            rows = listOf(regSegments),
                            paint = supportingPaint,
                            iconColor = midnightBlue,
                            startX = rightEdge - rightTextW,
                            maxWidth = rightTextW.toFloat(),
                            yStart = y + 2f,
                            centered = false,
                        )
                        rightBottomY = rbY
                        iconsDrawn += rightIcons
                    }
                    val textH = maxOf(leftBottomY - y, rightBottomY - y) + 4f
                    val blockHeight = maxOf(if (logoBitmap != null) largeLogoH else 0f, textH)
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
                    val logoOffset = if (logoBitmap != null) largeLogoW + 12f else 0f
                    val textWidth = (contentWidth - logoOffset - 8f).toInt().coerceAtLeast(80)
                    val instNameLayout = buildLayout(request.institute.name, instTitlePaint, textWidth)
                    val allRows = if (regSegments.isNotEmpty()) infoRows + listOf(regSegments) else infoRows
                    val (measuredInfoBottomY, _) = drawVectorInfoRows(
                        canvas = canvas,
                        drawContent = false,
                        rows = allRows,
                        paint = supportingPaint,
                        iconColor = clinicalBlue,
                        startX = marginX + logoOffset,
                        maxWidth = textWidth.toFloat(),
                        yStart = y + 2f + instNameLayout.height + 3f,
                        centered = false,
                    )
                    val textHeight = (measuredInfoBottomY - y) + 4f
                    val blockHeight = maxOf(if (logoBitmap != null) largeLogoH + 6f else 0f, textHeight)
                    if (logoBitmap != null) {
                        val dest = fitAspectRect(
                            logoBitmap.width,
                            logoBitmap.height,
                            marginX + 2f,
                            y + (blockHeight - largeLogoH) / 2f,
                            largeLogoW - 4f,
                            largeLogoH - 4f,
                        )
                        recordedLogoRect = dest
                    }
                    if (drawContent) {
                        val headerTint = Paint().apply { color = iceSurface; isAntiAlias = true }
                        canvas.drawRect(0f, 4.5f, width.toFloat(), y + blockHeight + 4f, headerTint)
                        if (logoBitmap != null && recordedLogoRect != null) {
                            canvas.drawBitmap(logoBitmap, null, recordedLogoRect, bitmapPaint)
                        }
                        canvas.save()
                        canvas.translate(marginX + logoOffset, y + 2f)
                        instNameLayout.draw(canvas)
                        canvas.restore()
                    }
                    val (_, drawnCount) = drawVectorInfoRows(
                        canvas = canvas,
                        drawContent = drawContent,
                        rows = allRows,
                        paint = supportingPaint,
                        iconColor = clinicalBlue,
                        startX = marginX + logoOffset,
                        maxWidth = textWidth.toFloat(),
                        yStart = y + 2f + instNameLayout.height + 3f,
                        centered = false,
                    )
                    iconsDrawn += drawnCount
                    y += blockHeight + 5f
                    if (drawContent) canvas.drawLine(marginX, y, rightEdge, y, headerRulePaint)
                    y + 6f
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
            vectorIconsDrawn = iconsDrawn,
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

    private fun buildInstituteInfoRows(request: PdfGenerationRequest): List<List<InfoSegment>> {
        val rows = mutableListOf<List<InfoSegment>>()
        if (request.institute.address.isNotBlank()) {
            rows += listOf(InfoSegment(InfoIconType.LOCATION, request.institute.address.trim()))
        }
        val contactRow = buildList {
            if (request.institute.contactNumber.isNotBlank()) {
                add(InfoSegment(InfoIconType.PHONE, request.institute.contactNumber.trim()))
            }
            request.institute.email?.trim()?.takeIf { it.isNotEmpty() }?.let {
                add(InfoSegment(InfoIconType.EMAIL, it))
            }
            request.institute.website?.trim()?.takeIf { it.isNotEmpty() }?.let {
                add(InfoSegment(InfoIconType.GLOBE, it))
            }
        }
        if (contactRow.isNotEmpty()) {
            rows += contactRow
        }
        return rows
    }

    private fun buildInstituteRegSegments(request: PdfGenerationRequest): List<InfoSegment> = buildList {
        request.institute.hfrId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(InfoSegment(InfoIconType.REGISTRATION, "HFR ID: $it"))
        }
        request.institute.ceaNumber?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(InfoSegment(InfoIconType.REGISTRATION, "CEA Reg: $it"))
        }
    }

    private fun drawVectorInfoRows(
        canvas: Canvas,
        drawContent: Boolean,
        rows: List<List<InfoSegment>>,
        paint: TextPaint,
        iconColor: Int,
        startX: Float,
        maxWidth: Float,
        yStart: Float,
        centered: Boolean,
    ): Pair<Float, Int> {
        var y = yStart
        var iconsDrawn = 0
        val iconSize = (paint.textSize * 0.92f).coerceIn(7.5f, 10f)
        val iconTextGap = 4f
        val segmentGap = 11f
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconColor
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Flow-wrap multi-segment rows that exceed maxWidth
        val wrappedLines = mutableListOf<List<InfoSegment>>()
        rows.forEach { row ->
            if (row.size == 1) {
                wrappedLines += row
            } else {
                var currentLine = mutableListOf<InfoSegment>()
                var currentW = 0f
                row.forEach { seg ->
                    val segW = iconSize + iconTextGap + paint.measureText(seg.text)
                    val needed = if (currentLine.isEmpty()) segW else currentW + segmentGap + segW
                    if (currentLine.isNotEmpty() && needed > maxWidth) {
                        wrappedLines += currentLine
                        currentLine = mutableListOf(seg)
                        currentW = segW
                    } else {
                        currentLine += seg
                        currentW = needed
                    }
                }
                if (currentLine.isNotEmpty()) wrappedLines += currentLine
            }
        }

        wrappedLines.forEach { line ->
            if (line.size == 1) {
                val seg = line.first()
                val textW = (maxWidth - iconSize - iconTextGap).toInt().coerceAtLeast(40)
                val layout = buildLayout(
                    text = seg.text,
                    paint = paint,
                    width = textW,
                    alignment = if (centered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL,
                )
                val rowX = if (centered) {
                    val lineActualW = minOf(maxWidth, iconSize + iconTextGap + paint.measureText(seg.text))
                    startX + ((maxWidth - lineActualW) / 2f).coerceAtLeast(0f)
                } else {
                    startX
                }
                if (drawContent) {
                    drawInfoVectorIcon(
                        canvas = canvas,
                        type = seg.icon,
                        x = rowX,
                        y = y + (paint.textSize - iconSize) * 0.45f,
                        size = iconSize,
                        paint = iconPaint,
                    )
                    canvas.save()
                    if (centered && layout.lineCount == 1) {
                        canvas.translate(rowX + iconSize + iconTextGap, y)
                        val singleLayout = buildLayout(seg.text, paint, textW, Layout.Alignment.ALIGN_NORMAL)
                        singleLayout.draw(canvas)
                    } else {
                        canvas.translate(startX + iconSize + iconTextGap, y)
                        layout.draw(canvas)
                    }
                    canvas.restore()
                }
                iconsDrawn++
                y += layout.height + 2.5f
            } else {
                val totalW = line.sumOf { (iconSize + iconTextGap + paint.measureText(it.text)).toDouble() }.toFloat() +
                    segmentGap * (line.size - 1)
                var curX = if (centered) startX + ((maxWidth - totalW) / 2f).coerceAtLeast(0f) else startX
                val lineHeight = paint.textSize * 1.25f
                line.forEach { seg ->
                    if (drawContent) {
                        drawInfoVectorIcon(
                            canvas = canvas,
                            type = seg.icon,
                            x = curX,
                            y = y + (paint.textSize - iconSize) * 0.45f,
                            size = iconSize,
                            paint = iconPaint,
                        )
                        val segLayout = buildLayout(seg.text, paint, (maxWidth - iconSize - iconTextGap).toInt().coerceAtLeast(30))
                        canvas.save()
                        canvas.translate(curX + iconSize + iconTextGap, y)
                        segLayout.draw(canvas)
                        canvas.restore()
                    }
                    iconsDrawn++
                    curX += iconSize + iconTextGap + paint.measureText(seg.text) + segmentGap
                }
                y += lineHeight + 2.5f
            }
        }
        return y to iconsDrawn
    }

    private fun drawInfoVectorIcon(
        canvas: Canvas,
        type: InfoIconType,
        x: Float,
        y: Float,
        size: Float,
        paint: Paint,
    ) {
        val cx = x + size / 2f
        val cy = y + size / 2f
        when (type) {
            InfoIconType.LOCATION -> {
                val path = Path().apply {
                    moveTo(cx, y + size * 0.95f)
                    cubicTo(x + size * 0.12f, y + size * 0.56f, x + size * 0.15f, y + size * 0.08f, cx, y + size * 0.08f)
                    cubicTo(x + size * 0.85f, y + size * 0.08f, x + size * 0.88f, y + size * 0.56f, cx, y + size * 0.95f)
                    close()
                }
                canvas.drawPath(path, paint)
                canvas.drawCircle(cx, y + size * 0.38f, size * 0.12f, paint)
            }
            InfoIconType.PHONE -> {
                val path = Path().apply {
                    moveTo(x + size * 0.22f, y + size * 0.15f)
                    lineTo(x + size * 0.38f, y + size * 0.15f)
                    lineTo(x + size * 0.43f, y + size * 0.36f)
                    lineTo(x + size * 0.32f, y + size * 0.46f)
                    quadTo(x + size * 0.42f, y + size * 0.62f, x + size * 0.55f, y + size * 0.68f)
                    lineTo(x + size * 0.65f, y + size * 0.57f)
                    lineTo(x + size * 0.85f, y + size * 0.62f)
                    lineTo(x + size * 0.85f, y + size * 0.79f)
                    quadTo(x + size * 0.75f, y + size * 0.92f, x + size * 0.52f, y + size * 0.82f)
                    quadTo(x + size * 0.18f, y + size * 0.62f, x + size * 0.15f, y + size * 0.28f)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            InfoIconType.EMAIL -> {
                val top = y + size * 0.2f
                val bottom = y + size * 0.82f
                val left = x + size * 0.08f
                val right = x + size * 0.92f
                canvas.drawRect(left, top, right, bottom, paint)
                val flap = Path().apply {
                    moveTo(left, top)
                    lineTo(cx, y + size * 0.54f)
                    lineTo(right, top)
                }
                canvas.drawPath(flap, paint)
            }
            InfoIconType.GLOBE -> {
                val r = size * 0.42f
                canvas.drawCircle(cx, cy, r, paint)
                canvas.drawLine(cx - r, cy, cx + r, cy, paint)
                canvas.drawOval(RectF(cx - r * 0.48f, cy - r, cx + r * 0.48f, cy + r), paint)
            }
            InfoIconType.REGISTRATION -> {
                val shield = Path().apply {
                    moveTo(cx, y + size * 0.08f)
                    lineTo(x + size * 0.86f, y + size * 0.22f)
                    lineTo(x + size * 0.82f, y + size * 0.62f)
                    quadTo(cx, y + size * 0.92f, cx, y + size * 0.94f)
                    quadTo(cx, y + size * 0.92f, x + size * 0.18f, y + size * 0.62f)
                    lineTo(x + size * 0.14f, y + size * 0.22f)
                    close()
                }
                canvas.drawPath(shield, paint)
                val check = Path().apply {
                    moveTo(x + size * 0.34f, y + size * 0.50f)
                    lineTo(x + size * 0.46f, y + size * 0.63f)
                    lineTo(x + size * 0.68f, y + size * 0.38f)
                }
                canvas.drawPath(check, paint)
            }
        }
    }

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
        sealBoxH: Float,
        supportingPaint: TextPaint,
        supportingBoldPaint: TextPaint,
        linePaint: Paint,
    ) {
        val leftColW = (contentWidth * 0.42f).toInt()
        val sealHeadingLayout = buildLayout(
            "Seal with Name, Designation, TNMC Registration Number and Station",
            supportingBoldPaint,
            leftColW,
        )
        canvas.save()
        canvas.translate(marginX, yStart + sigAreaHeight)
        sealHeadingLayout.draw(canvas)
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
            decodeSafeBitmap(request.config.signatureAssetSnapshotPath, rightColW.toInt(), sigAreaHeight.toInt(), request.assetBaseDir)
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

    private fun buildStyledParagraph(
        paragraph: String,
        styledParagraphs: List<StyledParagraph>,
        patientFullLabel: String,
    ): Pair<CharSequence, Int> {
        val matched = styledParagraphs.firstOrNull { it.text == paragraph }
        if (matched != null && matched.boldRanges.isNotEmpty()) {
            val builder = SpannableStringBuilder(paragraph)
            var count = 0
            matched.boldRanges.forEach { range ->
                val start = range.first.coerceIn(0, paragraph.length)
                val end = (range.last + 1).coerceIn(start, paragraph.length)
                if (end > start) {
                    builder.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    count++
                }
            }
            return builder to count
        }
        if (patientFullLabel.isNotBlank()) {
            val idx = paragraph.indexOf(patientFullLabel)
            if (idx >= 0) {
                val builder = SpannableStringBuilder(paragraph)
                builder.setSpan(
                    StyleSpan(Typeface.BOLD),
                    idx,
                    idx + patientFullLabel.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                return builder to 1
            }
        }
        return paragraph to 0
    }

    private inline fun drawWrappedLines(
        text: CharSequence,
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
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val layout = buildLayout(trimmed, paint, width)
        val measuredH = measureLayoutHeight(layout, paint)
        var y = getY()
        if (y + measuredH <= bottomLimit) {
            if (draw) {
                val c = getCanvas()
                c.save()
                c.translate(marginX, y)
                layout.draw(c)
                c.restore()
            }
            setY(y + measuredH)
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
            var endChar = layout.getLineEnd(endLine - 1)
            while (endChar > startChar && trimmed[endChar - 1].isWhitespace()) {
                endChar--
            }
            if (endChar > startChar) {
                val sliceText = trimmed.subSequence(startChar, endChar)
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

    private fun decodeSafeBitmap(
        path: String?,
        reqWidth: Int,
        reqHeight: Int,
        baseFilesDir: File? = null,
    ): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = InstituteMediaAssetManager.resolveAssetFile(baseFilesDir, path) ?: return null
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
            val opts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                this.inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun buildPatientDetailsRows(
        patient: PatientSnapshot,
        referenceDate: LocalDate,
    ): List<Pair<String, String>> {
        val rows = mutableListOf<Pair<String, String>>()
        val fullName = "${patient.title} ${patient.fullName}".trim()
        if (fullName.isNotEmpty()) {
            rows += "Patient Name" to fullName
        }
        patient.relativeName?.trim()?.takeIf { it.isNotEmpty() }?.let { relName ->
            val relLabel = patient.resolvedRelationshipLabel() ?: "Father / Guardian"
            rows += relLabel to relName
        }
        val ageText = when (val disp = PatientAgeCalculator.resolveDisplay(patient.dobOrAge, referenceDate)) {
            is PatientAgeDisplay.CurrentAge -> "${disp.years} years"
            is PatientAgeDisplay.AgeAtRegistration -> "${disp.years} years (at registration)"
            is PatientAgeDisplay.LegacyRaw -> disp.raw
            PatientAgeDisplay.Unavailable -> null
        }
        val sexText = patient.gender?.trim()?.takeIf { it.isNotEmpty() }
        val ageAndSex = listOfNotNull(ageText, sexText).joinToString(" · ")
        if (ageAndSex.isNotEmpty()) {
            rows += "Age & Sex" to ageAndSex
        }
        patient.address?.trim()?.takeIf { it.isNotEmpty() }?.let { addr ->
            rows += "Address" to addr
        }
        return rows
    }

    private fun buildCertificateSpecificRows(
        request: PdfGenerationRequest,
        renderedWording: CertificateWordingResult?,
    ): List<Pair<String, String>> {
        val payload = request.payload ?: return request.config.keyFacts.ifEmpty {
            renderedWording?.keyFacts ?: emptyList()
        }
        val rows = mutableListOf<Pair<String, String>>()
        fun fmtDate(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            return runCatching {
                LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE)
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
            }.getOrDefault(trimmed)
        }
        when (payload) {
            is MedicalLeavePayload -> {
                fmtDate(payload.examinationDate).takeIf { it.isNotEmpty() }?.let { rows += "Clinical Examination Date" to it }
                if (payload.basis == MedicalLeaveBasis.UNDER_TREATMENT_SINCE && payload.treatmentStartDate.isNotBlank()) {
                    rows += "Under Medical Care Since" to fmtDate(payload.treatmentStartDate)
                }
                val start = fmtDate(payload.restStartDate)
                val end = fmtDate(payload.restEndDate)
                if (start.isNotEmpty() && end.isNotEmpty()) {
                    rows += "Leave Period" to "$start to $end"
                }
                payload.calculatedRestDays()?.let { days ->
                    rows += "Total Duration" to NumberToWordsFormatter.formatDays(days)
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let { rows += "Remarks" to it }
            }
            is MedicalFitnessPayload -> {
                fmtDate(payload.examinationDate).takeIf { it.isNotEmpty() }?.let { rows += "Examination Date" to it }
                payload.examinationPurpose.trim().takeIf { it.isNotEmpty() }?.let { rows += "Fitness Purpose" to it }
                if (payload.fitnessDecision != FitnessDecision.UNSELECTED) {
                    rows += "Fitness Decision" to payload.fitnessDecision.label
                }
                payload.remarksOrRestrictions.trim().takeIf { it.isNotEmpty() }?.let { rows += "Restrictions / Remarks" to it }
                fmtDate(payload.validUntil).takeIf { it.isNotEmpty() }?.let { rows += "Valid Until" to it }
            }
            is JobJoiningFitnessPayload -> {
                payload.employerName.trim().takeIf { it.isNotEmpty() }?.let { rows += "Employer / Organisation" to it }
                payload.designation.trim().takeIf { it.isNotEmpty() }?.let { rows += "Designation" to it }
                fmtDate(payload.examinationDate).takeIf { it.isNotEmpty() }?.let { rows += "Examination Date" to it }
                if (payload.fitnessDecision != FitnessDecision.UNSELECTED) {
                    rows += "Fitness Decision" to payload.fitnessDecision.label
                }
                payload.remarksOrRestrictions.trim().takeIf { it.isNotEmpty() }?.let { rows += "Restrictions / Remarks" to it }
            }
            is MedicalLeaveExtensionPayload -> {
                payload.originalCertificateReference.trim().takeIf { it.isNotEmpty() }?.let { rows += "Original Certificate" to it }
                val origS = fmtDate(payload.originalLeaveStartDate)
                val origE = fmtDate(payload.originalLeaveEndDate)
                if (origS.isNotEmpty() && origE.isNotEmpty()) {
                    rows += "Original Leave Period" to "$origS to $origE"
                }
                val extS = fmtDate(payload.extendedLeaveStartDate)
                val extE = fmtDate(payload.extendedLeaveEndDate)
                if (extS.isNotEmpty() && extE.isNotEmpty()) {
                    rows += "Extended Period" to "$extS to $extE"
                }
                payload.calculatedExtendedDays()?.let { days ->
                    rows += "Extended Duration" to NumberToWordsFormatter.formatDays(days)
                }
                if (payload.includeDiagnosis && payload.extensionReason.isNotBlank()) {
                    rows += "Clinical Justification" to payload.extensionReason.trim()
                }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let { rows += "Remarks" to it }
            }
            is GeneralMedicalPayload -> {
                fmtDate(payload.examinationDate).takeIf { it.isNotEmpty() }?.let { rows += "Consultation Date" to it }
                payload.certificatePurpose.trim().takeIf { it.isNotEmpty() }?.let { rows += "Purpose" to it }
                payload.addressee.trim().takeIf { it.isNotEmpty() }?.let { rows += "Addressed To" to it }
                payload.doctorRemarks.trim().takeIf { it.isNotEmpty() }?.let { rows += "Remarks" to it }
            }
            is HospitalAdmissionPayload -> {
                val admDate = fmtDate(payload.admissionDate)
                val admTime = payload.admissionTime.trim()
                if (admDate.isNotEmpty()) {
                    rows += "Admission Date & Time" to if (admTime.isNotEmpty()) "$admDate at $admTime" else admDate
                }
                payload.wardOrDepartment.trim().takeIf { it.isNotEmpty() }?.let { rows += "Ward / Unit" to it }
                payload.admissionNumber.trim().takeIf { it.isNotEmpty() }?.let { rows += "IP / Admission No." to it }
                rows += "Admission Status" to payload.admissionStatus.label
                fmtDate(payload.dischargeDate).takeIf { it.isNotEmpty() }?.let { rows += "Discharge Date" to it }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let { rows += "Remarks" to it }
            }
            is MedicalAttendancePayload -> {
                val visits = payload.effectiveVisitDates().map { fmtDate(it) }.filter { it.isNotEmpty() }
                if (visits.isNotEmpty()) {
                    rows += "Attendance Date(s)" to visits.joinToString(", ")
                }
                val tFrom = payload.attendanceTimeFrom.trim()
                val tTo = payload.attendanceTimeTo.trim()
                if (tFrom.isNotEmpty() && tTo.isNotEmpty()) {
                    rows += "Attendance Time" to "$tFrom to $tTo"
                }
                payload.attendancePurpose.trim().takeIf { it.isNotEmpty() }?.let { rows += "Attendance Purpose" to it }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let { rows += "Remarks" to it }
            }
            is TravelFitnessPayload -> {
                fmtDate(payload.examinationDate).takeIf { it.isNotEmpty() }?.let { rows += "Examination Date" to it }
                val tStart = fmtDate(payload.travelStartDate)
                val tEnd = fmtDate(payload.travelEndDate)
                if (tStart.isNotEmpty()) {
                    rows += "Travel Date(s)" to if (tEnd.isNotEmpty()) "$tStart to $tEnd" else tStart
                }
                payload.travelMode.trim().takeIf { it.isNotEmpty() }?.let { rows += "Travel Mode" to it }
                val route = listOf(payload.travelFrom.trim(), payload.travelTo.trim()).filter { it.isNotEmpty() }.joinToString(" to ")
                if (route.isNotEmpty()) {
                    rows += "Destination / Route" to route
                }
                rows += "Travel Decision" to payload.travelDecision.label
                payload.travelRestrictions.trim().takeIf { it.isNotEmpty() }?.let { rows += "Precautions / Restrictions" to it }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let { rows += "Remarks" to it }
            }
            is SchoolCollegeMedicalPayload -> {
                payload.institutionName.trim().takeIf { it.isNotEmpty() }?.let { rows += "Institution" to it }
                payload.classOrCourse.trim().takeIf { it.isNotEmpty() }?.let { rows += "Class / Course" to it }
                payload.rollOrAdmissionNo.trim().takeIf { it.isNotEmpty() }?.let { rows += "Roll / Admission No." to it }
                rows += "Purpose" to payload.schoolPurpose.label
                fmtDate(payload.examinationDate).takeIf { it.isNotEmpty() }?.let { rows += "Examination Date" to it }
                val absS = fmtDate(payload.absenceStartDate)
                val absE = fmtDate(payload.absenceEndDate)
                if (absS.isNotEmpty() && absE.isNotEmpty()) {
                    rows += "Absence Period" to "$absS to $absE"
                }
                payload.affectedExamDates.trim().takeIf { it.isNotEmpty() }?.let { rows += "Affected Exam Date(s)" to it }
                payload.additionalRemarks.trim().takeIf { it.isNotEmpty() }?.let { rows += "Remarks" to it }
            }
        }
        return rows
    }

    private fun drawPdfTable(
        rows: List<Pair<String, String>>,
        labelPaint: TextPaint,
        valuePaint: TextPaint,
        linePaint: Paint,
        headerBgColor: Int?,
        marginX: Float,
        contentWidth: Int,
        bottomLimit: Float,
        draw: Boolean,
        getCanvas: () -> Canvas,
        getY: () -> Float,
        setY: (Float) -> Unit,
        onNewPage: () -> Unit,
    ) {
        if (rows.isEmpty()) return
        val labelColW = (contentWidth * 0.34f).toInt().coerceAtLeast(80)
        val valueColW = (contentWidth - labelColW - 16).coerceAtLeast(100)
        val padY = 2f
        val padX = 5f
        val dividerPaint = Paint(linePaint).apply {
            color = borderGrey
            strokeWidth = 0.5f
        }

        rows.forEachIndexed { idx, (label, value) ->
            val labelLayout = buildLayout(label, labelPaint, labelColW - 6)
            val valueLayout = buildLayout(value, valuePaint, valueColW)
            val labelH = measureLayoutHeight(labelLayout, labelPaint)
            val valueH = measureLayoutHeight(valueLayout, valuePaint)
            val rowH = maxOf(labelH, valueH) + (padY * 2f)
            if (getY() + rowH > bottomLimit) {
                onNewPage()
            }
            val rowTop = getY()
            if (draw) {
                val canvas = getCanvas()
                if (headerBgColor != null && idx % 2 == 0) {
                    val bgPaint = Paint().apply { color = headerBgColor; isAntiAlias = true }
                    canvas.drawRect(marginX, rowTop, marginX + contentWidth, rowTop + rowH, bgPaint)
                }
                canvas.save()
                canvas.translate(marginX + padX, rowTop + padY)
                labelLayout.draw(canvas)
                canvas.restore()

                canvas.save()
                canvas.translate(marginX + labelColW + padX, rowTop + padY)
                valueLayout.draw(canvas)
                canvas.restore()

                if (idx < rows.lastIndex) {
                    canvas.drawLine(marginX, rowTop + rowH, marginX + contentWidth, rowTop + rowH, dividerPaint)
                } else {
                    canvas.drawRect(
                        marginX,
                        rowTop + rowH,
                        marginX + contentWidth,
                        rowTop + rowH + 0.6f,
                        dividerPaint,
                    )
                }
            }
            setY(rowTop + rowH)
        }
    }

    private fun makeTextPaint(sizePt: Float, colorInt: Int, bold: Boolean): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePt
            color = colorInt
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun measureLayoutHeight(layout: StaticLayout, paint: TextPaint): Float =
        minOf(layout.height.toFloat(), layout.lineCount.coerceAtLeast(1) * paint.textSize * 1.32f)

    private fun buildLayout(
        text: CharSequence,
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
