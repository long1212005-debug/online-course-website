package com.soa.enrollment_service.controller;

import com.soa.enrollment_service.dto.EnrollmentRequestDTO;
import com.soa.enrollment_service.service.EnrollmentService;
// Đảm bảo bạn đã copy class UserPrincipal vào project enrollment-service
import com.soa.enrollment_service.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import com.soa.enrollment_service.repository.EnrollmentRepository;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    private final EnrollmentRepository enrollments;
    private final RestTemplate http = new RestTemplate();
    @Value("${service.course.url}") private String courseUrl;

    record Course(String title, String status, BigDecimal price, Long teacherId, String imageUrl) {}

    @GetMapping("/access/{courseId}")
    public boolean hasAccess(@PathVariable Long courseId, Authentication auth) {
        return enrollments.existsByStudentEmailIgnoreCaseAndCourseId(auth.getName(), courseId);
    }

    @PostMapping
    public ResponseEntity<?> enroll(@RequestBody EnrollmentRequestDTO request, Authentication auth) {
        if (request.getCourseId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Course course = http.getForObject(courseUrl + "/api/v1/courses/{id}", Course.class, request.getCourseId());
        if (course == null || !"APPROVED".equals(course.status()) || course.price() == null || course.price().signum() != 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Khóa học cần thanh toán");
        }
        UserPrincipal student = (UserPrincipal) auth.getPrincipal();
        enrollmentService.createEnrollment(student.getId(), auth.getName(), request.getCourseId(), course.teacherId(),
                course.title(), 0.0, course.imageUrl());
        return ResponseEntity.ok("Đăng ký thành công!");
    }

    @GetMapping("/my-courses")
    public ResponseEntity<?> getMyCourses(Authentication authentication) {
        // Hàm này đã đổi tên trong Interface thành getMyEnrollments
        return ResponseEntity.ok(enrollmentService.getMyEnrollments(authentication.getName()));
    }
}
