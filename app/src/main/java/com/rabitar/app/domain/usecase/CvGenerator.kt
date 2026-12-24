package com.rabitar.app.domain.usecase

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.ResumeVersion
import com.rabitar.app.data.model.UserProfile
import java.io.File
import java.io.FileOutputStream

object CvGenerator {
    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val LETTER_WIDTH = 612
    private const val LETTER_HEIGHT = 792

    private const val COLOR_INK = "#1B1D20"
    private const val COLOR_MUTED = "#5E646C"
    private const val COLOR_RULE = "#D6D9DE"
    private const val COLOR_EU_SLATE = "#2E3338"
    private const val COLOR_EU_SUBTITLE = "#D6D9DD"

    private val NON_SLUG_REGEX = Regex("[^a-z0-9_]+")
    private val MULTI_UNDERSCORE_REGEX = Regex("_+")

    fun normalizeFormat(format: String): String {
        val norm = format.trim().lowercase()
        return when {
            norm == "us" || norm.startsWith("us ") || norm.contains("united states") -> "US"
            norm == "uk" || norm.startsWith("uk ") || norm.contains("united kingdom") -> "UK"
            norm.startsWith("eu") || norm.contains("europass") -> "EU"
            else -> "India"
        }
    }

    fun fileNameForJob(job: Job): String {
        return "${slug(job.company)}_${slug(normalizeFormat(job.countryFormat))}_cv.pdf"
    }

    fun fileNameForVersion(version: ResumeVersion): String {
        return "${slug(version.company)}_${slug(version.targetRole)}_${slug(normalizeFormat(version.countryFormat))}_cv.pdf"
    }

    fun generateForJob(context: Context, profile: UserProfile, job: Job): File {
        return generatePdf(
            context = context,
            profile = profile,
            countryFormat = job.countryFormat,
            targetRole = job.title,
            company = job.company,
            versionTag = "Tailored · ${normalizeFormat(job.countryFormat)}",
            fileName = fileNameForJob(job)
        )
    }

    fun generateForVersion(context: Context, profile: UserProfile, version: ResumeVersion): File {
        return generatePdf(
            context = context,
            profile = profile,
            countryFormat = version.countryFormat,
            targetRole = version.targetRole,
            company = version.company,
            versionTag = version.versionTag,
            fileName = fileNameForVersion(version)
        )
    }

    fun generatePdf(
        context: Context,
        profile: UserProfile,
        countryFormat: String,
        targetRole: String,
        company: String,
        versionTag: String,
        fileName: String
    ): File {
        val format = normalizeFormat(countryFormat)
        val cvDir = File(context.filesDir, "cvs").apply { mkdirs() }
        val safeBase = slug(fileName.removeSuffix(".pdf").substringAfterLast('/').substringAfterLast('\\'))
        val outputFile = File(cvDir, "${safeBase}.pdf")

        val pageWidth = if (format == "US") LETTER_WIDTH else A4_WIDTH
        val pageHeight = if (format == "US") LETTER_HEIGHT else A4_HEIGHT

        val displayName = profile.name.trim().ifEmpty { "Candidate" }
        val displayRole = targetRole.trim()
            .ifEmpty { profile.role.trim() }
            .ifEmpty { profile.field.trim() }
            .ifEmpty { "Software Candidate" }
        val contactParts = buildList {
            if (profile.email.isNotBlank()) add(profile.email.trim())
            if (profile.phone.isNotBlank()) add(profile.phone.trim())
            val loc = profile.location.trim().ifEmpty { profile.preferredLocation.trim() }
            if (loc.isNotBlank()) add(loc)
        }
        val contactLine = contactParts.joinToString("  |  ").ifEmpty { "Contact details available on request" }
        val skillsList = profile.skills.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val skillsText = if (skillsList.isNotEmpty()) {
            skillsList.joinToString("  ·  ") { formatSkillLabel(it) }
        } else {
            "Problem solving  ·  Software fundamentals  ·  Collaboration"
        }
        val summaryText = buildSummary(profile, displayRole, company)
        val experienceLines = buildExperienceLines(profile, displayRole, skillsList)
        val educationLines = buildEducationLines(profile)

        val document = PdfDocument()
        try {
            val writer = PdfWriter(
                document = document,
                pageWidth = pageWidth,
                pageHeight = pageHeight,
                margin = 44f,
                bottomMargin = 48f
            )
            when (format) {
                "US" -> renderUsLayout(writer, displayName, contactLine, summaryText, skillsText, experienceLines, educationLines)
                "UK" -> renderUkLayout(writer, displayName, contactLine, summaryText, skillsText, experienceLines, educationLines)
                "EU" -> renderEuLayout(
                    writer = writer,
                    profile = profile,
                    displayName = displayName,
                    displayRole = displayRole,
                    versionTag = versionTag,
                    experienceLines = experienceLines,
                    educationLines = educationLines,
                    skillsText = skillsText
                )
                else -> renderIndiaLayout(writer, displayName, contactLine, summaryText, skillsText, experienceLines, educationLines)
            }
            writer.finishCurrentPage()

            FileOutputStream(outputFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }

        return outputFile
    }

    fun openOrShareCv(context: Context, file: File, share: Boolean = false): Result<Unit> {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserIntent = Intent.createChooser(sendIntent, "Share CV PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (share) {
                context.startActivity(chooserIntent)
            } else {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    clipData = ClipData.newRawUri(file.name, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(viewIntent)
                } catch (_: ActivityNotFoundException) {
                    context.startActivity(chooserIntent)
                }
            }
        }
    }

