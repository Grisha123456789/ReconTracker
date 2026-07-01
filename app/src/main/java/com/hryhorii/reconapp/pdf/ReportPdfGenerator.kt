package com.hryhorii.reconapp.pdf

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.hryhorii.reconapp.data.entity.Car
import com.hryhorii.reconapp.data.entity.Stage
import com.hryhorii.reconapp.data.entity.WashItem
import com.hryhorii.reconapp.data.entity.WorkerRole
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Produces a Polish-only PDF report for the boss: car identity, every work
 * entry grouped by role (using Stage.descriptionPl, never the RU/UK original),
 * wash checklist, and totals. Filename is built from make/model/plate so
 * reports are easy to find on disk regardless of which month the car closed in.
 */
class ReportPdfGenerator(private val context: Context) {

    private val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale("pl", "PL"))

    private val roleLabelPl = mapOf(
        WorkerRole.MECHANIC to "Mechanik",
        WorkerRole.ELECTRICIAN to "Elektryk",
        WorkerRole.BODYWORK to "Blacharz / Lakiernik",
        WorkerRole.OTHER to "Inne"
    )

    fun generate(
        car: Car,
        stages: List<Stage>,
        washItems: List<WashItem>,
        workerNames: Map<Long, String>
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 @ 72dpi
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true }
        val headingPaint = Paint().apply { textSize = 14f; isFakeBoldText = true }
        val bodyPaint = Paint().apply { textSize = 11f }
        val marginX = 40f
        var y = 50f
        val pageBottom = 800f
        val lineHeight = 16f

        fun newPageIfNeeded(extra: Float = lineHeight) {
            if (y + extra > pageBottom) {
                document.finishPage(page)
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = 50f
            }
        }

        fun line(text: String, paint: Paint, indent: Float = 0f) {
            newPageIfNeeded()
            canvas.drawText(text, marginX + indent, y, paint)
            y += lineHeight
        }

        val title = listOfNotNull(car.make, car.model).joinToString(" ").ifBlank { "Pojazd" }
        line("Raport prac serwisowych — $title", titlePaint)
        y += 6
        line("Nr rejestracyjny: ${car.plateNumber}", bodyPaint)
        car.vin?.let { line("VIN: $it", bodyPaint) }
        line("Data przyjęcia: ${dateFmt.format(car.intakeDate)}", bodyPaint)
        car.washDate?.let { line("Data mycia: ${dateFmt.format(it)}", bodyPaint) }
        car.lotDate?.let { line("Data wystawienia na placu: ${dateFmt.format(it)}", bodyPaint) }
        y += 10

        line("Wykonane prace", headingPaint)
        y += 4
        WorkerRole.values().forEach { role ->
            val roleStages = stages.filter { it.role == role }
            if (roleStages.isNotEmpty()) {
                line(roleLabelPl.getValue(role) + ":", bodyPaint)
                roleStages.forEach { stage ->
                    val who = stage.workerId?.let { workerNames[it] } ?: "—"
                    val costTxt = stage.cost?.let { " — %.2f zł".format(it) } ?: ""
                    line("• ${dateFmt.format(stage.date)} ($who): ${stage.descriptionPl}$costTxt", bodyPaint, indent = 12f)
                }
                y += 4
            }
        }

        if (washItems.isNotEmpty() || car.washTotal != null) {
            line("Mycie / detailing", headingPaint)
            y += 4
            washItems.forEach { item ->
                val priceTxt = item.price?.let { " — %.2f zł".format(it) } ?: ""
                line("• ${item.name}$priceTxt", bodyPaint, indent = 12f)
            }
            car.washTotal?.let { line("Suma za mycie: %.2f zł".format(it), bodyPaint, indent = 12f) }
            y += 4
        }

        val stagesCost = stages.sumOf { it.cost ?: 0.0 }
        val washCost = washItems.sumOf { it.price ?: 0.0 } + (car.washTotal ?: 0.0)
        line("Łączny koszt prac: %.2f zł".format(stagesCost + washCost), headingPaint)

        document.finishPage(page)

        val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
        val safeName = title.replace(Regex("[^A-Za-z0-9]+"), "_")
        val outFile = File(reportsDir, "${safeName}_${car.plateNumber}.pdf")
        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()
        return outFile
    }
}
