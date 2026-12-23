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
import com.certq.core.domain.model.AddressFormatter
import com.certq.core.domain.model.LetterheadDesign
import com.certq.core.domain.validation.SetupValidators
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

sealed interface ActiveInstituteState {
    data object NoInstitutes : ActiveInstituteState
    data object NoneSelected : ActiveInstituteState
    data class Unavailable(val instituteId: Long) : ActiveInstituteState
    data class Active(
        val institute: InstituteEntity,
        val doctors: List<DoctorEntity>,
        val departments: List<DepartmentEntity>,
    ) : ActiveInstituteState
}

data class InstituteDetailsData(
    val institute: InstituteEntity,
    val departments: List<DepartmentEntity>,
    val doctors: List<DoctorEntity>,
    val associations: List<DoctorInstituteAssociationEntity>,
    val canHardDelete: Boolean,
)

sealed interface SwitchInstituteOutcome {
    data object Switched : SwitchInstituteOutcome
    data class RequiresDraftConfirmation(
        val draftCount: Int,
        val currentInstituteName: String,
    ) : SwitchInstituteOutcome
}

sealed interface SaveDepartmentOutcome {
    data class Saved(val departmentId: Long) : SaveDepartmentOutcome
    data object DuplicateName : SaveDepartmentOutcome
    data class InvalidInput(val message: String) : SaveDepartmentOutcome
}

