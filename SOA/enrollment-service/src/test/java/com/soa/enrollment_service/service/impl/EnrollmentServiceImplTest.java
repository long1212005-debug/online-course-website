package com.soa.enrollment_service.service.impl;

import com.soa.enrollment_service.dto.EnrollmentResponseDTO;
import com.soa.enrollment_service.entity.Enrollment;
import com.soa.enrollment_service.repository.EnrollmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceImplTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(enrollmentService, "courseServiceBaseUrl", "http://127.0.0.1:1");
    }

    @Test
    void createEnrollment_alreadyExists_skipsSave() {
        when(enrollmentRepository.existsByStudentEmailIgnoreCaseAndCourseId("student@test.com", 10L))
                .thenReturn(true);

        enrollmentService.createEnrollment(1L, "  STUDENT@Test.com ", 10L, 2L, "Java", 100000.0, "/img.png");

        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void createEnrollment_newEnrollment_normalizesEmailAndSaves() {
        when(enrollmentRepository.existsByStudentEmailIgnoreCaseAndCourseId("student@test.com", 10L))
                .thenReturn(false);

        enrollmentService.createEnrollment(5L, "  Student@TEST.com ", 10L, 2L, "Spring Boot", 250000.0, "/cover.png");

        ArgumentCaptor<Enrollment> captor = ArgumentCaptor.forClass(Enrollment.class);
        verify(enrollmentRepository).saveAndFlush(captor.capture());

        Enrollment saved = captor.getValue();
        assertEquals(5L, saved.getUserId());
        assertEquals("student@test.com", saved.getStudentEmail());
        assertEquals(10L, saved.getCourseId());
        assertEquals(2L, saved.getTeacherId());
        assertEquals("Spring Boot", saved.getCourseTitle());
        assertEquals(250000.0, saved.getAmount());
    }

    @Test
    void getMyEnrollments_normalizesEmailAndMapsDTOs() {
        Enrollment e = new Enrollment();
        e.setId(1L);
        e.setUserId(5L);
        e.setStudentEmail("student@test.com");
        e.setCourseId(10L);
        e.setTeacherId(2L);
        e.setCourseTitle("React");
        e.setAmount(199000.0);
        e.setImageUrl("/react.png");
        e.setEnrolledAt(LocalDateTime.now());

        when(enrollmentRepository.findByStudentEmailIgnoreCase("student@test.com")).thenReturn(List.of(e));

        List<EnrollmentResponseDTO> result = enrollmentService.getMyEnrollments(" STUDENT@test.com ");

        assertEquals(1, result.size());
        assertEquals("React", result.get(0).getCourseTitle());
        assertEquals(10L, result.get(0).getCourseId());
    }
}
