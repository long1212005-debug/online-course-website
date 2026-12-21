package com.soa.enrollment_service.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilsTest {

    private JwtUtils jwtUtils;
    private static final String SECRET = "enrollment-service-unit-test-secret-key-at-least-32-chars";

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", SECRET);
    }

    @Test
    void validToken_validatesAndParsesClaims() {
        String token = Jwts.builder()
                .setSubject("student@test.com")
                .claim("roles", List.of("ROLE_STUDENT"))
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes()), SignatureAlgorithm.HS256)
                .compact();

        assertTrue(jwtUtils.validateJwtToken(token));
        assertEquals("student@test.com", jwtUtils.getEmailFromJwtToken(token));
        assertEquals(List.of("ROLE_STUDENT"), jwtUtils.getRolesFromJwtToken(token));
    }

    @Test
    void invalidToken_returnsFalse() {
        assertFalse(jwtUtils.validateJwtToken("corrupted.token"));
    }
}
