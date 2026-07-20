package com.theoslms.app.core.model

enum class UserRole {
    STUDENT,
    GUARDIAN,
    TEACHER,
    SECRETARY,
    SCHOOL_ADMIN,
    SCHOOL_OWNER,
    FINANCE,
    SUPER_ADMIN;

    val label: String
        get() = when (this) {
            STUDENT -> "Estudante"
            GUARDIAN -> "Responsável"
            TEACHER -> "Professor"
            SECRETARY -> "Secretaria"
            SCHOOL_ADMIN -> "Administrador"
            SCHOOL_OWNER -> "Dono da escola"
            FINANCE -> "Financeiro"
            SUPER_ADMIN -> "Superadministrador"
        }
}

enum class UserStatus { ACTIVE, INVITED, SUSPENDED, DELETED }
enum class CourseStatus { DRAFT, PUBLISHED, ARCHIVED }
enum class LessonType { VIDEO, AUDIO, TEXT, PDF, QUIZ, ASSIGNMENT, LIVE }
enum class PaymentStatus { APPROVED, PENDING, DECLINED, CANCELLED, REFUNDED }
enum class EnrollmentStatus { ACTIVE, COMPLETED, CANCELLED }
enum class AppThemeMode { SYSTEM, LIGHT, DARK }

data class SessionUser(
    val id: String,
    val schoolId: String?,
    val name: String,
    val email: String,
    val role: UserRole,
    val status: UserStatus
)

data class DashboardMetric(
    val label: String,
    val value: String,
    val supportingText: String = ""
)

data class CourseProgress(
    val courseId: String,
    val title: String,
    val subtitle: String,
    val progress: Float,
    val completedLessons: Int,
    val totalLessons: Int
)

data class WeeklyActivity(val day: String, val minutes: Int)
