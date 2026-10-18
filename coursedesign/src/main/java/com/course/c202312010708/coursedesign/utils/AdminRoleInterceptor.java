package com.course.c202312010708.coursedesign.utils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.PrintWriter;

/**
 * 管理员接口二次校验（JWT 已由 {@link JwtInterceptor} 处理）。
 */
@Component
public class AdminRoleInterceptor implements HandlerInterceptor {

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getServletPath();
        if (path == null || path.isEmpty()) {
            path = "/";
        }

        if (!matchesAny(path, AdminApiPaths.PATTERNS)) {
            return true;
        }

        String role = (String) request.getAttribute(JwtInterceptor.ATTR_ROLE);
        if (!RoleConstants.isAdminRole(role)) {
            writeJson(response, 403, "需要管理员权限");
            return false;
        }
        return true;
    }

    private boolean matchesAny(String path, String[] patterns) {
        for (String p : patterns) {
            if (pathMatcher.match(p, path)) {
                return true;
            }
        }
        return false;
    }

    private void writeJson(HttpServletResponse response, int httpStatus, String msg) throws Exception {
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(httpStatus);
        PrintWriter out = response.getWriter();
        out.write("{\"code\":" + httpStatus + ",\"msg\":\"" + escapeJson(msg) + "\"}");
        out.flush();
        out.close();
    }

    private static String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
