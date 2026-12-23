package com.certq.core.pdf

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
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
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object CertificatePrintAndShareHelper {

    fun stageSharePdfFile(context: Context, pdfFile: File): File {
        require(pdfFile.exists() && pdfFile.isFile) { "Certificate PDF file is missing." }
        val sharedDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
        val sharedCanonical = sharedDir.canonicalFile
        val srcCanonical = pdfFile.canonicalFile
        val prefix = sharedCanonical.path.let { if (it.endsWith(File.separator)) it else it + File.separator }
        if (srcCanonical.path.startsWith(prefix)) {
            TemporaryPdfCacheManager.cleanupExpiredCaches(
                cacheDir = context.cacheDir,
                protectedCanonicalPaths = setOf(srcCanonical.path),
            )
            return srcCanonical
        }
        val stagedTarget = File(sharedCanonical, pdfFile.name)
        pdfFile.copyTo(stagedTarget, overwrite = true)
        val stagedCanonical = stagedTarget.canonicalFile
        TemporaryPdfCacheManager.cleanupExpiredCaches(
            cacheDir = context.cacheDir,
            protectedCanonicalPaths = setOf(stagedCanonical.path),
        )
        return stagedCanonical
    }

    fun createReadOnlyUri(context: Context, pdfFile: File): Uri {
        val shareableFile = stageSharePdfFile(context, pdfFile)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareableFile)
    }

    fun printPdf(
        context: Context,
        jobName: String,
        pdfFile: File,
    ): Result<Unit> = runCatching {
        if (!pdfFile.exists()) error("Certificate PDF file is missing.")
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: error("System Print service is unavailable on this device.")

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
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
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                if (destination == null) {
                    callback.onWriteFailed("Invalid print destination.")
                    return
                }
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.message ?: "Failed to write PDF to print spooler.")
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun sharePdf(
        context: Context,
        certificateNumber: String,
        pdfFile: File,
    ): Result<Unit> = runCatching {
        if (!pdfFile.exists()) error("Certificate PDF file is missing.")
        val uri = createReadOnlyUri(context, pdfFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Medical Certificate $certificateNumber")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Certificate PDF")
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            error("No compatible application is available to share PDF files.")
        }
    }

    fun openPdfPreview(
        context: Context,
        pdfFile: File,
    ): Result<Unit> = runCatching {
        if (!pdfFile.exists()) error("Certificate PDF file is missing.")
        val uri = createReadOnlyUri(context, pdfFile)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(viewIntent)
        } catch (_: ActivityNotFoundException) {
            error("No PDF viewer application is available on this device.")
        }
    }
}