    private fun renderIndiaLayout(
        writer: PdfWriter,
        displayName: String,
        contactLine: String,
        objective: String,
        skillsText: String,
        experienceLines: List<String>,
        educationLines: List<String>
    ) {
        val namePaint = makePaint(21f, COLOR_INK, bold = true)
        val contactPaint = makePaint(10f, COLOR_MUTED)
        val bodyPaint = makePaint(10.5f, COLOR_INK)

        writer.startPage()
        writer.drawWrapped(displayName, namePaint, lineHeight = 26f)
        writer.y += 2f
        writer.drawWrapped(contactLine, contactPaint, lineHeight = 14f)
        writer.y += 8f
        writer.drawRule(COLOR_INK, strokeWidth = 1.4f)
        writer.y += 14f

        writer.drawSectionHeading("CAREER OBJECTIVE")
        writer.drawWrapped(objective, bodyPaint, lineHeight = 15f)
        writer.y += 12f

        writer.drawSectionHeading("TECHNICAL SKILLS")
        writer.drawWrapped(skillsText, bodyPaint, lineHeight = 15f)
        writer.y += 12f

        writer.drawSectionHeading("EXPERIENCE & PROJECTS")
        experienceLines.forEach { line ->
            writer.drawWrapped("• $line", bodyPaint, lineHeight = 15f)
            writer.y += 4f
        }
        writer.y += 10f

        writer.drawSectionHeading("EDUCATION")
        educationLines.forEach { line ->
            writer.drawWrapped("• $line", bodyPaint, lineHeight = 15f)
            writer.y += 4f
        }
        writer.y += 18f

        writer.drawRule(COLOR_RULE, strokeWidth = 0.8f)
        writer.y += 12f
        writer.drawSectionHeading("DECLARATION")
        writer.drawWrapped(
            "I hereby declare that the information furnished above is true to the best of my knowledge.",
            makePaint(10f, COLOR_MUTED),
            lineHeight = 14f
        )
    }

