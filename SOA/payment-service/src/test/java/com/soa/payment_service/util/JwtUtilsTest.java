package com.soa.payment_service.util;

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
    private static final String SECRET = "payment-service-unit-test-secret-key-at-least-32-chars";

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", SECRET);
    }

    @Test
    void validToken_extractsUserIdEmailAndRoles() {
        String token = Jwts.builder()
                .setSubject("teacher@test.com")
                .claim("id", 88L)
                .claim("roles", List.of("ROLE_TEACHER"))
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();

        assertTrue(jwtUtils.validateJwtToken(token));
        assertEquals(88L, jwtUtils.getUserIdFromJwtToken(token));
        assertEquals("teacher@test.com", jwtUtils.getUserEmailFromJwtToken(token));
        assertEquals(List.of("ROLE_TEACHER"), jwtUtils.getUserRolesFromJwtToken(token));
    }

    @Test
    void invalidToken_returnsFalseAndNullUserId() {
        assertFalse(jwtUtils.validateJwtToken("bad-token"));
        assertNull(jwtUtils.getUserIdFromJwtToken("bad-token"));
    }
}
