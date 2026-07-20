package com.theoslms.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    val data: T? = null,
    val error: ApiErrorDto? = null,
    val meta: ApiMetaDto? = null
)

@Serializable
data class ApiErrorDto(val code: String, val message: String, val details: Map<String, String> = emptyMap())

@Serializable
data class ApiMetaDto(val requestId: String? = null, val nextCursor: String? = null)

@Serializable
data class LoginRequestDto(val tenantSlug: String, val email: String, val password: String)

@Serializable
data class RefreshRequestDto(val refreshToken: String)

@Serializable
data class RegisterStudentRequestDto(
    val tenantSlug: String,
    val name: String,
    val email: String,
    val password: String
)

@Serializable
data class RemoteSessionDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val tenant: RemoteTenantDto,
    val user: RemoteUserDto
)

@Serializable
data class RemoteTenantDto(val id: String, val slug: String, val name: String, val primaryColor: String? = null)

@Serializable
data class RemoteUserDto(
    val id: String,
    val tenantId: String,
    val name: String,
    val email: String,
    val role: String,
    val status: String
)

@Serializable
data class RemoteDashboardDto(
    val activeStudents: Int,
    val activeClasses: Int,
    val attendanceRate: Double,
    val openInvoicesCents: Long,
    val overdueInvoicesCents: Long
)

@Serializable
data class RemoteStudentDto(
    val id: String,
    val registrationNumber: String,
    val name: String,
    val email: String?,
    val status: String,
    val className: String? = null,
    val classId: String? = null
)

@Serializable
data class RemoteClassDto(
    val id: String,
    val name: String,
    val gradeLevel: String,
    val shift: String,
    val academicYear: Int,
    val studentCount: Int
)

@Serializable
data class RemoteAttendanceMarkDto(val studentId: String, val status: String, val note: String? = null)

@Serializable
data class RemoteAttendanceSessionDto(
    val id: String,
    val classId: String,
    val date: String,
    val status: String,
    val records: List<RemoteAttendanceMarkDto> = emptyList()
)

@Serializable
data class RemoteInvoiceDto(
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
data class RemoteCourseDto(
    val id: String,
    val title: String,
    val status: String,
    val priceCents: Long,
    val studentCount: Int = 0,
    val progress: Double? = null
)

@Serializable
data class SyncPushRequestDto(val operations: List<SyncOperationDto>)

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
data class SyncPushResponseDto(val accepted: List<String>, val rejected: List<SyncRejectedDto>)

@Serializable
data class SyncRejectedDto(val clientOperationId: String, val code: String, val message: String)

@Serializable
data class SyncPullResponseDto(val cursor: String, val changes: List<RemoteChangeDto>)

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
data class CreateRemoteCourseRequestDto(
    val title: String,
    val description: String,
    val category: String,
    val priceCents: Long,
    val certificateEnabled: Boolean
)

@Serializable
data class OpenRemoteAttendanceRequestDto(
    val classId: String,
    val date: String,
    val subjectId: String? = null,
    val lessonContent: String? = null
)

@Serializable
data class CreateRemoteInvoiceRequestDto(
    val studentId: String,
    val description: String,
    val amountCents: Long,
    val dueDate: String,
    val installments: Int = 1,
    val discountCents: Long = 0
)

@Serializable
data class RecordRemotePaymentRequestDto(
    val invoiceId: String,
    val gateway: String,
    val gatewayPaymentId: String,
    val amountCents: Long,
    val method: String
)

@Serializable
data class RecordRemoteGradeRequestDto(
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
data class RemoteGradeDto(
    val id: String,
    val studentId: String,
    val assessmentName: String,
    val score: Double,
    val maxScore: Double,
    val periodName: String,
    val feedback: String? = null
)

@Serializable
data class UpdateRemoteTenantBrandRequestDto(
    val name: String,
    val primaryColor: String,
    val secondaryColor: String,
    val logoUrl: String? = null,
    val locale: String = "pt-MZ",
    val timezone: String = "Africa/Maputo"
)

@Serializable
data class RemoteTenantBrandDto(
    val id: String,
    val slug: String,
    val name: String,
    val primaryColor: String,
    val secondaryColor: String,
    val logoUrl: String? = null,
    val locale: String,
    val timezone: String
)
