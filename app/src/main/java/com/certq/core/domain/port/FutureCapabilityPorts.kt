package com.certq.core.domain.port

/**
 * Modular boundary interfaces for future dedicated security, PDF, QR, and backup milestones.
 * Milestone 1 defines contracts only; no incomplete cryptographic implementations are exposed.
 */
interface PdfGeneratorPort {
    fun isReady(): Boolean
}

interface SignatureProviderPort {
    fun supportsVisualSignatures(): Boolean
}

interface BackupCryptoPort {
    fun isBackupEngineAvailable(): Boolean
}

interface QrVerificationPort {
    fun isOfflineQrAvailable(): Boolean
}

interface AppLockPort {
    fun isAppLockConfigured(): Boolean
}
