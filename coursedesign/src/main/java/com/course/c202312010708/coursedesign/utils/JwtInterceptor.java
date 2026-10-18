package com.course.c202312010708.coursedesign.utils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.PrintWriter;

/**
 * JWT 校验：通过后写入 request 属性供后续使用。
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    public static final String ATTR_USERNAME = "jwtUsername";
    public static final String ATTR_ROLE = "jwtRole";
    public static final String ATTR_USER_ID = "jwtUserId";

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Autowired
    private JwtUtils jwtUtils;

    /**
     * 与 Node server.js 调用 Spring 时请求头 X-Node-Service-Key 一致；未配置时不启用该放行逻辑。
     */
    @Value("${app.node-service-key:}")
    private String nodeServiceKey;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getServletPath();
        if (path == null || path.isEmpty()) {
            path = "/";
        }

        if (matchesAny(path, JwtPublicPaths.PATTERNS)) {
            return true;
        }

        if (allowTrustedNodeService(request, path)) {
            request.setAttribute(ATTR_USERNAME, "node-service");
            request.setAttribute(ATTR_ROLE, "普通用户");
            request.setAttribute(ATTR_USER_ID, 0);
            return true;
        }

        String token = getTokenFromRequest(request);
        String err = jwtUtils.validateToken(token);
        if (err != null) {
            writeJson(response, 401, err);
            return false;
        }

        String username = jwtUtils.getUsernameFromToken(token);
        String role = jwtUtils.getRoleFromToken(token);
        Integer userId = jwtUtils.getUserIdFromToken(token);

        request.setAttribute(ATTR_USERNAME, username);
        request.setAttribute(ATTR_ROLE, role);
        request.setAttribute(ATTR_USER_ID, userId);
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

    /**
     * 仅允许 Node 服务端以共享密钥调用「画像回写」接口，避免把 /updateUserAndPortrait 完全公开。
     */
    private boolean allowTrustedNodeService(HttpServletRequest request, String path) {
        if (!StringUtils.hasText(nodeServiceKey)) {
            return false;
        }
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        if (!pathMatcher.match("/updateUserAndPortrait", path)) {
            return false;
        }
        String key = request.getHeader("X-Node-Service-Key");
        if (!StringUtils.hasText(key)) {
            key = request.getHeader("x-node-service-key");
        }
        return nodeServiceKey.equals(key);
    }

    private String getTokenFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token == null) {
            token = request.getHeader("authorization");
        }
        if (token == null) {
            token = request.getHeader("token");
        }
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        return token;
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
