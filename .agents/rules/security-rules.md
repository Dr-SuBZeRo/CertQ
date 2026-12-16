---
trigger: always_on
---

# Security Rules — CertQ

- **Zero Secrets in VCS:** Never commit private keys, `.jks`/`.keystore` files, `keystore.properties`, passwords, API tokens, or personal credentials to Git.
- **App Lock:** Support optional PIN/password (stored as salted cryptographic hash) and optional `BiometricPrompt` lock.
- **Key Management:** Use Android Keystore (hardware-backed where available) for local secret protection.
- **Encrypted Backups:** Every backup must require a user-supplied password, use authenticated encryption (e.g., AES-256-GCM) with strong key derivation, and verify integrity before restore.
- **Signature Honesty:** Never label, represent, or imply that v1.0 visual signatures (drawn/imported/manual) are cryptographic digital signatures.
- **Secure File Sharing:** Share generated PDFs and backups exclusively via scoped `FileProvider` URIs or Storage Access Framework — never expose raw file paths or world-readable files.
