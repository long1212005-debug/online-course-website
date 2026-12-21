package com.soa.enrollment_service.controller;

import com.soa.enrollment_service.dto.InternalEnrollRequest;
import com.soa.enrollment_service.service.EnrollmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InternalEnrollmentControllerTest {

    @Mock
    private EnrollmentService enrollmentService;

    @InjectMocks
    private InternalEnrollmentController controller;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(controller, "internalSecret", "Ba0MatN0iBo_123456");
    }

    @Test
    void enrollInternal_missingOrInvalidSecret_throws403Forbidden() {
        InternalEnrollRequest req = new InternalEnrollRequest();
        req.setStudentEmail("s@test.com");

        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class,
                () -> controller.enrollInternal(req, null));
        assertEquals(HttpStatus.FORBIDDEN, ex1.getStatusCode());

        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class,
                () -> controller.enrollInternal(req, "wrong-secret"));
        assertEquals(HttpStatus.FORBIDDEN, ex2.getStatusCode());

        verify(enrollmentService, never()).createEnrollment(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void enrollInternal_validSecret_invokesEnrollmentService() {
        InternalEnrollRequest req = new InternalEnrollRequest();
        req.setStudentId(15L);
        req.setAmount(199000.0);
        req.setCourseId(9L);
        req.setCourseTitle("Microservices");
        req.setStudentEmail("buyer@test.com");
        req.setTeacherId(4L);
        req.setImageUrl("default.png");

        controller.enrollInternal(req, "Ba0MatN0iBo_123456");

        verify(enrollmentService).createEnrollment(
                15L, "buyer@test.com", 9L, 4L, "Microservices", 199000.0, "default.png");
    }
}
