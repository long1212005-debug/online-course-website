package com.soa.user_service.exception;

import com.soa.user_service.dto.RestResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleBadRequestException_returns400() {
        ResponseEntity<RestResponse<Object>> res = handler.handleBadRequestException(new BadRequestException("Invalid"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals(400, res.getBody().getStatusCode());
        assertEquals("Invalid", res.getBody().getError());
    }

    @Test
    void handleResourceNotFoundException_returns404() {
        ResponseEntity<RestResponse<Object>> res = handler.handleResourceNotFoundException(new ResourceNotFoundException("Missing"));
        assertEquals(HttpStatus.NOT_FOUND, res.getStatusCode());
        assertEquals(404, res.getBody().getStatusCode());
    }

    @Test
    void handleAccessDeniedException_returns403() {
        ResponseEntity<RestResponse<Object>> res = handler.handleAccessDeniedException(new AccessDeniedException("Denied"));
        assertEquals(HttpStatus.FORBIDDEN, res.getStatusCode());
        assertEquals(403, res.getBody().getStatusCode());
    }

    @Test
    void handleIdException_returns400() {
        ResponseEntity<RestResponse<Object>> res = handler.handleIdException(new IdInvalidException("Bad ID"));
        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals(400, res.getBody().getStatusCode());
    }

    @Test
    void handleAuthenticationException_returns401() {
        ResponseEntity<RestResponse<Object>> res = handler.handleAuthenticationException(new BadCredentialsException("Bad creds"));
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
        assertEquals(401, res.getBody().getStatusCode());
    }

    @Test
    void handleGeneralException_returns500() {
        ResponseEntity<RestResponse<Object>> res = handler.handleGeneralException(new RuntimeException("Boom"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, res.getStatusCode());
        assertEquals(500, res.getBody().getStatusCode());
        assertEquals("Boom", res.getBody().getError());
    }
}
