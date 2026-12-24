package com.rabitar.app.domain.usecase

import android.content.Context
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream
import java.util.zip.ZipInputStream

data class ParsedResume(
    val skills: List<String>,
    val usedFallback: Boolean,
    val detectedFormat: String
)

object ResumeParser {
    const val MAX_READ_BYTES = 2 * 1024 * 1024 // 2 MB
    private const val MAX_DECOMPRESSED_STREAM_BYTES = 256 * 1024 // 256 KB
    private const val MAX_SKILLS = 15

    val DEFAULT_FALLBACK_SKILLS: List<String> = listOf("kotlin", "python", "java", "html", "css")

    private val SKILL_CATALOG: List<String> = listOf(
        "kotlin",
        "java",
        "swift",
        "dart",
        "flutter",
        "jetpack compose",
        "android",
        "ios",
        "python",
        "javascript",
        "typescript",
        "react",
        "next.js",
        "node.js",
        "express",
        "angular",
        "vue",
        "html",
        "css",
        "tailwind",
        "sql",
        "postgresql",
        "mysql",
        "mongodb",
        "firebase",
        "supabase",
        "c++",
        "c#",
        "go",
        "rust",
        "ruby",
        "php",
        "spring boot",
        "django",
        "flask",
        "fastapi",
        "graphql",
        "rest api",
        "docker",
        "kubernetes",
        "aws",
        "gcp",
        "azure",
        "git",
        "github",
        "ci/cd",
        "linux",
        "figma",
        "ui/ux",
        "machine learning",
        "deep learning",
        "tensorflow",
        "pytorch",
        "pandas",
        "numpy",
        "nlp",
        "data structures",
        "algorithms",
        "compose",
        "coroutines",
        "room",
        "retrofit"
    )

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val XML_TAG_REGEX = Regex("<[^>]+>")
    private val NUMERIC_ENTITY_REGEX = Regex("&#(\\d+);")
    private val HEX_ENTITY_REGEX = Regex("&#x([0-9a-fA-F]+);")
    private val STREAM_MARKER = "stream".toByteArray(StandardCharsets.US_ASCII)
    private val ENDSTREAM_MARKER = "endstream".toByteArray(StandardCharsets.US_ASCII)
    private val END_PREFIX = "end".toByteArray(StandardCharsets.US_ASCII)

