package com.igraded.security;

import com.igraded.user.Role;

public final class Permissions {

    private Permissions() {
    }

    public static boolean isStaff(Role role) {
        return role == Role.ADMIN || role == Role.SUPER_ADMIN;
    }

    public static boolean canPostTo(Role role, Long actorDepartmentId, Long targetDepartmentId) {
        if (role == Role.SUPER_ADMIN) {
            return true;
        }
        if (role == Role.ADMIN) {
            return targetDepartmentId == null
                    || (actorDepartmentId != null && actorDepartmentId.equals(targetDepartmentId));
        }
        return false;
    }

    public static boolean canManageAnnouncement(Role role, Long actorId, Long actorDepartmentId,
                                                Long announcementDepartmentId, Long announcementCreatedBy) {
        if (role == Role.SUPER_ADMIN) {
            return true;
        }
        if (role == Role.ADMIN) {
            boolean wroteIt = announcementCreatedBy != null && announcementCreatedBy.equals(actorId);
            boolean itsForMyDepartment = announcementDepartmentId != null
                    && announcementDepartmentId.equals(actorDepartmentId);
            return wroteIt || itsForMyDepartment;
        }
        return false;
    }

    public static boolean canSeeAnnouncement(Long userDepartmentId, Long announcementDepartmentId) {
        return announcementDepartmentId == null || announcementDepartmentId.equals(userDepartmentId);
    }

    public static boolean canAssignToAll(Role role) {
        return role == Role.SUPER_ADMIN;
    }

    public static boolean canAssignToDepartment(Role role, Long actorDepartmentId, Long targetDepartmentId) {
        if (role == Role.SUPER_ADMIN) {
            return true;
        }
        return role == Role.ADMIN && actorDepartmentId != null && actorDepartmentId.equals(targetDepartmentId);
    }

    public static boolean canUnassign(Role role, Long actorId, Long assignedBy) {
        if (role == Role.SUPER_ADMIN) {
            return true;
        }
        return role == Role.ADMIN && assignedBy != null && assignedBy.equals(actorId);
    }

    public static boolean isTeacherLike(Role role) {
        return role == Role.TEACHER || role == Role.ADMIN || role == Role.SUPER_ADMIN;
    }

    public static boolean canCreateSection(Role role) {
        return isStaff(role);
    }

    public static boolean canManageSection(Role role, Long actorId, Long adviserId) {
        if (isStaff(role)) {
            return true;
        }
        return role == Role.TEACHER && actorId != null && actorId.equals(adviserId);
    }

    public static boolean canViewSection(Role role, Long actorId, Long adviserId, boolean teachesIt) {
        return canManageSection(role, actorId, adviserId) || (role == Role.TEACHER && teachesIt);
    }

    public static boolean canAddClass(Role role) {
        return isTeacherLike(role);
    }

    public static boolean canRunAttendance(Role role, Long actorId, Long classTeacherId, Long adviserId) {
        if (isStaff(role)) {
            return true;
        }
        return role == Role.TEACHER && actorId != null
                && (actorId.equals(classTeacherId) || actorId.equals(adviserId));
    }

    public static boolean canScan(Role role) {
        return role == Role.STUDENT;
    }
}
