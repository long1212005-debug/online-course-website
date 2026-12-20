package com.soa.enrollment_service.controller;

import org.springframework.beans.factory.annotation.Value;
import com.soa.enrollment_service.dto.InternalEnrollRequest;
import com.soa.enrollment_service.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/enrollments/internal")
public class InternalEnrollmentController {

    private final EnrollmentService enrollmentService;
    @Value("${INTERNAL_SECRET}")
    private String internalSecret;

    public InternalEnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/enroll")
    public void enrollInternal(
            @RequestBody InternalEnrollRequest request,
            @RequestHeader(value = "X-Internal-Secret", required = false) String secretKey) {

        if (!internalSecret.equals(secretKey)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (request.getStudentId() == null || request.getAmount() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        enrollmentService.createEnrollment(request.getStudentId(), request.getStudentEmail(), request.getCourseId(),
                request.getTeacherId(), request.getCourseTitle(), request.getAmount(), request.getImageUrl());
    }
}
