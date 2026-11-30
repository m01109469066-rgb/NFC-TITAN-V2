
package com.example.nfctitan

import org.json.JSONArray
import org.json.JSONObject

class BackupManager(context: android.content.Context) {

    private val database = DatabaseManager(context)

    companion object {
        private const val FORMAT = "NFC_TITAN_BACKUP"
        private const val VERSION = 1
        private const val MAX_SCANS = 500
        private const val MAX_BACKUP_LENGTH = 2_000_000
    }

    fun createBackup(): String {
        val scans = database.getHistory()

        require(scans.size <= MAX_SCANS) {
            "Too many scans for backup"
        }

        val array = JSONArray()

        scans.forEach { scan ->
            array.put(
                JSONObject().apply {
                    put("tagId", scan.tagId)
                    put("technologies", JSONArray(scan.technologies))
                    put("isNdef", scan.isNdef)
                    put("records", JSONArray(scan.records))
                    put("message", scan.message)
                }
            )
        }

        return JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("totalScans", scans.size)
            put("scans", array)
        }.toString(2)
    }

    fun restoreBackup(json: String): Boolean {
        if (json.isBlank() || json.length > MAX_BACKUP_LENGTH) {
            return false
        }

        return try {
            val root = JSONObject(json)

            if (root.optString("format") != FORMAT) {
                return false
            }

            if (root.optInt("version") != VERSION) {
                return false
            }

            val array = root.optJSONArray("scans")
                ?: return false

            if (array.length() > MAX_SCANS) {
                return false
            }

            val restored = mutableListOf<NfcScanResult>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i)
                    ?: return false

                val technologies = item.optJSONArray("technologies")
                    ?: return false

                val records = item.optJSONArray("records")
                    ?: return false

                if (technologies.length() > 50 ||
                    records.length() > 200
                ) {
                    return false
                }

                val technologyList = mutableListOf<String>()
                for (j in 0 until technologies.length()) {
                    val value = technologies.optString(j)
                    if (value.length > 100) return false
                    technologyList.add(value)
                }

                val recordList = mutableListOf<String>()
                for (j in 0 until records.length()) {
                    val value = records.optString(j)
                    if (value.length > 10000) return false
                    recordList.add(value)
                }

                val tagId = item.optString("tagId")
                val message = item.optString("message")

                if (tagId.length > 100 || message.length > 10000) {
                    return false
                }

                restored.add(
                    NfcScanResult(
                        tagId = tagId,
                        technologies = technologyList,
                        isNdef = item.optBoolean("isNdef"),
                        records = recordList,
                        message = message
                    )
                )
            }

            if (root.has("totalScans") &&
                root.optInt("totalScans") != restored.size
            ) {
                return false
            }

            // Replace the existing history only after validation.
            database.clearHistory()

            restored.asReversed().forEach { scan ->
                database.saveScan(scan)
            }

            true

        } catch (_: Exception) {
            false
        }
    }
}
