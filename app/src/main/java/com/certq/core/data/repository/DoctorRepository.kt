package com.certq.core.data.repository

import android.content.Context
import com.certq.core.data.local.dao.AuditHistoryDao
import com.certq.core.data.local.dao.CertificateDao
import com.certq.core.data.local.dao.DepartmentDao
import com.certq.core.data.local.dao.DoctorDao
import com.certq.core.data.local.dao.InstituteDao
import com.certq.core.data.local.entity.AuditHistoryEntity
import com.certq.core.data.local.entity.DepartmentEntity
import com.certq.core.data.local.entity.DoctorEntity
import com.certq.core.data.local.entity.DoctorInstituteAssociationEntity
import com.certq.core.data.local.entity.InstituteEntity
import com.certq.core.data.preferences.OnboardingPreferencesDataStore
import com.certq.core.domain.model.SignatureMode
import com.certq.core.pdf.InstituteMediaAssetManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SignatureAssetUpdate {
    data object PreserveExisting : SignatureAssetUpdate
    data class Replace(val path: String) : SignatureAssetUpdate
    data object Remove : SignatureAssetUpdate
}

sealed interface ActiveDoctorState {
    data object NoDoctors : ActiveDoctorState
    data object NoneSelected : ActiveDoctorState
    data class Unavailable(val doctorId: Long, val reason: String) : ActiveDoctorState
    data class Active(
        val doctor: DoctorEntity,
        val instituteId: Long?,
        val department: DepartmentEntity?,
    ) : ActiveDoctorState
}

data class DoctorAssociationItem(
    val association: DoctorInstituteAssociationEntity,
    val institute: InstituteEntity,
    val department: DepartmentEntity?,
)

data class DoctorDetailsData(
    val doctor: DoctorEntity,
    val associations: List<DoctorAssociationItem>,
    val canHardDelete: Boolean,
)

