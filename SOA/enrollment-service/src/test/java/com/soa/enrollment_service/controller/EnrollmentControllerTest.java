package com.soa.enrollment_service.controller;

import com.soa.enrollment_service.dto.EnrollmentRequestDTO;
import com.soa.enrollment_service.dto.EnrollmentResponseDTO;
import com.soa.enrollment_service.repository.EnrollmentRepository;
import com.soa.enrollment_service.service.EnrollmentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentControllerTest {

    @Mock
    private EnrollmentService enrollmentService;
    @Mock
    private EnrollmentRepository enrollments;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private EnrollmentController enrollmentController;

    @Test
    void hasAccess_checksRepositoryByEmailAndCourseId() {
        when(authentication.getName()).thenReturn("student@test.com");
        when(enrollments.existsByStudentEmailIgnoreCaseAndCourseId("student@test.com", 12L)).thenReturn(true);

        assertTrue(enrollmentController.hasAccess(12L, authentication));
    }

    @Test
    void enroll_missingCourseId_throws400BadRequest() {
        EnrollmentRequestDTO req = new EnrollmentRequestDTO();
        req.setCourseId(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> enrollmentController.enroll(req, authentication));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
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
