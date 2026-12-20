package com.soa.course_service.security;

import com.soa.course_service.dto.CourseResponseDTO;
import com.soa.course_service.exception.ResourceNotFoundException;
import com.soa.course_service.repository.VideoRepository;
import com.soa.course_service.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class CourseAccess {
    private final CourseService courses;
    private final VideoRepository videos;
    private final RestTemplate http = new RestTemplate();
    @Value("${ENROLLMENT_SERVICE_URL:http://localhost:8084}") private String enrollmentUrl;

    public boolean canManage(CourseResponseDTO course, Authentication auth) {
        return auth != null && (auth.getName().equals(course.getTeacherEmail()) ||
                auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    public void requireVideo(Long videoId, Authentication auth, String authorization) {
        Long id = videos.courseIdForVideo(videoId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy video"));
        requireCourse(id, auth, authorization);
    }

    public void requireCourse(Long courseId, Authentication auth, String authorization) {
        if (canManage(courses.getCourseById(courseId), auth)) return;
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorization);
        Boolean enrolled = http.exchange(enrollmentUrl + "/api/v1/enrollments/access/{id}",
                HttpMethod.GET, new HttpEntity<>(headers), Boolean.class, courseId).getBody();
        if (!Boolean.TRUE.equals(enrolled)) throw new AccessDeniedException("Bạn cần ghi danh để vào học");
    }
}
