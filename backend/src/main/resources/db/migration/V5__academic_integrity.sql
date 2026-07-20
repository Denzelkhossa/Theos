-- Prevent duplicate legal diary entries for the same teacher, subject, class and date.
CREATE UNIQUE INDEX IF NOT EXISTS uq_class_diary_daily_entry
ON class_diary_entries(tenant_id, class_id, subject_id, teacher_user_id, entry_date);

-- Speeds the mobile/web class roster and authorization checks.
CREATE INDEX IF NOT EXISTS idx_enrollments_active_class
ON enrollments(tenant_id, class_id, status, student_id);

CREATE INDEX IF NOT EXISTS idx_teacher_assignments_active
ON teacher_assignments(tenant_id, teacher_user_id, class_id, subject_id);
