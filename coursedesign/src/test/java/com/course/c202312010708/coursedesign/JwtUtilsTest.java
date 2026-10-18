package com.course.c202312010708.coursedesign;

import com.course.c202312010708.coursedesign.utils.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JWT 签发与解析的单元测试
 */
class JwtUtilsTest {

    private JwtUtils jwtUtils;

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        jwtUtils.setSecret("test-secret-key-at-least-32-bytes-long!!");
        jwtUtils.setExpirationMs(3600000); // 1 小时
    }

    @Test
    void generateAndValidate_shouldRoundTrip() {
        String token = jwtUtils.generateToken("admin", "管理员", 1);
        assertNotNull(token);
        assertNull(jwtUtils.validateToken(token));               // 合法 token 返回 null
        assertEquals("admin", jwtUtils.getUsernameFromToken(token));
        assertEquals("管理员", jwtUtils.getRoleFromToken(token));
        assertEquals(1, jwtUtils.getUserIdFromToken(token));
    }

    @Test
    void generateToken_shouldDefaultRoleWhenNull() {
        String token = jwtUtils.generateToken("test", null, null);
        assertEquals("用户", jwtUtils.getRoleFromToken(token));
        assertNull(jwtUtils.getUserIdFromToken(token));
    }

    @Test
    void validate_shouldRejectInvalidToken() {
        assertEquals("token不能为空", jwtUtils.validateToken(null));
        assertEquals("token不能为空", jwtUtils.validateToken("  "));
        assertEquals("token无效", jwtUtils.validateToken("not-a-valid-jwt"));
    }

    @Test
    void getClaims_shouldReturnNullForInvalid() {
        assertNull(jwtUtils.getUsernameFromToken("bad-token"));
        assertNull(jwtUtils.getRoleFromToken("bad-token"));
        assertNull(jwtUtils.getUserIdFromToken("bad-token"));
    }
}
