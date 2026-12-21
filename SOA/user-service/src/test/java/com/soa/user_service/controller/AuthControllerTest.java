package com.soa.user_service.controller;

import com.soa.user_service.dto.*;
import com.soa.user_service.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    void registerStudent_returns201Created() {
        RegisterRequestDTO req = new RegisterRequestDTO();
        req.setEmail("s@test.com");
        UserResponseDTO resDto = new UserResponseDTO();
        resDto.setId(1L);
        resDto.setEmail("s@test.com");
        resDto.setRoles(Set.of("ROLE_STUDENT"));

        when(authService.registerStudent(req)).thenReturn(resDto);

        ResponseEntity<UserResponseDTO> response = authController.registerStudent(req);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("s@test.com", response.getBody().getEmail());
    }

    @Test
    void registerTeacher_returns201Created() {
        RegisterRequestDTO req = new RegisterRequestDTO();
        req.setEmail("t@test.com");
        UserResponseDTO resDto = new UserResponseDTO();
        resDto.setId(2L);
        resDto.setEmail("t@test.com");

        when(authService.registerTeacher(req)).thenReturn(resDto);

        ResponseEntity<UserResponseDTO> response = authController.registerTeacher(req);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(2L, response.getBody().getId());
    }

    @Test
    void authenticateUser_returns200WithToken() {
        LoginRequestDTO req = new LoginRequestDTO();
        req.setEmail("s@test.com");
        req.setPassword("123456");
        LoginResponseDTO loginRes = new LoginResponseDTO("jwt", 1L, "s@test.com", List.of("ROLE_STUDENT"));

        when(authService.loginUser(req)).thenReturn(loginRes);

        ResponseEntity<LoginResponseDTO> response = authController.authenticateUser(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("jwt", response.getBody().getToken());
    }

    @Test
    void forgotPassword_returnsNeutral200Message() {
        ForgotPasswordRequestDTO req = new ForgotPasswordRequestDTO();
        req.setEmail("any@test.com");

        ResponseEntity<String> response = authController.forgotPassword(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(authService).forgotPassword("any@test.com");
    }

    @Test
    void resetPassword_returns200() {
        ResetPasswordRequestDTO req = new ResetPasswordRequestDTO();
        req.setToken("tok-1");
        req.setNewPassword("newpass");

        ResponseEntity<String> response = authController.resetPassword(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(authService).resetPassword("tok-1", "newpass");
    }
}
