
package com.example.nfctitan

import org.json.JSONArray
import org.json.JSONObject

class ExportManager {

    companion object {
        private const val FORMAT = "NFC_TITAN_EXPORT"
        private const val VERSION = 1
        private const val MAX_SCANS = 500
        private const val MAX_TEXT_LENGTH = 10000
    }

    fun exportScans(scans: List<NfcScanResult>): String {
        require(scans.size <= MAX_SCANS) {
            "Too many scans to export"
        }

        val scanArray = JSONArray()

        scans.forEach { scan ->
            scanArray.put(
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
            put("app", "NFC TITAN V2")
            put("format", FORMAT)
            put("version", VERSION)
            put("totalScans", scans.size)
            put("scans", scanArray)
        }.toString(2)
    }

    fun importScans(json: String): List<NfcScanResult>? {
        if (json.isBlank() || json.length > 2_000_000) {
            return null
        }

        return try {
            val root = JSONObject(json)

            if (root.optString("format") != FORMAT) {
                return null
            }

            if (root.optInt("version") != VERSION) {
                return null
            }

            val array = root.optJSONArray("scans")
                ?: return null

            if (array.length() > MAX_SCANS) {
                return null
            }

            val imported = mutableListOf<NfcScanResult>()

            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index)
                    ?: return null

                val tagId = item.optString("tagId")
                val message = item.optString("message")
                val technologies = item.optJSONArray("technologies")
                    ?: return null
                val records = item.optJSONArray("records")
                    ?: return null

                if (tagId.length > MAX_TEXT_LENGTH ||
                    message.length > MAX_TEXT_LENGTH ||
                    technologies.length() > 50 ||
                    records.length() > 200
                ) {
                    return null
                }

                val technologyList = mutableListOf<String>()
                for (i in 0 until technologies.length()) {
                    val value = technologies.optString(i)
                    if (value.length > 100) return null
                    technologyList.add(value)
                }

                val recordList = mutableListOf<String>()
                for (i in 0 until records.length()) {
                    val value = records.optString(i)
                    if (value.length > MAX_TEXT_LENGTH) return null
                    recordList.add(value)
                }

                imported.add(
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
                root.optInt("totalScans") != imported.size
            ) {
                return null
            }

            imported

        } catch (_: Exception) {
            null
        }
    }
}