    private fun renderUsLayout(
        writer: PdfWriter,
        displayName: String,
        contactLine: String,
        summary: String,
        skillsText: String,
        experienceLines: List<String>,
        educationLines: List<String>
    ) {
        val namePaint = makePaint(21f, COLOR_INK, bold = true).apply { textAlign = Paint.Align.CENTER }
        val contactPaint = makePaint(10f, COLOR_MUTED).apply { textAlign = Paint.Align.CENTER }
        val bodyPaint = makePaint(10.5f, COLOR_INK)

        writer.startPage()
        writer.drawCentered(displayName, namePaint, lineHeight = 25f)
        writer.y += 2f
        writer.drawCentered(contactLine, contactPaint, lineHeight = 14f)
        writer.y += 8f
        writer.drawRule(COLOR_INK, strokeWidth = 1f)
        writer.y += 14f

        writer.drawSectionHeading("SUMMARY")
        writer.drawWrapped(summary, bodyPaint, lineHeight = 15f)
        writer.y += 12f

        writer.drawSectionHeading("SKILLS")
        writer.drawWrapped(skillsText, bodyPaint, lineHeight = 15f)
        writer.y += 12f

        writer.drawSectionHeading("EXPERIENCE & PROJECTS")
        experienceLines.forEach { line ->
            writer.drawWrapped("• $line", bodyPaint, lineHeight = 15f)
            writer.y += 4f
        }
        writer.y += 10f

        writer.drawSectionHeading("EDUCATION")
        educationLines.forEach { line ->
            writer.drawWrapped("• $line", bodyPaint, lineHeight = 15f)
            writer.y += 4f
        }
    }

    private fun renderUkLayout(
        writer: PdfWriter,
        displayName: String,
        contactLine: String,
        profileSummary: String,
        skillsText: String,
        experienceLines: List<String>,
        educationLines: List<String>
    ) {
        val eyebrowPaint = makePaint(8.5f, COLOR_MUTED, bold = true).apply { letterSpacing = 0.16f }
        val namePaint = makePaint(21f, COLOR_INK, bold = true)
        val contactPaint = makePaint(10f, COLOR_MUTED)
        val bodyPaint = makePaint(10.5f, COLOR_INK)

        writer.startPage()
        writer.drawWrapped("CURRICULUM VITAE", eyebrowPaint, lineHeight = 12f)
        writer.y += 4f
        writer.drawWrapped(displayName, namePaint, lineHeight = 26f)
        writer.y += 2f
        writer.drawWrapped(contactLine, contactPaint, lineHeight = 14f)
        writer.y += 10f
        writer.drawRule(COLOR_RULE, strokeWidth = 1f)
        writer.y += 14f

        writer.drawSectionHeading("PERSONAL PROFILE")
        writer.drawWrapped(profileSummary, bodyPaint, lineHeight = 15f)
        writer.y += 12f

        writer.drawSectionHeading("KEY SKILLS")
        writer.drawWrapped(skillsText, bodyPaint, lineHeight = 15f)
        writer.y += 12f

        writer.drawSectionHeading("EXPERIENCE & PROJECTS")
        experienceLines.forEach { line ->
            writer.drawWrapped("• $line", bodyPaint, lineHeight = 15f)
            writer.y += 4f
        }
        writer.y += 10f

        writer.drawSectionHeading("EDUCATION")
        educationLines.forEach { line ->
            writer.drawWrapped("• $line", bodyPaint, lineHeight = 15f)
            writer.y += 4f
        }
        writer.y += 20f

        writer.drawWrapped("References available on request.", makePaint(10f, COLOR_MUTED), lineHeight = 14f)
    }

    private fun renderEuLayout(
        writer: PdfWriter,
        profile: UserProfile,
        displayName: String,
        displayRole: String,
        versionTag: String,
        experienceLines: List<String>,
        educationLines: List<String>,
        skillsText: String
    ) {
        writer.startPage()
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(COLOR_EU_SLATE) }
        writer.canvas.drawRect(0f, 0f, writer.pageWidth.toFloat(), 92f, bandPaint)

        val whiteNamePaint = makePaint(21f, "#FFFFFF", bold = true)
        val subtitlePaint = makePaint(10.5f, COLOR_EU_SUBTITLE)
        val subtitle = buildString {
            append("Europass-style CV  ·  ")
            append(displayRole)
            if (versionTag.isNotBlank()) {
                append("  ·  ")
                append(versionTag)
            }
        }
        writer.y = 38f
        writer.drawWrapped(displayName, whiteNamePaint, lineHeight = 24f)
        writer.y += 2f
        writer.drawWrapped(subtitle, subtitlePaint, lineHeight = 14f)
        writer.y = 114f

        val labelPaint = makePaint(9.5f, COLOR_MUTED, bold = true)
        val valuePaint = makePaint(10.5f, COLOR_INK)

