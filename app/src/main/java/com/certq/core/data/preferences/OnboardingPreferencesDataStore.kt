package com.certq.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.certq.core.domain.model.OnboardingStep
import com.certq.core.domain.model.SignatureMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.certqDataStore: DataStore<Preferences> by preferencesDataStore(name = "certq_onboarding_prefs")

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * Stores onboarding navigation state and application-level preferences only.
 * Doctor, institute, and numbering records are stored authoritatively in Room.
 */
data class OnboardingPreferencesState(
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val onboardingCompleted: Boolean = false,
    val hasEnteredApp: Boolean = false,
    val activeInstituteId: Long? = null,
    val activeDoctorId: Long? = null,
    val registrationContextId: String? = null,
    val contextInstituteId: Long? = null,
    val contextDoctorId: Long? = null,
    val signatureMode: SignatureMode = SignatureMode.MANUAL_PRINT_AND_SIGN,
    val appLockPreferred: Boolean = false,
    val biometricPreferred: Boolean = false,
    val backupAcknowledged: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
)

@Singleton
class OnboardingPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val CURRENT_STEP = stringPreferencesKey("current_step")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val HAS_ENTERED_APP = booleanPreferencesKey("has_entered_app")
        val ACTIVE_INSTITUTE_ID = longPreferencesKey("active_institute_id")
        val ACTIVE_DOCTOR_ID = longPreferencesKey("active_doctor_id")
        val REGISTRATION_CONTEXT_ID = stringPreferencesKey("registration_context_id")
        val CONTEXT_INSTITUTE_ID = longPreferencesKey("context_institute_id")
        val CONTEXT_DOCTOR_ID = longPreferencesKey("context_doctor_id")
        val SIGNATURE_MODE = stringPreferencesKey("signature_mode")
        val APP_LOCK_PREFERRED = booleanPreferencesKey("app_lock_preferred")
        val BIOMETRIC_PREFERRED = booleanPreferencesKey("biometric_preferred")
        val BACKUP_ACKNOWLEDGED = booleanPreferencesKey("backup_acknowledged")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
    }

    val state: Flow<OnboardingPreferencesState> = context.certqDataStore.data.map { prefs ->
        val stepName = prefs[Keys.CURRENT_STEP]
        val step = if (stepName == "DOCTOR_ASSOCIATION") {
            OnboardingStep.DOCTOR_PROFILE
        } else {
            OnboardingStep.entries.firstOrNull { it.name == stepName } ?: OnboardingStep.WELCOME
        }
        val sigName = prefs[Keys.SIGNATURE_MODE]
        val sigMode = SignatureMode.entries.firstOrNull { it.name == sigName } ?: SignatureMode.MANUAL_PRINT_AND_SIGN

        OnboardingPreferencesState(
            currentStep = step,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            hasEnteredApp = prefs[Keys.HAS_ENTERED_APP] ?: false,
            activeInstituteId = prefs[Keys.ACTIVE_INSTITUTE_ID],
            activeDoctorId = prefs[Keys.ACTIVE_DOCTOR_ID],
            registrationContextId = prefs[Keys.REGISTRATION_CONTEXT_ID],
            contextInstituteId = prefs[Keys.CONTEXT_INSTITUTE_ID],
            contextDoctorId = prefs[Keys.CONTEXT_DOCTOR_ID],
            signatureMode = sigMode,
            appLockPreferred = prefs[Keys.APP_LOCK_PREFERRED] ?: false,
            biometricPreferred = prefs[Keys.BIOMETRIC_PREFERRED] ?: false,
            backupAcknowledged = prefs[Keys.BACKUP_ACKNOWLEDGED] ?: false,
            themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: AppThemeMode.SYSTEM,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
        )
    }

    suspend fun setCurrentStep(step: OnboardingStep) {
        context.certqDataStore.edit { it[Keys.CURRENT_STEP] = step.name }
    }

    suspend fun setHasEnteredApp(entered: Boolean) {
        context.certqDataStore.edit { it[Keys.HAS_ENTERED_APP] = entered }
    }

    suspend fun setActiveInstituteId(instituteId: Long?) {
        context.certqDataStore.edit { prefs ->
            if (instituteId == null) {
                prefs.remove(Keys.ACTIVE_INSTITUTE_ID)
            } else {
                prefs[Keys.ACTIVE_INSTITUTE_ID] = instituteId
            }
        }
    }

    suspend fun setActiveDoctorId(doctorId: Long?) {
        context.certqDataStore.edit { prefs ->
            if (doctorId == null) {
                prefs.remove(Keys.ACTIVE_DOCTOR_ID)
            } else {
                prefs[Keys.ACTIVE_DOCTOR_ID] = doctorId
            }
        }
    }

    suspend fun startFreshOnboardingContext(contextId: String) {
        context.certqDataStore.edit { prefs ->
            prefs[Keys.REGISTRATION_CONTEXT_ID] = contextId
            prefs.remove(Keys.CONTEXT_INSTITUTE_ID)
            prefs.remove(Keys.CONTEXT_DOCTOR_ID)
            prefs[Keys.CURRENT_STEP] = OnboardingStep.INSTITUTE_PROFILE.name
            prefs[Keys.ONBOARDING_COMPLETED] = false
        }
    }

    suspend fun setContextInstituteId(instituteId: Long?) {
        context.certqDataStore.edit { prefs ->
            if (instituteId == null) {
                prefs.remove(Keys.CONTEXT_INSTITUTE_ID)
            } else {
                prefs[Keys.CONTEXT_INSTITUTE_ID] = instituteId
            }
        }
    }

    suspend fun setContextDoctorId(doctorId: Long?) {
        context.certqDataStore.edit { prefs ->
            if (doctorId == null) {
                prefs.remove(Keys.CONTEXT_DOCTOR_ID)
            } else {
                prefs[Keys.CONTEXT_DOCTOR_ID] = doctorId
            }
        }
    }

    suspend fun saveSignatureMode(mode: SignatureMode) {
        context.certqDataStore.edit { it[Keys.SIGNATURE_MODE] = mode.name }
    }

    suspend fun saveSecurityPreferences(
        appLockPreferred: Boolean,
        biometricPreferred: Boolean,
        backupAcknowledged: Boolean,
    ) {
        context.certqDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_PREFERRED] = appLockPreferred
            prefs[Keys.BIOMETRIC_PREFERRED] = biometricPreferred
            prefs[Keys.BACKUP_ACKNOWLEDGED] = backupAcknowledged
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.certqDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.certqDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR_ENABLED] = enabled
        }
    }

    suspend fun markOnboardingCompleted() {
        context.certqDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.HAS_ENTERED_APP] = true
            prefs[Keys.CURRENT_STEP] = OnboardingStep.COMPLETED.name
            prefs.remove(Keys.REGISTRATION_CONTEXT_ID)
            prefs.remove(Keys.CONTEXT_INSTITUTE_ID)
            prefs.remove(Keys.CONTEXT_DOCTOR_ID)
        }
    }

    internal suspend fun clearAllForTesting() {
        context.certqDataStore.edit { it.clear() }
    }
}
