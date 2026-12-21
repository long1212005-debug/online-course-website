package com.soa.course_service.controller;

import com.soa.course_service.dto.CourseResponseDTO;
import com.soa.course_service.dto.SectionDTO;
import com.soa.course_service.entity.Course;
import com.soa.course_service.repository.CourseRepository;
import com.soa.course_service.security.CourseAccess;
import com.soa.course_service.security.UserPrincipal;
import com.soa.course_service.service.CourseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseControllerTest {

    @Mock
    private CourseService courseService;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private CourseAccess access;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private CourseController courseController;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(courseController, "internalSecret", "test-internal-secret");
    }

    @Test
    void getAll_returnsApprovedCourses() {
        CourseResponseDTO dto = new CourseResponseDTO();
        dto.setId(1L);
        when(courseService.getAllCourses()).thenReturn(List.of(dto));

        ResponseEntity<List<CourseResponseDTO>> res = courseController.getAll();

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(1, res.getBody().size());
    }

    @Test
    void getContent_withAuthenticatedUser_checksAccessAndPassesUserId() {
        UserPrincipal principal = new UserPrincipal(15L, "student@test.com", List.of());
        when(authentication.getPrincipal()).thenReturn(principal);
        when(courseService.getCourseContent(1L, 15L)).thenReturn(List.of(new SectionDTO()));

        ResponseEntity<List<SectionDTO>> res = courseController.getContent(1L, authentication, "Bearer tok");

        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(access).requireCourse(1L, authentication, "Bearer tok");
        verify(courseService).getCourseContent(1L, 15L);
    }

    @Test
    void markVideoCompleted_unauthenticated_returns401() {
        ResponseEntity<String> res = courseController.markVideoCompleted(10L, null, "Bearer tok");
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
    }

    @Test
    void markVideoCompleted_authenticated_checksVideoAccessAndCallsService() {
        UserPrincipal principal = new UserPrincipal(15L, "student@test.com", List.of());
        when(authentication.getPrincipal()).thenReturn(principal);

        ResponseEntity<String> res = courseController.markVideoCompleted(10L, authentication, "Bearer tok");

        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(access).requireVideo(10L, authentication, "Bearer tok");
        verify(courseService).markVideoAsCompleted(10L, 15L);
    }

    @Test
    void create_usesPrincipalEmailAndId() throws Exception {
        UserPrincipal principal = new UserPrincipal(9L, "teacher@test.com", List.of());
        when(authentication.getPrincipal()).thenReturn(principal);
        CourseResponseDTO created = new CourseResponseDTO();
        created.setId(100L);
        when(courseService.createCourse(any(), eq(null), eq("teacher@test.com"), eq(9L))).thenReturn(created);

        ResponseEntity<?> res = courseController.create("Title", "Desc", BigDecimal.TEN, null, authentication);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(created, res.getBody());
    }

    @Test
    void approveAndRejectCourse_returns200() {
        assertEquals(HttpStatus.OK, courseController.approveCourse(1L).getStatusCode());
        assertEquals(HttpStatus.OK, courseController.rejectCourse(1L).getStatusCode());
        verify(courseService).approveCourse(1L);
        verify(courseService).rejectCourse(1L);
    }

    @Test
    void getAdminStats_returnsTrendAndTopCourses() {
        when(courseRepository.getNewCoursesTrend()).thenReturn(List.<Object[]>of(new Object[]{"2026-01", 3L}));
        Course top = new Course();
        top.setTitle("React");
        top.setStudentCount(50);
        when(courseRepository.findTop5ByOrderByStudentCountDesc()).thenReturn(List.of(top));

        ResponseEntity<Map<String, Object>> res = courseController.getAdminStats();

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody().get("trend"));
        assertNotNull(res.getBody().get("topCourses"));
    }

    @Test
    void incrementStudentCount_validSecret_callsService_invalidSecret_returns403() {
        assertEquals(HttpStatus.FORBIDDEN, courseController.incrementStudentCount(5L, "wrong").getStatusCode());
        assertEquals(HttpStatus.OK, courseController.incrementStudentCount(5L, "test-internal-secret").getStatusCode());
        verify(courseService, times(1)).increaseStudentCount(5L);
    }
}
