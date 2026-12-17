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
import com.certq.core.domain.model.CertificateType
import com.certq.core.domain.model.CertificateWordingRenderer
import com.certq.core.domain.model.DepartmentSnapshot
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.GeneralMedicalPayload
import com.certq.core.domain.model.HospitalAdmissionPayload
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.IssuanceConfigSnapshot
import com.certq.core.domain.model.JobJoiningFitnessPayload
import com.certq.core.domain.model.MedicalAttendancePayload
import com.certq.core.domain.model.MedicalFitnessPayload
import com.certq.core.domain.model.MedicalLeaveExtensionPayload
import com.certq.core.domain.model.MedicalLeavePayload
import com.certq.core.domain.model.PatientSnapshot
import com.certq.core.domain.model.PdfPaperSize
import com.certq.core.domain.model.SchoolCollegeMedicalPayload
import com.certq.core.domain.model.SignatureMode
import com.certq.core.domain.model.TravelFitnessPayload
import com.certq.core.domain.validation.PatientDobAgeHelper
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
    private val graphite = Color.parseColor("#263442")
    private val mutedGrey = Color.parseColor("#475569")
    private val borderGrey = Color.parseColor("#CBD5E1")
    private val subtleFill = Color.parseColor("#F4F8FB")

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
        val marginY = if (request.paperSize == PdfPaperSize.A5) 24f else 38f
        val contentWidth = (width - marginX * 2f).toInt().coerceAtLeast(100)
        val footerReservedHeight = 28f
        val bottomLimit = height - marginY - footerReservedHeight

        val scale = if (request.paperSize == PdfPaperSize.A5) 0.86f else 1.0f
        val instTitlePaint = makeTextPaint(15.5f * scale, midnightBlue, bold = true)
        val docTitlePaint = makeTextPaint(16.0f * scale, midnightBlue, bold = true)
        val headingPaint = makeTextPaint(11.5f * scale, clinicalBlue, bold = true)
        val bodyPaint = makeTextPaint(11.0f * scale, graphite, bold = false)
        val boldBodyPaint = makeTextPaint(10.5f * scale, graphite, bold = true)
        val labelPaint = makeTextPaint(9.5f * scale, mutedGrey, bold = true)
        val smallPaint = makeTextPaint(9.5f * scale, mutedGrey, bold = false)
        val footerPaint = makeTextPaint(8.5f * scale, mutedGrey, bold = false)
        val linePaint = Paint().apply {
            color = borderGrey
            strokeWidth = 0.8f
            isAntiAlias = true
        }
        val accentRulePaint = Paint().apply {
            color = clinicalBlue
            strokeWidth = 1.4f
            isAntiAlias = true
        }

        val dummyCanvas = if (writer == null) Canvas() else null
        var pageNumber = 1
        var canvas: Canvas = writer?.startPage(width, height, pageNumber) ?: dummyCanvas!!
        var y = marginY

        fun finishCurrentPage() {
            if (writer != null) {
                val footerY = height - marginY - 14f
                canvas.drawLine(marginX, footerY - 6f, width - marginX, footerY - 6f, linePaint)
                val footerText = "CertQ Offline Record  ·  ${request.certificateNumber}  ·  Page $pageNumber of $totalPages"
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

        fun drawSectionHeading(title: String, minFollowingHeight: Float = 28f) {
            val headingLayout = buildLayout(title, headingPaint, contentWidth)
            ensureSpace(headingLayout.height + minFollowingHeight + 10f)
            if (writer != null) {
                canvas.save()
                canvas.translate(marginX, y)
                headingLayout.draw(canvas)
                canvas.restore()
            }
            y += headingLayout.height + 4f
            if (writer != null) {
                canvas.drawLine(marginX, y, width - marginX, y, linePaint)
            }
            y += 8f
        }

        fun drawKeyValueRows(rows: List<Pair<String, String>>) {
            val cleanRows = rows.filter { it.second.isNotBlank() }
            if (cleanRows.isEmpty()) return
            val labelWidth = (contentWidth * 0.34f).toInt().coerceAtLeast(90)
            val valueWidth = (contentWidth - labelWidth - 12).coerceAtLeast(100)
            cleanRows.forEach { (label, value) ->
                val lLayout = buildLayout(label, labelPaint, labelWidth)
                val vLayout = buildLayout(value.trim(), bodyPaint, valueWidth)
                val rowHeight = maxOf(lLayout.height, vLayout.height).toFloat()
                if (y + rowHeight + 4f <= bottomLimit) {
                    if (writer != null) {
                        canvas.save()
                        canvas.translate(marginX, y)
                        lLayout.draw(canvas)
                        canvas.translate(labelWidth + 12f, 0f)
                        vLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += rowHeight + 6f
                } else {
                    // Long multi-line value: draw label then paginate value line-by-line
                    ensureSpace(lLayout.height + 20f)
                    if (writer != null) {
                        canvas.save()
                        canvas.translate(marginX, y)
                        lLayout.draw(canvas)
                        canvas.restore()
                    }
                    y += lLayout.height + 4f
                    drawWrappedLines(
                        text = value.trim(),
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
                    y += 6f
                }
            }
        }

        // 1. Institute Letterhead
        y = drawHeaderBlock(
            canvas = canvas,
            drawContent = writer != null,
            request = request,
            marginX = marginX,
            width = width,
            contentWidth = contentWidth,
            yStart = y,
            instTitlePaint = instTitlePaint,
            smallPaint = smallPaint,
            accentRulePaint = accentRulePaint,
        )

        // 2. Certificate Title
        val certTitle = request.certificateType.displayName.uppercase(Locale.ENGLISH)
        val titleLayout = buildLayout(certTitle, docTitlePaint, contentWidth, Layout.Alignment.ALIGN_CENTER)
        ensureSpace(titleLayout.height + 40f)
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            titleLayout.draw(canvas)
            canvas.restore()
        }
        y += titleLayout.height + 10f

        // 3. Certificate Metadata Row (balanced left/right, never squeezed)
        val issueDateStr = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(request.issuedAtMillis))
        val leftMeta = "Certificate No.: ${request.certificateNumber}"
        val rightMeta = buildString {
            append("Issue Date: $issueDateStr")
            request.config.place?.trim()?.takeIf { it.isNotEmpty() }?.let {
                append("\nPlace: $it")
            }
        }
        val halfW = (contentWidth * 0.48f).toInt()
        val leftMetaLayout = buildLayout(leftMeta, boldBodyPaint, halfW)
        val rightMetaLayout = buildLayout(rightMeta, boldBodyPaint, halfW, Layout.Alignment.ALIGN_OPPOSITE)
        val metaH = maxOf(leftMetaLayout.height, rightMetaLayout.height).toFloat()
        ensureSpace(metaH + 14f)
        if (writer != null) {
            canvas.save()
            canvas.translate(marginX, y)
            leftMetaLayout.draw(canvas)
            canvas.restore()
            canvas.save()
            canvas.translate(width - marginX - halfW, y)
            rightMetaLayout.draw(canvas)
            canvas.restore()
        }
        y += metaH + 10f
        if (writer != null) {
            canvas.drawLine(marginX, y, width - marginX, y, linePaint)
        }
        y += 14f

        // 4. Patient Details (clean structured section)
        drawSectionHeading("PATIENT DETAILS", minFollowingHeight = 56f)
        val leftColW = (contentWidth * 0.48f).toInt()
        val rightColW = (contentWidth * 0.48f).toInt()
        val patientLeft = buildList {
            add("Name: ${request.patient.title} ${request.patient.fullName}".trim())
            add(PatientDobAgeHelper.formatDisplay(request.patient.dobOrAge))
            if (!request.patient.gender.isNullOrBlank()) {
                add("Gender: ${request.patient.gender}")
            }
        }.joinToString("\n")
        val patientRight = buildList {
            add("Contact: ${request.patient.primaryContact}")
            if (!request.patient.address.isNullOrBlank()) {
                add("Address: ${request.patient.address}")
            }
        }.joinToString("\n")

        val pLeftLayout = buildLayout(patientLeft, bodyPaint, leftColW)
        val pRightLayout = buildLayout(patientRight, bodyPaint, rightColW)
        val marksText = "Identification Mark 1: ${request.patient.identificationMark1}\nIdentification Mark 2: ${request.patient.identificationMark2}"
        val marksLayout = buildLayout(marksText, bodyPaint, contentWidth - 16)
        val patientBlockH = maxOf(pLeftLayout.height, pRightLayout.height) + marksLayout.height + 24f
        ensureSpace(patientBlockH)

        if (writer != null) {
            val bgPaint = Paint().apply { color = subtleFill; style = Paint.Style.FILL }
            canvas.drawRect(marginX, y, width - marginX, y + patientBlockH, bgPaint)
            canvas.drawRect(marginX, y, width - marginX, y + patientBlockH, Paint(linePaint).apply { style = Paint.Style.STROKE })

            canvas.save()
            canvas.translate(marginX + 8f, y + 8f)
            pLeftLayout.draw(canvas)
            canvas.restore()

            canvas.save()
            canvas.translate(marginX + contentWidth - rightColW - 8f, y + 8f)
            pRightLayout.draw(canvas)
            canvas.restore()

            canvas.save()
            canvas.translate(marginX + 8f, y + maxOf(pLeftLayout.height, pRightLayout.height) + 14f)
            marksLayout.draw(canvas)
            canvas.restore()
        }
        y += patientBlockH + 16f

        // 5. Type-Specific Structured Details (when typed payload is available)
        request.payload?.let { typedPayload ->
            val (sectionTitle, rows) = buildTypeSpecificSection(typedPayload, request.institute.name)
            if (rows.isNotEmpty()) {
                drawSectionHeading(sectionTitle, minFollowingHeight = 36f)
                drawKeyValueRows(rows)
                y += 10f
            }
        }

        // 6. Certification Statement (editable wording)
        val paragraphs = request.wordingText.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
        if (paragraphs.isNotEmpty()) {
            val firstParaH = buildLayout(paragraphs.first(), bodyPaint, contentWidth).height.toFloat()
            drawSectionHeading("CERTIFICATION", minFollowingHeight = minOf(firstParaH, 48f))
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
                y += 8f
            }
        }

        y += 12f

        // 7. Doctor Signature & Official Seal Block (kept intact, anchored cleanly near bottom when space permits)
        val doctorLines = buildList {
            add(request.doctor.fullName)
            add(request.doctor.qualification)
            if (!request.doctor.specialization.isNullOrBlank()) add(request.doctor.specialization)
            add("${request.doctor.medicalCouncil} · Reg. No.: ${request.doctor.registrationNumber}")
            if (!request.doctor.hprId.isNullOrBlank()) add("ABDM HPR ID: ${request.doctor.hprId}")
        }.joinToString("\n")
        val rightColWDoctor = (contentWidth * 0.52f).toInt()
        val doctorLayout = buildLayout(doctorLines, smallPaint, rightColWDoctor)
        val sigAreaHeight = 64f * scale
        val sigTitleLayout = buildLayout("Authorised Medical Practitioner", labelPaint, rightColWDoctor)
        val sigBlockHeight = sigTitleLayout.height + sigAreaHeight + doctorLayout.height + 22f

        if (y + sigBlockHeight > bottomLimit) {
            startNewPage("Signature")
            val contextText = "Issued for ${request.patient.title} ${request.patient.fullName} — ${request.certificateType.displayName} (${request.certificateNumber})"
            drawWrappedLines(
                text = contextText,
                paint = smallPaint,
                width = contentWidth,
                marginX = marginX,
                bottomLimit = bottomLimit,
                draw = writer != null,
                getCanvas = { canvas },
                getY = { y },
                setY = { y = it },
                onNewPage = { startNewPage() },
            )
            y += 14f
        }

        // Anchor signature near the bottom of the final page if there is generous remaining space,
        // avoiding an awkward floating signature in the middle of the page.
        val anchoredY = maxOf(y + 12f, bottomLimit - sigBlockHeight - 8f)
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
                labelPaint = labelPaint,
                smallPaint = smallPaint,
                linePaint = linePaint,
            )
        }

        finishCurrentPage()
        return pageNumber
    }

    private fun buildTypeSpecificSection(
        payload: CertificatePayload,
        instituteName: String,
    ): Pair<String, List<Pair<String, String>>> = when (payload) {
        is MedicalLeavePayload -> "MEDICAL LEAVE DETAILS" to buildList {
            add("Examination Date" to CertificateWordingRenderer.formatDate(payload.examinationDate))
            add("Clinical Findings / Reason" to payload.clinicalFindings)
            add("Recommended Rest Start" to CertificateWordingRenderer.formatDate(payload.restStartDate))
            add("Recommended Rest End" to CertificateWordingRenderer.formatDate(payload.restEndDate))
            payload.calculatedRestDays()?.let { add("Calculated Duration" to "$it day(s) (inclusive)") }
            if (payload.additionalRemarks.isNotBlank()) add("Additional Remarks" to payload.additionalRemarks)
        }
        is MedicalFitnessPayload -> "MEDICAL FITNESS DETAILS" to buildList {
            add("Examination Date" to CertificateWordingRenderer.formatDate(payload.examinationDate))
            add("Examination Purpose" to payload.examinationPurpose)
            add("Fitness Decision" to payload.fitnessDecision.label)
            add("Clinical Assessment" to payload.fitnessAssessment)
            if (payload.remarksOrRestrictions.isNotBlank()) add("Remarks / Restrictions" to payload.remarksOrRestrictions)
        }
        is JobJoiningFitnessPayload -> "JOB JOINING FITNESS DETAILS" to buildList {
            add("Examination Date" to CertificateWordingRenderer.formatDate(payload.examinationDate))
            add("Employer / Organisation" to payload.employerName)
            add("Designation / Role" to payload.designation)
            add("Fitness Decision" to payload.fitnessDecision.label)
            add("Occupational Assessment" to payload.fitnessAssessment)
            if (payload.remarksOrRestrictions.isNotBlank()) add("Restrictions / Remarks" to payload.remarksOrRestrictions)
        }
        is MedicalLeaveExtensionPayload -> "LEAVE EXTENSION DETAILS" to buildList {
            add("Original Certificate Ref" to payload.originalCertificateReference)
            add(
                "Original Leave Period" to "${CertificateWordingRenderer.formatDate(payload.originalLeaveStartDate)} to ${CertificateWordingRenderer.formatDate(payload.originalLeaveEndDate)}",
            )
            add("Extension Exam Date" to CertificateWordingRenderer.formatDate(payload.extensionExaminationDate))
            add(
                "Extended Leave Period" to "${CertificateWordingRenderer.formatDate(payload.extendedLeaveStartDate)} to ${CertificateWordingRenderer.formatDate(payload.extendedLeaveEndDate)}",
            )
            payload.calculatedExtendedDays()?.let { add("Extended Duration" to "$it day(s) (inclusive)") }
            add("Reason for Extension" to payload.extensionReason)
            if (payload.additionalRemarks.isNotBlank()) add("Additional Remarks" to payload.additionalRemarks)
        }
        is GeneralMedicalPayload -> "CLINICAL DETAILS" to buildList {
            add("Examination Date" to CertificateWordingRenderer.formatDate(payload.examinationDate))
            add("Certificate Purpose" to payload.certificatePurpose)
            add("Clinical Findings" to payload.clinicalFindings)
            if (payload.doctorRemarks.isNotBlank()) add("Doctor's Remarks" to payload.doctorRemarks)
            if (payload.additionalInfo.isNotBlank()) add("Additional Information" to payload.additionalInfo)
        }
        is HospitalAdmissionPayload -> "HOSPITAL ADMISSION DETAILS" to buildList {
            add("Admitting Hospital" to instituteName)
            add("Admission Date" to CertificateWordingRenderer.formatDate(payload.admissionDate))
            add("Admission Purpose" to payload.admissionPurpose)
            if (payload.hospitalDetails.isNotBlank()) add("Hospital / Ward Details" to payload.hospitalDetails)
            if (payload.dischargeDate.isNotBlank()) add("Discharge Date" to CertificateWordingRenderer.formatDate(payload.dischargeDate))
            if (payload.additionalRemarks.isNotBlank()) add("Additional Remarks" to payload.additionalRemarks)
        }
        is MedicalAttendancePayload -> "MEDICAL ATTENDANCE DETAILS" to buildList {
            val dateRange = if (payload.attendanceEndDate.isNotBlank() &&
                payload.attendanceEndDate.trim() != payload.attendanceStartDate.trim()
            ) {
                "${CertificateWordingRenderer.formatDate(payload.attendanceStartDate)} to ${CertificateWordingRenderer.formatDate(payload.attendanceEndDate)}"
            } else {
                CertificateWordingRenderer.formatDate(payload.attendanceStartDate)
            }
            add("Attendance Date(s)" to dateRange)
            payload.calculatedAttendanceDays()?.let { add("Attendance Span" to "$it day(s)") }
            add("Attendance Purpose" to payload.attendancePurpose)
            if (payload.attendanceDetails.isNotBlank()) add("Attendance Details" to payload.attendanceDetails)
            if (payload.additionalRemarks.isNotBlank()) add("Additional Remarks" to payload.additionalRemarks)
        }
        is TravelFitnessPayload -> "TRAVEL FITNESS DETAILS" to buildList {
            add("Examination Date" to CertificateWordingRenderer.formatDate(payload.examinationDate))
            val travelPeriod = if (payload.travelEndDate.isNotBlank() &&
                payload.travelEndDate.trim() != payload.travelStartDate.trim()
            ) {
                "${CertificateWordingRenderer.formatDate(payload.travelStartDate)} to ${CertificateWordingRenderer.formatDate(payload.travelEndDate)}"
            } else {
                CertificateWordingRenderer.formatDate(payload.travelStartDate)
            }
            add("Intended Travel Period" to travelPeriod)
            if (payload.travelMode.isNotBlank()) add("Travel Mode" to payload.travelMode)
            add("Fitness Assessment" to payload.fitnessAssessment)
            if (payload.travelRestrictions.isNotBlank()) add("Travel Restrictions" to payload.travelRestrictions)
            if (payload.additionalRemarks.isNotBlank()) add("Additional Remarks" to payload.additionalRemarks)
        }
        is SchoolCollegeMedicalPayload -> "SCHOOL / COLLEGE MEDICAL DETAILS" to buildList {
            add("School / College" to payload.institutionName)
            if (payload.classOrCourse.isNotBlank()) add("Class / Course" to payload.classOrCourse)
            add("Examination Date" to CertificateWordingRenderer.formatDate(payload.examinationDate))
            if (payload.absenceStartDate.isNotBlank() && payload.absenceEndDate.isNotBlank()) {
                add(
                    "Absence Period" to "${CertificateWordingRenderer.formatDate(payload.absenceStartDate)} to ${CertificateWordingRenderer.formatDate(payload.absenceEndDate)}",
                )
                payload.calculatedAbsenceDays()?.let { add("Absence Duration" to "$it day(s) (inclusive)") }
            }
            add("Medical Assessment" to payload.medicalAssessment)
            if (payload.additionalRemarks.isNotBlank()) add("Additional Remarks" to payload.additionalRemarks)
        }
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
        smallPaint: TextPaint,
        accentRulePaint: Paint,
    ): Float {
        var y = yStart
        val customHeaderBitmap = decodeSafeBitmap(request.config.headerAssetSnapshotPath, contentWidth, 96)
        if (customHeaderBitmap != null) {
            val aspect = customHeaderBitmap.width.toFloat() / customHeaderBitmap.height.coerceAtLeast(1).toFloat()
            val targetH = minOf(84f, contentWidth / aspect)
            if (drawContent) {
                val destRect = Rect(
                    marginX.toInt(),
                    y.toInt(),
                    (marginX + contentWidth).toInt(),
                    (y + targetH).toInt(),
                )
                canvas.drawBitmap(customHeaderBitmap, null, destRect, null)
            }
            customHeaderBitmap.recycle()
            y += targetH + 8f
            if (drawContent) canvas.drawLine(marginX, y, width - marginX, y, accentRulePaint)
            return y + 14f
        }

        val logoSize = 48f
        val logoBitmap = decodeSafeBitmap(request.config.logoAssetSnapshotPath, 96, 96)
        val logoOffset = 58f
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
            logoBitmap.recycle()
        } else if (drawContent) {
            val initials = request.institute.name
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifEmpty { "CQ" }
            val monoBg = Paint().apply { color = midnightBlue; isAntiAlias = true }
            canvas.drawRect(marginX, y, marginX + logoSize, y + logoSize, monoBg)
            val monoTextPaint = makeTextPaint(17f, Color.WHITE, bold = true)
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
        val infoLines = buildList {
            add(request.institute.address)
            val contactLine = buildList {
                add("Contact: ${request.institute.contactNumber}")
                request.institute.email?.let { add("Email: $it") }
                request.institute.website?.let { add(it) }
            }.joinToString("  ·  ")
            add(contactLine)
            request.department?.let { add("Department: ${it.name}") }
            val regExtras = listOfNotNull(
                request.institute.hfrId?.let { "HFR ID: $it" },
                request.institute.ceaNumber?.let { "CEA Reg: $it" },
            )
            if (regExtras.isNotEmpty()) add(regExtras.joinToString("  ·  "))
        }.joinToString("\n")
        val infoLayout = buildLayout(infoLines, smallPaint, textWidth)

        if (drawContent) {
            canvas.save()
            canvas.translate(marginX + logoOffset, y)
            instNameLayout.draw(canvas)
            canvas.translate(0f, instNameLayout.height + 3f)
            infoLayout.draw(canvas)
            canvas.restore()
        }

        val blockHeight = maxOf(logoSize, (instNameLayout.height + infoLayout.height + 6f))
        y += blockHeight + 10f
        if (drawContent) canvas.drawLine(marginX, y, width - marginX, y, accentRulePaint)
        return y + 14f
    }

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
        labelPaint: TextPaint,
        smallPaint: TextPaint,
        linePaint: Paint,
    ) {
        // Left column: Date/Place & Seal area
        val leftColW = (contentWidth * 0.40f).toInt()
        val sealText = buildString {
            append("Date: $issueDateStr")
            request.config.place?.trim()?.takeIf { it.isNotEmpty() }?.let { append("\nPlace: $it") }
            append("\n\nOfficial Seal / Stamp")
        }
        val leftLayout = buildLayout(sealText, smallPaint, leftColW)
        canvas.save()
        canvas.translate(marginX, yStart + sigAreaHeight * 0.4f)
        leftLayout.draw(canvas)
        canvas.restore()

        // Right column: Signature & Doctor Credentials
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
        .setLineSpacing(2.5f, 1.25f)
        .setIncludePad(false)
        .build()
}
