package com.example.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.database.ChargingSessionEntity
import com.example.database.SessionTelemetryPointEntity
import java.io.OutputStream

object ExportUtils {

    fun exportSessionsToCsv(
        context: Context,
        uri: Uri,
        sessions: List<ChargingSessionEntity>
    ): Result<Int> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writeCsv(out, sessions)
        } ?: error("Gagal membuka tujuan berkas CSV")
        sessions.size
    }

    private fun writeCsv(out: OutputStream, sessions: List<ChargingSessionEntity>) {
        val sb = StringBuilder()
        sb.appendLine("ID,Tanggal,Waktu Mulai,Waktu Selesai,Level Awal (%),Level Akhir (%),Durasi (detik),Sumber,Tegangan Rata-rata (V),Arus Rata-rata (mA),Daya Rata-rata (W),Daya Maks (W),Suhu Rata-rata (C),Suhu Maks (C)")
        for (s in sessions) {
            val endStr = s.endTimeMillis?.let { Formatters.formatTime(it) } ?: "Berlangsung"
            sb.appendLine(
                listOf(
                    s.id,
                    "\"${Formatters.formatDate(s.startTimeMillis)}\"",
                    Formatters.formatTime(s.startTimeMillis),
                    endStr,
                    s.startLevelPercent,
                    s.endLevelPercent,
                    s.durationMillis / 1000L,
                    "\"${s.chargingSource}\"",
                    s.avgVoltageV?.let { String.format(java.util.Locale.US, "%.3f", it) } ?: "",
                    s.avgCurrentMa?.let { String.format(java.util.Locale.US, "%.0f", it) } ?: "",
                    s.avgPowerWatts?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "",
                    s.maxPowerWatts?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "",
                    s.avgTemperatureC?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "",
                    s.maxTemperatureC?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: ""
                ).joinToString(",")
            )
        }
        out.write(sb.toString().toByteArray(Charsets.UTF_8))
        out.flush()
    }

    fun exportSessionsToPdf(
        context: Context,
        uri: Uri,
        sessions: List<ChargingSessionEntity>,
        singleSessionPoints: List<SessionTelemetryPointEntity>? = null
    ): Result<Int> = runCatching {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0B1C26")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#00838F")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var y = 48f
        canvas.drawText("AX CHARGE — LAPORAN RIWAYAT PENGISIAN", 36f, y, titlePaint)
        y += 18f
        canvas.drawText("Advanced Battery & Charging Monitor • Developed By ~ Ax", 36f, y, subPaint)
        y += 12f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 22f

        fun newPageIfNeeded(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
            }
        }

        if (sessions.isEmpty()) {
            canvas.drawText("Belum ada sesi pengisian yang tersimpan.", 36f, y, bodyPaint)
        } else {
            for (s in sessions) {
                newPageIfNeeded(84f)
                val header = "${Formatters.formatDateTime(s.startTimeMillis)} | Sumber: ${s.chargingSource}"
                canvas.drawText(header, 36f, y, subPaint)
                y += 15f
                val line1 = "Level: ${s.startLevelPercent}% -> ${s.endLevelPercent}% | Durasi: ${Formatters.formatDuration(s.durationMillis)}"
                canvas.drawText(line1, 36f, y, bodyPaint)
                y += 14f
                val line2 = "Tegangan Avg: ${Formatters.formatVoltage(s.avgVoltageV, com.example.domain.VoltageUnit.V)} | Arus Avg: ${s.avgCurrentMa?.let { Formatters.formatCurrentMa(it) } ?: "N/A"}"
                canvas.drawText(line2, 36f, y, bodyPaint)
                y += 14f
                val line3 = "Daya Avg/Max: ${Formatters.formatPowerW(s.avgPowerWatts)} / ${Formatters.formatPowerW(s.maxPowerWatts)} | Suhu Max: ${Formatters.formatTempC(s.maxTemperatureC)}"
                canvas.drawText(line3, 36f, y, bodyPaint)
                y += 12f
                canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
                y += 16f
            }

            if (!singleSessionPoints.isNullOrEmpty()) {
                newPageIfNeeded(40f)
                y += 8f
                canvas.drawText("Sampel Telemetri Sesi (${singleSessionPoints.size} titik):", 36f, y, subPaint)
                y += 16f
                for (pt in singleSessionPoints.take(80)) {
                    newPageIfNeeded(16f)
                    val ptText = "${Formatters.formatTime(pt.timestampMillis)} | ${pt.levelPercent}% | ${Formatters.formatVoltage(pt.voltageV, com.example.domain.VoltageUnit.V)} | ${pt.currentMa?.let { Formatters.formatCurrentMa(it) } ?: "N/A"} | ${Formatters.formatPowerW(pt.powerWatts)} | ${Formatters.formatTempC(pt.temperatureC)}"
                    canvas.drawText(ptText, 36f, y, bodyPaint)
                    y += 13f
                }
            }
        }

        pdf.finishPage(page)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            pdf.writeTo(out)
            out.flush()
        } ?: error("Gagal membuka tujuan berkas PDF")
        pdf.close()
        sessions.size
    }
}
