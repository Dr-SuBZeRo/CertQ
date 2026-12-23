package com.certq.core.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.certq.core.data.local.dao.CertificateAssetRefTuple
import com.certq.core.data.local.entity.CertificateEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.domain.model.DoctorSnapshot
import com.certq.core.domain.model.InstituteSnapshot
import com.certq.core.domain.model.IssuanceConfigSnapshot
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.util.UUID

enum class InstituteAssetKind(
    val filePrefix: String,
    val maxWidthPx: Int,
    val maxHeightPx: Int,
) {
    LOGO("logo", 1024, 1024),
    CUSTOM_HEADER("header", 1600, 600),
}

enum class DoctorAssetKind(
    val filePrefix: String,
    val maxWidthPx: Int,
    val maxHeightPx: Int,
) {
    PHOTOGRAPH("photo", 1024, 1024),
    SIGNATURE("signature", 1200, 600),
}

object InstituteMediaAssetManager {
    const val INSTITUTE_ASSETS_DIR = "institute_assets"
    const val DOCTOR_ASSETS_DIR = "doctor_assets"
    const val CERTIFICATE_ASSETS_DIR = "certificates/assets"
    const val MAX_INPUT_BYTES = 10 * 1024 * 1024 // 10 MB
    const val MAX_DIMENSION_PX = 4096
    const val MIN_DIMENSION_PX = 32