sealed interface SwitchDoctorOutcome {
    data object Switched : SwitchDoctorOutcome
    data class RequiresDraftConfirmation(
        val draftCount: Int,
        val currentDoctorName: String,
    ) : SwitchDoctorOutcome
    data class NotEligible(val reason: String) : SwitchDoctorOutcome
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class DoctorRepository @Inject constructor(
    private val prefsDataStore: OnboardingPreferencesDataStore,
    private val doctorDao: DoctorDao,
    private val instituteDao: InstituteDao,
    private val departmentDao: DepartmentDao,
    private val certificateDao: CertificateDao,
    private val auditHistoryDao: AuditHistoryDao,
    @ApplicationContext private val context: Context? = null,
) {
    val activeDoctorState: Flow<ActiveDoctorState> = combine(
        prefsDataStore.state,
        doctorDao.observeActiveDoctors(),
        instituteDao.observeActiveInstitutes(),
    ) { prefs, doctors, institutes ->
        Triple(prefs.activeDoctorId, prefs.activeInstituteId, doctors to institutes)
    }.flatMapLatest { (activeDocId, activeInstId, lists) ->
        val (doctors, _) = lists
        when {
            doctors.isEmpty() -> flowOf(ActiveDoctorState.NoDoctors)
            activeDocId == null -> flowOf(ActiveDoctorState.NoneSelected)
            else -> {
                val doc = doctors.firstOrNull { it.id == activeDocId }
                when {
                    doc == null -> flowOf(
                        ActiveDoctorState.Unavailable(activeDocId, "Selected doctor is archived or missing."),
                    )
                    !doc.isActive -> flowOf(
                        ActiveDoctorState.Unavailable(activeDocId, "Selected doctor (${doc.fullName}) is deactivated."),
                    )
                    activeInstId != null -> {
                        val assoc = doctorDao.getAssociation(doc.id, activeInstId)
                        if (assoc == null || !assoc.isActive) {
                            flowOf(
                                ActiveDoctorState.Unavailable(
                                    activeDocId,
                                    "${doc.fullName} is not associated with the active institute.",
                                ),
                            )
                        } else {
                            val dept = assoc.departmentId?.let { departmentDao.getById(it) }
                            flowOf(ActiveDoctorState.Active(doc, activeInstId, dept))
                        }
                    }
                    else -> flowOf(ActiveDoctorState.Active(doc, null, null))
                }
            }
        }
    }

    fun observeDoctors(query: String): Flow<List<DoctorEntity>> {
        val clean = query.trim()
        return if (clean.isEmpty()) {
            doctorDao.observeActiveDoctors()
        } else {
            doctorDao.searchDoctors(clean)
        }
    }

    fun observeDoctorsForInstitute(instituteId: Long): Flow<List<DoctorEntity>> =
        doctorDao.observeDoctorsForInstitute(instituteId)

    fun observeDoctorDetails(doctorId: Long): Flow<DoctorDetailsData?> =
        combine(
            doctorDao.observeById(doctorId),
            doctorDao.observeAssociationsForDoctor(doctorId),
            instituteDao.observeActiveInstitutes(),
        ) { doctor, associations, _ ->
            if (doctor == null) {
                null
            } else {
                val items = associations.mapNotNull { assoc ->
                    val inst = instituteDao.getById(assoc.instituteId) ?: return@mapNotNull null
                    val dept = assoc.departmentId?.let { departmentDao.getById(it) }
                    DoctorAssociationItem(assoc, inst, dept)
                }
                val canDelete = doctorDao.countLinkedCertificates(doctor.id) == 0 &&
                    doctorDao.countLinkedAssociations(doctor.id) == 0
                DoctorDetailsData(
                    doctor = doctor,
                    associations = items,
                    canHardDelete = canDelete,
                )
            }
        }

    suspend fun getDoctor(id: Long): DoctorEntity? = doctorDao.getById(id)

    suspend fun saveDoctor(
        existingId: Long?,
        fullName: String,
        qualification: String,
        specialization: String?,
        medicalCouncilId: String?,
        medicalCouncil: String,
        registrationNumber: String,
        registrationDate: String?,
        hprId: String?,
        contactNumber: String?,
        email: String?,
        photoPath: String?,
        signatureMode: SignatureMode,
        signatureAssetPath: String?,
        setAsActiveIfNone: Boolean = true,
        signatureAssetUpdate: SignatureAssetUpdate = SignatureAssetUpdate.PreserveExisting,
    ): Long {
        val existing = existingId?.let { doctorDao.getById(it) }
        val now = System.currentTimeMillis()
        // Retain registrationNumber exactly as entered (trim surrounding whitespace only)
        val preservedRegNo = registrationNumber.trim()
        val rawSignaturePath = when (signatureAssetUpdate) {
            SignatureAssetUpdate.PreserveExisting ->
                signatureAssetPath?.trim()?.ifEmpty { null } ?: existing?.signatureAssetPath
            is SignatureAssetUpdate.Replace ->
                signatureAssetUpdate.path.trim().ifEmpty { null }
            SignatureAssetUpdate.Remove -> null
        }
        val normalizedPhotoPath = photoPath?.trim()?.ifEmpty { null }?.let { candidate ->
            InstituteMediaAssetManager.normalizeDoctorAssetPath(context?.filesDir, candidate)
                ?: existing?.photoPath?.takeIf { it == candidate }
                ?: throw IllegalArgumentException("Doctor photograph path is outside the app-private doctor_assets directory.")
        }
        val normalizedSignaturePath = rawSignaturePath?.let { candidate ->
            InstituteMediaAssetManager.normalizeDoctorAssetPath(context?.filesDir, candidate)
                ?: existing?.signatureAssetPath?.takeIf { it == candidate }
                ?: throw IllegalArgumentException("Doctor signature path is outside the app-private doctor_assets directory.")
        }
        val entity = DoctorEntity(
            id = existing?.id ?: 0L,
            fullName = fullName.trim(),
            qualification = qualification.trim(),
            specialization = specialization?.trim()?.ifEmpty { null },
            medicalCouncilId = medicalCouncilId?.trim()?.ifEmpty { null },
            medicalCouncil = medicalCouncil.trim(),
            registrationNumber = preservedRegNo,
            registrationDate = registrationDate?.trim()?.ifEmpty { null },
            hprId = hprId?.trim()?.ifEmpty { null },
            contactNumber = contactNumber?.trim()?.ifEmpty { null },
            email = email?.trim()?.ifEmpty { null },
            photoPath = normalizedPhotoPath,
            signatureMode = signatureMode.name,
            signatureAssetPath = normalizedSignaturePath,
            isActive = existing?.isActive ?: true,
            isArchived = existing?.isArchived ?: false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val upsertResult = try {
            doctorDao.upsert(entity)
        } catch (t: Throwable) {
            // DB update failed: retain old DB/assets and clean up only newly imported unreferenced files.
            val newCandidates = listOfNotNull(
                normalizedPhotoPath?.takeIf { it != existing?.photoPath },
                normalizedSignaturePath?.takeIf { it != existing?.signatureAssetPath },
            )
            if (newCandidates.isNotEmpty() && context?.filesDir != null) {
                val referenced = InstituteMediaAssetManager.collectReferencedAssetPathsFromTuples(
                    institutes = instituteDao.getAllInstitutes(),
                    doctors = doctorDao.getAllDoctors(),
                    certificateRefs = certificateDao.getAllAssetReferenceSnapshots(),
                )
                val resolvedRefs = referenced
                    .mapNotNull { InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, it)?.canonicalPath }
                    .toSet()
                newCandidates.forEach { rel ->
                    val file = InstituteMediaAssetManager.resolveDoctorAssetFile(context.filesDir, rel)
                    if (file != null && file.exists() && file.canonicalPath !in resolvedRefs) {
                        file.delete()
                    }
                }
            }
            throw t
        }
        val savedId = existing?.id ?: upsertResult

        if (setAsActiveIfNone && prefsDataStore.state.first().activeDoctorId == null) {
            prefsDataStore.setActiveDoctorId(savedId)
        }

        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DOCTOR",
                entityId = savedId,
                action = if (existing == null) "CREATED" else "UPDATED",
                summary = "Saved doctor ${entity.fullName}",
            ),
        )

