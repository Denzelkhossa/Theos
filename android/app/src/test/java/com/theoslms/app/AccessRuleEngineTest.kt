package com.theoslms.app

import com.theoslms.app.core.model.UserRole
import com.theoslms.app.core.security.AccessRuleEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessRuleEngineTest {
    @Test fun studentCannotManageSchool() {
        assertFalse(AccessRuleEngine.can(UserRole.STUDENT, AccessRuleEngine.Permission.MANAGE_SCHOOL))
    }

    @Test fun ownerCanManageSchool() {
        assertTrue(AccessRuleEngine.can(UserRole.SCHOOL_OWNER, AccessRuleEngine.Permission.MANAGE_SCHOOL))
    }

    @Test fun superAdminCanManagePlatform() {
        assertTrue(AccessRuleEngine.can(UserRole.SUPER_ADMIN, AccessRuleEngine.Permission.MANAGE_PLATFORM))
    }
}
