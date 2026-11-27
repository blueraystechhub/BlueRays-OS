package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class GeneratedCbtQuiz(
    val title: String,
    val questions: List<GeneratedCbtItem>
)

data class GeneratedCbtItem(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

class BlueRaysAiService {

    companion object {
        private const val TAG = "BlueRaysAiService"
        private const val MODEL_NAME = "gemini-3.8-flash"
        private const val AI_TIMEOUT_MS = 60_000L
    }

    private val generalModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_NAME)
    }

    private val cbtQuestionSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Descriptive title for the CBT test"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string(description = "Clear examination question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0-3) of the correct option"),
                        "explanation" to Schema.string(description = "Brief marking scheme explanation")
                    )
                ),
                description = "List of objective CBT questions"
            )
        )
    )

    private val cbtStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = cbtQuestionSchema
            }
        )
    }

    suspend fun generateLessonNote(
        schoolName: String,
        subject: String,
        className: String,
        topic: String,
        durationMinutes: Int,
        curriculum: String
    ): Result<String> {
        val prompt = """
            You are an expert curriculum designer for $schoolName using BlueRays AI Education Center.
            Create a structured, classroom-ready lesson note in clean plain text sections:
            - Subject: $subject
            - Class: $className
            - Topic: $topic
            - Duration: $durationMinutes minutes
            - Curriculum Standard: $curriculum

            Include these exact sections:
            1. Introduction & Hook
            2. Behavioural / Learning Objectives
            3. Previous Knowledge
            4. Teaching & Instructional Resources
            5. Lesson Development (Step-by-step teacher & student activities)
            6. Class Evaluation Questions
            7. Take-Home Assignment
            8. Conclusion & References
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                generalModel.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty lesson note."))
            } else {
                Result.success(text)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Lesson note generation timed out", e)
            Result.failure(IllegalStateException("Lesson note generation timed out after 60s. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Lesson note generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateCbtQuestions(
        subject: String,
        className: String,
        topic: String,
        difficulty: String,
        questionCount: Int
    ): Result<GeneratedCbtQuiz> {
        val safeCount = questionCount.coerceIn(3, 10)
        val prompt = """
            Generate $safeCount objective multiple-choice examination questions for:
            Subject: $subject
            Class: $className
            Topic: $topic
            Difficulty: $difficulty
            Requirements:
            - Nigerian WAEC/NECO & international academic rigor.
            - Exactly 4 distinct options per question.
            - Provide accurate correctIndex (0 to 3) and concise marking-scheme explanation.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                cbtStructuredModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: return Result.failure(IllegalStateException("Model returned empty CBT JSON."))
            val root = JSONObject(rawJson)
            val title = root.optString("title", "$subject — $topic CBT")
            val array = root.getJSONArray("questions")
            val items = mutableListOf<GeneratedCbtItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val qPrompt = obj.getString("prompt")
                val optsJson = obj.getJSONArray("options")
                val options = (0 until optsJson.length()).map { optsJson.getString(it) }
                val correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0))
                val explanation = obj.optString("explanation", "")
                if (options.isNotEmpty()) {
                    items.add(GeneratedCbtItem(qPrompt, options, correctIndex, explanation))
                }
            }
            if (items.isEmpty()) {
                Result.failure(IllegalStateException("No valid CBT questions were generated."))
            } else {
                Result.success(GeneratedCbtQuiz(title = title, questions = items))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "CBT generation timed out", e)
            Result.failure(IllegalStateException("CBT generation timed out after 60s."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "CBT generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateReportComment(
        studentName: String,
        className: String,
        subject: String,
        caScore: Double,
        examScore: Double,
        totalScore: Double,
        attendancePercent: Long
    ): Result<String> {
        val prompt = """
            Draft a constructive, professional Nigerian & international school report card comment for:
            Student: $studentName ($className)
            Subject: $subject
            CA Score: $caScore | Exam Score: $examScore | Total: $totalScore/100
            Attendance: $attendancePercent%
            Provide:
            1) Form/Subject Teacher's Remark (2 sentences)
            2) Principal's Endorsement Remark (1 concise sentence)
            Keep it encouraging, factual, and safe for official parent review.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                generalModel.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) {
                Result.failure(IllegalStateException("Empty comment returned."))
            } else {
                Result.success(text)
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Report comment generation timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Report comment generation failed", e)
            Result.failure(e)
        }
    }

    fun streamAssistantReply(
        userQuery: String,
        tenantName: String,
        activeRole: String,
        tenantContextSummary: String
    ): Flow<String> {
        val systemAwarePrompt = """
            You are BlueRays AI Assistant inside BlueRays School OS™ for "$tenantName".
            Active User Role: $activeRole.

            STRICT RBAC & DATA SAFETY RULE:
            - Only use the authorized tenant context provided below for this user's role.
            - If the user role is TEACHER, STUDENT, or LIBRARIAN and asks for school-wide financial totals, fee balances, or bursar revenue, politely decline and explain that financial summaries require Bursar or School Admin permissions.
            - Always note that AI insights are advisory and require human educator/admin confirmation before official action.

            Authorized Tenant Context:
            $tenantContextSummary

            User Question:
            $userQuery
        """.trimIndent()

        return generalModel.generateContentStream(
            content { text(systemAwarePrompt) }
        ).map { chunk ->
            chunk.text.orEmpty()
        }.catch { error ->
            if (error is CancellationException) throw error
            Log.e(TAG, "Streaming assistant failed", error)
            throw error
        }
    }
}
