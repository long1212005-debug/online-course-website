package com.soa.enrollment_service.controller;

import com.soa.enrollment_service.dto.EnrollmentRequestDTO;
import com.soa.enrollment_service.dto.EnrollmentResponseDTO;
import com.soa.enrollment_service.security.UserPrincipal;
import com.soa.enrollment_service.service.EnrollmentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentControllerTest {

    @Mock
    private EnrollmentService enrollmentService;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private EnrollmentController enrollmentController;

    @Test
    void enroll_withUserPrincipalAndNullAmount_defaultsAmountToZero() {
        UserPrincipal principal = new UserPrincipal(8L, "student@test.com", List.of());
        when(authentication.getPrincipal()).thenReturn(principal);
        when(authentication.getName()).thenReturn("student@test.com");

        EnrollmentRequestDTO req = new EnrollmentRequestDTO();
        req.setCourseId(12L);
        req.setTeacherId(3L);
        req.setCourseTitle("Docker");
        req.setAmount(null);
        req.setImageUrl("/docker.png");

        ResponseEntity<?> res = enrollmentController.enroll(req, authentication);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(enrollmentService).createEnrollment(8L, "student@test.com", 12L, 3L, "Docker", 0.0, "/docker.png");
    }

    @Test
    void getMyCourses_returnsEnrollmentsForAuthenticatedUser() {
        when(authentication.getName()).thenReturn("student@test.com");
        EnrollmentResponseDTO dto = new EnrollmentResponseDTO();
        dto.setCourseId(12L);
        when(enrollmentService.getMyEnrollments("student@test.com")).thenReturn(List.of(dto));

        ResponseEntity<?> res = enrollmentController.getMyCourses(authentication);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(List.of(dto), res.getBody());
    }
}
