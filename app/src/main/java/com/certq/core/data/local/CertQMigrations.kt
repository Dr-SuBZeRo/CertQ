package com.certq.core.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object CertQMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Add updatedAt to patients and backfill from createdAt
            db.execSQL("ALTER TABLE patients ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("UPDATE patients SET updatedAt = createdAt")

            // 2. Recreate certificates with departmentSnapshotJson, RESTRICT department FK, and self-referencing FKs
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `certificates_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `certificateNumber` TEXT,
                    `certificateType` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `instituteId` INTEGER NOT NULL,
                    `departmentId` INTEGER,
                    `doctorId` INTEGER NOT NULL,
                    `patientId` INTEGER NOT NULL,
                    `parentCertificateId` INTEGER,
                    `replacedByCertificateId` INTEGER,
                    `payloadJson` TEXT NOT NULL,
                    `doctorSnapshotJson` TEXT,
                    `instituteSnapshotJson` TEXT,
                    `departmentSnapshotJson` TEXT,
                    `patientSnapshotJson` TEXT,
                    `pdfPath` TEXT,
                    `issuedAt` INTEGER,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    FOREIGN KEY(`instituteId`) REFERENCES `institutes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`departmentId`) REFERENCES `departments`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`doctorId`) REFERENCES `doctors`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`patientId`) REFERENCES `patients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`parentCertificateId`) REFERENCES `certificates`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`replacedByCertificateId`) REFERENCES `certificates`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent(),
            )

            db.execSQL(
                """
                INSERT INTO `certificates_new` (
                    `id`, `certificateNumber`, `certificateType`, `status`,
                    `instituteId`, `departmentId`, `doctorId`, `patientId`,
                    `parentCertificateId`, `replacedByCertificateId`, `payloadJson`,
                    `doctorSnapshotJson`, `instituteSnapshotJson`, `departmentSnapshotJson`,
                    `patientSnapshotJson`, `pdfPath`, `issuedAt`, `createdAt`, `updatedAt`
                )
                SELECT
                    `id`, `certificateNumber`, `certificateType`, `status`,
                    `instituteId`, `departmentId`, `doctorId`, `patientId`,
                    `parentCertificateId`, `replacedByCertificateId`, `payloadJson`,
                    `doctorSnapshotJson`, `instituteSnapshotJson`, NULL,
                    `patientSnapshotJson`, `pdfPath`, `issuedAt`, `createdAt`, `updatedAt`
                FROM `certificates`
                """.trimIndent(),
            )

            db.execSQL("DROP TABLE `certificates`")
            db.execSQL("ALTER TABLE `certificates_new` RENAME TO `certificates`")

            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_certificates_certificateNumber` ON `certificates` (`certificateNumber`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_instituteId` ON `certificates` (`instituteId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_departmentId` ON `certificates` (`departmentId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_doctorId` ON `certificates` (`doctorId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_patientId` ON `certificates` (`patientId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_status` ON `certificates` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_parentCertificateId` ON `certificates` (`parentCertificateId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_certificates_replacedByCertificateId` ON `certificates` (`replacedByCertificateId`)")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `institutes` ADD COLUMN `logoPath` TEXT")
            db.execSQL("ALTER TABLE `institutes` ADD COLUMN `customHeaderPath` TEXT")

            db.execSQL("ALTER TABLE `departments` ADD COLUMN `normalizedName` TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE `departments` SET `normalizedName` = LOWER(TRIM(`name`))")
            db.execSQL("ALTER TABLE `departments` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("UPDATE `departments` SET `updatedAt` = `createdAt`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_departments_instituteId_normalizedName` ON `departments` (`instituteId`, `normalizedName`)")
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `doctors` ADD COLUMN `medicalCouncilId` TEXT")
            db.execSQL("ALTER TABLE `doctors` ADD COLUMN `registrationDate` TEXT")
            db.execSQL("ALTER TABLE `doctors` ADD COLUMN `email` TEXT")
            db.execSQL("ALTER TABLE `doctors` ADD COLUMN `photoPath` TEXT")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `certificate_numbering_configs` ADD COLUMN `lastIssuedYear` INTEGER")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `configSnapshotJson` TEXT")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `wordingText` TEXT")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `paperSize` TEXT")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `voidReason` TEXT")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `voidedAt` INTEGER")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `replacementReason` TEXT")
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `templateId` TEXT")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `templateVersion` INTEGER")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `includeDiagnosis` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `certificates` ADD COLUMN `doctorReviewConfirmed` INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `institutes` ADD COLUMN `streetAddressLine1` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `institutes` ADD COLUMN `streetAddressLine2` TEXT")
            db.execSQL("ALTER TABLE `institutes` ADD COLUMN `city` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `institutes` ADD COLUMN `stateOrProvince` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `institutes` ADD COLUMN `postalCode` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `institutes` ADD COLUMN `country` TEXT NOT NULL DEFAULT ''")
            // Preserve the legacy free-text `address` intact and safely mirror it into
            // `streetAddressLine1` when empty without inventing city, state, postal code, or country.
            db.execSQL(
                "UPDATE `institutes` SET `streetAddressLine1` = TRIM(`address`) " +
                    "WHERE `streetAddressLine1` = '' AND TRIM(`address`) != ''",
            )
        }
    }

    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Expand patients with nullable Guardian/Relative and 6-field structured address columns.
            // Preserve legacy `address` untouched without guessing how to split old values.
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `relativeName` TEXT")
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `relationshipType` TEXT")
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `customRelationship` TEXT")
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `street1` TEXT")
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `street2` TEXT")
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `city` TEXT")
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `state` TEXT")
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `pinCode` TEXT")
            db.execSQL("ALTER TABLE `patients` ADD COLUMN `country` TEXT")
        }
    }
}
