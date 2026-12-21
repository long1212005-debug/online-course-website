package com.soa.user_service.service.impl;

import com.soa.user_service.dto.LoginRequestDTO;
import com.soa.user_service.dto.LoginResponseDTO;
import com.soa.user_service.dto.NotificationMessageDTO;
import com.soa.user_service.dto.RegisterRequestDTO;
import com.soa.user_service.dto.UserResponseDTO;
import com.soa.user_service.entity.ERole;
import com.soa.user_service.entity.PasswordResetToken;
import com.soa.user_service.entity.Role;
import com.soa.user_service.entity.User;
import com.soa.user_service.exception.BadRequestException;
import com.soa.user_service.repository.PasswordResetTokenRepository;
import com.soa.user_service.repository.RoleRepository;
import com.soa.user_service.repository.UserRepository;
import com.soa.user_service.security.services.UserDetailsImpl;
import com.soa.user_service.util.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtUtils jwtUtils;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private PasswordResetTokenRepository tokenRepository;
    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "frontendUrl", "http://localhost:5173");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private RegisterRequestDTO sampleRegisterRequest(String email) {
        RegisterRequestDTO dto = new RegisterRequestDTO();
        dto.setFullName("Nguyen Van A");
        dto.setEmail(email);
        dto.setPassword("secret123");
        dto.setPhoneNumber("0901234567");
        dto.setBio("Learner");
        return dto;
    }

    @Test
    void registerStudent_success() {
        RegisterRequestDTO req = sampleRegisterRequest("student@test.com");
        Role studentRole = new Role(ERole.ROLE_STUDENT);

        when(userRepository.existsByEmail(req.getEmail())).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("encoded-pass");
        when(roleRepository.findByName(ERole.ROLE_STUDENT)).thenReturn(Optional.of(studentRole));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        UserResponseDTO result = authService.registerStudent(req);

        assertEquals(1L, result.getId());
        assertEquals("student@test.com", result.getEmail());
        assertEquals("Nguyen Van A", result.getFullName());
        assertTrue(result.getRoles().contains("ROLE_STUDENT"));
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerStudent_duplicateEmail_throwsBadRequest() {
        RegisterRequestDTO req = sampleRegisterRequest("dup@test.com");
        when(userRepository.existsByEmail("dup@test.com")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.registerStudent(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerStudent_missingRole_throwsRuntimeException() {
        RegisterRequestDTO req = sampleRegisterRequest("student@test.com");
        when(userRepository.existsByEmail(req.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("encoded");
        when(roleRepository.findByName(ERole.ROLE_STUDENT)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.registerStudent(req));
    }

    @Test
    void registerTeacher_success() {
        RegisterRequestDTO req = sampleRegisterRequest("teacher@test.com");
        Role teacherRole = new Role(ERole.ROLE_TEACHER);

        when(userRepository.existsByEmail(req.getEmail())).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("encoded-pass");
        when(roleRepository.findByName(ERole.ROLE_TEACHER)).thenReturn(Optional.of(teacherRole));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(2L);
            return u;
        });

        UserResponseDTO result = authService.registerTeacher(req);

        assertEquals(2L, result.getId());
        assertEquals("teacher@test.com", result.getEmail());
        assertTrue(result.getRoles().contains("ROLE_TEACHER"));
    }

    @Test
    void registerTeacher_duplicateEmail_throwsBadRequest() {
        RegisterRequestDTO req = sampleRegisterRequest("teacher@test.com");
        when(userRepository.existsByEmail(req.getEmail())).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.registerTeacher(req));
    }

    @Test
    void loginUser_success_returnsTokenAndRoles() {
        LoginRequestDTO loginReq = new LoginRequestDTO();
        loginReq.setEmail("student@test.com");
        loginReq.setPassword("secret123");

        UserDetailsImpl principal = new UserDetailsImpl(
                10L,
                "student@test.com",
                "encoded",
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(principal);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(jwtUtils.generateJwtToken(auth)).thenReturn("mock-jwt-token");

        LoginResponseDTO response = authService.loginUser(loginReq);

        assertEquals("mock-jwt-token", response.getToken());
        assertEquals(10L, response.getId());
        assertEquals("student@test.com", response.getEmail());
        assertEquals(List.of("ROLE_STUDENT"), response.getRoles());
        assertEquals(auth, SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void forgotPassword_userNotFound_returnsSilentlyWithoutSendingMessage() {
        when(userRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

        authService.forgotPassword("unknown@test.com");

        verify(tokenRepository, never()).save(any());
        verify(rabbitTemplate, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void forgotPassword_userExistsWithOldToken_deletesOldTokenAndSendsNotification() {
        User user = new User();
        user.setId(5L);
        user.setEmail("user@test.com");
        user.setFullName("Test User");

        PasswordResetToken oldToken = new PasswordResetToken("old-token", user);

        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(tokenRepository.findByUser(user)).thenReturn(Optional.of(oldToken));

        authService.forgotPassword("user@test.com");

        verify(tokenRepository).delete(oldToken);
        verify(tokenRepository).flush();
        verify(tokenRepository).save(any(PasswordResetToken.class));

        ArgumentCaptor<NotificationMessageDTO> captor = ArgumentCaptor.forClass(NotificationMessageDTO.class);
        verify(rabbitTemplate).convertAndSend(eq("notification_queue"), captor.capture());

        NotificationMessageDTO sent = captor.getValue();
        assertEquals("user@test.com", sent.getRecipientEmail());
        assertTrue(sent.getBody().contains("http://localhost:5173/reset-password?token="));
    }

    @Test
    void resetPassword_validToken_updatesPasswordAndDeletesToken() {
        User user = new User();
        user.setEmail("user@test.com");
        PasswordResetToken resetToken = new PasswordResetToken("valid-token", user);
        resetToken.setExpiryDate(LocalDateTime.now().plusMinutes(10));

        when(tokenRepository.findByToken("valid-token")).thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode("newPass123")).thenReturn("encoded-new");

        authService.resetPassword("valid-token", "newPass123");

        assertEquals("encoded-new", user.getPassword());
        verify(userRepository).save(user);
        verify(tokenRepository).delete(resetToken);
    }

    @Test
    void resetPassword_invalidToken_throwsBadRequest() {
        when(tokenRepository.findByToken("bad-token")).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> authService.resetPassword("bad-token", "newPass"));
    }

    @Test
    void resetPassword_expiredToken_throwsBadRequest() {
        User user = new User();
        PasswordResetToken expired = new PasswordResetToken("expired-token", user);
        expired.setExpiryDate(LocalDateTime.now().minusMinutes(5));

        when(tokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expired));

        assertThrows(BadRequestException.class, () -> authService.resetPassword("expired-token", "newPass"));
        verify(userRepository, never()).save(any());
    }
}
