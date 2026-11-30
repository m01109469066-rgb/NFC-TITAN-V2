
package com.example.nfctitan

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportManager {

    fun createPdf(
        context: Context,
        destination: Uri,
        scans: List<NfcScanResult>
    ): Boolean {

        val document = PdfDocument()

        return try {
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f
            val lineHeight = 20f
            val bottomLimit = 790f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(190, 145, 35)
                textSize = 23f
                typeface = Typeface.create(
                    Typeface.DEFAULT,
                    Typeface.BOLD
                )
            }

            val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(130, 95, 20)
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
            }

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.BLACK
                textSize = 10f
                typeface = Typeface.DEFAULT
            }

            val date = SimpleDateFormat(
                "yyyy-MM-dd HH:mm",
                Locale.getDefault()
            ).format(Date())

            val lines = mutableListOf<Pair<String, Boolean>>()

            lines.add("NFC TITAN V2" to true)
            lines.add("NFC SCAN REPORT" to false)
            lines.add("Generated: $date" to false)
            lines.add("Total scans: ${scans.size}" to false)
            lines.add("" to false)

            scans.forEachIndexed { index, scan ->
                lines.add("SCAN ${index + 1}" to true)
                lines.add("Tag ID: ${scan.tagId}" to false)
                lines.add(
                    "Technologies: ${scan.technologies.joinToString(", ")}"
                        to false
                )
                lines.add(
                    "NDEF: ${if (scan.isNdef) "Available" else "Unavailable"}"
                        to false
                )
                lines.add("Status: ${scan.message}" to false)

                if (scan.records.isEmpty()) {
                    lines.add("Records: None" to false)
                } else {
                    scan.records.forEachIndexed { recordIndex, record ->
                        lines.add(
                            "Record ${recordIndex + 1}: $record" to false
                        )
                    }
                }

                lines.add("--------------------------------" to false)
                lines.add("" to false)
            }

            val preparedLines = lines.flatMap { (text, heading) ->
                wrapText(
                    text,
                    if (heading) headingPaint else textPaint,
                    pageWidth - 2 * margin
                ).map { it to heading }
            }

            var pageNumber = 1
            var page = document.startPage(
                PdfDocument.PageInfo.Builder(
                    pageWidth,
                    pageHeight,
                    pageNumber
                ).create()
            )

            var canvas: Canvas = page.canvas
            var y = 90f

            fun drawHeader() {
                canvas.drawText(
                    "NFC TITAN V2",
                    margin,
                    48f,
                    titlePaint
                )

                canvas.drawText(
                    "Page $pageNumber",
                    pageWidth - 95f,
                    48f,
                    textPaint
                )
            }

            drawHeader()

            preparedLines.forEach { (line, isHeading) ->

                if (y + lineHeight > bottomLimit) {
                    document.finishPage(page)

                    pageNumber++

                    page = document.startPage(
                        PdfDocument.PageInfo.Builder(
                            pageWidth,
                            pageHeight,
                            pageNumber
                        ).create()
                    )

                    canvas = page.canvas
                    y = 90f
                    drawHeader()
                }

                canvas.drawText(
                    line,
                    margin,
                    y,
                    if (isHeading) headingPaint else textPaint
                )

                y += lineHeight
            }

            document.finishPage(page)

            val output = context.contentResolver
                .openOutputStream(destination)
                ?: return false

            output.use {
                document.writeTo(it)
                it.flush()
            }

            true

        } catch (_: Exception) {
            false
        } finally {
            document.close()
        }
    }

    private fun wrapText(
        text: String,
        paint: Paint,
        maxWidth: Float
    ): List<String> {

        if (text.isEmpty()) return listOf("")

        val words = text.split(" ")
        val result = mutableListOf<String>()
        var currentLine = ""

        for (word in words) {
            val candidate = if (currentLine.isEmpty()) {
                word
            } else {
                "$currentLine $word"
            }

            if (paint.measureText(candidate) <= maxWidth) {
                currentLine = candidate
            } else {
                if (currentLine.isNotEmpty()) {
                    result.add(currentLine)
                }

                currentLine = word
            }
        }

        if (currentLine.isNotEmpty()) {
            result.add(currentLine)
        }

        return result
    }
}
