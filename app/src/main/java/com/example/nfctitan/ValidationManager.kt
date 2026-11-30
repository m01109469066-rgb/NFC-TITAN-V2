
package com.example.nfctitan

import org.json.JSONObject

data class ValidationResult(
    val isValid: Boolean,
    val message: String
)

class ValidationManager {

    companion object {
        private const val EXPECTED_FORMAT = "NFC_TITAN_BACKUP"
        private const val EXPECTED_VERSION = 1
        private const val MAX_BACKUP_SIZE = 2_000_000
        private const val MAX_SCANS = 500
        private const val MAX_RECORDS = 200
        private const val MAX_TECHNOLOGIES = 50
        private const val MAX_TEXT_LENGTH = 10000
    }

    fun validateBackup(json: String): ValidationResult {

        if (json.isBlank()) {
            return invalid("Backup file is empty")
        }

        if (json.length > MAX_BACKUP_SIZE) {
            return invalid("Backup file is too large")
        }

        return try {
            val root = JSONObject(json)

            if (root.optString("format") != EXPECTED_FORMAT) {
                return invalid("Unknown backup format")
            }

            if (root.optInt("version") != EXPECTED_VERSION) {
                return invalid("Unsupported backup version")
            }

            val scans = root.optJSONArray("scans")
                ?: return invalid("Scan data is missing")

            if (scans.length() > MAX_SCANS) {
                return invalid("Backup contains too many scans")
            }

            if (root.has("totalScans") &&
                root.optInt("totalScans") != scans.length()
            ) {
                return invalid("Scan count does not match")
            }

            for (index in 0 until scans.length()) {

                val scan = scans.optJSONObject(index)
                    ?: return invalid(
                        "Invalid scan at position ${index + 1}"
                    )

                val tagId = scan.optString("tagId")
                val message = scan.optString("message")

                if (tagId.length > MAX_TEXT_LENGTH ||
                    message.length > MAX_TEXT_LENGTH
                ) {
                    return invalid("Scan text is too long")
                }

                if (!scan.has("isNdef") ||
                    scan.opt("isNdef") !is Boolean
                ) {
                    return invalid("Invalid NDEF status")
                }

                val technologies =
                    scan.optJSONArray("technologies")
                        ?: return invalid("Technologies are missing")

                val records =
                    scan.optJSONArray("records")
                        ?: return invalid("Records are missing")

                if (technologies.length() > MAX_TECHNOLOGIES) {
                    return invalid("Too many technologies")
                }

                if (records.length() > MAX_RECORDS) {
                    return invalid("Too many records")
                }

                for (i in 0 until technologies.length()) {
                    val value = technologies.opt(i)

                    if (value !is String || value.length > 100) {
                        return invalid("Invalid technology entry")
                    }
                }

                for (i in 0 until records.length()) {
                    val value = records.opt(i)

                    if (value !is String ||
                        value.length > MAX_TEXT_LENGTH
                    ) {
                        return invalid("Invalid record entry")
                    }
                }
            }

            ValidationResult(
                isValid = true,
                message = "Backup data is valid"
            )

        } catch (_: Exception) {
            invalid("Invalid or corrupted backup file")
        }
    }

    private fun invalid(message: String): ValidationResult {
        return ValidationResult(
            isValid = false,
            message = message
        )
    }
}
