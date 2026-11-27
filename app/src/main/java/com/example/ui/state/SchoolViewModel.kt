package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BlueRaysAiService
import com.example.ai.GeneratedCbtQuiz
import com.example.data.SchoolRepository
import com.example.domain.AcademicResult
import com.example.domain.AdmissionApplication
import com.example.domain.AiApprovalStatus
import com.example.domain.AiArtifact
import com.example.domain.AiToolType
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.AuditLog
import com.example.domain.CbtExam
import com.example.domain.CbtQuestion
import com.example.domain.CurrencyEngine
import com.example.domain.FeeInvoice
import com.example.domain.InvoiceStatus
import com.example.domain.PaymentGateway
import com.example.domain.Student
import com.example.domain.SubscriptionPlan
import com.example.domain.Tenant
import com.example.domain.TenantType
import com.example.domain.UserProfile
import com.example.domain.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiGenState {
    data object Idle : AiGenState
    data object Loading : AiGenState
    data class Streaming(val text: String) : AiGenState
    data class LessonSuccess(val text: String, val subject: String, val className: String, val topic: String) : AiGenState
    data class CbtSuccess(val quiz: GeneratedCbtQuiz, val subject: String, val className: String) : AiGenState
    data class CommentSuccess(val text: String, val studentName: String, val subject: String) : AiGenState
    data class Error(val message: String) : AiGenState
}

