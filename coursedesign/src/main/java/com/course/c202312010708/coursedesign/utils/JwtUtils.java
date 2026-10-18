package com.course.c202312010708.coursedesign.utils;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 签发与解析（密钥长度须满足 HS256 要求）。
 */
@Component
public class JwtUtils {

    private static final String CLAIM_USERNAME = "username";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_USER_ID = "userId";

    private String secret;
    private long expirationMs;

    @Value("${jwt.secret:change-me-32-byte-secret}")
    public void setSecret(String secret) {
        this.secret = secret;
    }

    @Value("${jwt.expiration-ms:7200000}")
    public void setExpirationMs(long expirationMs) {
        this.expirationMs = expirationMs;
    }

    private SecretKey secretKey() {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(bytes, 0, padded, 0, Math.min(bytes.length, 32));
            for (int i = bytes.length; i < 32; i++) {
                padded[i] = (byte) i;
            }
            bytes = padded;
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public String generateToken(String username, String role, Integer userId) {
        Date issuedAt = new Date();
        Date exp = new Date(issuedAt.getTime() + expirationMs);

        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_USERNAME, username);
        claims.put(CLAIM_ROLE, role != null ? role : "用户");
        if (userId != null) {
            claims.put(CLAIM_USER_ID, userId);
        }

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(issuedAt)
                .setExpiration(exp)
                .signWith(secretKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * @return null 表示合法；否则为错误说明
     */
    public String validateToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return "token不能为空";
        }
        try {
            Jwts.parserBuilder()
                    .setSigningKey(secretKey())
                    .build()
                    .parseClaimsJws(token);
            return null;
        } catch (ExpiredJwtException e) {
            return "token已过期，请重新登录";
        } catch (JwtException e) {
            return "token无效";
        }
    }

    public String getUsernameFromToken(String token) {
        try {
            Claims claims = parseClaims(token);
            return claims.get(CLAIM_USERNAME, String.class);
        } catch (Exception e) {
            return null;
        }
    }

    public String getRoleFromToken(String token) {
        try {
            Claims claims = parseClaims(token);
            return claims.get(CLAIM_ROLE, String.class);
        } catch (Exception e) {
            return null;
        }
    }

    public Integer getUserIdFromToken(String token) {
        try {
            Claims claims = parseClaims(token);
            Object v = claims.get(CLAIM_USER_ID);
            if (v == null) {
                return null;
            }
            if (v instanceof Number) {
                return ((Number) v).intValue();
            }
            return Integer.parseInt(v.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