    private val PNG_MAGIC = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )

    fun isPngBytes(bytes: ByteArray): Boolean =
        bytes.size >= PNG_MAGIC.size && PNG_MAGIC.indices.all { bytes[it] == PNG_MAGIC[it] }

    fun isJpegBytes(bytes: ByteArray): Boolean =
        bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()

    fun importFromUri(
        context: Context,
        uri: Uri,
        kind: InstituteAssetKind,
    ): Result<String> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { readBounded(it) }
            ?: throw IllegalArgumentException("Unable to read selected image file.")
        importFromBytes(context, rawBytes, kind).getOrThrow()
    }

    fun importFromBytes(
        context: Context,
        rawBytes: ByteArray,
        kind: InstituteAssetKind,
    ): Result<String> = runCatching {
        require(rawBytes.isNotEmpty()) { "Selected image file is empty." }
        require(rawBytes.size <= MAX_INPUT_BYTES) {
            "Image exceeds maximum allowed size of 10 MB."
        }
        val isPng = isPngBytes(rawBytes)
        val isJpeg = isJpegBytes(rawBytes)
        require(isPng || isJpeg) {
            "Only PNG and JPEG images are supported."
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        require(srcW >= MIN_DIMENSION_PX && srcH >= MIN_DIMENSION_PX) {
            "Image is too small or corrupted (minimum ${MIN_DIMENSION_PX}×${MIN_DIMENSION_PX} px)."
        }
        require(srcW <= MAX_DIMENSION_PX && srcH <= MAX_DIMENSION_PX) {
            "Image dimensions exceed ${MAX_DIMENSION_PX}×${MAX_DIMENSION_PX} px."
        }

        val sampleSize = calculateInSampleSize(srcW, srcH, kind.maxWidthPx, kind.maxHeightPx)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            if (isPng) {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalStateException("Unable to decode selected image.")

        val scaled = scaleToFit(decoded, kind.maxWidthPx, kind.maxHeightPx)
        if (scaled !== decoded) decoded.recycle()

        val dir = File(context.filesDir, INSTITUTE_ASSETS_DIR).apply { mkdirs() }
        val ext = if (isPng) "png" else "jpg"
        val fileName = "${kind.filePrefix}_${UUID.randomUUID()}.$ext"
        val staged = File(dir, "$fileName.tmp")
        val target = File(dir, fileName)
        try {
            // Re-encoding strips all EXIF/metadata from the original image.
            staged.outputStream().use { out ->
                val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val ok = scaled.compress(format, 92, out)
                check(ok) { "Failed to write processed image." }
            }
            if (!staged.renameTo(target)) {
                staged.copyTo(target, overwrite = true)
                staged.delete()
            }
        } catch (t: Throwable) {
            if (staged.exists()) staged.delete()
            if (target.exists()) target.delete()
            throw t
        } finally {
            scaled.recycle()
        }
        "$INSTITUTE_ASSETS_DIR/$fileName"
    }

    /**
     * Resolves a stored relative asset path (or legacy absolute path inside [baseFilesDir])
     * with path-traversal protection.
     */
    fun resolveAssetFile(baseFilesDir: File?, storedPath: String?): File? {
        val raw = storedPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (raw.indexOf('\u0000') >= 0) return null
        if (baseFilesDir == null) return null
        val candidate = File(raw)
        val baseCanonical = runCatching { baseFilesDir.canonicalFile }.getOrNull() ?: return null
        val basePrefix = baseCanonical.path.let { if (it.endsWith(File.separator)) it else it + File.separator }
        if (candidate.isAbsolute) {
            val targetCanonical = runCatching { candidate.canonicalFile }.getOrNull() ?: return null
            return if (targetCanonical.path.startsWith(basePrefix)) targetCanonical else null
        }
        val normalized = raw.replace('\\', '/')
        if (normalized.startsWith("/") || normalized.split('/').any { it == ".." || it.isEmpty() }) {
            return null
        }
        val targetCanonical = runCatching { File(baseCanonical, normalized).canonicalFile }.getOrNull() ?: return null
        return if (targetCanonical.path.startsWith(basePrefix)) targetCanonical else null
    }

    private fun resolveValidatedSubdir(baseFilesDir: File, subdirName: String): File? {
        val baseCanonical = runCatching { baseFilesDir.canonicalFile }.getOrNull() ?: return null
        val basePrefix = baseCanonical.path.let { if (it.endsWith(File.separator)) it else it + File.separator }
        val rawSubdir = File(baseCanonical, subdirName)
        if (runCatching { Files.isSymbolicLink(rawSubdir.toPath()) }.getOrDefault(true)) {
            return null
        }
        val subdirCanonical = runCatching { rawSubdir.canonicalFile }.getOrNull() ?: return null
        if (subdirCanonical == baseCanonical || !subdirCanonical.path.startsWith(basePrefix)) {
            return null
        }
        return subdirCanonical
    }

    /**
     * Resolves a doctor photo/signature asset path strictly within [baseFilesDir]/[DOCTOR_ASSETS_DIR].
     * Independently verifies that [DOCTOR_ASSETS_DIR] is a genuine non-symlink child of canonical
     * [baseFilesDir], then verifies the target file is strictly inside that validated directory.
     */
    fun resolveDoctorAssetFile(baseFilesDir: File?, storedPath: String?): File? {
        val raw = storedPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (raw.indexOf('\u0000') >= 0 || baseFilesDir == null) return null
        val doctorDirCanonical = resolveValidatedSubdir(baseFilesDir, DOCTOR_ASSETS_DIR) ?: return null
        val doctorPrefix = doctorDirCanonical.path.let {
            if (it.endsWith(File.separator)) it else it + File.separator
        }
        val candidate = File(raw)
        val rawTarget = if (candidate.isAbsolute) {
            candidate
        } else {
            val normalized = raw.replace('\\', '/')
            if (normalized.startsWith("/") || normalized.split('/').any { it == ".." || it.isEmpty() }) {
                return null
            }
            val subPath = if (normalized.startsWith("$DOCTOR_ASSETS_DIR/")) {
                normalized.removePrefix("$DOCTOR_ASSETS_DIR/")
            } else {
                return null
            }
            File(doctorDirCanonical, subPath)
        }
        if (runCatching { Files.isSymbolicLink(rawTarget.toPath()) }.getOrDefault(true)) {
            return null
        }
        val targetCanonical = runCatching { rawTarget.canonicalFile }.getOrNull() ?: return null
        return if (targetCanonical.path.startsWith(doctorPrefix)) targetCanonical else null
    }

    /**
     * Normalizes a valid relative or legacy in-sandbox absolute doctor asset path into
     * the portable relative form ("doctor_assets/<file>"). Returns null if external or unsafe.
     */
    fun normalizeDoctorAssetPath(baseFilesDir: File?, storedPath: String?): String? {
        val raw = storedPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (baseFilesDir == null) {
            val normalized = raw.replace('\\', '/')
            val validRel = !File(raw).isAbsolute &&
                !normalized.startsWith("/") &&
                normalized.startsWith("$DOCTOR_ASSETS_DIR/") &&
                normalized.split('/').none { it == ".." || it.isEmpty() } &&
                raw.indexOf('\u0000') < 0
            return if (validRel) normalized else null
        }
        val doctorDirCanonical = resolveValidatedSubdir(baseFilesDir, DOCTOR_ASSETS_DIR) ?: return null
        val resolved = resolveDoctorAssetFile(baseFilesDir, raw) ?: return null
        val rel = resolved.relativeToOrNull(doctorDirCanonical)?.path?.replace('\\', '/') ?: return null
        if (rel.isEmpty() || rel.split('/').any { it == ".." || it.isEmpty() }) return null
        return "$DOCTOR_ASSETS_DIR/$rel"
    }

    /**
     * Deletes unreferenced regular files in [INSTITUTE_ASSETS_DIR] and [DOCTOR_ASSETS_DIR] only
     * after verifying each directory is a genuine non-symlink child of [baseFilesDir] and each
     * candidate is not a symlink or referenced by any institute, doctor, draft, or certificate snapshot.
     */
    fun deleteOrphanAssetsIfUnreferenced(
        baseFilesDir: File,
        referencedPaths: Set<String>,
    ): Int {
        val resolvedReferenced = referencedPaths
            .flatMap { path ->
                listOfNotNull(
                    resolveAssetFile(baseFilesDir, path)?.canonicalPath,
                    resolveDoctorAssetFile(baseFilesDir, path)?.canonicalPath,
                )
            }
            .toSet()
        var deleted = 0
        listOf(INSTITUTE_ASSETS_DIR, DOCTOR_ASSETS_DIR).forEach { dirName ->
            val validatedDir = resolveValidatedSubdir(baseFilesDir, dirName) ?: return@forEach
            val dirPrefix = validatedDir.path.let { if (it.endsWith(File.separator)) it else it + File.separator }
            if (validatedDir.exists() && validatedDir.isDirectory) {
                validatedDir.listFiles()?.forEach { file ->
                    val isSymlink = runCatching { Files.isSymbolicLink(file.toPath()) }.getOrDefault(true)
                    val canonical = runCatching { file.canonicalFile }.getOrNull()
                    if (!isSymlink &&
                        file.isFile &&
                        !file.name.endsWith(".tmp") &&
                        canonical != null &&
                        canonical.path.startsWith(dirPrefix) &&
                        canonical.path !in resolvedReferenced
                    ) {
                        if (file.delete()) deleted++
                    }
                }
            }
        }
        return deleted
    }

    /**
     * Collects all asset paths referenced by active/archived institutes, active/archived doctors,
     * and historical certificate snapshots (draft, issued, voided, replaced).
     */
    fun collectReferencedAssetPaths(
        institutes: List<InstituteEntity>,
        doctors: List<DoctorEntity>,
        certificates: List<CertificateEntity>,
    ): Set<String> = collectReferencedAssetPathsFromTuples(
        institutes = institutes,
        doctors = doctors,
        certificateRefs = certificates.map {
            CertificateAssetRefTuple(
                instituteSnapshotJson = it.instituteSnapshotJson,
                doctorSnapshotJson = it.doctorSnapshotJson,
                configSnapshotJson = it.configSnapshotJson,
            )
        },
    )

    fun collectReferencedAssetPathsFromTuples(
        institutes: List<InstituteEntity>,
        doctors: List<DoctorEntity>,
        certificateRefs: List<CertificateAssetRefTuple>,
    ): Set<String> {
        val refs = LinkedHashSet<String>()
        institutes.forEach { inst ->
            inst.logoPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
            inst.customHeaderPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
        }
        doctors.forEach { doc ->
            doc.photoPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
            doc.signatureAssetPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
        }
        certificateRefs.forEach { cert ->
            InstituteSnapshot.fromJson(cert.instituteSnapshotJson)?.let { snap ->
                snap.logoPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
                snap.customHeaderPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
            }
            DoctorSnapshot.fromJson(cert.doctorSnapshotJson)?.let { snap ->
                snap.signatureAssetPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
            }
            IssuanceConfigSnapshot.fromJson(cert.configSnapshotJson)?.let { snap ->
                snap.signatureAssetSnapshotPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
                snap.logoAssetSnapshotPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
                snap.headerAssetSnapshotPath?.trim()?.takeIf { it.isNotEmpty() }?.let(refs::add)
            }
        }
        return refs
    }

    /**
     * Safely deletes genuinely unreferenced files in [INSTITUTE_ASSETS_DIR] and [DOCTOR_ASSETS_DIR]
     * without ever touching certificate snapshot directories or failing the calling save operation.
     */
    fun cleanupUnreferencedAssetsSafely(
        baseFilesDir: File?,
        institutes: List<InstituteEntity>,
        doctors: List<DoctorEntity>,
        certificates: List<CertificateEntity>,
    ): Int {
        if (baseFilesDir == null) return 0
        return runCatching {
            val referenced = collectReferencedAssetPaths(institutes, doctors, certificates)
            deleteOrphanAssetsIfUnreferenced(baseFilesDir, referenced)
        }.getOrDefault(0)
    }

    fun cleanupUnreferencedAssetsSafelyFromTuples(
        baseFilesDir: File?,
        institutes: List<InstituteEntity>,
        doctors: List<DoctorEntity>,
        certificateRefs: List<CertificateAssetRefTuple>,
    ): Int {
        if (baseFilesDir == null) return 0
        return runCatching {
            val referenced = collectReferencedAssetPathsFromTuples(institutes, doctors, certificateRefs)
            deleteOrphanAssetsIfUnreferenced(baseFilesDir, referenced)
        }.getOrDefault(0)
    }

    fun decodeDoctorThumbnail(context: Context, path: String?, maxDim: Int = 240): Bitmap? {
        val resolved = resolveDoctorAssetFile(context.filesDir, path) ?: return null
        return decodeThumbnail(resolved.absolutePath, maxDim)
    }

    fun decodeThumbnail(context: Context, path: String?, maxDim: Int = 240): Bitmap? {
        val resolved = resolveDoctorAssetFile(context.filesDir, path)
            ?: resolveAssetFile(context.filesDir, path)
            ?: return null
        return decodeThumbnail(resolved.absolutePath, maxDim)
    }

    fun decodeThumbnail(path: String?, maxDim: Int = 240): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun importDoctorAssetFromUri(
        context: Context,
        uri: Uri,
        kind: DoctorAssetKind,
    ): Result<String> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { readBounded(it) }
            ?: throw IllegalArgumentException("Unable to read selected image file.")
        importDoctorAssetFromBytes(context, rawBytes, kind).getOrThrow()
    }

    fun importDoctorAssetFromBytes(
        context: Context,
        rawBytes: ByteArray,
        kind: DoctorAssetKind,
    ): Result<String> = runCatching {
        require(rawBytes.isNotEmpty()) { "Selected image file is empty." }
        require(rawBytes.size <= MAX_INPUT_BYTES) {
            "Image exceeds maximum allowed size of 10 MB."
        }
        val isPng = isPngBytes(rawBytes)
        val isJpeg = isJpegBytes(rawBytes)
        require(isPng || isJpeg) {
            "Only PNG and JPEG images are supported."
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        require(srcW >= MIN_DIMENSION_PX && srcH >= MIN_DIMENSION_PX) {
            "Image is too small or corrupted (minimum ${MIN_DIMENSION_PX}×${MIN_DIMENSION_PX} px)."
        }
        require(srcW <= MAX_DIMENSION_PX && srcH <= MAX_DIMENSION_PX) {
            "Image dimensions exceed ${MAX_DIMENSION_PX}×${MAX_DIMENSION_PX} px."
        }

        val sampleSize = calculateInSampleSize(srcW, srcH, kind.maxWidthPx, kind.maxHeightPx)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            if (isPng) {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalStateException("Unable to decode selected image.")

        val scaled = scaleToFit(decoded, kind.maxWidthPx, kind.maxHeightPx)
        if (scaled !== decoded) decoded.recycle()

        val ext = if (isPng) "png" else "jpg"
        val dir = File(context.filesDir, DOCTOR_ASSETS_DIR).apply { mkdirs() }
        val fileName = "${kind.filePrefix}_${UUID.randomUUID()}.$ext"
        val staged = File(dir, "$fileName.tmp")
        val target = File(dir, fileName)
        try {
            staged.outputStream().use { out ->
                val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val quality = if (isPng) 100 else 90
                val ok = scaled.compress(format, quality, out)
                if (!ok) throw IllegalStateException("Failed to save validated image.")
            }
            if (!staged.renameTo(target)) {
                staged.copyTo(target, overwrite = true)
                staged.delete()
            }
        } catch (t: Throwable) {
            if (staged.exists()) staged.delete()
            if (target.exists()) target.delete()
            throw t
        } finally {
            scaled.recycle()
        }
        "$DOCTOR_ASSETS_DIR/$fileName"
    }

    private fun readBounded(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            require(total <= MAX_INPUT_BYTES) { "Image exceeds maximum allowed size of 10 MB." }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleToFit(bitmap: Bitmap, maxW: Int, maxH: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxW && h <= maxH) return bitmap
        val ratio = minOf(maxW.toFloat() / w.toFloat(), maxH.toFloat() / h.toFloat())
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
