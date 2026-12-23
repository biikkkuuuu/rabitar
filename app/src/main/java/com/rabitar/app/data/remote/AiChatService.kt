package com.rabitar.app.data.remote

import com.rabitar.app.data.model.ChatMessage
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AiChatService {
    private const val MODEL = "gemini-2.5-flash"

    suspend fun chat(
        apiKey: String,
        userPrompt: String,
        profile: UserProfile,
        jobs: List<Job>,
        history: List<ChatMessage>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("API_KEY_MISSING")
            )
        }

        val endpoint =
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$apiKey"

        val jobSummary = jobs.joinToString("\n") {
            "- ${it.title} at ${it.company} (${it.location}, ${it.type}, ${it.salary}, ${it.matchScore}% match, ${if (it.isHiddenJob) "Hidden job" else it.source})"
        }

        val systemInstruction = """
            You are Rabitar, a concise, friendly AI career assistant inside the Rabitar mobile app for Indian students and freshers.
            Keep replies short (2-4 lines max), practical, and natural (reply in English or Hinglish matching the user's language).
            Never invent fake external job links or pretend you sent an email you didn't send.
            
            User Profile:
            - Name: ${profile.name}
            - Target Field: ${profile.field.ifBlank { profile.role }}
            - Stage: ${profile.stage.ifBlank { "Fresher" }}
            - Preferred Location: ${profile.preferredLocation.ifBlank { "Remote / India" }}
            - Resume Skills: ${profile.skills.joinToString(", ")}
            
            Currently Matched Jobs in App:
            $jobSummary
        """.trimIndent()

        val contentsArray = JSONArray()
        history.takeLast(6).forEach { msg ->
            contentsArray.put(
                JSONObject().apply {
                    put("role", if (msg.isUser) "user" else "model")
                    put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", msg.text))
                    )
                }
            )
        }
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            }
        )

        val requestBody = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put("contents", contentsArray)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 256)
                }
            )
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }

        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(requestBody.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(stream.reader(Charsets.UTF_8)).use { it.readText() }

            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(body).getJSONObject("error").getString("message")
                }.getOrDefault("AI request failed ($code)")
                return@withContext Result.failure(IllegalStateException(errMsg))
            }

            val json = JSONObject(body)
            val text = json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()

            Result.success(text)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn.disconnect()
        }
    }
}