    fun parse(
        context: Context,
        uri: Uri,
        fileName: String = "",
        fallbackSkills: List<String> = DEFAULT_FALLBACK_SKILLS
    ): ParsedResume {
        return try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return ParsedResume(fallbackSkills, usedFallback = true, detectedFormat = "fallback")
            val bytes = stream.use { readBounded(it, MAX_READ_BYTES) }
            extractSkillsFromBytes(bytes, fileName, fallbackSkills)
        } catch (_: SecurityException) {
            ParsedResume(fallbackSkills, usedFallback = true, detectedFormat = "fallback")
        } catch (_: IOException) {
            ParsedResume(fallbackSkills, usedFallback = true, detectedFormat = "fallback")
        } catch (_: IllegalArgumentException) {
            ParsedResume(fallbackSkills, usedFallback = true, detectedFormat = "fallback")
        }
    }

    fun extractSkillsFromBytes(
        bytes: ByteArray,
        fileName: String = "",
        fallbackSkills: List<String> = DEFAULT_FALLBACK_SKILLS
    ): ParsedResume {
        if (bytes.isEmpty()) {
            return ParsedResume(fallbackSkills, usedFallback = true, detectedFormat = "empty")
        }

        val cappedBytes = if (bytes.size > MAX_READ_BYTES) {
            bytes.copyOf(MAX_READ_BYTES)
        } else {
            bytes
        }

        return when {
            isDocx(cappedBytes, fileName) -> {
                val extracted = extractDocxText(cappedBytes)
                val parsed = extractSkillsFromText(extracted, fallbackSkills)
                parsed.copy(detectedFormat = "docx")
            }
            isPdf(cappedBytes, fileName) -> {
                val extracted = extractPdfText(cappedBytes)
                val parsed = extractSkillsFromText(extracted, fallbackSkills)
                parsed.copy(detectedFormat = "pdf")
            }
            else -> {
                val text = sanitizePlainText(String(cappedBytes, StandardCharsets.UTF_8))
                extractSkillsFromText(text, fallbackSkills).copy(detectedFormat = "text")
            }
        }
    }

    fun extractSkillsFromText(
        rawText: String,
        fallbackSkills: List<String> = DEFAULT_FALLBACK_SKILLS
    ): ParsedResume {
        if (rawText.isBlank()) {
            return ParsedResume(fallbackSkills, usedFallback = true, detectedFormat = "text")
        }

        val normalized = rawText.lowercase().replace(WHITESPACE_REGEX, " ")
        val matched = mutableListOf<Pair<Int, String>>()
        val coveredSpans = mutableListOf<IntRange>()

        // Match longer terms first so multi-word skills like "jetpack compose" take priority
        // over subsumed single tokens unless the single token also appears independently.
        val sortedCatalog = SKILL_CATALOG.sortedByDescending { it.length }
        for (skill in sortedCatalog) {
            val matchStart = findUncoveredSkillStart(normalized, skill, coveredSpans)
            if (matchStart >= 0) {
                matched.add(matchStart to skill)
                coveredSpans.add(matchStart until (matchStart + skill.length))
            }
        }

        if (matched.isEmpty()) {
            return ParsedResume(fallbackSkills, usedFallback = true, detectedFormat = "text")
        }

        val orderedSkills = matched
            .sortedWith(compareBy<Pair<Int, String>> { it.first }.thenByDescending { it.second.length })
            .map { it.second }
            .distinct()
            .take(MAX_SKILLS)

        return ParsedResume(
            skills = orderedSkills,
            usedFallback = false,
            detectedFormat = "text"
        )
    }

    internal fun containsSkillTerm(rawText: String, skill: String): Boolean {
        val term = skill.trim().lowercase()
        if (term.isEmpty() || rawText.isBlank()) return false
        val normalized = rawText.lowercase().replace(WHITESPACE_REGEX, " ")
        return findSkillStart(normalized, term, startIndex = 0) >= 0
    }

    private fun findUncoveredSkillStart(
        normalizedText: String,
        skill: String,
        coveredSpans: List<IntRange>
    ): Int {
        var searchFrom = 0
        while (searchFrom <= normalizedText.length - skill.length) {
            val idx = findSkillStart(normalizedText, skill, searchFrom)
            if (idx < 0) return -1
            val candidateSpan = idx until (idx + skill.length)
            val isSubsumed = coveredSpans.any { existing ->
                candidateSpan.first >= existing.first && candidateSpan.last <= existing.last
            }
            if (!isSubsumed) return idx
            searchFrom = idx + 1
        }
        return -1
    }

    private fun findSkillStart(normalizedText: String, skill: String, startIndex: Int): Int {
        var searchFrom = startIndex
        while (searchFrom <= normalizedText.length - skill.length) {
            val idx = normalizedText.indexOf(skill, searchFrom)
            if (idx < 0) return -1
            val end = idx + skill.length
            val leadingOk = idx == 0 || !isTokenChar(normalizedText[idx - 1])
            val trailingOk = end == normalizedText.length || !isTokenChar(normalizedText[end])
            if (leadingOk && trailingOk) return idx
            searchFrom = idx + 1
        }
        return -1
    }

    private fun isTokenChar(ch: Char): Boolean {
        return ch.isLetterOrDigit() || ch == '+' || ch == '#' || ch == '_'
    }

    private fun isDocx(bytes: ByteArray, fileName: String): Boolean {
        val hasZipMagic = bytes.size >= 4 &&
            bytes[0] == 'P'.code.toByte() &&
            bytes[1] == 'K'.code.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
        return hasZipMagic || fileName.endsWith(".docx", ignoreCase = true)
    }

    private fun isPdf(bytes: ByteArray, fileName: String): Boolean {
        val hasPdfMagic = bytes.size >= 4 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        return hasPdfMagic || fileName.endsWith(".pdf", ignoreCase = true)
    }

    private fun extractDocxText(bytes: ByteArray): String {
        val builder = StringBuilder()
        var totalRead = 0
        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                while (totalRead < MAX_READ_BYTES) {
                    val entry = zis.nextEntry ?: break
                    val name = entry.name.lowercase()
                    val isWordContent = !entry.isDirectory && (
                        name == "word/document.xml" ||
                            (name.startsWith("word/header") && name.endsWith(".xml")) ||
                            (name.startsWith("word/footer") && name.endsWith(".xml"))
                        )
                    if (isWordContent) {
                        val remaining = MAX_READ_BYTES - totalRead
                        val xmlBytes = readBounded(zis, remaining)
                        totalRead += xmlBytes.size
                        val xmlText = String(xmlBytes, StandardCharsets.UTF_8)
                        val stripped = XML_TAG_REGEX.replace(xmlText, " ")
                        builder.append(unescapeXmlEntities(stripped)).append('\n')
                    }
                    zis.closeEntry()
                }
            }
        }
        return builder.toString()
    }

    private fun extractPdfText(bytes: ByteArray): String {
        val builder = StringBuilder()
        builder.append(extractPrintableAsciiRuns(bytes))
        builder.append('\n')

        var totalInflated = 0
        var searchPos = 0
        while (searchPos < bytes.size && totalInflated < MAX_READ_BYTES) {
            val markerIdx = indexOfBytes(bytes, STREAM_MARKER, searchPos)
            if (markerIdx < 0) break

            // Skip "endstream" occurrences
            if (markerIdx >= END_PREFIX.size && matchesAt(bytes, markerIdx - END_PREFIX.size, END_PREFIX)) {
                searchPos = markerIdx + STREAM_MARKER.size
                continue
            }

            var dataStart = markerIdx + STREAM_MARKER.size
            if (dataStart < bytes.size && bytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < bytes.size && bytes[dataStart] == '\n'.code.toByte()) {
                dataStart++
            } else {
                // PDF stream keyword must be followed by EOL
                searchPos = dataStart
                continue
            }

            val endIdx = indexOfBytes(bytes, ENDSTREAM_MARKER, dataStart)
            if (endIdx < 0) break

            var dataEnd = endIdx
            if (dataEnd > dataStart && bytes[dataEnd - 1] == '\n'.code.toByte()) dataEnd--
            if (dataEnd > dataStart && bytes[dataEnd - 1] == '\r'.code.toByte()) dataEnd--

            val dataLen = dataEnd - dataStart
            if (dataLen > 0) {
                val maxForStream = minOf(MAX_DECOMPRESSED_STREAM_BYTES, MAX_READ_BYTES - totalInflated)
                val inflated = runCatching {
                    val inflater = Inflater()
                    try {
                        InflaterInputStream(
                            ByteArrayInputStream(bytes, dataStart, dataLen),
                            inflater
                        ).use { readBounded(it, maxForStream) }
                    } finally {
                        inflater.end()
                    }
                }.getOrNull()

                if (inflated != null && inflated.isNotEmpty()) {
                    totalInflated += inflated.size
                    builder.append(extractPrintableAsciiRuns(inflated)).append('\n')
                }
            }

            searchPos = endIdx + ENDSTREAM_MARKER.size
        }

        return unescapePdfLiteralEscapes(builder.toString())
    }

    private fun extractPrintableAsciiRuns(bytes: ByteArray): String {
        val out = StringBuilder(bytes.size)
        var lastWasSpace = false
        for (raw in bytes) {
            val code = raw.toInt() and 0xFF
            val isPrintable = code in 0x20..0x7E || code == '\n'.code || code == '\r'.code || code == '\t'.code
            if (isPrintable) {
                out.append(code.toChar())
                lastWasSpace = false
            } else if (!lastWasSpace) {
                out.append(' ')
                lastWasSpace = true
            }
        }
        return out.toString()
    }

    private fun unescapePdfLiteralEscapes(text: String): String {
        return text
            .replace("\\(", "(")
            .replace("\\)", ")")
            .replace("\\\\", "\\")
    }

    private fun unescapeXmlEntities(text: String): String {
        var result = text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
        result = NUMERIC_ENTITY_REGEX.replace(result) { match ->
            match.groupValues[1].toIntOrNull()?.takeIf { it in 1..0x10FFFF }?.toChar()?.toString() ?: " "
        }
        result = HEX_ENTITY_REGEX.replace(result) { match ->
            match.groupValues[1].toIntOrNull(16)?.takeIf { it in 1..0x10FFFF }?.toChar()?.toString() ?: " "
        }
        return result
    }

    private fun sanitizePlainText(text: String): String {
        val out = StringBuilder(text.length)
        for (ch in text) {
            val code = ch.code
            if (ch == '\n' || ch == '\r' || ch == '\t' || (code >= 0x20 && code != 0x7F)) {
                out.append(ch)
            } else {
                out.append(' ')
            }
        }
        return out.toString()
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (total < maxBytes) {
            val toRead = minOf(buffer.size, maxBytes - total)
            val read = input.read(buffer, 0, toRead)
            if (read <= 0) break
            output.write(buffer, 0, read)
            total += read
        }
        return output.toByteArray()
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, fromIndex: Int): Int {
        if (needle.isEmpty() || fromIndex > haystack.size - needle.size) return -1
        val limit = haystack.size - needle.size
        for (i in fromIndex..limit) {
            if (matchesAt(haystack, i, needle)) return i
        }
        return -1
    }

    private fun matchesAt(haystack: ByteArray, offset: Int, needle: ByteArray): Boolean {
        if (offset < 0 || offset + needle.size > haystack.size) return false
        for (j in needle.indices) {
            if (haystack[offset + j] != needle[j]) return false
        }
        return true
    }
}