        writer.drawSectionHeading("PERSONAL INFORMATION")
        val personalRows = buildList {
            add("Name" to displayName)
            if (profile.email.isNotBlank()) add("Email" to profile.email.trim())
            if (profile.phone.isNotBlank()) add("Phone" to profile.phone.trim())
            val loc = profile.location.trim().ifEmpty { profile.preferredLocation.trim() }
            if (loc.isNotBlank()) add("Location" to loc)
            add("Target Role" to displayRole)
        }
        personalRows.forEach { (label, value) ->
            writer.ensureSpace(18f)
            writer.canvas.drawText(label, writer.margin, writer.y, labelPaint)
            writer.canvas.drawText(value.take(70), writer.margin + 96f, writer.y, valuePaint)
            writer.y += 16f
        }
        writer.y += 12f

        writer.drawSectionHeading("WORK EXPERIENCE & PROJECTS")
        experienceLines.forEach { line ->
            writer.drawWrapped("• $line", valuePaint, lineHeight = 15f)
            writer.y += 4f
        }
        writer.y += 12f

        writer.drawSectionHeading("EDUCATION & TRAINING")
        educationLines.forEach { line ->
            writer.drawWrapped("• $line", valuePaint, lineHeight = 15f)
            writer.y += 4f
        }
        writer.y += 12f

