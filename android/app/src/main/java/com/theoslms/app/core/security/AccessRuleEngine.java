package com.theoslms.app.core.security;

import java.util.EnumSet;
import com.theoslms.app.core.model.UserRole;

public final class AccessRuleEngine {
    public enum Permission {
        STUDY_COURSES,
        CREATE_COURSES,
        GRADE_ASSIGNMENTS,
        MANAGE_STUDENTS,
        MANAGE_TEAM,
        VIEW_FINANCE,
        MANAGE_BRANDING,
        MANAGE_SCHOOL,
        MANAGE_PLATFORM,
        MANAGE_ADMISSIONS,
        MANAGE_ATTENDANCE,
        MANAGE_TUITION,
        MANAGE_GRADES,
        MANAGE_VIDEO,
        NOTIFY_GUARDIANS,
        MANAGE_INTEGRATIONS
    }

    private AccessRuleEngine() {}

    public static boolean can(UserRole role, Permission permission) {
        EnumSet<Permission> permissions;
        switch (role) {
            case STUDENT:
                permissions = EnumSet.of(Permission.STUDY_COURSES);
                break;
            case GUARDIAN:
                permissions = EnumSet.of(Permission.STUDY_COURSES);
                break;
            case TEACHER:
                permissions = EnumSet.of(Permission.STUDY_COURSES, Permission.CREATE_COURSES,
                        Permission.GRADE_ASSIGNMENTS, Permission.MANAGE_ATTENDANCE,
                        Permission.MANAGE_GRADES, Permission.MANAGE_VIDEO, Permission.NOTIFY_GUARDIANS);
                break;
            case SECRETARY:
                permissions = EnumSet.of(Permission.MANAGE_STUDENTS, Permission.MANAGE_ADMISSIONS,
                        Permission.MANAGE_ATTENDANCE, Permission.NOTIFY_GUARDIANS);
                break;
            case FINANCE:
                permissions = EnumSet.of(Permission.VIEW_FINANCE, Permission.MANAGE_STUDENTS,
                        Permission.MANAGE_TUITION);
                break;
            case SCHOOL_ADMIN:
                permissions = EnumSet.of(Permission.STUDY_COURSES, Permission.CREATE_COURSES,
                        Permission.GRADE_ASSIGNMENTS, Permission.MANAGE_STUDENTS, Permission.MANAGE_TEAM,
                        Permission.VIEW_FINANCE, Permission.MANAGE_BRANDING, Permission.MANAGE_ADMISSIONS,
                        Permission.MANAGE_ATTENDANCE, Permission.MANAGE_TUITION, Permission.MANAGE_GRADES,
                        Permission.MANAGE_VIDEO, Permission.NOTIFY_GUARDIANS, Permission.MANAGE_INTEGRATIONS);
                break;
            case SCHOOL_OWNER:
                permissions = EnumSet.of(Permission.STUDY_COURSES, Permission.CREATE_COURSES,
                        Permission.GRADE_ASSIGNMENTS, Permission.MANAGE_STUDENTS, Permission.MANAGE_TEAM,
                        Permission.VIEW_FINANCE, Permission.MANAGE_BRANDING, Permission.MANAGE_SCHOOL,
                        Permission.MANAGE_ADMISSIONS, Permission.MANAGE_ATTENDANCE, Permission.MANAGE_TUITION,
                        Permission.MANAGE_GRADES, Permission.MANAGE_VIDEO, Permission.NOTIFY_GUARDIANS,
                        Permission.MANAGE_INTEGRATIONS);
                break;
            case SUPER_ADMIN:
                permissions = EnumSet.allOf(Permission.class);
                break;
            default:
                permissions = EnumSet.noneOf(Permission.class);
        }
        return permissions.contains(permission);
    }
}
