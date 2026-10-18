package com.course.c202312010708.coursedesign.utils;

/**
 * 不校验 JWT 的路径（Ant 风格，相对 servlet path）。
 */
public final class JwtPublicPaths {

    private JwtPublicPaths() {
    }

    public static final String[] PATTERNS = {
            "/logincommit1",
            "/logincommit2",
            "/register",
            "/avatars/**",
            "/upload/**",
            "/img/**",
            "/error"
    };
}