data class ChatMessage(
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class TenantWorkspaceData(
    val tenant: Tenant,
    val students: List<Student> = emptyList(),
    val admissions: List<AdmissionApplication> = emptyList(),
    val attendance: List<AttendanceRecord> = emptyList(),
    val results: List<AcademicResult> = emptyList(),
    val cbtExams: List<CbtExam> = emptyList(),
    val invoices: List<FeeInvoice> = emptyList(),
    val aiArtifacts: List<AiArtifact> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModel(
    private val repository: SchoolRepository,
    private val aiService: BlueRaysAiService,
    val currentUserId: String
) : ViewModel() {

    companion object {
        private const val TAG = "SchoolViewModel"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    private val _selectedTenantId = MutableStateFlow<String?>(null)
    private val _activeRole = MutableStateFlow(UserRole.SCHOOL_ADMIN)
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _selectedChildId = MutableStateFlow<String?>(null)
    val selectedChildId: StateFlow<String?> = _selectedChildId.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _aiGenState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val aiGenState: StateFlow<AiGenState> = _aiGenState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                isUser = false,
                text = "Welcome to BlueRays AI Assistant. Ask about student attendance trends, generate WAEC-aligned tests, draft parent announcements, or summarize class performance within your role permissions."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _chatStreaming = MutableStateFlow(false)
    val chatStreaming: StateFlow<Boolean> = _chatStreaming.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val fsErr = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Profile stream error", fsErr)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val tenantsState: StateFlow<UiState<List<Tenant>>> = repository.observeTenants(currentUserId)
        .toUiState("Failed to load schools")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activeTenant: StateFlow<Tenant?> = combine(tenantsState, _selectedTenantId, userProfile) { state, selectedId, profile ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == selectedId }
            ?: list.firstOrNull { it.id == profile?.activeTenantId }
            ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val workspaceState: StateFlow<UiState<TenantWorkspaceData?>> = activeTenant
        .flatMapLatest { tenant ->
            if (tenant == null) {
                flowOf<UiState<TenantWorkspaceData?>>(UiState.Success(null))
            } else {
                val studentsFlow = repository.observeStudents(tenant.id, currentUserId)
                val admissionsFlow = repository.observeAdmissions(tenant.id, currentUserId)
                val attendanceFlow = repository.observeAttendance(tenant.id, currentUserId)
                val resultsFlow = repository.observeResults(tenant.id, currentUserId)
                val cbtFlow = repository.observeCbtExams(tenant.id, currentUserId)
                val invoicesFlow = repository.observeInvoices(tenant.id, currentUserId)
                val aiFlow = repository.observeAiArtifacts(tenant.id, currentUserId)
                val auditFlow = repository.observeAuditLogs(tenant.id, currentUserId)

                val academicsCombined = combine(
                    studentsFlow, admissionsFlow, attendanceFlow, resultsFlow, cbtFlow
                ) { students, admissions, attendance, results, cbt ->
                    AcademicBundle(students, admissions, attendance, results, cbt)
                }

                combine(academicsCombined, invoicesFlow, aiFlow, auditFlow) { acad, invoices, ai, audits ->
                    UiState.Success(
                        TenantWorkspaceData(
                            tenant = tenant,
                            students = acad.students,
                            admissions = acad.admissions,
                            attendance = acad.attendance,
                            results = acad.results,
                            cbtExams = acad.cbt,
                            invoices = invoices,
                            aiArtifacts = ai,
                            auditLogs = audits
                        )
                    ) as UiState<TenantWorkspaceData?>
                }.catch { error ->
                    val root = unwrapFirestoreErrorOrThrow(error)
                    Log.w(TAG, "Workspace observation error", root)
                    emit(UiState.Error(root.message ?: "Failed to load tenant workspace"))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun selectTenant(tenantId: String) {
        _selectedTenantId.value = tenantId
        _selectedChildId.value = null
        viewModelScope.launch {
            repository.updateUserWorkspaceSelection(tenantId, _activeRole.value)
        }
    }

    fun switchRole(role: UserRole) {
        _activeRole.value = role
        viewModelScope.launch {
            repository.updateUserWorkspaceSelection(activeTenant.value?.id, role)
        }
        _actionMessage.value = "Switched active portal view to ${role.label}"
    }

    fun selectChild(studentId: String) {
        _selectedChildId.value = studentId
    }

    fun seedDemoSchools() {
        launchMutation("Provisioned Baptist Heritage Academy & Emerald Crest demo tenants") {
            repository.seedNigerianDemoSandbox().map { id ->
                _selectedTenantId.value = id
            }
        }
    }

    fun onboardSchool(
        name: String,
        slug: String,
        tenantType: TenantType,
        country: String,
        state: String,
        lga: String,
        address: String,
        principalName: String,
        baseCurrency: String,
        gradingSystemName: String,
        caWeight: Int,
        plan: SubscriptionPlan
    ) {
        launchMutation("Onboarded $name") {
            repository.onboardNewTenant(
                name, slug, tenantType, country, state, lga, address,
                principalName, baseCurrency, gradingSystemName, caWeight, plan
            ).map { newId -> _selectedTenantId.value = newId }
        }
    }

    fun updateTenantConfig(tenantId: String, displayCurrency: String, gradingSystem: String, caWeight: Int) {
        launchMutation("Updated school currency & grading configuration") {
            repository.updateTenantCurrencyAndGrading(tenantId, displayCurrency, gradingSystem, caWeight)
        }
    }

    fun submitAdmission(
        tenantId: String,
        applicantName: String,
        targetClass: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String,
        stateOfOrigin: String,
        lga: String,
        notes: String
    ) {
        launchMutation("Admission submitted for $applicantName") {
            repository.submitAdmission(
                tenantId, applicantName, targetClass, parentName, parentPhone,
                parentEmail, stateOfOrigin, lga, notes, _activeRole.value
            )
        }
    }

    fun enrollApplicant(tenantId: String, application: AdmissionApplication, gender: String, campus: String) {
        launchMutation("Enrolled ${application.applicantName} into ${application.targetClass}") {
            repository.approveAndEnrollAdmission(tenantId, application, gender, campus, _activeRole.value).map { }
        }
    }

    fun markAttendance(tenantId: String, student: Student, dateIso: String, status: AttendanceStatus, reason: String) {
        launchMutation("${student.fullName} marked ${status.label}") {
            repository.markStudentAttendance(
                tenantId, student, dateIso, status, reason, _activeRole.value.label, _activeRole.value
            )
        }
    }

    fun saveResult(
        tenant: Tenant,
        existingResult: AcademicResult?,
        student: Student,
        subject: String,
        caScore: Double,
        examScore: Double,
        teacherComment: String,
        principalComment: String,
        lockResult: Boolean,
        amendmentReason: String
    ) {
        launchMutation("Saved $subject result for ${student.fullName}") {
            repository.saveOrUpdateResult(
                tenant, existingResult, student, subject, caScore, examScore,
                teacherComment, principalComment, lockResult, amendmentReason, _activeRole.value
            )
        }
    }

    fun submitCbtAttempt(tenantId: String, exam: CbtExam, scorePercent: Double) {
        launchMutation("CBT auto-marked: ${scorePercent.toInt()}%") {
            repository.recordCbtSubmission(tenantId, exam, scorePercent, _activeRole.value)
        }
    }

    fun createInvoice(tenant: Tenant, student: Student, title: String, currency: String, amount: Double) {
        launchMutation("Issued invoice in $currency") {
            repository.createInvoice(tenant, student, title, currency, amount, _activeRole.value)
        }
    }

    fun settleInvoice(
        tenant: Tenant,
        invoice: FeeInvoice,
        gateway: PaymentGateway,
        paymentCurrency: String,
        amount: Double,
        reference: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.settleInvoice(
                tenant, invoice, gateway, paymentCurrency, amount, reference, _activeRole.value
            )
            _isBusy.value = false
            result.onSuccess { receipt ->
                _actionMessage.value = "Payment recorded! Verifiable Receipt: $receipt"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Payment settlement failed"
            }
        }
    }

    // --- AI EDUCATION CENTER ---
    fun generateLessonNote(
        tenant: Tenant,
        subject: String,
        className: String,
        topic: String,
        durationMinutes: Int,
        curriculum: String
    ) {
        if (tenant.aiCreditsUsed >= tenant.aiCreditsQuota) {
            _aiGenState.value = AiGenState.Error("Tenant AI credit quota reached (${tenant.aiCreditsQuota}). Upgrade SaaS plan.")
            return
        }
        viewModelScope.launch {
            _aiGenState.value = AiGenState.Loading
            val result = aiService.generateLessonNote(
                tenant.name, subject, className, topic, durationMinutes, curriculum
            )
            result.onSuccess { text ->
                _aiGenState.value = AiGenState.LessonSuccess(text, subject, className, topic)
            }.onFailure { err ->
                _aiGenState.value = AiGenState.Error(err.localizedMessage ?: "Lesson note generation failed")
            }
        }
    }

    fun generateCbtQuestions(
        tenant: Tenant,
        subject: String,
        className: String,
        topic: String,
        difficulty: String,
        questionCount: Int
    ) {
        if (tenant.aiCreditsUsed >= tenant.aiCreditsQuota) {
            _aiGenState.value = AiGenState.Error("Tenant AI credit quota reached.")
            return
        }
        viewModelScope.launch {
            _aiGenState.value = AiGenState.Loading
            val result = aiService.generateCbtQuestions(subject, className, topic, difficulty, questionCount)
            result.onSuccess { quiz ->
                _aiGenState.value = AiGenState.CbtSuccess(quiz, subject, className)
            }.onFailure { err ->
                _aiGenState.value = AiGenState.Error(err.localizedMessage ?: "CBT question generation failed")
            }
        }
    }

    fun generateReportComment(tenant: Tenant, student: Student, resultRecord: AcademicResult) {
        viewModelScope.launch {
            _aiGenState.value = AiGenState.Loading
            val res = aiService.generateReportComment(
                studentName = student.fullName,
                className = student.className,
                subject = resultRecord.subject,
                caScore = resultRecord.caScore,
                examScore = resultRecord.examScore,
                totalScore = resultRecord.totalScore,
                attendancePercent = student.attendancePercent
            )
            res.onSuccess { text ->
                _aiGenState.value = AiGenState.CommentSuccess(text, student.fullName, resultRecord.subject)
            }.onFailure { err ->
                _aiGenState.value = AiGenState.Error(err.localizedMessage ?: "Comment generation failed")
            }
        }
    }

    fun approveAndSaveAiLesson(tenantId: String, subject: String, className: String, topic: String, content: String) {
        launchMutation("Educator approved & published AI lesson note") {
            repository.saveAiArtifact(
                tenantId, AiToolType.LESSON_NOTE, subject, className, topic,
                content, AiApprovalStatus.PUBLISHED, _activeRole.value
            ).map { _aiGenState.value = AiGenState.Idle }
        }
    }

    fun approveAndPublishAiCbt(tenantId: String, subject: String, className: String, quiz: GeneratedCbtQuiz) {
        launchMutation("Published AI CBT '${quiz.title}' to CBT Engine") {
            val questions = quiz.questions.map {
                CbtQuestion(it.prompt, it.options, it.correctIndex.toLong(), it.explanation)
            }
            repository.createCbtExam(
                tenantId, quiz.title, subject, className,
                durationMinutes = 20, negativeMarking = false, questions = questions, role = _activeRole.value
            ).map {
                repository.saveAiArtifact(
                    tenantId, AiToolType.CBT_TEST, subject, className, quiz.title,
                    "Published ${questions.size} questions to CBT Engine.",
                    AiApprovalStatus.PUBLISHED, _activeRole.value
                )
                _aiGenState.value = AiGenState.Idle
            }
        }
    }

    fun sendAssistantPrompt(workspace: TenantWorkspaceData, prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() || _chatStreaming.value) return
        val role = _activeRole.value
        val canSeeFinance = role in setOf(UserRole.SCHOOL_ADMIN, UserRole.SUPER_ADMIN, UserRole.PRINCIPAL, UserRole.BURSAR)

        val studentSummary = workspace.students.joinToString("; ") {
            "${it.fullName} (${it.className}): ${it.attendancePercent}% att, avg ${it.averageScore}%"
        }.ifBlank { "No students enrolled yet" }

        val financeSummary = if (canSeeFinance) {
            val collected = workspace.invoices.sumOf { it.amountPaidBase }
            val totalBilled = workspace.invoices.sumOf { it.convertedBaseAmount }
            val outstanding = (totalBilled - collected).coerceAtLeast(0.0)
            "Fees Collected: ${CurrencyEngine.format(collected, workspace.tenant.baseCurrency)}, Outstanding: ${CurrencyEngine.format(outstanding, workspace.tenant.baseCurrency)}"
        } else {
            "Financial data REDACTED for role ${role.label}."
        }

        val contextSummary = """
            School: ${workspace.tenant.name} (${workspace.tenant.domain}), Term: ${workspace.tenant.currentTerm} ${workspace.tenant.academicSession}
            Students (${workspace.students.size}): $studentSummary
            Finance: $financeSummary
            Active CBT Exams: ${workspace.cbtExams.size}, Admissions Pipeline: ${workspace.admissions.size}
        """.trimIndent()

        _chatMessages.value = _chatMessages.value +
            ChatMessage(isUser = true, text = trimmed) +
            ChatMessage(isUser = false, text = "", isStreaming = true)

        viewModelScope.launch {
            _chatStreaming.value = true
            val acc = StringBuilder()
            try {
                aiService.streamAssistantReply(trimmed, workspace.tenant.name, role.label, contextSummary)
                    .collect { chunk ->
                        acc.append(chunk)
                        val updated = _chatMessages.value.dropLast(1) + ChatMessage(
                            isUser = false,
                            text = acc.toString(),
                            isStreaming = true
                        )
                        _chatMessages.value = updated
                    }
                val finalText = acc.toString().ifBlank { "No response generated." }
                _chatMessages.value = _chatMessages.value.dropLast(1) + ChatMessage(
                    isUser = false,
                    text = finalText,
                    isStreaming = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant chat error", e)
                _chatMessages.value = _chatMessages.value.dropLast(1) + ChatMessage(
                    isUser = false,
                    text = "AI Assistant Error: ${e.localizedMessage ?: "Unable to reach Gemini via App Check"}",
                    isStreaming = false
                )
            } finally {
                _chatStreaming.value = false
            }
        }
    }

    fun resetAiState() {
        _aiGenState.value = AiGenState.Idle
    }

    private fun launchMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = successMessage
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Operation failed"
            }
        }
    }

    private fun <T> Flow<T>.toUiState(defaultMessage: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreErrorOrThrow(error)
                Log.w(TAG, defaultMessage, root)
                emit(UiState.Error(root.message ?: defaultMessage))
            }

    private fun unwrapFirestoreErrorOrThrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private data class AcademicBundle(
        val students: List<Student>,
        val admissions: List<AdmissionApplication>,
        val attendance: List<AttendanceRecord>,
        val results: List<AcademicResult>,
        val cbt: List<CbtExam>
    )
}
