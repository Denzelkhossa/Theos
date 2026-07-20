package com.theoslms.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TheosDao {
    @Query("SELECT COUNT(*) FROM schools")
    suspend fun schoolCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchools(items: List<SchoolEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(items: List<UserEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(items: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModules(items: List<ModuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(items: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnrollments(items: List<EnrollmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(items: List<PaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(items: List<QuizQuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(items: List<FlashcardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(items: List<NoteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificates(items: List<CertificateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(items: List<NotificationEntity>)

    @Query("SELECT * FROM users WHERE lower(email) = lower(:email) LIMIT 1")
    suspend fun userByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun userById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE schoolId = :schoolId ORDER BY name")
    fun usersBySchool(schoolId: String): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun allUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM schools WHERE id = :id LIMIT 1")
    fun school(id: String): Flow<SchoolEntity?>

    @Query("SELECT * FROM schools WHERE id = :id LIMIT 1")
    suspend fun schoolSnapshot(id: String): SchoolEntity?

    @Query("SELECT * FROM schools ORDER BY name")
    fun schools(): Flow<List<SchoolEntity>>


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourse(item: CourseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchool(item: SchoolEntity)

    @Query("SELECT * FROM courses WHERE status = 'PUBLISHED' ORDER BY featured DESC, title")
    fun publishedCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE schoolId = :schoolId ORDER BY title")
    fun coursesBySchool(schoolId: String): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE id = :id LIMIT 1")
    fun course(id: String): Flow<CourseEntity?>

    @Query("SELECT * FROM modules WHERE courseId = :courseId ORDER BY position")
    fun modules(courseId: String): Flow<List<ModuleEntity>>

    @Query("SELECT * FROM lessons WHERE courseId = :courseId ORDER BY moduleId, position")
    fun lessons(courseId: String): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
    fun lesson(id: String): Flow<LessonEntity?>

    @Query("SELECT * FROM enrollments WHERE userId = :userId ORDER BY enrolledAt DESC")
    fun enrollments(userId: String): Flow<List<EnrollmentEntity>>

    @Query("SELECT * FROM enrollments WHERE userId = :userId AND courseId = :courseId LIMIT 1")
    suspend fun enrollment(userId: String, courseId: String): EnrollmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnrollment(item: EnrollmentEntity)

    @Query("SELECT * FROM payments WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun paymentsBySchool(schoolId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY createdAt DESC")
    fun allPayments(): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(item: PaymentEntity)

    @Query("SELECT * FROM quiz_questions WHERE lessonId = :lessonId")
    fun questions(lessonId: String): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM flashcards WHERE courseId = :courseId ORDER BY nextReviewAt")
    fun flashcards(courseId: String): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM notes WHERE userId = :userId ORDER BY pinned DESC, updatedAt DESC")
    fun notes(userId: String): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id AND userId = :userId")
    suspend fun deleteNote(id: String, userId: String)

    @Query("SELECT * FROM certificates WHERE userId = :userId ORDER BY issuedAt DESC")
    fun certificates(userId: String): Flow<List<CertificateEntity>>

    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun notifications(userId: String): Flow<List<NotificationEntity>>

    @Query("UPDATE notifications SET read = 1 WHERE id = :id AND userId = :userId")
    suspend fun markNotificationRead(id: String, userId: String)

    @Transaction
    suspend fun seed(
        schools: List<SchoolEntity>,
        users: List<UserEntity>,
        courses: List<CourseEntity>,
        modules: List<ModuleEntity>,
        lessons: List<LessonEntity>,
        enrollments: List<EnrollmentEntity>,
        payments: List<PaymentEntity>,
        questions: List<QuizQuestionEntity>,
        flashcards: List<FlashcardEntity>,
        notes: List<NoteEntity>,
        certificates: List<CertificateEntity>,
        notifications: List<NotificationEntity>
    ) {
        insertSchools(schools)
        insertUsers(users)
        insertCourses(courses)
        insertModules(modules)
        insertLessons(lessons)
        insertEnrollments(enrollments)
        insertPayments(payments)
        insertQuestions(questions)
        insertFlashcards(flashcards)
        insertNotes(notes)
        insertCertificates(certificates)
        insertNotifications(notifications)
    }

    // Operações escolares: admissões, mensalidades, turmas, presença, notas e conteúdos.
    @Query("SELECT COUNT(*) FROM admission_applications")
    suspend fun operationSeedCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGuardians(items: List<GuardianEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdmissionApplications(items: List<AdmissionApplicationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassGroups(items: List<ClassGroupEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassMemberships(items: List<ClassMembershipEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceSessions(items: List<AttendanceSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceRecords(items: List<AttendanceRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTuitionPlans(items: List<TuitionPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(items: List<InvoiceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchoolCoupons(items: List<SchoolCouponEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrades(items: List<GradeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParentNotifications(items: List<ParentNotificationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideoAssets(items: List<VideoAssetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourseResources(items: List<CourseResourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntegrationConfigs(items: List<IntegrationConfigEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideoWatchProgress(items: List<VideoWatchProgressEntity>)

    @Query("SELECT * FROM guardians WHERE schoolId = :schoolId ORDER BY name")
    fun guardiansBySchool(schoolId: String): Flow<List<GuardianEntity>>

    @Query("SELECT * FROM guardians WHERE id = :id LIMIT 1")
    suspend fun guardianById(id: String): GuardianEntity?

    @Query("SELECT * FROM admission_applications WHERE schoolId = :schoolId ORDER BY submittedAt DESC")
    fun admissionApplications(schoolId: String): Flow<List<AdmissionApplicationEntity>>

    @Query("SELECT * FROM admission_applications WHERE id = :id LIMIT 1")
    suspend fun admissionApplication(id: String): AdmissionApplicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdmissionApplication(item: AdmissionApplicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGuardian(item: GuardianEntity)

    @Query("SELECT * FROM class_groups WHERE schoolId = :schoolId ORDER BY startDate DESC, name")
    fun classGroups(schoolId: String): Flow<List<ClassGroupEntity>>

    @Query("SELECT * FROM class_groups WHERE id = :id LIMIT 1")
    suspend fun classGroup(id: String): ClassGroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassGroup(item: ClassGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassMembership(item: ClassMembershipEntity)

    @Query("SELECT * FROM class_memberships WHERE classId = :classId ORDER BY enrolledAt")
    fun classMembers(classId: String): Flow<List<ClassMembershipEntity>>

    @Query("SELECT * FROM attendance_sessions WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun attendanceSessions(schoolId: String): Flow<List<AttendanceSessionEntity>>

    @Query("SELECT * FROM attendance_sessions WHERE id = :id LIMIT 1")
    suspend fun attendanceSession(id: String): AttendanceSessionEntity?

    @Query("SELECT r.* FROM attendance_records r INNER JOIN attendance_sessions s ON s.id = r.sessionId WHERE s.schoolId = :schoolId ORDER BY r.markedAt DESC")
    fun attendanceRecordsBySchool(schoolId: String): Flow<List<AttendanceRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceSession(item: AttendanceSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceRecord(item: AttendanceRecordEntity)

    @Query("SELECT * FROM tuition_plans WHERE schoolId = :schoolId ORDER BY active DESC, amountCents")
    fun tuitionPlans(schoolId: String): Flow<List<TuitionPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTuitionPlan(item: TuitionPlanEntity)

    @Query("SELECT * FROM invoices WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun invoicesBySchool(schoolId: String): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun invoice(id: String): InvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(item: InvoiceEntity)

    @Query("SELECT * FROM school_coupons WHERE schoolId = :schoolId ORDER BY active DESC, code")
    fun schoolCoupons(schoolId: String): Flow<List<SchoolCouponEntity>>

    @Query("SELECT * FROM school_coupons WHERE schoolId = :schoolId AND upper(code) = upper(:code) LIMIT 1")
    suspend fun schoolCouponByCode(schoolId: String, code: String): SchoolCouponEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchoolCoupon(item: SchoolCouponEntity)

    @Query("SELECT * FROM grades WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun gradesBySchool(schoolId: String): Flow<List<GradeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGrade(item: GradeEntity)

    @Query("SELECT * FROM parent_notifications WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun parentNotifications(schoolId: String): Flow<List<ParentNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParentNotification(item: ParentNotificationEntity)

    @Query("SELECT * FROM video_assets WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun videoAssets(schoolId: String): Flow<List<VideoAssetEntity>>

    @Query("SELECT * FROM video_assets WHERE id = :id LIMIT 1")
    suspend fun videoAsset(id: String): VideoAssetEntity?

    @Query("SELECT * FROM video_assets WHERE lessonId = :lessonId LIMIT 1")
    suspend fun videoAssetByLesson(lessonId: String): VideoAssetEntity?

    @Query("SELECT * FROM video_watch_progress WHERE schoolId = :schoolId ORDER BY updatedAt DESC")
    fun videoWatchProgress(schoolId: String): Flow<List<VideoWatchProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideoWatchProgress(item: VideoWatchProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideoAsset(item: VideoAssetEntity)

    @Query("SELECT * FROM integration_configs WHERE schoolId = :schoolId ORDER BY category, provider")
    fun integrationConfigs(schoolId: String): Flow<List<IntegrationConfigEntity>>

    @Query("SELECT * FROM integration_configs WHERE id = :id LIMIT 1")
    suspend fun integrationConfig(id: String): IntegrationConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntegrationConfig(item: IntegrationConfigEntity)

    @Transaction
    suspend fun seedSchoolOperations(
        guardians: List<GuardianEntity>,
        applications: List<AdmissionApplicationEntity>,
        classes: List<ClassGroupEntity>,
        memberships: List<ClassMembershipEntity>,
        sessions: List<AttendanceSessionEntity>,
        attendance: List<AttendanceRecordEntity>,
        tuitionPlans: List<TuitionPlanEntity>,
        invoices: List<InvoiceEntity>,
        coupons: List<SchoolCouponEntity>,
        grades: List<GradeEntity>,
        parentNotifications: List<ParentNotificationEntity>,
        videos: List<VideoAssetEntity>,
        resources: List<CourseResourceEntity>,
        integrations: List<IntegrationConfigEntity>,
        videoProgress: List<VideoWatchProgressEntity>
    ) {
        insertGuardians(guardians)
        insertAdmissionApplications(applications)
        insertClassGroups(classes)
        insertClassMemberships(memberships)
        insertAttendanceSessions(sessions)
        insertAttendanceRecords(attendance)
        insertTuitionPlans(tuitionPlans)
        insertInvoices(invoices)
        insertSchoolCoupons(coupons)
        insertGrades(grades)
        insertParentNotifications(parentNotifications)
        insertVideoAssets(videos)
        insertCourseResources(resources)
        insertIntegrationConfigs(integrations)
        insertVideoWatchProgress(videoProgress)
    }


    @Query("SELECT * FROM sync_queue WHERE status IN ('PENDING', 'FAILED') AND attemptCount < :maxAttempts ORDER BY createdAt LIMIT :limit")
    suspend fun pendingSyncOperations(limit: Int = 50, maxAttempts: Int = 8): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncOperation(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = :status, attemptCount = :attemptCount, lastError = :lastError, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSyncOperationStatus(
        id: String,
        status: String,
        attemptCount: Int,
        lastError: String?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM sync_queue WHERE status = 'SYNCED' AND updatedAt < :olderThan")
    suspend fun purgeSyncedOperations(olderThan: Long)

}
