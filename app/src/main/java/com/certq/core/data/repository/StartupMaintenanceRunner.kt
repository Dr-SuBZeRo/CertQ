package com.certq.core.data.repository

import android.content.Context
import com.certq.core.data.local.dao.CertificateDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.pdf.InstituteMediaAssetManager
import com.certq.core.pdf.TemporaryPdfCacheManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Performs non-blocking, single-flight background maintenance at application startup:
 * 1. Cleans expired temporary PDF cache files older than 1 hour.
 * 2. Purges genuinely unreferenced orphan files in institute_assets/ and doctor_assets/
 *    using lightweight asset-reference projections without loading full certificate rows.
 */
@Singleton
class StartupMaintenanceRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val instituteDao: InstituteDao,
    private val doctorDao: DoctorDao,
    private val certificateDao: CertificateDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cleanupMutex = Mutex()
    private val scheduled = AtomicBoolean(false)

    fun scheduleStartupMaintenance() {
        if (!scheduled.compareAndSet(false, true)) return
        scope.launch {
            runMaintenanceNow()
        }
    }

    suspend fun runMaintenanceNow(): Boolean {
        if (!cleanupMutex.tryLock()) return false
        return try {
            runCatching {
                TemporaryPdfCacheManager.cleanupExpiredCaches(context.cacheDir)
            }
            runCatching {
                val institutes = instituteDao.getAllInstitutes()
                val doctors = doctorDao.getAllDoctors()
                val certRefs = certificateDao.getAllAssetReferenceSnapshots()
                InstituteMediaAssetManager.cleanupUnreferencedAssetsSafelyFromTuples(
                    baseFilesDir = context.filesDir,
                    institutes = institutes,
                    doctors = doctors,
                    certificateRefs = certRefs,
                )
            }
            true
        } finally {
            cleanupMutex.unlock()
        }
    }
}
