package com.soa.user_service.util;

import com.soa.user_service.security.services.UserDetailsImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilsTest {

    private JwtUtils jwtUtils;
    private static final String SECRET = "super-secret-key-for-unit-testing-jwt-utils-at-least-32-chars";

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", 60_000);
    }

    @Test
    void generateAndValidateToken_success() {
        UserDetailsImpl principal = new UserDetailsImpl(
                42L,
                "alice@test.com",
                "encoded",
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        String token = jwtUtils.generateJwtToken(auth);

        assertNotNull(token);
        assertTrue(jwtUtils.validateJwtToken(token));
        assertEquals("alice@test.com", jwtUtils.getEmailFromJwtToken(token));
    }

    @Test
    void validateJwtToken_expiredToken_returnsFalse() {
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", -10_000);
        UserDetailsImpl principal = new UserDetailsImpl(
                1L, "expired@test.com", "pass", List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        String expiredToken = jwtUtils.generateJwtToken(auth);

        assertFalse(jwtUtils.validateJwtToken(expiredToken));
    }

    @Test
    void validateJwtToken_malformedOrEmpty_returnsFalse() {
        assertFalse(jwtUtils.validateJwtToken("not-a-jwt-token"));
        assertFalse(jwtUtils.validateJwtToken(""));
        assertFalse(jwtUtils.validateJwtToken(null));
    }
}
