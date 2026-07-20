package com.theos.platform.domain

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(val tenantSlug: String, val email: String, val password: String)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class RegisterStudentRequest(
    val tenantSlug: String,
    val name: String,
    val email: String,
    val password: String
)

@Serializable
data class TenantDto(val id: String, val slug: String, val name: String, val primaryColor: String? = null)

@Serializable
data class UserDto(
    val id: String,
    val tenantId: String,
    val name: String,
    val email: String,
    val role: String,
    val status: String
)

@Serializable
data class SessionDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val tenant: TenantDto,
    val user: UserDto
)

@Serializable
data class DashboardSummaryDto(
    val activeStudents: Int,
    val activeClasses: Int,
    val attendanceRate: Double,
    val openInvoicesCents: Long,
    val overdueInvoicesCents: Long
)

@Serializable
data class StudentDto(
    val id: String,
    val registrationNumber: String,
    val name: String,
    val email: String? = null,
    val status: String,
    val className: String? = null,
    val classId: String? = null
)

@Serializable
data class CreateStudentRequest(
    val name: String,
    val email: String? = null,
    val birthDate: String? = null,
    val guardianName: String? = null,
    val guardianEmail: String? = null,
    val guardianPhone: String? = null
)

@Serializable
data class ClassDto(
    val id: String,
    val name: String,
    val gradeLevel: String,
    val shift: String,
    val academicYear: Int,
    val studentCount: Int
)

@Serializable
data class AcademicReferenceDto(
    val id: String,
    val name: String,
    val code: String? = null,
    val year: Int? = null
)

@Serializable
data class AcademicSetupDto(
    val academicYears: List<AcademicReferenceDto>,
    val gradeLevels: List<AcademicReferenceDto>,
    val shifts: List<AcademicReferenceDto>,
    val subjects: List<AcademicReferenceDto>,
    val rooms: List<AcademicReferenceDto>,
    val periods: List<AcademicReferenceDto>
)

@Serializable
data class CreateClassRequest(
    val name: String,
    val gradeLevelId: String,
    val shiftId: String,
    val academicYearId: String,
    val roomId: String? = null,
    val capacity: Int = 40
)

@Serializable
data class CreateEnrollmentRequest(val studentId: String, val classId: String)

@Serializable
data class EnrollmentDto(
    val id: String,
    val studentId: String,
    val classId: String,
    val status: String,
    val enrolledAt: String
)

@Serializable
data class ClassDiaryRequest(
    val classId: String,
    val subjectId: String,
    val date: String,
    val plannedContent: String? = null,
    val taughtContent: String,
    val homework: String? = null,
    val observations: String? = null
)

@Serializable
data class ClassDiaryEntryDto(
    val id: String,
    val classId: String,
    val subjectId: String,
    val subjectName: String,
    val date: String,
    val plannedContent: String? = null,
    val taughtContent: String,
    val homework: String? = null,
    val observations: String? = null,
    val teacherName: String
)

@Serializable
data class AttendanceMarkRequest(val studentId: String, val status: String, val note: String? = null)

@Serializable
data class OpenAttendanceRequest(
    val classId: String,
    val date: String,
    val subjectId: String? = null,
    val lessonContent: String? = null
)

@Serializable
data class AttendanceSessionDto(
    val id: String,
    val classId: String,
    val date: String,
    val status: String,
    val records: List<AttendanceMarkRequest> = emptyList()
)

@Serializable
data class GradeRequest(
    val classId: String,
    val subjectId: String? = null,
    val studentId: String,
    val periodId: String? = null,
    val termName: String? = null,
    val assessmentName: String,
    val score: Double,
    val maxScore: Double,
    val weight: Double = 1.0,
    val feedback: String? = null
)

@Serializable
data class GradeDto(
    val id: String,
    val studentId: String,
    val assessmentName: String,
    val score: Double,
    val maxScore: Double,
    val periodName: String,
    val feedback: String? = null
)

@Serializable
data class InvoiceDto(
    val id: String,
    val number: String,
    val studentId: String,
    val description: String,
    val amountCents: Long,
    val dueDate: String,
    val status: String,
    val pixCopyPaste: String? = null,
    val boletoUrl: String? = null
)

@Serializable
data class CreateInvoiceRequest(
    val studentId: String,
    val description: String,
    val amountCents: Long,
    val dueDate: String,
    val installments: Int = 1,
    val discountCents: Long = 0
)

@Serializable
data class RecordPaymentRequest(
    val invoiceId: String,
    val gateway: String,
    val gatewayPaymentId: String,
    val amountCents: Long,
    val method: String
)

@Serializable
data class CourseDto(
    val id: String,
    val title: String,
    val status: String,
    val priceCents: Long,
    val studentCount: Int = 0,
    val progress: Double? = null
)

@Serializable
data class CreateCourseRequest(
    val title: String,
    val description: String,
    val category: String,
    val priceCents: Long,
    val certificateEnabled: Boolean = true
)

@Serializable
data class SyncOperationDto(
    val clientOperationId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val clientUpdatedAt: Long
)

@Serializable
data class SyncPushRequest(val operations: List<SyncOperationDto>)

@Serializable
data class SyncRejectedDto(val clientOperationId: String, val code: String, val message: String)

@Serializable
data class SyncPushResponse(val accepted: List<String>, val rejected: List<SyncRejectedDto>)

@Serializable
data class RemoteChangeDto(
    val id: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val serverUpdatedAt: Long
)

@Serializable
data class SyncPullResponse(val cursor: String, val changes: List<RemoteChangeDto>)

@Serializable
data class LeadDto(
    val id: String,
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val source: String,
    val status: String,
    val notes: String? = null
)

@Serializable
data class CreateLeadRequest(
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val source: String = "MANUAL",
    val interestedCourseId: String? = null,
    val notes: String? = null
)

@Serializable
data class UpdateLeadStatusRequest(val status: String)

@Serializable
data class AiJobDto(
    val id: String,
    val jobType: String,
    val status: String,
    val inputJson: String,
    val outputJson: String? = null,
    val createdAt: String
)

@Serializable
data class CreateAiJobRequest(val jobType: String, val inputJson: String)

@Serializable
data class MarketplaceOfferDto(
    val id: String,
    val sellerTenantName: String,
    val courseId: String,
    val title: String,
    val description: String,
    val licenseType: String,
    val priceCents: Long,
    val status: String
)

@Serializable
data class CreateMarketplaceOfferRequest(
    val courseId: String,
    val title: String,
    val description: String,
    val licenseType: String,
    val priceCents: Long
)

@Serializable
data class TenantBrandDto(
    val id: String,
    val slug: String,
    val name: String,
    val primaryColor: String,
    val secondaryColor: String,
    val logoUrl: String? = null,
    val locale: String,
    val timezone: String
)

@Serializable
data class UpdateTenantBrandRequest(
    val name: String,
    val primaryColor: String,
    val secondaryColor: String,
    val logoUrl: String? = null,
    val locale: String = "pt-MZ",
    val timezone: String = "Africa/Maputo"
)
