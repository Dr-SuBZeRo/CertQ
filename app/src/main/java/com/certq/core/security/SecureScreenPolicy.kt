package com.certq.core.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import com.certq.core.designsystem.component.CertQRoutes
import com.certq.core.domain.model.OnboardingStep

/**
 * Determines whether [WindowManager.LayoutParams.FLAG_SECURE] should be applied for a given
 * navigation route to protect sensitive patient, certificate, and signature screens from
 * screenshots and screen-recording previews while preserving printing and FileProvider sharing.
 */
object SecureScreenPolicy {
    fun shouldEnableFlagSecure(route: String?): Boolean {
        if (route.isNullOrBlank()) return false
        return route == OnboardingStep.DOCTOR_PROFILE.route ||
            route == OnboardingStep.SIGNATURE_CONFIG.route ||
            route == CertQRoutes.DOCTORS ||
            route.startsWith("doctors/") ||
            route == CertQRoutes.PATIENTS ||
            route.startsWith("patients/") ||
            route == CertQRoutes.NEW_CERTIFICATE ||
            route == CertQRoutes.HISTORY ||
            route.startsWith("certificates/")
    }

    fun applyForRoute(context: Context, route: String?) {
        val window = context.findActivity()?.window ?: return
        if (shouldEnableFlagSecure(route)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
