package com.certq.core.pdf

import java.io.File
import java.nio.file.Files

/**
 * Manages safe, expiry-based cleanup of temporary PDF files under the three approved
 * cache subdirectories: [SHARED_PDFS_DIR], [PREVIEW_PDFS_DIR], and [STAGED_PDFS_DIR].
 *
 * Never operates outside [cacheDir], never follows symlinks, and never touches permanent
 * certificate storage in filesDir.
 */
object TemporaryPdfCacheManager {
    const val SHARED_PDFS_DIR = "shared_pdfs"
    const val PREVIEW_PDFS_DIR = "preview_pdfs"
    const val STAGED_PDFS_DIR = "staged_pdfs"
    const val DEFAULT_MAX_AGE_MILLIS = 60L * 60L * 1000L // 1 hour

    val APPROVED_SUBDIRS: List<String> = listOf(
        SHARED_PDFS_DIR,
        PREVIEW_PDFS_DIR,
        STAGED_PDFS_DIR,
    )

    fun cleanupExpiredCaches(
        cacheDir: File?,
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS,
        protectedCanonicalPaths: Set<String> = emptySet(),
    ): Int {
        if (cacheDir == null) return 0
        val cacheCanonical = runCatching { cacheDir.canonicalFile }.getOrNull() ?: return 0
        val cachePrefix = cacheCanonical.path.let {
            if (it.endsWith(File.separator)) it else it + File.separator
        }
        val cutoffMillis = nowMillis - maxAgeMillis.coerceAtLeast(0L)
        var deletedCount = 0

        APPROVED_SUBDIRS.forEach { subdirName ->
            runCatching {
                val rawSubdir = File(cacheCanonical, subdirName)
                if (!rawSubdir.exists()) return@runCatching
                if (Files.isSymbolicLink(rawSubdir.toPath())) return@runCatching
                val subdirCanonical = rawSubdir.canonicalFile
                if (subdirCanonical == cacheCanonical ||
                    !subdirCanonical.path.startsWith(cachePrefix) ||
                    !subdirCanonical.isDirectory
                ) {
                    return@runCatching
                }
                val subdirPrefix = subdirCanonical.path.let {
                    if (it.endsWith(File.separator)) it else it + File.separator
                }

                subdirCanonical.listFiles()?.forEach { candidate ->
                    runCatching {
                        if (Files.isSymbolicLink(candidate.toPath())) return@runCatching
                        if (!candidate.isFile) return@runCatching
                        val canonical = candidate.canonicalFile
                        if (!canonical.path.startsWith(subdirPrefix)) return@runCatching
                        if (canonical.path in protectedCanonicalPaths) return@runCatching
                        if (candidate.lastModified() <= cutoffMillis) {
                            if (candidate.delete()) {
                                deletedCount++
                            }
                        }
                    }
                }
            }
        }
        return deletedCount
    }
}
