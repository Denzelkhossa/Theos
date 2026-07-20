package com.theoslms.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SchoolEntity::class,
        UserEntity::class,
        CourseEntity::class,
        ModuleEntity::class,
        LessonEntity::class,
        EnrollmentEntity::class,
        PaymentEntity::class,
        QuizQuestionEntity::class,
        FlashcardEntity::class,
        NoteEntity::class,
        CertificateEntity::class,
        NotificationEntity::class,
        GuardianEntity::class,
        AdmissionApplicationEntity::class,
        ClassGroupEntity::class,
        ClassMembershipEntity::class,
        AttendanceSessionEntity::class,
        AttendanceRecordEntity::class,
        TuitionPlanEntity::class,
        InvoiceEntity::class,
        SchoolCouponEntity::class,
        GradeEntity::class,
        ParentNotificationEntity::class,
        VideoAssetEntity::class,
        CourseResourceEntity::class,
        IntegrationConfigEntity::class,
        VideoWatchProgressEntity::class,
        SyncQueueEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class TheosDatabase : RoomDatabase() {
    abstract fun dao(): TheosDao

    companion object {
        @Volatile private var INSTANCE: TheosDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS guardians (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, studentUserId TEXT, name TEXT NOT NULL, email TEXT NOT NULL, phone TEXT NOT NULL, relationship TEXT NOT NULL, address TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_guardians_schoolId ON guardians(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_guardians_studentUserId ON guardians(studentUserId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS admission_applications (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, applicantName TEXT NOT NULL, email TEXT NOT NULL, phone TEXT NOT NULL, birthDate TEXT NOT NULL, guardianId TEXT, courseId TEXT NOT NULL, status TEXT NOT NULL, notes TEXT NOT NULL, submittedAt INTEGER NOT NULL, reviewedAt INTEGER, reviewedBy TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admission_applications_schoolId ON admission_applications(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admission_applications_courseId ON admission_applications(courseId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admission_applications_email ON admission_applications(email)")
                db.execSQL("CREATE TABLE IF NOT EXISTS class_groups (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, courseId TEXT NOT NULL, teacherId TEXT NOT NULL, name TEXT NOT NULL, term TEXT NOT NULL, startDate TEXT NOT NULL, endDate TEXT NOT NULL, capacity INTEGER NOT NULL, status TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_class_groups_schoolId ON class_groups(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_class_groups_courseId ON class_groups(courseId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_class_groups_teacherId ON class_groups(teacherId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS class_memberships (classId TEXT NOT NULL, studentId TEXT NOT NULL, status TEXT NOT NULL, enrolledAt INTEGER NOT NULL, PRIMARY KEY(classId, studentId))")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_class_memberships_studentId ON class_memberships(studentId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS attendance_sessions (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, classId TEXT NOT NULL, lessonId TEXT, date TEXT NOT NULL, openedBy TEXT NOT NULL, status TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_attendance_sessions_schoolId ON attendance_sessions(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_attendance_sessions_classId ON attendance_sessions(classId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_attendance_sessions_date ON attendance_sessions(date)")
                db.execSQL("CREATE TABLE IF NOT EXISTS attendance_records (sessionId TEXT NOT NULL, studentId TEXT NOT NULL, status TEXT NOT NULL, note TEXT NOT NULL, markedAt INTEGER NOT NULL, PRIMARY KEY(sessionId, studentId))")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_attendance_records_studentId ON attendance_records(studentId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS tuition_plans (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, name TEXT NOT NULL, billingCycle TEXT NOT NULL, amountCents INTEGER NOT NULL, installments INTEGER NOT NULL, annualDiscountPercent INTEGER NOT NULL, active INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tuition_plans_schoolId ON tuition_plans(schoolId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS invoices (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, userId TEXT NOT NULL, courseId TEXT NOT NULL, planId TEXT, number TEXT NOT NULL, description TEXT NOT NULL, amountCents INTEGER NOT NULL, dueAt INTEGER NOT NULL, status TEXT NOT NULL, paidAt INTEGER, paymentId TEXT, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_invoices_schoolId ON invoices(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_invoices_userId ON invoices(userId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_invoices_courseId ON invoices(courseId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_invoices_status ON invoices(status)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_invoices_number ON invoices(number)")
                db.execSQL("CREATE TABLE IF NOT EXISTS school_coupons (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, code TEXT NOT NULL, discountType TEXT NOT NULL, value INTEGER NOT NULL, validUntil INTEGER NOT NULL, maxUses INTEGER NOT NULL, usedCount INTEGER NOT NULL, active INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_school_coupons_schoolId ON school_coupons(schoolId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_school_coupons_schoolId_code ON school_coupons(schoolId, code)")
                db.execSQL("CREATE TABLE IF NOT EXISTS grades (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, classId TEXT NOT NULL, studentId TEXT NOT NULL, assessmentName TEXT NOT NULL, score REAL NOT NULL, maxScore REAL NOT NULL, weight REAL NOT NULL, term TEXT NOT NULL, feedback TEXT NOT NULL, createdBy TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_grades_schoolId ON grades(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_grades_classId ON grades(classId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_grades_studentId ON grades(studentId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS parent_notifications (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, guardianId TEXT, studentId TEXT NOT NULL, title TEXT NOT NULL, message TEXT NOT NULL, channel TEXT NOT NULL, status TEXT NOT NULL, createdAt INTEGER NOT NULL, sentAt INTEGER)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_parent_notifications_schoolId ON parent_notifications(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_parent_notifications_studentId ON parent_notifications(studentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_parent_notifications_guardianId ON parent_notifications(guardianId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS video_assets (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, courseId TEXT NOT NULL, lessonId TEXT, teacherId TEXT NOT NULL, title TEXT NOT NULL, sourceType TEXT NOT NULL, sourceUrl TEXT NOT NULL, status TEXT NOT NULL, durationSeconds INTEGER NOT NULL, sizeBytes INTEGER NOT NULL, progressPercent INTEGER NOT NULL, captionsUrl TEXT, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_video_assets_schoolId ON video_assets(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_video_assets_courseId ON video_assets(courseId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_video_assets_lessonId ON video_assets(lessonId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_video_assets_teacherId ON video_assets(teacherId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS course_resources (id TEXT NOT NULL PRIMARY KEY, lessonId TEXT NOT NULL, title TEXT NOT NULL, type TEXT NOT NULL, uri TEXT NOT NULL, sizeBytes INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_course_resources_lessonId ON course_resources(lessonId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS integration_configs (id TEXT NOT NULL PRIMARY KEY, schoolId TEXT NOT NULL, provider TEXT NOT NULL, category TEXT NOT NULL, enabled INTEGER NOT NULL, credentialHint TEXT NOT NULL, status TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_integration_configs_schoolId ON integration_configs(schoolId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_integration_configs_schoolId_provider ON integration_configs(schoolId, provider)")
                db.execSQL("CREATE TABLE IF NOT EXISTS video_watch_progress (videoId TEXT NOT NULL, userId TEXT NOT NULL, schoolId TEXT NOT NULL, watchedSeconds INTEGER NOT NULL, totalSeconds INTEGER NOT NULL, lastPositionSeconds INTEGER NOT NULL, completed INTEGER NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(videoId, userId))")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_video_watch_progress_schoolId ON video_watch_progress(schoolId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_video_watch_progress_userId ON video_watch_progress(userId)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS sync_queue (id TEXT NOT NULL PRIMARY KEY, tenantId TEXT NOT NULL, entityType TEXT NOT NULL, entityId TEXT NOT NULL, operation TEXT NOT NULL, payloadJson TEXT NOT NULL, status TEXT NOT NULL, attemptCount INTEGER NOT NULL, lastError TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_queue_tenantId ON sync_queue(tenantId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_queue_status ON sync_queue(status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_queue_createdAt ON sync_queue(createdAt)")
            }
        }

        fun get(context: Context): TheosDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                TheosDatabase::class.java,
                "theos.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
        }
    }
}
