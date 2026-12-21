package com.soa.course_service.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilsTest {

    private JwtUtils jwtUtils;
    private static final String SECRET = "course-service-unit-test-secret-key-at-least-32-bytes";

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", SECRET);
    }

    private String createToken(String email, Long id, List<String> roles, long ttlMs) {
        return Jwts.builder()
                .setSubject(email)
                .claim("id", id)
                .claim("roles", roles)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ttlMs))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }

    @Test
    void validToken_extractsEmailIdAndRoles() {
        String token = createToken("teacher@test.com", 77L, List.of("ROLE_TEACHER"), 60_000);

        assertTrue(jwtUtils.validateJwtToken(token));
        assertEquals("teacher@test.com", jwtUtils.getEmailFromJwtToken(token));
        assertEquals(77L, jwtUtils.getIdFromJwtToken(token));
        assertEquals(List.of("ROLE_TEACHER"), jwtUtils.getRolesFromJwtToken(token));
    }

    @Test
    void expiredOrInvalidToken_returnsFalse() {
        String expired = createToken("old@test.com", 1L, List.of("ROLE_STUDENT"), -5_000);
        assertFalse(jwtUtils.validateJwtToken(expired));
        assertFalse(jwtUtils.validateJwtToken("invalid.jwt.token"));
        assertNull(jwtUtils.getIdFromJwtToken("invalid.jwt.token"));
    }
}
