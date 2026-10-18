package com.course.c202312010708.coursedesign.utils;

/**
 * 与库中 user.role 字段取值对齐的管理员判断。
 */
public final class RoleConstants {

    private RoleConstants() {
    }

    public static boolean isAdminRole(String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        return "管理员".equals(role) || "超级管理员".equals(role);
    }
}