sealed interface DeleteOutcome {
    data object Deleted : DeleteOutcome
    data object BlockedByHistory : DeleteOutcome
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class OrganizationRepository @Inject constructor(
    private val prefsDataStore: OnboardingPreferencesDataStore,
    private val instituteDao: InstituteDao,
    private val departmentDao: DepartmentDao,
    private val doctorDao: DoctorDao,
    private val certificateDao: CertificateDao,
    private val auditHistoryDao: AuditHistoryDao,
    @ApplicationContext private val context: Context? = null,
) {
    val activeInstituteState: Flow<ActiveInstituteState> = combine(
        prefsDataStore.state,
        instituteDao.observeActiveInstitutes(),
    ) { prefs, activeInstitutes ->
        prefs.activeInstituteId to activeInstitutes
    }.flatMapLatest { (activeId, activeInstitutes) ->
        when {
            activeInstitutes.isEmpty() -> flowOf(ActiveInstituteState.NoInstitutes)
            activeId == null -> flowOf(ActiveInstituteState.NoneSelected)
            else -> {
                val active = activeInstitutes.firstOrNull { it.id == activeId }
                if (active == null) {
                    flowOf(ActiveInstituteState.Unavailable(activeId))
                } else {
                    combine(
                        doctorDao.observeDoctorsForInstitute(active.id),
                        departmentDao.observeByInstitute(active.id),
                    ) { doctors, departments ->
                        ActiveInstituteState.Active(
                            institute = active,
                            doctors = doctors,
                            departments = departments,
                        )
                    }
                }
            }
        }
    }

    fun observeInstitutes(query: String): Flow<List<InstituteEntity>> {
        val clean = query.trim()
        return if (clean.isEmpty()) {
            instituteDao.observeActiveInstitutes()
        } else {
            instituteDao.searchActive(clean)
        }
    }

    fun observeArchivedInstitutes(): Flow<List<InstituteEntity>> =
        instituteDao.observeArchivedInstitutes()

    fun observeInstituteDetails(instituteId: Long): Flow<InstituteDetailsData?> =
        combine(
            instituteDao.observeById(instituteId),
            departmentDao.observeByInstitute(instituteId),
            doctorDao.observeDoctorsForInstitute(instituteId),
            doctorDao.observeAssociationsForInstitute(instituteId),
        ) { institute, departments, doctors, associations ->
            if (institute == null) {
                null
            } else {
                val canDelete = !hasInstituteLinkedRecords(institute.id)
                InstituteDetailsData(
                    institute = institute,
                    departments = departments,
                    doctors = doctors,
                    associations = associations,
                    canHardDelete = canDelete,
                )
            }
        }

    fun observeDepartments(instituteId: Long, query: String): Flow<List<DepartmentEntity>> {
        val clean = query.trim()
        return if (clean.isEmpty()) {
            departmentDao.observeByInstitute(instituteId)
        } else {
            departmentDao.searchByInstitute(instituteId, clean)
        }
    }

    fun observeArchivedDepartments(instituteId: Long): Flow<List<DepartmentEntity>> =
        departmentDao.observeArchivedByInstitute(instituteId)

    suspend fun getInstitute(id: Long): InstituteEntity? = instituteDao.getById(id)

    suspend fun getDepartment(id: Long): DepartmentEntity? = departmentDao.getById(id)

    suspend fun saveInstitute(
        existingId: Long?,
        name: String,
        address: String = "",
        contactNumber: String,
        hfrId: String?,
        ceaNumber: String?,
        email: String?,
        website: String?,
        logoPath: String?,
        customHeaderPath: String?,
        letterheadId: Int = 1,
        setAsActiveIfNone: Boolean = true,
        streetAddressLine1: String? = null,
        streetAddressLine2: String? = null,
        city: String? = null,
        stateOrProvince: String? = null,
        postalCode: String? = null,
        country: String? = null,
    ): Long {
        val existing = existingId?.let { instituteDao.getById(it) }
        val resolvedLine1 = streetAddressLine1?.trim() ?: existing?.streetAddressLine1 ?: ""
        val resolvedLine2 = if (streetAddressLine2 != null) {
            streetAddressLine2.trim().ifEmpty { null }
        } else {
            existing?.streetAddressLine2
        }
        val resolvedCity = city?.trim() ?: existing?.city ?: ""
        val resolvedState = stateOrProvince?.trim() ?: existing?.stateOrProvince ?: ""
        val resolvedPostal = postalCode?.trim() ?: existing?.postalCode ?: ""
        val resolvedCountry = country?.trim() ?: existing?.country ?: ""
        val isStructuredEdit = streetAddressLine1 != null ||
            streetAddressLine2 != null ||
            city != null ||
            stateOrProvince != null ||
            postalCode != null ||
            country != null
        val canonicalAddress = AddressFormatter.formatCanonical(
            streetAddressLine1 = resolvedLine1,
            streetAddressLine2 = resolvedLine2 ?: "",
            city = resolvedCity,
            stateOrProvince = resolvedState,
            postalCode = resolvedPostal,
            country = resolvedCountry,
            legacyFallback = if (isStructuredEdit) address.trim() else address.ifBlank { existing?.address ?: "" },
        )
        val now = System.currentTimeMillis()
        val resolvedLetterheadId = LetterheadDesign.fromId(letterheadId).id
        val entity = InstituteEntity(
            id = existing?.id ?: 0L,
            name = name.trim(),
            address = canonicalAddress,
            streetAddressLine1 = resolvedLine1,
            streetAddressLine2 = resolvedLine2,
            city = resolvedCity,
            stateOrProvince = resolvedState,
            postalCode = resolvedPostal,
            country = resolvedCountry,
            contactNumber = contactNumber.trim(),
            hfrId = hfrId?.trim()?.ifEmpty { null },
            ceaNumber = ceaNumber?.trim()?.ifEmpty { null },
            email = email?.trim()?.ifEmpty { null },
            website = website?.trim()?.ifEmpty { null },
            logoPath = logoPath?.trim()?.ifEmpty { null },
            customHeaderPath = customHeaderPath?.trim()?.ifEmpty { null },
            letterheadId = resolvedLetterheadId,
            isActive = existing?.isActive ?: true,
            isArchived = existing?.isArchived ?: false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val upsertResult = instituteDao.upsert(entity)
        val savedId = existing?.id ?: upsertResult

        if (setAsActiveIfNone && prefsDataStore.state.first().activeInstituteId == null) {
            prefsDataStore.setActiveInstituteId(savedId)
        }

        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "INSTITUTE",
                entityId = savedId,
                action = if (existing == null) "CREATED" else "UPDATED",
                summary = "Saved institute ${entity.name}",
            ),
        )

        if (existing != null &&
            (existing.logoPath != entity.logoPath || existing.customHeaderPath != entity.customHeaderPath)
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

    suspend fun requestSwitchActiveInstitute(
        currentActiveId: Long?,
        targetInstituteId: Long,
    ): SwitchInstituteOutcome {
        val target = instituteDao.getById(targetInstituteId)
        require(target != null && !target.isArchived) { "Target institute is unavailable." }

        if (currentActiveId != null && currentActiveId != targetInstituteId) {
            val draftCount = certificateDao.countDraftsForInstitute(currentActiveId)
            if (draftCount > 0) {
                val currentName = instituteDao.getById(currentActiveId)?.name ?: "current institute"
                return SwitchInstituteOutcome.RequiresDraftConfirmation(
                    draftCount = draftCount,
                    currentInstituteName = currentName,
                )
            }
        }
        confirmSwitchActiveInstitute(targetInstituteId)
        return SwitchInstituteOutcome.Switched
    }

    suspend fun confirmSwitchActiveInstitute(targetInstituteId: Long) {
        val target = instituteDao.getById(targetInstituteId)
        require(target != null && !target.isArchived) { "Target institute is unavailable." }
        prefsDataStore.setActiveInstituteId(targetInstituteId)
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "INSTITUTE",
                entityId = targetInstituteId,
                action = "ACTIVATED",
                summary = "Switched active institute to ${target.name}",
            ),
        )
    }

