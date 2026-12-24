package com.rabitar.app

import com.rabitar.app.domain.usecase.ResumeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ResumeParserTest {

    @Test
    fun `extracts and deduplicates skills from plain text`() {
        val text = "Built apps using Kotlin, Python, kotlin, SQL, Docker, and Git."
        val result = ResumeParser.extractSkillsFromText(text)
        assertFalse(result.usedFallback)
        assertEquals(listOf("kotlin", "python", "sql", "docker", "git"), result.skills)
    }

    @Test
    fun `respects word boundaries for java vs javascript and go vs good`() {
        val text = "JavaScript developer with good communication skills and strong TypeScript."
        val result = ResumeParser.extractSkillsFromText(text)
        assertFalse(result.usedFallback)
        assertTrue(result.skills.contains("javascript"))
        assertTrue(result.skills.contains("typescript"))
        assertFalse("java must not match inside javascript", result.skills.contains("java"))
        assertFalse("go must not match inside good", result.skills.contains("go"))
    }

    @Test
    fun `extracts multi-character and punctuation skills accurately`() {
        val text = "Experience: C++, Node.js, Jetpack Compose, UI/UX, and CI/CD pipelines."
        val result = ResumeParser.extractSkillsFromText(text)
        assertFalse(result.usedFallback)
        assertTrue(result.skills.contains("c++"))
        assertTrue(result.skills.contains("node.js"))
        assertTrue(result.skills.contains("jetpack compose"))
        assertTrue(result.skills.contains("ui/ux"))
        assertTrue(result.skills.contains("ci/cd"))
    }

    @Test
    fun `extracts skills from in-memory docx zip archive`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document><w:body>
              <w:p><w:r><w:t>Skills: Kotlin, Firebase &amp; Jetpack Compose</w:t></w:r></w:p>
              <w:p><w:r><w:t>Tools: Figma, Android</w:t></w:r></w:p>
            </w:body></w:document>
        """.trimIndent()
        val docxBytes = buildZip(mapOf("word/document.xml" to xml))

        val result = ResumeParser.extractSkillsFromBytes(docxBytes, "resume.docx")
        assertFalse(result.usedFallback)
        assertEquals("docx", result.detectedFormat)
        assertTrue(result.skills.contains("kotlin"))
        assertTrue(result.skills.contains("firebase"))
        assertTrue(result.skills.contains("jetpack compose"))
        assertTrue(result.skills.contains("figma"))
        assertTrue(result.skills.contains("android"))
    }

    @Test
    fun `extracts skills from pdf-like raw bytes`() {
        val pdfBytes = "%PDF-1.4\n1 0 obj << /Type /Page >>\nBT (Python, FastAPI, PostgreSQL) Tj ET\n%%EOF"
            .toByteArray(StandardCharsets.US_ASCII)

        val result = ResumeParser.extractSkillsFromBytes(pdfBytes, "cv.pdf")
        assertFalse(result.usedFallback)
        assertEquals("pdf", result.detectedFormat)
        assertTrue(result.skills.contains("python"))
        assertTrue(result.skills.contains("fastapi"))
        assertTrue(result.skills.contains("postgresql"))
    }

    @Test
    fun `returns fallback skills on empty and garbled binary bytes`() {
        val emptyResult = ResumeParser.extractSkillsFromBytes(ByteArray(0), "empty.pdf")
        assertTrue(emptyResult.usedFallback)
        assertEquals("empty", emptyResult.detectedFormat)
        assertEquals(ResumeParser.DEFAULT_FALLBACK_SKILLS, emptyResult.skills)

        val garbled = byteArrayOf(
            0x00, 0xFF.toByte(), 0x13, 0x7F, 0x89.toByte(), 0xAB.toByte(), 0xCD.toByte(), 0xEF.toByte()
        )
        val garbledResult = ResumeParser.extractSkillsFromBytes(garbled, "scan.pdf")
        assertTrue(garbledResult.usedFallback)
        assertEquals("pdf", garbledResult.detectedFormat)
        assertEquals(ResumeParser.DEFAULT_FALLBACK_SKILLS, garbledResult.skills)
    }

    private fun buildZip(entries: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            for ((name, content) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
