package com.theoslms.app

import com.theoslms.app.core.model.UserRole
import com.theoslms.app.core.security.AccessRuleEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SchoolOperationsSecurityTest {
    @Test fun studentCannotManageSchoolOperations() {
        assertFalse(AccessRuleEngine.can(UserRole.STUDENT, AccessRuleEngine.Permission.MANAGE_ADMISSIONS))
        assertFalse(AccessRuleEngine.can(UserRole.STUDENT, AccessRuleEngine.Permission.MANAGE_TUITION))
        assertFalse(AccessRuleEngine.can(UserRole.STUDENT, AccessRuleEngine.Permission.MANAGE_ATTENDANCE))
    }

    @Test fun teacherCanManageAcademicOperationsButNotTuition() {
        assertTrue(AccessRuleEngine.can(UserRole.TEACHER, AccessRuleEngine.Permission.MANAGE_ATTENDANCE))
        assertTrue(AccessRuleEngine.can(UserRole.TEACHER, AccessRuleEngine.Permission.MANAGE_GRADES))
        assertTrue(AccessRuleEngine.can(UserRole.TEACHER, AccessRuleEngine.Permission.MANAGE_VIDEO))
        assertFalse(AccessRuleEngine.can(UserRole.TEACHER, AccessRuleEngine.Permission.MANAGE_TUITION))
    }

    @Test fun financeCanManageTuitionButNotGrades() {
        assertTrue(AccessRuleEngine.can(UserRole.FINANCE, AccessRuleEngine.Permission.MANAGE_TUITION))
        assertFalse(AccessRuleEngine.can(UserRole.FINANCE, AccessRuleEngine.Permission.MANAGE_GRADES))
    }
}