    suspend fun archiveInstitute(instituteId: Long, currentActiveId: Long?) {
        val existing = instituteDao.getById(instituteId) ?: return
        instituteDao.update(
            existing.copy(
                isArchived = true,
                isActive = false,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        if (currentActiveId == instituteId) {
            prefsDataStore.setActiveInstituteId(null)
        }
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "INSTITUTE",
                entityId = instituteId,
                action = "ARCHIVED",
                summary = "Archived institute ${existing.name}",
            ),
        )
    }

    suspend fun deleteInstituteIfSafe(instituteId: Long, currentActiveId: Long?): DeleteOutcome {
        if (hasInstituteLinkedRecords(instituteId)) {
            return DeleteOutcome.BlockedByHistory
        }
        val existing = instituteDao.getById(instituteId) ?: return DeleteOutcome.Deleted
        instituteDao.deleteById(instituteId)
        if (currentActiveId == instituteId) {
            prefsDataStore.setActiveInstituteId(null)
        }
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "INSTITUTE",
                entityId = instituteId,
                action = "DELETED",
                summary = "Deleted unused institute ${existing.name}",
            ),
        )
        return DeleteOutcome.Deleted
    }

    private suspend fun hasInstituteLinkedRecords(instituteId: Long): Boolean {
        return instituteDao.countLinkedCertificates(instituteId) > 0 ||
            instituteDao.countLinkedDepartments(instituteId) > 0 ||
            instituteDao.countLinkedAssociations(instituteId) > 0 ||
            instituteDao.countLinkedTemplates(instituteId) > 0 ||
            instituteDao.countLinkedNumberingConfigs(instituteId) > 0
    }

    suspend fun saveDepartment(
        instituteId: Long,
        departmentId: Long?,
        rawName: String,
    ): SaveDepartmentOutcome {
        val validation = SetupValidators.validateDepartment(rawName)
        if (!validation.isValid) {
            return SaveDepartmentOutcome.InvalidInput(validation.nameError ?: "Invalid department name.")
        }
        val institute = instituteDao.getById(instituteId)
        if (institute == null || institute.isArchived) {
            return SaveDepartmentOutcome.InvalidInput("Parent institute is missing or archived.")
        }

        val cleanName = rawName.trim().replace(Regex("\\s+"), " ")
        val normalized = SetupValidators.normalizeDepartmentName(cleanName)
        val excludeId = departmentId ?: 0L
        val dupCount = departmentDao.countActiveWithNormalizedName(instituteId, normalized, excludeId)
        if (dupCount > 0) {
            return SaveDepartmentOutcome.DuplicateName
        }

        val existing = departmentId?.let { departmentDao.getById(it) }
        if (existing != null && existing.instituteId != instituteId) {
            return SaveDepartmentOutcome.InvalidInput("Department does not belong to the selected institute.")
        }

        val now = System.currentTimeMillis()
        val entity = DepartmentEntity(
            id = existing?.id ?: 0L,
            instituteId = instituteId,
            name = cleanName,
            normalizedName = normalized,
            isArchived = existing?.isArchived ?: false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val upsertResult = departmentDao.upsert(entity)
        val savedId = existing?.id ?: upsertResult
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DEPARTMENT",
                entityId = savedId,
                action = if (existing == null) "CREATED" else "UPDATED",
                summary = "Saved department $cleanName",
            ),
        )
        return SaveDepartmentOutcome.Saved(savedId)
    }

    suspend fun archiveDepartment(departmentId: Long) {
        val existing = departmentDao.getById(departmentId) ?: return
        departmentDao.upsert(
            existing.copy(
                isArchived = true,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DEPARTMENT",
                entityId = departmentId,
                action = "ARCHIVED",
                summary = "Archived department ${existing.name}",
            ),
        )
    }

    suspend fun restoreInstitute(instituteId: Long) {
        val existing = instituteDao.getById(instituteId) ?: return
        instituteDao.upsert(
            existing.copy(
                isArchived = false,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "INSTITUTE",
                entityId = instituteId,
                action = "RESTORED",
                summary = "Restored institute ${existing.name}",
            ),
        )
    }

    suspend fun restoreDepartment(departmentId: Long) {
        val existing = departmentDao.getById(departmentId) ?: return
        departmentDao.upsert(
            existing.copy(
                isArchived = false,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DEPARTMENT",
                entityId = departmentId,
                action = "RESTORED",
                summary = "Restored department ${existing.name}",
            ),
        )
    }

    suspend fun assignDoctorToDepartment(
        doctorId: Long,
        instituteId: Long,
        departmentId: Long?,
    ): Result<Unit> = runCatching {
        val existingAssoc = doctorDao.getAssociation(doctorId, instituteId)
            ?: throw IllegalStateException("Doctor is not associated with this institute.")
        if (departmentId != null) {
            val dept = departmentDao.getById(departmentId)
                ?: throw IllegalArgumentException("Department not found.")
            require(dept.instituteId == instituteId && !dept.isArchived) {
                "Department must belong to the same active institute."
            }
        }
        doctorDao.upsertAssociation(
            existingAssoc.copy(
                departmentId = departmentId,
                isActive = true,
            ),
        )
    }

    suspend fun deleteDepartmentIfSafe(departmentId: Long): DeleteOutcome {
        val hasRefs = departmentDao.countLinkedCertificates(departmentId) > 0 ||
            departmentDao.countLinkedAssociations(departmentId) > 0
        if (hasRefs) return DeleteOutcome.BlockedByHistory
        val existing = departmentDao.getById(departmentId) ?: return DeleteOutcome.Deleted
        departmentDao.deleteById(departmentId)
        auditHistoryDao.insert(
            AuditHistoryEntity(
                entityType = "DEPARTMENT",
                entityId = departmentId,
                action = "DELETED",
                summary = "Deleted unused department ${existing.name}",
            ),
        )
        return DeleteOutcome.Deleted
    }

    /**
     * Associates a doctor with an institute and optional department, enforcing same-institute ownership.
     */
    suspend fun assignDoctorToInstitute(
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

        return doctorDao.upsertAssociation(
            DoctorInstituteAssociationEntity(
                doctorId = doctorId,
                instituteId = instituteId,
                departmentId = departmentId,
                isPrimary = isPrimary,
                isActive = true,
            ),
        )
    }
}