        if (existing != null &&
            (existing.signatureAssetPath != entity.signatureAssetPath || existing.photoPath != entity.photoPath)
        ) {
            InstituteMediaAssetManager.cleanupUnreferencedAssetsSafelyFromTuples(
                baseFilesDir = context?.filesDir,
                institutes = instituteDao.getAllInstitutes(),
                doctors = doctorDao.getAllDoctors(),
                certificateRefs = certificateDao.getAllAssetReferenceSnapshots(),
            )
        }

        return savedId
    }

    suspend fun setDoctorActiveStatus(doctorId: Long, isActive: Boolean) {
        val existing = doctorDao.getById(doctorId) ?: return
        doctorDao.upsert(
            existing.copy(
                isActive = isActive,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DOCTOR",
                entityId = doctorId,
                action = if (isActive) "ACTIVATED" else "DEACTIVATED",
                summary = "${if (isActive) "Activated" else "Deactivated"} doctor ${existing.fullName}",
            ),
        )
    }

    suspend fun archiveDoctor(doctorId: Long) {
        val existing = doctorDao.getById(doctorId) ?: return
        doctorDao.upsert(
            existing.copy(
                isArchived = true,
                isActive = false,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        if (prefsDataStore.state.first().activeDoctorId == doctorId) {
            prefsDataStore.setActiveDoctorId(null)
        }
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DOCTOR",
                entityId = doctorId,
                action = "ARCHIVED",
                summary = "Archived doctor ${existing.fullName}",
            ),
        )
    }

    fun observeArchivedDoctors(): Flow<List<DoctorEntity>> =
        doctorDao.observeArchivedDoctors()

    suspend fun restoreDoctor(doctorId: Long) {
        val existing = doctorDao.getById(doctorId) ?: return
        doctorDao.upsert(
            existing.copy(
                isArchived = false,
                isActive = true,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DOCTOR",
                entityId = doctorId,
                action = "RESTORED",
                summary = "Restored doctor ${existing.fullName}",
            ),
        )
    }

    suspend fun deleteDoctorIfSafe(doctorId: Long): DeleteOutcome {
        val hasRefs = doctorDao.countLinkedCertificates(doctorId) > 0 ||
            doctorDao.countLinkedAssociations(doctorId) > 0
        if (hasRefs) return DeleteOutcome.BlockedByHistory

        val existing = doctorDao.getById(doctorId) ?: return DeleteOutcome.Deleted
        doctorDao.deleteDoctorById(doctorId)
        if (prefsDataStore.state.first().activeDoctorId == doctorId) {
            prefsDataStore.setActiveDoctorId(null)
        }
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DOCTOR",
                entityId = doctorId,
                action = "DELETED",
                summary = "Deleted unused doctor ${existing.fullName}",
            ),
        )
        return DeleteOutcome.Deleted
    }

    suspend fun requestSwitchActiveDoctor(targetDoctorId: Long): SwitchDoctorOutcome {
        val prefs = prefsDataStore.state.first()
        val target = doctorDao.getById(targetDoctorId)
        if (target == null || target.isArchived || !target.isActive) {
            return SwitchDoctorOutcome.NotEligible("Selected doctor is archived or deactivated.")
        }
        val activeInstId = prefs.activeInstituteId
        if (activeInstId != null) {
            val assoc = doctorDao.getAssociation(targetDoctorId, activeInstId)
            if (assoc == null || !assoc.isActive) {
                return SwitchDoctorOutcome.NotEligible(
                    "${target.fullName} is not associated with the active institute. Associate them first.",
                )
            }
        }
        val currentDocId = prefs.activeDoctorId
        if (currentDocId != null && currentDocId != targetDoctorId) {
            val drafts = certificateDao.countDraftsForDoctor(currentDocId)
            if (drafts > 0) {
                val currentName = doctorDao.getById(currentDocId)?.fullName ?: "current doctor"
                return SwitchDoctorOutcome.RequiresDraftConfirmation(drafts, currentName)
            }
        }
        confirmSwitchActiveDoctor(targetDoctorId)
        return SwitchDoctorOutcome.Switched
    }

    suspend fun confirmSwitchActiveDoctor(targetDoctorId: Long) {
        val target = doctorDao.getById(targetDoctorId)
        require(target != null && !target.isArchived && target.isActive) { "Doctor is unavailable." }
        prefsDataStore.setActiveDoctorId(targetDoctorId)
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DOCTOR",
                entityId = targetDoctorId,
                action = "SELECTED_ACTIVE",
                summary = "Set active doctor to ${target.fullName}",
            ),
        )
    }

    suspend fun associateDoctorWithInstitute(
        doctorId: Long,
        instituteId: Long,
        departmentId: Long?,
        isPrimary: Boolean = false,
    ): Long {
        val doctor = doctorDao.getById(doctorId)
        require(doctor != null && !doctor.isArchived) { "Doctor is missing or archived." }
        val institute = instituteDao.getById(instituteId)
        require(institute != null && !institute.isArchived) { "Institute is missing or archived." }
        if (departmentId != null) {
            val dept = departmentDao.getById(departmentId)
            require(dept != null && !dept.isArchived) { "Department is missing or archived." }
            require(dept.instituteId == instituteId) {
                "Department (${dept.instituteId}) does not belong to institute ($instituteId)."
            }
        }
        val id = doctorDao.upsertAssociation(
            DoctorInstituteAssociationEntity(
                doctorId = doctorId,
                instituteId = instituteId,
                departmentId = departmentId,
                isPrimary = isPrimary,
                isActive = true,
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DOCTOR_ASSOCIATION",
                entityId = id,
                action = "UPSERTED",
                summary = "Associated ${doctor.fullName} with ${institute.name}",
            ),
        )
        return id
    }

    suspend fun deactivateOrRemoveAssociation(doctorId: Long, instituteId: Long) {
        val existing = doctorDao.getAssociation(doctorId, instituteId) ?: return
        val linkedCerts = doctorDao.countLinkedCertificatesForAssociation(doctorId, instituteId)
        if (linkedCerts > 0) {
            doctorDao.updateAssociation(existing.copy(isActive = false))
        } else {
            doctorDao.deleteAssociationById(existing.id)
        }
    }
}
