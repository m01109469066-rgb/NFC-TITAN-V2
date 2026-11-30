
package com.example.nfctitan

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag

class NfcReaderManager(
    private val activity: Activity,
    private val onScanCompleted: (NfcScanResult) -> Unit,
    private val onError: (String) -> Unit
) {

    private val adapter: NfcAdapter? =
        NfcAdapter.getDefaultAdapter(activity)

    private val scanManager = ScanManager()

    @Volatile
    private var scanning = false

    private val readerCallback =
        NfcAdapter.ReaderCallback { tag: Tag ->

            if (!scanning) return@ReaderCallback

            try {
                val result = scanManager.analyzeTag(tag)

                activity.runOnUiThread {
                    if (scanning) {
                        onScanCompleted(result)
                    }
                }

            } catch (exception: Exception) {

                activity.runOnUiThread {
                    if (scanning) {
                        onError(
                            exception.message
                                ?: "Unable to read NFC tag"
                        )
                    }
                }
            }
        }

    fun isSupported(): Boolean {
        return adapter != null
    }

    fun isEnabled(): Boolean {
        return adapter?.isEnabled == true
    }

    fun startScanning(): Boolean {

        val nfcAdapter = adapter ?: return false

        if (!nfcAdapter.isEnabled) {
            return false
        }

        return try {

            nfcAdapter.enableReaderMode(
                activity,
                readerCallback,
                NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V,
                null
            )

            scanning = true
            true

        } catch (_: Exception) {
            scanning = false
            false
        }
    }

    fun stopScanning() {

        scanning = false

        try {
            adapter?.disableReaderMode(activity)
        } catch (_: Exception) {
            onError("Could not stop NFC scanning")
        }
    }
}
