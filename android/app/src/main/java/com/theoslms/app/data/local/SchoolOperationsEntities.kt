package com.theoslms.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "guardians", indices = [Index("schoolId"), Index("studentUserId")])
data class GuardianEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val studentUserId: String? = null,
    val name: String,
    val email: String,
    val phone: String,
    val relationship: String,
    val address: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "admission_applications", indices = [Index("schoolId"), Index("courseId"), Index("email")])
data class AdmissionApplicationEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val applicantName: String,
    val email: String,
    val phone: String,
    val birthDate: String = "",
    val guardianId: String? = null,
    val courseId: String,
    val status: String = "SUBMITTED",
    val notes: String = "",
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
    val reviewedBy: String? = null
)

@Entity(tableName = "class_groups", indices = [Index("schoolId"), Index("courseId"), Index("teacherId")])
data class ClassGroupEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val courseId: String,
    val teacherId: String,
    val name: String,
    val term: String,
    val startDate: String,
    val endDate: String,
    val capacity: Int = 40,
    val status: String = "ACTIVE"
)

@Entity(tableName = "class_memberships", primaryKeys = ["classId", "studentId"], indices = [Index("studentId")])
data class ClassMembershipEntity(
    val classId: String,
    val studentId: String,
    val status: String = "ACTIVE",
    val enrolledAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "attendance_sessions", indices = [Index("schoolId"), Index("classId"), Index("date")])
data class AttendanceSessionEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val classId: String,
    val lessonId: String? = null,
    val date: String,
    val openedBy: String,
    val status: String = "OPEN",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "attendance_records", primaryKeys = ["sessionId", "studentId"], indices = [Index("studentId")])
data class AttendanceRecordEntity(
    val sessionId: String,
    val studentId: String,
    val status: String,
    val note: String = "",
    val markedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tuition_plans", indices = [Index("schoolId")])
data class TuitionPlanEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val name: String,
    val billingCycle: String,
    val amountCents: Int,
    val installments: Int = 1,
    val annualDiscountPercent: Int = 0,
    val active: Boolean = true
)

@Entity(tableName = "invoices", indices = [Index("schoolId"), Index("userId"), Index("courseId"), Index("status"), Index(value = ["number"], unique = true)])
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val userId: String,
    val courseId: String,
    val planId: String? = null,
    val number: String,
    val description: String,
    val amountCents: Int,
    val dueAt: Long,
    val status: String = "OPEN",
    val paidAt: Long? = null,
    val paymentId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "school_coupons", indices = [Index("schoolId"), Index(value = ["schoolId", "code"], unique = true)])
data class SchoolCouponEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val code: String,
    val discountType: String,
    val value: Int,
    val validUntil: Long,
    val maxUses: Int = 100,
    val usedCount: Int = 0,
    val active: Boolean = true
)

@Entity(tableName = "grades", indices = [Index("schoolId"), Index("classId"), Index("studentId")])
data class GradeEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val classId: String,
    val studentId: String,
    val assessmentName: String,
    val score: Double,
    val maxScore: Double,
    val weight: Double = 1.0,
    val term: String,
    val feedback: String = "",
    val createdBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "parent_notifications", indices = [Index("schoolId"), Index("studentId"), Index("guardianId")])
data class ParentNotificationEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val guardianId: String? = null,
    val studentId: String,
    val title: String,
    val message: String,
    val channel: String,
    val status: String = "QUEUED",
    val createdAt: Long = System.currentTimeMillis(),
    val sentAt: Long? = null
)

@Entity(tableName = "video_assets", indices = [Index("schoolId"), Index("courseId"), Index("lessonId"), Index("teacherId")])
data class VideoAssetEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val courseId: String,
    val lessonId: String? = null,
    val teacherId: String,
    val title: String,
    val sourceType: String,
    val sourceUrl: String,
    val status: String = "UPLOADING",
    val durationSeconds: Int = 0,
    val sizeBytes: Long = 0,
    val progressPercent: Int = 0,
    val captionsUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "course_resources", indices = [Index("lessonId")])
data class CourseResourceEntity(
    @PrimaryKey val id: String,
    val lessonId: String,
    val title: String,
    val type: String,
    val uri: String,
    val sizeBytes: Long = 0
)

@Entity(tableName = "integration_configs", indices = [Index("schoolId"), Index(value = ["schoolId", "provider"], unique = true)])
data class IntegrationConfigEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val provider: String,
    val category: String,
    val enabled: Boolean = false,
    val credentialHint: String = "Não configurado",
    val status: String = "DISCONNECTED",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "video_watch_progress", primaryKeys = ["videoId", "userId"], indices = [Index("schoolId"), Index("userId")])
data class VideoWatchProgressEntity(
    val videoId: String,
    val userId: String,
    val schoolId: String,
    val watchedSeconds: Int,
    val totalSeconds: Int,
    val lastPositionSeconds: Int,
    val completed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "sync_queue", indices = [Index("tenantId"), Index("status"), Index("createdAt")])
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val status: String = "PENDING",
    val attemptCount: Int = 0,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