        writer.drawSectionHeading("DIGITAL & TECHNICAL SKILLS")
        writer.drawWrapped(skillsText, valuePaint, lineHeight = 15f)
    }

    private fun buildSummary(profile: UserProfile, targetRole: String, company: String): String {
        val stageText = profile.stage.trim().ifEmpty { "Early-career" }
        val fieldText = profile.field.trim().ifEmpty { profile.role.trim() }.ifEmpty { "software development" }
        val workTypeText = profile.workType.trim().lowercase().takeIf { it.isNotEmpty() && it != "both" }
        val prefLoc = profile.preferredLocation.trim()
        val companyClause = if (company.isNotBlank() && !company.equals("Master CV", ignoreCase = true)) {
            " at $company"
        } else {
            ""
        }
        return buildString {
            append("$stageText candidate focused on $fieldText, applying for $targetRole$companyClause.")
            if (workTypeText != null) append(" Open to $workTypeText opportunities")
            if (prefLoc.isNotBlank()) {
                append(if (workTypeText != null) " ($prefLoc)." else " Preferred location: $prefLoc.")
            } else if (workTypeText != null) {
                append(".")
            }
        }
    }

    private fun buildExperienceLines(
        profile: UserProfile,
        targetRole: String,
        skillsList: List<String>
    ): List<String> {
        val explicit = profile.experience.map { it.trim() }.filter { it.isNotEmpty() }
        if (explicit.isNotEmpty()) return explicit

        val stageText = profile.stage.trim().ifEmpty { "Early-career" }
        val fieldText = profile.field.trim().ifEmpty { targetRole }
        val topSkills = skillsList.take(4).joinToString(", ") { formatSkillLabel(it) }
        return if (topSkills.isNotEmpty()) {
            listOf("$stageText profile in $fieldText with hands-on work in $topSkills.")
        } else {
            listOf("$stageText profile targeting $targetRole roles. Add detailed experience in your profile.")
        }
    }

    private fun buildEducationLines(profile: UserProfile): List<String> {
        val explicit = profile.education.map { it.trim() }.filter { it.isNotEmpty() }
        if (explicit.isNotEmpty()) return explicit

        val fieldText = profile.field.trim().ifEmpty { profile.role.trim() }
        val base = if (profile.stage.contains("student", ignoreCase = true)) {
            "Currently pursuing studies"
        } else {
            "Academic background"
        }
        return if (fieldText.isNotEmpty()) {
            listOf("$base focused on $fieldText. Update profile to add degree and institution.")
        } else {
            listOf("$base — update profile to add degree and institution.")
        }
    }

    private fun formatSkillLabel(raw: String): String {
        return when (raw.lowercase()) {
            "html" -> "HTML"
            "css" -> "CSS"
            "sql" -> "SQL"
            "aws" -> "AWS"
            "gcp" -> "GCP"
            "nlp" -> "NLP"
            "ios" -> "iOS"
            "php" -> "PHP"
            "ui/ux" -> "UI/UX"
            "ci/cd" -> "CI/CD"
            "rest api" -> "REST API"
            "graphql" -> "GraphQL"
            "next.js" -> "Next.js"
            "node.js" -> "Node.js"
            "mysql" -> "MySQL"
            "postgresql" -> "PostgreSQL"
            "mongodb" -> "MongoDB"
            "github" -> "GitHub"
            "fastapi" -> "FastAPI"
            "pytorch" -> "PyTorch"
            "tensorflow" -> "TensorFlow"
            "javascript" -> "JavaScript"
            "typescript" -> "TypeScript"
            else -> raw.split(" ").joinToString(" ") { word ->
                word.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
            }
        }
    }

    private fun slug(raw: String): String {
        val cleaned = raw.trim()
            .lowercase()
            .replace(" ", "_")
            .replace("-", "_")
            .replace(NON_SLUG_REGEX, "")
            .replace(MULTI_UNDERSCORE_REGEX, "_")
            .trim('_')
            .take(48)
        return cleaned.ifEmpty { "cv" }
    }

    private fun makePaint(size: Float, colorHex: String, bold: Boolean = false): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            color = Color.parseColor(colorHex)
            typeface = if (bold) Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) else Typeface.SANS_SERIF
        }
    }

    private class PdfWriter(
        private val document: PdfDocument,
        val pageWidth: Int,
        val pageHeight: Int,
        val margin: Float,
        private val bottomMargin: Float
    ) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        lateinit var canvas: Canvas
            private set
        var y: Float = margin

        private val contentWidth: Float
            get() = pageWidth - margin * 2f

        private val headingPaint = makePaint(9.5f, COLOR_MUTED, bold = true).apply {
            letterSpacing = 0.08f
        }

        fun startPage() {
            finishCurrentPage()
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = document.startPage(info)
            currentPage = page
            canvas = page.canvas
            y = margin + 12f
        }

        fun finishCurrentPage() {
            currentPage?.let {
                document.finishPage(it)
                currentPage = null
            }
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - bottomMargin) {
                startPage()
            }
        }

        fun drawSectionHeading(title: String) {
            ensureSpace(26f)
            canvas.drawText(title, margin, y, headingPaint)
            y += 6f
            drawRule(COLOR_RULE, strokeWidth = 0.7f)
            y += 14f
        }

        fun drawRule(colorHex: String, strokeWidth: Float) {
            ensureSpace(strokeWidth + 4f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(colorHex)
                this.strokeWidth = strokeWidth
            }
            canvas.drawLine(margin, y, pageWidth - margin, y, paint)
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float) {
            val lines = wrapLines(text, paint, contentWidth)
            for (line in lines) {
                ensureSpace(lineHeight)
                canvas.drawText(line, margin, y, paint)
                y += lineHeight
            }
        }

        fun drawCentered(text: String, paint: Paint, lineHeight: Float) {
            val centerX = pageWidth / 2f
            val lines = wrapLines(text, paint, contentWidth)
            for (line in lines) {
                ensureSpace(lineHeight)
                canvas.drawText(line, centerX, y, paint)
                y += lineHeight
            }
        }

        private fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
            val result = mutableListOf<String>()
            for (paragraph in text.split('\n')) {
                val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isEmpty()) {
                    result.add("")
                    continue
                }
                var current = ""
                for (word in words) {
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        current = candidate
                    } else {
                        if (current.isNotEmpty()) {
                            result.add(current)
                            current = ""
                        }
                        if (paint.measureText(word) <= maxWidth) {
                            current = word
                        } else {
                            // Break oversized tokens cleanly so nothing clips off-page.
                            var chunk = ""
                            for (ch in word) {
                                val next = chunk + ch
                                if (chunk.isNotEmpty() && paint.measureText(next) > maxWidth) {
                                    result.add(chunk)
                                    chunk = ch.toString()
                                } else {
                                    chunk = next
                                }
                            }
                            current = chunk
                        }
                    }
                }
                if (current.isNotEmpty()) result.add(current)
            }
            return result
        }
    }
}
