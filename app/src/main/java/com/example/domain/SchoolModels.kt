package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val badge: String) {
    SCHOOL_ADMIN("School Admin", "Admin"),
    SUPER_ADMIN("BlueRays SaaS Admin", "SaaS"),
    PRINCIPAL("Principal", "Principal"),
    TEACHER("Teacher", "Teacher"),
    PARENT("Parent", "Parent"),
    STUDENT("Student", "Student"),
    BURSAR("Bursar", "Finance"),
    LIBRARIAN("Librarian", "Library");

    companion object {
        fun safeParse(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: SCHOOL_ADMIN
    }
}

enum class TenantType(val label: String) {
    INDIVIDUAL_SCHOOL("Individual School"),
    MULTI_CAMPUS("Multi-Campus School"),
    SCHOOL_GROUP("School Group"),
    EDUCATION_NETWORK("Education Network"),
    FRANCHISE("Franchise School");

    companion object {
        fun safeParse(raw: String?): TenantType =
            entries.firstOrNull { it.name == raw } ?: INDIVIDUAL_SCHOOL
    }
}

enum class SubscriptionPlan(val label: String, val monthlyUsd: Int, val aiQuota: Int) {
    TRIAL("Free Trial (14 Days)", 0, 100),
    STARTER("Starter Plan", 49, 250),
    PROFESSIONAL("Professional Plan", 149, 1000),
    ENTERPRISE("Enterprise Plan", 399, 5000),
    SCHOOL_GROUP("School Group Network", 999, 20000);

    companion object {
        fun safeParse(raw: String?): SubscriptionPlan =
            entries.firstOrNull { it.name == raw } ?: PROFESSIONAL
    }
}

enum class SubscriptionStatus(val label: String) {
    TRIAL("Trial"),
    ACTIVE("Active"),
    GRACE_PERIOD("Grace Period"),
    PAST_DUE("Past Due"),
    SUSPENDED("Suspended");

    companion object {
        fun safeParse(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class AdmissionStatus(val label: String) {
    ENQUIRY("Enquiry"),
    SUBMITTED("Submitted"),
    SCREENING("Screening"),
    APPROVED("Approved"),
    ENROLLED("Enrolled"),
    DECLINED("Declined");

    companion object {
        fun safeParse(raw: String?): AdmissionStatus =
            entries.firstOrNull { it.name == raw } ?: ENQUIRY
    }
}

enum class AttendanceStatus(val label: String) {
    PRESENT("Present"),
    ABSENT("Absent"),
    LATE("Late"),
    EXCUSED("Excused");

    companion object {
        fun safeParse(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class InvoiceStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid"),
    WAIVED("Waived");

    companion object {
        fun safeParse(raw: String?): InvoiceStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class PaymentGateway(val label: String, val region: String) {
    NONE("Not Selected", "N/A"),
    PAYSTACK("Paystack", "Nigeria / Africa"),
    FLUTTERWAVE("Flutterwave", "Pan-African / Global"),
    MONIEPOINT("Moniepoint", "Nigeria"),
    INTERSWITCH("Interswitch", "Nigeria"),
    STRIPE("Stripe", "Global"),
    PAYPAL("PayPal", "Global"),
    BANK_TRANSFER("Bank Transfer / USSD", "Nigeria / Local");

    companion object {
        fun safeParse(raw: String?): PaymentGateway =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AiToolType(val label: String) {
    LESSON_NOTE("AI Lesson Note Generator"),
    CBT_TEST("AI CBT Test & Exam Generator"),
    REPORT_COMMENT("AI Report Comment Generator"),
    PERFORMANCE_ANALYSIS("AI Student Performance Analyzer"),
    ASSISTANT_CHAT("BlueRays AI Assistant");

    companion object {
        fun safeParse(raw: String?): AiToolType =
            entries.firstOrNull { it.name == raw } ?: LESSON_NOTE
    }
}

enum class AiApprovalStatus(val label: String) {
    AI_DRAFT_PENDING_REVIEW("AI Draft — Review Required"),
    APPROVED_BY_EDUCATOR("Approved by Educator"),
    PUBLISHED("Published");

    companion object {
        fun safeParse(raw: String?): AiApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: AI_DRAFT_PENDING_REVIEW
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeTenantId: String? = null,
    val activeRole: String = UserRole.SCHOOL_ADMIN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tenant(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val slug: String = "",
    val domain: String = "",
    val tenantType: String = TenantType.INDIVIDUAL_SCHOOL.name,
    val motto: String = "",
    val country: String = "Nigeria",
    val state: String = "Lagos",
    val lga: String = "Ikeja",
    val address: String = "",
    val principalName: String = "",
    val baseCurrency: String = "NGN",
    val displayCurrency: String = "NGN",
    val academicSession: String = "2026/2027",
    val currentTerm: String = "First Term",
    val caWeightPercent: Long = 40L,
    val examWeightPercent: Long = 60L,
    val gradingSystemName: String = "Nigerian WAEC / SSS",
    val subscriptionPlan: String = SubscriptionPlan.PROFESSIONAL.name,
    val subscriptionStatus: String = SubscriptionStatus.ACTIVE.name,
    val aiCreditsUsed: Long = 0L,
    val aiCreditsQuota: Long = 1000L,
    val demoData: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val memberUids: List<String> = emptyList(),
    val admissionNo: String = "",
    val fullName: String = "",
    val gender: String = "MALE",
    val className: String = "",
    val campus: String = "",
    val house: String = "",
    val hostel: String = "",
    val transportRoute: String = "",
    val stateOfOrigin: String = "",
    val lga: String = "",
    val nationality: String = "Nigerian",
    val guardianName: String = "",
    val guardianPhone: String = "",
    val attendancePercent: Long = 95L,
    val averageScore: Long = 80L,
    val feeBalanceAmount: Double = 0.0,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdmissionApplication(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val memberUids: List<String> = emptyList(),
    val applicantName: String = "",
    val targetClass: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val parentEmail: String = "",
    val stateOfOrigin: String = "",
    val lga: String = "",
    val status: String = AdmissionStatus.ENQUIRY.name,
    val registrationFeePaid: Boolean = false,
    val interviewDate: String = "",
    val notes: String = "",
    val assignedStudentId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val memberUids: List<String> = emptyList(),
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val dateIso: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val reason: String = "",
    val markedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AcademicResult(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val memberUids: List<String> = emptyList(),
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val subject: String = "",
    val term: String = "First Term",
    val session: String = "2026/2027",
    val caScore: Double = 0.0,
    val examScore: Double = 0.0,
    val totalScore: Double = 0.0,
    val grade: String = "A1",
    val remark: String = "Excellent",
    val teacherComment: String = "",
    val principalComment: String = "",
    val resultLocked: Boolean = false,
    val amendmentReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CbtQuestion(
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "prompt" to prompt,
        "options" to options,
        "correctIndex" to correctIndex,
        "explanation" to explanation
    )
}

@Keep
@IgnoreExtraProperties
data class CbtExam(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val subject: String = "",
    val className: String = "",
    val durationMinutes: Long = 20L,
    val negativeMarking: Boolean = false,
    val status: String = "PUBLISHED",
    val totalAttempts: Long = 0L,
    val lastScorePercent: Double = 0.0,
    val questions: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedQuestions(): List<CbtQuestion> = questions.mapNotNull { map ->
        val prompt = map["prompt"] as? String ?: return@mapNotNull null
        val rawOptions = (map["options"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val correctIndex = (map["correctIndex"] as? Number)?.toLong() ?: 0L
        val explanation = map["explanation"] as? String ?: ""
        CbtQuestion(
            prompt = prompt,
            options = rawOptions,
            correctIndex = correctIndex,
            explanation = explanation
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FeeInvoice(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val memberUids: List<String> = emptyList(),
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val title: String = "",
    val baseCurrency: String = "NGN",
    val paymentCurrency: String = "NGN",
    val originalAmount: Double = 0.0,
    val exchangeRate: Double = 1.0,
    val convertedBaseAmount: Double = 0.0,
    val amountPaidBase: Double = 0.0,
    val status: String = InvoiceStatus.UNPAID.name,
    val gateway: String = PaymentGateway.NONE.name,
    val paymentReference: String = "",
    val receiptCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiArtifact(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val memberUids: List<String> = emptyList(),
    val toolType: String = AiToolType.LESSON_NOTE.name,
    val subject: String = "",
    val className: String = "",
    val topic: String = "",
    val content: String = "",
    val approvalStatus: String = AiApprovalStatus.AI_DRAFT_PENDING_REVIEW.name,
    val generatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val memberUids: List<String> = emptyList(),
    val actorUid: String = "",
    val actorRole: String = "",
    val action: String = "",
    val resourceType: String = "",
    val resourceId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// Static campus operational catalogs (Staff, Library, Hostel, Transport, Timetable)
data class StaffMember(
    val staffId: String,
    val fullName: String,
    val roleTitle: String,
    val department: String,
    val subjectsOrUnit: String,
    val qualification: String,
    val attendanceStatus: String
)

data class TimetableSlot(
    val day: String,
    val period: String,
    val subject: String,
    val className: String,
    val teacher: String,
    val room: String
)

data class LibraryBook(
    val isbn: String,
    val title: String,
    val author: String,
    val category: String,
    val availableCopies: Int,
    val totalCopies: Int
)

data class HostelBlock(
    val name: String,
    val warden: String,
    val occupancy: Int,
    val capacity: Int,
    val gender: String
)

data class TransportRouteInfo(
    val routeCode: String,
    val routeName: String,
    val driverName: String,
    val vehiclePlate: String,
    val studentsAssigned: Int,
    val capacity: Int
)
