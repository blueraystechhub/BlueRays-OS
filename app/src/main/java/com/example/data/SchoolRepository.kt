package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.AcademicResult
import com.example.domain.AdmissionApplication
import com.example.domain.AdmissionStatus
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
import com.example.domain.GradingEngine
import com.example.domain.InvoiceStatus
import com.example.domain.PaymentGateway
import com.example.domain.Student
import com.example.domain.SubscriptionPlan
import com.example.domain.SubscriptionStatus
import com.example.domain.Tenant
import com.example.domain.TenantType
import com.example.domain.UserProfile
import com.example.domain.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

class SchoolRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun tenantsRef() = db.collection("tenants")
    private fun tenantDoc(tenantId: String) = tenantsRef().document(tenantId)

    // --- USER PROFILE ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile read." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, docRef.path, uid)
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val user = auth.currentUser!!
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "BlueRays Educator"),
                    "email" to (user.email?.takeIf { it.isNotBlank() } ?: "user@blueraysschool.com"),
                    "activeRole" to UserRole.SCHOOL_ADMIN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserWorkspaceSelection(tenantId: String?, role: UserRole): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val payload = mutableMapOf<String, Any?>(
                "activeRole" to role.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!tenantId.isNullOrBlank()) {
                payload["activeTenantId"] = tenantId
            }
            db.collection("users").document(uid)
                .update(payload.filterValues { it != null } as Map<String, Any>)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- TENANTS ---
    fun observeTenants(userId: String): Flow<List<Tenant>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "tenants"
        emitAll(
            tenantsRef()
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Tenant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .catch { error -> handleFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    // --- TENANT SUBCOLLECTIONS (all query-aligned with memberUids) ---
    fun observeStudents(tenantId: String, userId: String): Flow<List<Student>> =
        observeTenantSubcollection(tenantId, "students", userId, Student::class.java) { list ->
            list.sortedBy { it.fullName }
        }

    fun observeAdmissions(tenantId: String, userId: String): Flow<List<AdmissionApplication>> =
        observeTenantSubcollection(tenantId, "admissions", userId, AdmissionApplication::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAttendance(tenantId: String, userId: String): Flow<List<AttendanceRecord>> =
        observeTenantSubcollection(tenantId, "attendance", userId, AttendanceRecord::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeResults(tenantId: String, userId: String): Flow<List<AcademicResult>> =
        observeTenantSubcollection(tenantId, "results", userId, AcademicResult::class.java) { list ->
            list.sortedBy { it.studentName }
        }

    fun observeCbtExams(tenantId: String, userId: String): Flow<List<CbtExam>> =
        observeTenantSubcollection(tenantId, "cbt_exams", userId, CbtExam::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeInvoices(tenantId: String, userId: String): Flow<List<FeeInvoice>> =
        observeTenantSubcollection(tenantId, "invoices", userId, FeeInvoice::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAiArtifacts(tenantId: String, userId: String): Flow<List<AiArtifact>> =
        observeTenantSubcollection(tenantId, "ai_artifacts", userId, AiArtifact::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAuditLogs(tenantId: String, userId: String): Flow<List<AuditLog>> =
        observeTenantSubcollection(tenantId, "audit_logs", userId, AuditLog::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    private fun <T : Any> observeTenantSubcollection(
        tenantId: String,
        subcollection: String,
        userId: String,
        clazz: Class<T>,
        sortTransform: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "tenants/$tenantId/$subcollection"
        emitAll(
            tenantDoc(tenantId).collection(subcollection)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    sortTransform(snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
                }
                .catch { error -> handleFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<T>.handleFlowError(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- ONBOARDING & DUAL-TENANT NIGERIAN DEMO SANDBOX ---
    suspend fun seedNigerianDemoSandbox(): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            ensureUserProfile().getOrThrow()
            val primaryTenantId = "bha_${uid.take(8)}"
            val secondaryTenantId = "ecc_${uid.take(8)}"

            // Tenant A: Baptist Heritage Academy International (Lagos, NGN)
            val bhaExists = tenantDoc(primaryTenantId).get().await().exists()
            if (!bhaExists) {
                createTenantDoc(
                    tenantId = primaryTenantId,
                    uid = uid,
                    name = "Baptist Heritage Academy International",
                    slug = "baptistheritage",
                    tenantType = TenantType.MULTI_CAMPUS,
                    motto = "Character, Excellence & Innovation",
                    country = "Nigeria",
                    state = "Lagos",
                    lga = "Ikeja",
                    address = "14 Allen Avenue, Ikeja, Lagos",
                    principalName = "Dr. Folake Adeyemi",
                    baseCurrency = "NGN",
                    displayCurrency = "NGN",
                    gradingSystemName = "Nigerian WAEC / SSS",
                    caWeight = 40L,
                    examWeight = 60L,
                    plan = SubscriptionPlan.PROFESSIONAL,
                    demoData = true
                )
                seedBaptistHeritageData(primaryTenantId, uid)
            }

            // Tenant B: Emerald Crest International College (Abuja, USD/NGN) for Workflow G isolation testing
            val eccExists = tenantDoc(secondaryTenantId).get().await().exists()
            if (!eccExists) {
                createTenantDoc(
                    tenantId = secondaryTenantId,
                    uid = uid,
                    name = "Emerald Crest International College",
                    slug = "emeraldcrest",
                    tenantType = TenantType.INDIVIDUAL_SCHOOL,
                    motto = "Global Minds, African Roots",
                    country = "Nigeria",
                    state = "FCT Abuja",
                    lga = "Abuja Municipal (AMAC)",
                    address = "Plot 42 Maitama District, Abuja",
                    principalName = "Prof. Chidi Nwankwo",
                    baseCurrency = "USD",
                    displayCurrency = "NGN",
                    gradingSystemName = "International IGCSE",
                    caWeight = 30L,
                    examWeight = 70L,
                    plan = SubscriptionPlan.ENTERPRISE,
                    demoData = true
                )
                seedEmeraldCrestData(secondaryTenantId, uid)
            }

            updateUserWorkspaceSelection(primaryTenantId, UserRole.SCHOOL_ADMIN)
            Result.success(primaryTenantId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tenants")
            Result.failure(e)
        }
    }

    suspend fun onboardNewTenant(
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
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanSlug = slug.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "school" }
        val tenantId = "sch_${cleanSlug.take(12)}_${System.currentTimeMillis().toString().takeLast(6)}"
        return try {
            require(name.trim().length >= 2) { "School name must be at least 2 characters." }
            val safeCa = caWeight.coerceIn(0, 100).toLong()
            val safeExam = 100L - safeCa
            createTenantDoc(
                tenantId = tenantId,
                uid = uid,
                name = name.trim(),
                slug = cleanSlug,
                tenantType = tenantType,
                motto = "Innovate. Automate. Elevate.",
                country = country,
                state = state,
                lga = lga,
                address = address.trim().ifBlank { "$lga, $state" },
                principalName = principalName.trim().ifBlank { "Head of School" },
                baseCurrency = baseCurrency,
                displayCurrency = baseCurrency,
                gradingSystemName = gradingSystemName,
                caWeight = safeCa,
                examWeight = safeExam,
                plan = plan,
                demoData = false
            )
            appendAuditLog(
                tenantId = tenantId,
                role = UserRole.SCHOOL_ADMIN,
                action = "TENANT_ONBOARDED",
                resourceType = "TENANT",
                resourceId = tenantId,
                summary = "Onboarded $name ($baseCurrency, $gradingSystemName)"
            )
            updateUserWorkspaceSelection(tenantId, UserRole.SCHOOL_ADMIN)
            Result.success(tenantId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tenants/$tenantId")
            Result.failure(e)
        }
    }

    private suspend fun createTenantDoc(
        tenantId: String,
        uid: String,
        name: String,
        slug: String,
        tenantType: TenantType,
        motto: String,
        country: String,
        state: String,
        lga: String,
        address: String,
        principalName: String,
        baseCurrency: String,
        displayCurrency: String,
        gradingSystemName: String,
        caWeight: Long,
        examWeight: Long,
        plan: SubscriptionPlan,
        demoData: Boolean
    ) {
        val payload = mapOf(
            "ownerId" to uid,
            "memberUids" to listOf(uid),
            "name" to name,
            "slug" to slug,
            "domain" to "$slug.blueraysschool.com",
            "tenantType" to tenantType.name,
            "motto" to motto,
            "country" to country,
            "state" to state,
            "lga" to lga,
            "address" to address,
            "principalName" to principalName,
            "baseCurrency" to baseCurrency,
            "displayCurrency" to displayCurrency,
            "academicSession" to "2026/2027",
            "currentTerm" to "First Term",
            "caWeightPercent" to caWeight,
            "examWeightPercent" to examWeight,
            "gradingSystemName" to gradingSystemName,
            "subscriptionPlan" to plan.name,
            "subscriptionStatus" to SubscriptionStatus.ACTIVE.name,
            "aiCreditsUsed" to 0L,
            "aiCreditsQuota" to plan.aiQuota.toLong(),
            "demoData" to demoData,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        tenantDoc(tenantId).set(payload).await()
    }

    suspend fun updateTenantCurrencyAndGrading(
        tenantId: String,
        displayCurrency: String,
        gradingSystemName: String,
        caWeight: Int
    ): Result<Unit> {
        val path = "tenants/$tenantId"
        return try {
            requireUserId()
            val safeCa = caWeight.coerceIn(0, 100).toLong()
            val safeExam = 100L - safeCa
            tenantDoc(tenantId).update(
                mapOf(
                    "displayCurrency" to displayCurrency,
                    "gradingSystemName" to gradingSystemName,
                    "caWeightPercent" to safeCa,
                    "examWeightPercent" to safeExam,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- WORKFLOW A: ADMISSIONS -> ENROLLMENT ---
    suspend fun submitAdmission(
        tenantId: String,
        applicantName: String,
        targetClass: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String,
        stateOfOrigin: String,
        lga: String,
        notes: String,
        role: UserRole
    ): Result<Unit> {
        val path = "tenants/$tenantId/admissions"
        return try {
            val uid = requireUserId()
            require(applicantName.trim().length >= 2) { "Applicant name is required." }
            require(parentName.trim().length >= 2) { "Parent name is required." }
            val docRef = tenantDoc(tenantId).collection("admissions").document()
            val payload = mapOf(
                "tenantId" to tenantId,
                "memberUids" to listOf(uid),
                "applicantName" to applicantName.trim(),
                "targetClass" to targetClass,
                "parentName" to parentName.trim(),
                "parentPhone" to parentPhone.trim().ifBlank { "+2348000000000" },
                "parentEmail" to parentEmail.trim().ifBlank { "parent@example.com" },
                "stateOfOrigin" to stateOfOrigin,
                "lga" to lga,
                "status" to AdmissionStatus.SUBMITTED.name,
                "registrationFeePaid" to true,
                "interviewDate" to "2026-12-05 10:00 AM",
                "notes" to notes.trim().take(480),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            appendAuditLog(
                tenantId = tenantId,
                role = role,
                action = "ADMISSION_SUBMITTED",
                resourceType = "ADMISSION",
                resourceId = docRef.id,
                summary = "Submitted admission for ${applicantName.trim()} ($targetClass)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveAndEnrollAdmission(
        tenantId: String,
        application: AdmissionApplication,
        gender: String,
        campus: String,
        role: UserRole
    ): Result<String> {
        val path = "tenants/$tenantId/admissions/${application.id}"
        return try {
            val uid = requireUserId()
            val studentDoc = tenantDoc(tenantId).collection("students").document()
            val admNo = "BHA/2026/${(100..999).random()}"
            val batch = db.batch()
            batch.set(
                studentDoc,
                mapOf(
                    "tenantId" to tenantId,
                    "memberUids" to listOf(uid),
                    "admissionNo" to admNo,
                    "fullName" to application.applicantName,
                    "gender" to gender,
                    "className" to application.targetClass,
                    "campus" to campus,
                    "house" to "BlueRays Sapphire",
                    "hostel" to "Day Student",
                    "transportRoute" to "Parent Drop-off",
                    "stateOfOrigin" to application.stateOfOrigin,
                    "lga" to application.lga,
                    "nationality" to "Nigerian",
                    "guardianName" to application.parentName,
                    "guardianPhone" to application.parentPhone,
                    "attendancePercent" to 100L,
                    "averageScore" to 0L,
                    "feeBalanceAmount" to 150000.0,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                tenantDoc(tenantId).collection("admissions").document(application.id),
                mapOf(
                    "status" to AdmissionStatus.ENROLLED.name,
                    "assignedStudentId" to studentDoc.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            appendAuditLog(
                tenantId = tenantId,
                role = role,
                action = "ADMISSION_ENROLLED",
                resourceType = "STUDENT",
                resourceId = studentDoc.id,
                summary = "Enrolled ${application.applicantName} as $admNo in ${application.targetClass}"
            )
            Result.success(admNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- WORKFLOW B: ATTENDANCE, RESULTS & RESULT LOCKING ---
    suspend fun markStudentAttendance(
        tenantId: String,
        student: Student,
        dateIso: String,
        status: AttendanceStatus,
        reason: String,
        markedBy: String,
        role: UserRole
    ): Result<Unit> {
        val docId = "${student.id}_${dateIso.replace("-", "")}"
        val path = "tenants/$tenantId/attendance/$docId"
        return try {
            val uid = requireUserId()
            val docRef = tenantDoc(tenantId).collection("attendance").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "status" to status.name,
                        "reason" to reason.take(180),
                        "markedBy" to markedBy,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "tenantId" to tenantId,
                        "memberUids" to listOf(uid),
                        "studentId" to student.id,
                        "studentName" to student.fullName,
                        "className" to student.className,
                        "dateIso" to dateIso,
                        "status" to status.name,
                        "reason" to reason.take(180),
                        "markedBy" to markedBy,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val newAttendance = when (status) {
                AttendanceStatus.PRESENT -> (student.attendancePercent + 1).coerceAtMost(100L)
                AttendanceStatus.ABSENT -> (student.attendancePercent - 3).coerceAtLeast(0L)
                AttendanceStatus.LATE -> student.attendancePercent
                AttendanceStatus.EXCUSED -> student.attendancePercent
            }
            tenantDoc(tenantId).collection("students").document(student.id)
                .update(
                    mapOf(
                        "attendancePercent" to newAttendance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            appendAuditLog(
                tenantId = tenantId,
                role = role,
                action = "MARK_ATTENDANCE",
                resourceType = "ATTENDANCE",
                resourceId = docId,
                summary = "${student.fullName} marked ${status.name} for $dateIso"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOrUpdateResult(
        tenant: Tenant,
        existingResult: AcademicResult?,
        student: Student,
        subject: String,
        caScore: Double,
        examScore: Double,
        teacherComment: String,
        principalComment: String,
        lockResult: Boolean,
        amendmentReason: String,
        role: UserRole
    ): Result<Unit> {
        val path = "tenants/${tenant.id}/results"
        return try {
            val uid = requireUserId()
            val boundedCa = caScore.coerceIn(0.0, tenant.caWeightPercent.toDouble())
            val boundedExam = examScore.coerceIn(0.0, tenant.examWeightPercent.toDouble())
            val total = (boundedCa + boundedExam).coerceIn(0.0, 100.0)
            val evaluated = GradingEngine.evaluate(total, tenant.gradingSystemName)

            if (existingResult != null) {
                if (existingResult.resultLocked && amendmentReason.trim().length < 5) {
                    return Result.failure(
                        IllegalStateException("Result is locked. Provide an amendment reason (min 5 chars) to modify.")
                    )
                }
                tenantDoc(tenant.id).collection("results").document(existingResult.id)
                    .update(
                        mapOf(
                            "caScore" to boundedCa,
                            "examScore" to boundedExam,
                            "totalScore" to total,
                            "grade" to evaluated.grade,
                            "remark" to evaluated.remark,
                            "teacherComment" to teacherComment.take(280),
                            "principalComment" to principalComment.take(280),
                            "resultLocked" to lockResult,
                            "amendmentReason" to amendmentReason.trim().take(280),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                appendAuditLog(
                    tenantId = tenant.id,
                    role = role,
                    action = if (existingResult.resultLocked) "AMEND_LOCKED_RESULT" else "UPDATE_RESULT",
                    resourceType = "RESULT",
                    resourceId = existingResult.id,
                    summary = "${student.fullName} $subject updated to ${total.roundToInt()} (${evaluated.grade})"
                )
            } else {
                val docRef = tenantDoc(tenant.id).collection("results").document()
                docRef.set(
                    mapOf(
                        "tenantId" to tenant.id,
                        "memberUids" to listOf(uid),
                        "studentId" to student.id,
                        "studentName" to student.fullName,
                        "className" to student.className,
                        "subject" to subject,
                        "term" to tenant.currentTerm,
                        "session" to tenant.academicSession,
                        "caScore" to boundedCa,
                        "examScore" to boundedExam,
                        "totalScore" to total,
                        "grade" to evaluated.grade,
                        "remark" to evaluated.remark,
                        "teacherComment" to teacherComment.take(280),
                        "principalComment" to principalComment.take(280),
                        "resultLocked" to lockResult,
                        "amendmentReason" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                appendAuditLog(
                    tenantId = tenant.id,
                    role = role,
                    action = "CREATE_RESULT",
                    resourceType = "RESULT",
                    resourceId = docRef.id,
                    summary = "Recorded ${student.fullName} $subject: ${total.roundToInt()} (${evaluated.grade})"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- WORKFLOW D: CBT ENGINE ---
    suspend fun createCbtExam(
        tenantId: String,
        title: String,
        subject: String,
        className: String,
        durationMinutes: Int,
        negativeMarking: Boolean,
        questions: List<CbtQuestion>,
        role: UserRole
    ): Result<String> {
        val path = "tenants/$tenantId/cbt_exams"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Exam title must be at least 2 characters." }
            val docRef = tenantDoc(tenantId).collection("cbt_exams").document()
            docRef.set(
                mapOf(
                    "tenantId" to tenantId,
                    "memberUids" to listOf(uid),
                    "title" to title.trim().take(115),
                    "subject" to subject,
                    "className" to className,
                    "durationMinutes" to durationMinutes.coerceIn(5, 180).toLong(),
                    "negativeMarking" to negativeMarking,
                    "status" to "PUBLISHED",
                    "totalAttempts" to 0L,
                    "lastScorePercent" to 0.0,
                    "questions" to questions.take(50).map { it.toMap() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                tenantId = tenantId,
                role = role,
                action = "PUBLISH_CBT_EXAM",
                resourceType = "CBT_EXAM",
                resourceId = docRef.id,
                summary = "Published CBT '$title' ($subject, ${questions.size} Qs)"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCbtSubmission(
        tenantId: String,
        exam: CbtExam,
        scorePercent: Double,
        role: UserRole
    ): Result<Unit> {
        val path = "tenants/$tenantId/cbt_exams/${exam.id}"
        return try {
            requireUserId()
            val docRef = tenantDoc(tenantId).collection("cbt_exams").document(exam.id)
            docRef.update(
                mapOf(
                    "totalAttempts" to FieldValue.increment(1L),
                    "lastScorePercent" to scorePercent.coerceIn(0.0, 100.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                tenantId = tenantId,
                role = role,
                action = "SUBMIT_CBT_ATTEMPT",
                resourceType = "CBT_EXAM",
                resourceId = exam.id,
                summary = "Auto-marked CBT '${exam.title}': ${scorePercent.roundToInt()}%"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- WORKFLOW C: MULTI-CURRENCY FINANCE & PAYMENT SETTLEMENT ---
    suspend fun createInvoice(
        tenant: Tenant,
        student: Student,
        title: String,
        invoiceCurrency: String,
        amountInInvoiceCurrency: Double,
        role: UserRole
    ): Result<Unit> {
        val path = "tenants/${tenant.id}/invoices"
        return try {
            val uid = requireUserId()
            require(amountInInvoiceCurrency > 0.0) { "Invoice amount must be greater than zero." }
            val rateToBase = CurrencyEngine.rate(invoiceCurrency, tenant.baseCurrency)
            val convertedBase = CurrencyEngine.convert(amountInInvoiceCurrency, invoiceCurrency, tenant.baseCurrency)
            val docRef = tenantDoc(tenant.id).collection("invoices").document()
            docRef.set(
                mapOf(
                    "tenantId" to tenant.id,
                    "memberUids" to listOf(uid),
                    "studentId" to student.id,
                    "studentName" to student.fullName,
                    "className" to student.className,
                    "title" to title.trim().take(115),
                    "baseCurrency" to tenant.baseCurrency,
                    "paymentCurrency" to invoiceCurrency,
                    "originalAmount" to amountInInvoiceCurrency,
                    "exchangeRate" to rateToBase,
                    "convertedBaseAmount" to convertedBase,
                    "amountPaidBase" to 0.0,
                    "status" to InvoiceStatus.UNPAID.name,
                    "gateway" to PaymentGateway.NONE.name,
                    "paymentReference" to "",
                    "receiptCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                tenantId = tenant.id,
                role = role,
                action = "CREATE_INVOICE",
                resourceType = "INVOICE",
                resourceId = docRef.id,
                summary = "Issued $title for ${student.fullName}: ${CurrencyEngine.format(amountInInvoiceCurrency, invoiceCurrency)}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun settleInvoice(
        tenant: Tenant,
        invoice: FeeInvoice,
        gateway: PaymentGateway,
        paymentCurrency: String,
        amountInPaymentCurrency: Double,
        externalRef: String,
        role: UserRole
    ): Result<String> {
        val path = "tenants/${tenant.id}/invoices/${invoice.id}"
        return try {
            requireUserId()
            if (invoice.status == InvoiceStatus.PAID.name) {
                return Result.failure(IllegalStateException("Invoice is already PAID and locked."))
            }
            val paidInBase = CurrencyEngine.convert(amountInPaymentCurrency, paymentCurrency, invoice.baseCurrency)
            val newPaidTotal = (invoice.amountPaidBase + paidInBase).coerceAtMost(invoice.convertedBaseAmount)
            val isFull = newPaidTotal + 0.01 >= invoice.convertedBaseAmount
            val newStatus = if (isFull) InvoiceStatus.PAID.name else InvoiceStatus.PARTIAL.name
            val suffix = (10000..99999).random()
            val ref = externalRef.trim().ifBlank { "${gateway.name.take(3)}-SBX-$suffix" }
            val receipt = "BR-RCP-${tenant.slug.uppercase().take(4)}-$suffix"

            tenantDoc(tenant.id).collection("invoices").document(invoice.id)
                .update(
                    mapOf(
                        "amountPaidBase" to newPaidTotal,
                        "status" to newStatus,
                        "gateway" to gateway.name,
                        "paymentCurrency" to paymentCurrency,
                        "paymentReference" to ref,
                        "receiptCode" to receipt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            appendAuditLog(
                tenantId = tenant.id,
                role = role,
                action = "SETTLE_INVOICE",
                resourceType = "INVOICE",
                resourceId = invoice.id,
                summary = "Recorded ${CurrencyEngine.format(amountInPaymentCurrency, paymentCurrency)} via ${gateway.label} ($receipt)"
            )
            Result.success(receipt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- WORKFLOW E: AI ARTIFACT SAVE & HUMAN APPROVAL ---
    suspend fun saveAiArtifact(
        tenantId: String,
        toolType: AiToolType,
        subject: String,
        className: String,
        topic: String,
        content: String,
        approvalStatus: AiApprovalStatus,
        role: UserRole
    ): Result<String> {
        val path = "tenants/$tenantId/ai_artifacts"
        return try {
            val uid = requireUserId()
            val docRef = tenantDoc(tenantId).collection("ai_artifacts").document()
            docRef.set(
                mapOf(
                    "tenantId" to tenantId,
                    "memberUids" to listOf(uid),
                    "toolType" to toolType.name,
                    "subject" to subject.take(75),
                    "className" to className.take(35),
                    "topic" to topic.trim().ifBlank { "AI Curriculum Draft" }.take(150),
                    "content" to content.trim().take(19500),
                    "approvalStatus" to approvalStatus.name,
                    "generatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            tenantDoc(tenantId).update(
                mapOf(
                    "aiCreditsUsed" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                tenantId = tenantId,
                role = role,
                action = "AI_ARTIFACT_SAVED",
                resourceType = "AI_ARTIFACT",
                resourceId = docRef.id,
                summary = "${toolType.label}: $topic (${approvalStatus.label})"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveAndPublishAiArtifact(
        tenantId: String,
        artifactId: String,
        editedContent: String,
        role: UserRole
    ): Result<Unit> {
        val path = "tenants/$tenantId/ai_artifacts/$artifactId"
        return try {
            requireUserId()
            tenantDoc(tenantId).collection("ai_artifacts").document(artifactId)
                .update(
                    mapOf(
                        "content" to editedContent.trim().take(19500),
                        "approvalStatus" to AiApprovalStatus.PUBLISHED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            appendAuditLog(
                tenantId = tenantId,
                role = role,
                action = "AI_ARTIFACT_PUBLISHED",
                resourceType = "AI_ARTIFACT",
                resourceId = artifactId,
                summary = "Educator approved and published AI artifact $artifactId"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendAuditLog(
        tenantId: String,
        role: UserRole,
        action: String,
        resourceType: String,
        resourceId: String,
        summary: String
    ) {
        val uid = requireUserId()
        tenantDoc(tenantId).collection("audit_logs").document().set(
            mapOf(
                "tenantId" to tenantId,
                "memberUids" to listOf(uid),
                "actorUid" to uid,
                "actorRole" to role.name,
                "action" to action.take(55),
                "resourceType" to resourceType.take(55),
                "resourceId" to resourceId.take(120),
                "summary" to summary.take(290),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- SEED HELPERS ---
    private suspend fun seedBaptistHeritageData(tenantId: String, uid: String) {
        val batch = db.batch()
        val s1 = tenantDoc(tenantId).collection("students").document("stu_bha_1")
        val s2 = tenantDoc(tenantId).collection("students").document("stu_bha_2")
        val s3 = tenantDoc(tenantId).collection("students").document("stu_bha_3")
        val s4 = tenantDoc(tenantId).collection("students").document("stu_bha_4")

        val students = listOf(
            s1 to mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "admissionNo" to "BHA/2026/001", "fullName" to "Chinedu Okafor", "gender" to "MALE",
                "className" to "SS2 Science", "campus" to "Ikeja Main Campus", "house" to "Sapphire",
                "hostel" to "BlueRays Boys Hostel", "transportRoute" to "Victoria Island Express",
                "stateOfOrigin" to "Anambra", "lga" to "Awka South", "nationality" to "Nigerian",
                "guardianName" to "Engr. Emeka Okafor", "guardianPhone" to "+2348031112201",
                "attendancePercent" to 96L, "averageScore" to 86L, "feeBalanceAmount" to 0.0,
                "status" to "ACTIVE", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            ),
            s2 to mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "admissionNo" to "BHA/2026/002", "fullName" to "Aishat Balogun", "gender" to "FEMALE",
                "className" to "SS2 Science", "campus" to "Ikeja Main Campus", "house" to "Emerald",
                "hostel" to "Sapphire Girls Hostel", "transportRoute" to "Ikeja GRA Route",
                "stateOfOrigin" to "Lagos", "lga" to "Ikeja", "nationality" to "Nigerian",
                "guardianName" to "Alhaji Kareem Balogun", "guardianPhone" to "+2348094451109",
                "attendancePercent" to 93L, "averageScore" to 81L, "feeBalanceAmount" to 125000.0,
                "status" to "ACTIVE", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            ),
            s3 to mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "admissionNo" to "BHA/2026/003", "fullName" to "Toluwani Adeyinka", "gender" to "FEMALE",
                "className" to "JSS3", "campus" to "Lekki Annex", "house" to "Gold",
                "hostel" to "Day Student", "transportRoute" to "Lekki Phase 1 Bus",
                "stateOfOrigin" to "Ogun", "lga" to "Abeokuta South", "nationality" to "Nigerian",
                "guardianName" to "Mrs. Funmi Adeyinka", "guardianPhone" to "+2348027789012",
                "attendancePercent" to 72L, "averageScore" to 64L, "feeBalanceAmount" to 180000.0,
                "status" to "ACTIVE", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            ),
            s4 to mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "admissionNo" to "BHA/2026/004", "fullName" to "Ibrahim Musa", "gender" to "MALE",
                "className" to "Primary 5", "campus" to "Ikeja Main Campus", "house" to "Ruby",
                "hostel" to "Day Student", "transportRoute" to "Maryland Express",
                "stateOfOrigin" to "Kano", "lga" to "Kano Municipal", "nationality" to "Nigerian",
                "guardianName" to "Dr. Sani Musa", "guardianPhone" to "+2348056612340",
                "attendancePercent" to 98L, "averageScore" to 90L, "feeBalanceAmount" to 0.0,
                "status" to "ACTIVE", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        students.forEach { (ref, map) -> batch.set(ref, map) }

        // Seed admission enquiry
        batch.set(
            tenantDoc(tenantId).collection("admissions").document("adm_bha_1"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "applicantName" to "Kamsiyochukwu Eze", "targetClass" to "JSS1",
                "parentName" to "Barr. Uche Eze", "parentPhone" to "+2348039901122",
                "parentEmail" to "uche.eze@example.com", "stateOfOrigin" to "Enugu",
                "lga" to "Enugu North", "status" to AdmissionStatus.APPROVED.name,
                "registrationFeePaid" to true, "interviewDate" to "2026-12-03 09:30 AM",
                "notes" to "Passed BlueRays Entrance CBT with 88%. Ready for class placement.",
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Seed academic results (one locked, one unlocked)
        batch.set(
            tenantDoc(tenantId).collection("results").document("res_bha_1"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "studentId" to "stu_bha_1", "studentName" to "Chinedu Okafor",
                "className" to "SS2 Science", "subject" to "Mathematics",
                "term" to "First Term", "session" to "2026/2027",
                "caScore" to 35.0, "examScore" to 53.0, "totalScore" to 88.0,
                "grade" to "A1", "remark" to "Excellent",
                "teacherComment" to "Demonstrates analytical rigor across calculus & trigonometry.",
                "principalComment" to "Outstanding academic leadership.",
                "resultLocked" to true, "amendmentReason" to "",
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            tenantDoc(tenantId).collection("results").document("res_bha_2"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "studentId" to "stu_bha_2", "studentName" to "Aishat Balogun",
                "className" to "SS2 Science", "subject" to "Physics",
                "term" to "First Term", "session" to "2026/2027",
                "caScore" to 31.0, "examScore" to 49.0, "totalScore" to 80.0,
                "grade" to "A1", "remark" to "Excellent",
                "teacherComment" to "Strong practical laboratory technique.",
                "principalComment" to "Keep soaring.",
                "resultLocked" to false, "amendmentReason" to "",
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Seed CBT exam
        batch.set(
            tenantDoc(tenantId).collection("cbt_exams").document("cbt_bha_1"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "title" to "SS2 First Term Physics Assessment (WAEC Standard)",
                "subject" to "Physics", "className" to "SS2 Science",
                "durationMinutes" to 15L, "negativeMarking" to false,
                "status" to "PUBLISHED", "totalAttempts" to 14L, "lastScorePercent" to 85.0,
                "questions" to listOf(
                    mapOf(
                        "prompt" to "Which physical quantity is a vector?",
                        "options" to listOf("Speed", "Mass", "Momentum", "Energy"),
                        "correctIndex" to 2L,
                        "explanation" to "Momentum has both magnitude and direction (p = mv)."
                    ),
                    mapOf(
                        "prompt" to "What is the SI unit of electric potential difference?",
                        "options" to listOf("Ampere", "Volt", "Ohm", "Watt"),
                        "correctIndex" to 1L,
                        "explanation" to "Potential difference is measured in Volts (J/C)."
                    ),
                    mapOf(
                        "prompt" to "According to Newton's Second Law, force equals:",
                        "options" to listOf("Mass / acceleration", "Mass x velocity", "Rate of change of momentum", "Work x distance"),
                        "correctIndex" to 2L,
                        "explanation" to "F = dp/dt = ma for constant mass."
                    )
                ),
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Seed multi-currency invoices (one PAID NGN, one UNPAID USD diaspora fee, one UNPAID NGN boarding fee)
        batch.set(
            tenantDoc(tenantId).collection("invoices").document("inv_bha_1"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "studentId" to "stu_bha_1", "studentName" to "Chinedu Okafor",
                "className" to "SS2 Science", "title" to "First Term Tuition & STEM Lab",
                "baseCurrency" to "NGN", "paymentCurrency" to "NGN",
                "originalAmount" to 285000.0, "exchangeRate" to 1.0, "convertedBaseAmount" to 285000.0,
                "amountPaidBase" to 285000.0, "status" to InvoiceStatus.PAID.name,
                "gateway" to PaymentGateway.PAYSTACK.name, "paymentReference" to "PSK-BHA-90211",
                "receiptCode" to "BR-RCP-BHA-90211",
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            tenantDoc(tenantId).collection("invoices").document("inv_bha_2"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "studentId" to "stu_bha_2", "studentName" to "Aishat Balogun",
                "className" to "SS2 Science", "title" to "Boarding & Hostel Term Fee",
                "baseCurrency" to "NGN", "paymentCurrency" to "NGN",
                "originalAmount" to 125000.0, "exchangeRate" to 1.0, "convertedBaseAmount" to 125000.0,
                "amountPaidBase" to 0.0, "status" to InvoiceStatus.UNPAID.name,
                "gateway" to PaymentGateway.NONE.name, "paymentReference" to "", "receiptCode" to "",
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            tenantDoc(tenantId).collection("invoices").document("inv_bha_3"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "studentId" to "stu_bha_3", "studentName" to "Toluwani Adeyinka",
                "className" to "JSS3", "title" to "International Excursion & ICT Levy (USD)",
                "baseCurrency" to "NGN", "paymentCurrency" to "USD",
                "originalAmount" to 110.0, "exchangeRate" to 1620.0, "convertedBaseAmount" to 178200.0,
                "amountPaidBase" to 0.0, "status" to InvoiceStatus.UNPAID.name,
                "gateway" to PaymentGateway.NONE.name, "paymentReference" to "", "receiptCode" to "",
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.set(
            tenantDoc(tenantId).collection("audit_logs").document("log_bha_seed"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "actorUid" to uid, "actorRole" to UserRole.SCHOOL_ADMIN.name,
                "action" to "DEMO_SANDBOX_PROVISIONED", "resourceType" to "TENANT",
                "resourceId" to tenantId,
                "summary" to "Provisioned Baptist Heritage Academy International demo workspace (clearly labeled demo data).",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    private suspend fun seedEmeraldCrestData(tenantId: String, uid: String) {
        val batch = db.batch()
        batch.set(
            tenantDoc(tenantId).collection("students").document("stu_ecc_1"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "admissionNo" to "ECC/2026/101", "fullName" to "Zainab Danladi", "gender" to "FEMALE",
                "className" to "Year 10 IGCSE", "campus" to "Maitama Campus", "house" to "Emerald",
                "hostel" to "Maitama Residence", "transportRoute" to "Wuse II Shuttle",
                "stateOfOrigin" to "FCT Abuja", "lga" to "Abuja Municipal (AMAC)", "nationality" to "Nigerian",
                "guardianName" to "Amb. Yusuf Danladi", "guardianPhone" to "+2348035550011",
                "attendancePercent" to 97L, "averageScore" to 91L, "feeBalanceAmount" to 1450.0,
                "status" to "ACTIVE", "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            tenantDoc(tenantId).collection("invoices").document("inv_ecc_1"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "studentId" to "stu_ecc_1", "studentName" to "Zainab Danladi",
                "className" to "Year 10 IGCSE", "title" to "Cambridge Term Tuition (USD Base)",
                "baseCurrency" to "USD", "paymentCurrency" to "GBP",
                "originalAmount" to 1145.50, "exchangeRate" to 1.2658, "convertedBaseAmount" to 1450.0,
                "amountPaidBase" to 0.0, "status" to InvoiceStatus.UNPAID.name,
                "gateway" to PaymentGateway.NONE.name, "paymentReference" to "", "receiptCode" to "",
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            tenantDoc(tenantId).collection("audit_logs").document("log_ecc_seed"),
            mapOf(
                "tenantId" to tenantId, "memberUids" to listOf(uid),
                "actorUid" to uid, "actorRole" to UserRole.SCHOOL_ADMIN.name,
                "action" to "ISOLATED_TENANT_SEEDED", "resourceType" to "TENANT",
                "resourceId" to tenantId,
                "summary" to "Provisioned isolated Emerald Crest International College (Abuja, USD base).",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }
}
