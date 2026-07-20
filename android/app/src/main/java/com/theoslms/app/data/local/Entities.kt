package com.theoslms.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "schools")
data class SchoolEntity(
    @PrimaryKey val id: String,
    val name: String,
    val slug: String,
    val slogan: String,
    val email: String,
    val phone: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val isActive: Boolean = true,
    val plan: String = "Professional",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true), Index("schoolId")],
    foreignKeys = [ForeignKey(
        entity = SchoolEntity::class,
        parentColumns = ["id"],
        childColumns = ["schoolId"],
        onDelete = ForeignKey.SET_NULL
    )]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val schoolId: String?,
    val name: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String,
    val status: String = "ACTIVE",
    val phone: String = "",
    val avatarSeed: String = name.take(2).uppercase(),
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long? = null
)

@Entity(
    tableName = "courses",
    indices = [Index("schoolId"), Index(value = ["slug"], unique = true)],
    foreignKeys = [ForeignKey(
        entity = SchoolEntity::class,
        parentColumns = ["id"], childColumns = ["schoolId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class CourseEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val teacherId: String,
    val slug: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: String,
    val level: String,
    val durationHours: Int,
    val priceCents: Int,
    val rating: Double,
    val studentsCount: Int,
    val status: String = "PUBLISHED",
    val accent: Long,
    val certificateEnabled: Boolean = true,
    val featured: Boolean = false
)

@Entity(
    tableName = "modules",
    indices = [Index("courseId")],
    foreignKeys = [ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["id"], childColumns = ["courseId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class ModuleEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val title: String,
    val position: Int
)

@Entity(
    tableName = "lessons",
    indices = [Index("moduleId"), Index("courseId")],
    foreignKeys = [
        ForeignKey(entity = ModuleEntity::class, parentColumns = ["id"], childColumns = ["moduleId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CourseEntity::class, parentColumns = ["id"], childColumns = ["courseId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class LessonEntity(
    @PrimaryKey val id: String,
    val moduleId: String,
    val courseId: String,
    val title: String,
    val description: String,
    val type: String,
    val position: Int,
    val durationMinutes: Int,
    val content: String,
    val mediaUrl: String? = null,
    val isPreview: Boolean = false
)

@Entity(
    tableName = "enrollments",
    primaryKeys = ["userId", "courseId"],
    indices = [Index("courseId")]
)
data class EnrollmentEntity(
    val userId: String,
    val courseId: String,
    val status: String = "ACTIVE",
    val progress: Float = 0f,
    val completedLessonIds: String = "",
    val lastLessonId: String? = null,
    val enrolledAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(tableName = "payments", indices = [Index("userId"), Index("courseId"), Index("schoolId")])
data class PaymentEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val userId: String,
    val courseId: String,
    val amountCents: Int,
    val status: String,
    val method: String,
    val couponCode: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_questions", indices = [Index("lessonId")])
data class QuizQuestionEntity(
    @PrimaryKey val id: String,
    val lessonId: String,
    val prompt: String,
    val options: String,
    val correctIndex: Int,
    val explanation: String
)

@Entity(tableName = "flashcards", indices = [Index("courseId")])
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val front: String,
    val back: String,
    val difficulty: Int = 1,
    val nextReviewAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes", indices = [Index("userId"), Index("courseId")])
data class NoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val courseId: String?,
    val lessonId: String?,
    val title: String,
    val body: String,
    val tags: String = "",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "certificates", indices = [Index("userId"), Index("courseId")])
data class CertificateEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val courseId: String,
    val code: String,
    val issuedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications", indices = [Index("userId")])
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val read: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
