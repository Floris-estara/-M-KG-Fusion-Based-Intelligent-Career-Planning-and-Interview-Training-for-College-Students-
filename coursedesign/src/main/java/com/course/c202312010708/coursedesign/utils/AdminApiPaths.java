package com.course.c202312010708.coursedesign.utils;

/**
 * 需要「管理员」角色的接口（JWT 校验通过后二次校验）。
 */
public final class AdminApiPaths {

    private AdminApiPaths() {
    }

    public static final String[] PATTERNS = {
            "/admin/**",
            "/userlistbypage",
            "/userlist",
            "/userlistbyname",
            "/selectDetail",
            "/selectDetailbyname",
            "/adduser",
            "/deleteuserbyid",
            "/addUser",
            "/deleteUser",
            "/updateUser",
            "/getUserById",
            "/getUserList",
            "/batchDeleteUsers",
            "/toggleUserStatus",
            "/initUserStatus",
            "/deleteUserPortrait",
            "/userdetailbyid",
            "/interview/listByPage",
            "/interview/batchDelete",
            "/interview/delete",
            "/interview/getInterviewStats"
    };
}
