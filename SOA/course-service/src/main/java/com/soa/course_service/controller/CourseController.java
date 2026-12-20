package com.soa.course_service.controller;

import org.springframework.beans.factory.annotation.Value;
import com.soa.course_service.dto.*;
import com.soa.course_service.service.CourseService;
import com.soa.course_service.security.UserPrincipal;
import com.soa.course_service.security.CourseAccess;
import com.soa.course_service.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
// 🔥 ĐÃ XÓA @CrossOrigin ĐỂ TRÁNH LỖI "MULTIPLE VALUES"
public class CourseController {

    private final CourseService courseService;
    private final CourseRepository courseRepository;

    private final CourseAccess access;
    @Value("${INTERNAL_SECRET}")
    private String internalSecret;

    // --- 1. API PUBLIC/TEACHER ---

    @GetMapping
    public ResponseEntity<List<CourseResponseDTO>> getAll() {
        // Đây là API public, ai cũng xem được danh sách khóa học
        return ResponseEntity.ok(courseService.getAllCourses());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CourseResponseDTO> getById(@PathVariable Long id, Authentication auth) {
        CourseResponseDTO course = courseService.getCourseById(id);
        if (!"APPROVED".equals(course.getStatus()) && !access.canManage(course, auth)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(course);
    }


    record LessonOutline(Long id, String title, String type) {}
    record SectionOutline(Long id, String title, List<LessonOutline> lessons) {}

    @GetMapping("/{id}/syllabus")
    public ResponseEntity<List<SectionOutline>> syllabus(@PathVariable Long id, Authentication auth) {
        CourseResponseDTO course = courseService.getCourseById(id);
        if (!"APPROVED".equals(course.getStatus()) && !access.canManage(course, auth)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(courseService.getCourseContent(id, null).stream().map(s ->
                new SectionOutline(s.getId(), s.getTitle(), s.getLessons().stream().map(l ->
                        new LessonOutline(l.getId(), l.getTitle(), l.getType())).toList())).toList());
    }

    @GetMapping("/{id}/content")
    public ResponseEntity<List<SectionDTO>> getContent(@PathVariable Long id, Authentication auth,
            @RequestHeader("Authorization") String authorization) {
        access.requireCourse(id, auth, authorization);
        return ResponseEntity.ok(courseService.getCourseContent(id, ((UserPrincipal) auth.getPrincipal()).getId()));
    }

    // 2. Thêm API đánh dấu hoàn thành video (User gọi khi xem xong)
    @PostMapping("/progress/video/{videoId}")
    public ResponseEntity<String> markVideoCompleted(@PathVariable Long videoId, Authentication authentication,
            @RequestHeader("Authorization") String authorization) {
        if (authentication == null) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        UserPrincipal user = (UserPrincipal) authentication.getPrincipal();
        access.requireVideo(videoId, authentication, authorization);
        courseService.markVideoAsCompleted(videoId, user.getId());

        return ResponseEntity.ok("Đã lưu tiến độ học tập!");
    }

    @GetMapping("/my-courses")
    public ResponseEntity<List<CourseResponseDTO>> getMyCourses(Authentication auth) {
        return ResponseEntity.ok(courseService.getMyCourses(auth.getName()));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CourseResponseDTO> update(
            @PathVariable Long id,
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("price") BigDecimal price,
            @RequestParam(value = "image", required = false) MultipartFile image,
            Authentication authentication) throws IOException {

        // Lấy thông tin user đang đăng nhập
        UserPrincipal user = (UserPrincipal) authentication.getPrincipal(); // Hoặc dùng authentication.getName() tùy
                                                                            // logic Service

        CourseRequestDTO request = new CourseRequestDTO();
        request.setTitle(title);
        request.setDescription(description);
        request.setPrice(price);

        // Gọi service update
        // Lưu ý: authentication.getName() trả về email (theo logic
        // UserDetailsServiceImpl của bạn)
        return ResponseEntity.ok(courseService.updateCourse(id, request, image, authentication.getName()));
    }

    // 🔥 THÊM API XÓA KHÓA HỌC (CHO GIÁO VIÊN)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        courseService.deleteCourse(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> create(
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("price") BigDecimal price,
            @RequestParam(value = "image", required = false) MultipartFile image,
            Authentication authentication) throws IOException {

        UserPrincipal user = (UserPrincipal) authentication.getPrincipal();

        CourseRequestDTO request = new CourseRequestDTO();
        request.setTitle(title);
        request.setDescription(description);
        request.setPrice(price);

        return ResponseEntity.ok(courseService.createCourse(request, image, user.getEmail(), user.getId()));
    }

    @PostMapping("/{id}/sections")
    public ResponseEntity<SectionDTO> createSection(@PathVariable Long id, @RequestBody SectionRequestDTO req,
            Authentication auth) {
        return ResponseEntity.ok(courseService.createSection(id, req, auth.getName()));
    }

    // --- 2. API QUẢN LÝ ADMIN ---

    @GetMapping("/admin/all")
    public ResponseEntity<List<CourseResponseDTO>> getAllForAdmin() {
        return ResponseEntity.ok(courseService.getAllCoursesForAdmin());
    }

    @PutMapping("/{id}/approve")
    public ResponseEntity<String> approveCourse(@PathVariable Long id) {
        courseService.approveCourse(id);
        return ResponseEntity.ok("Đã duyệt khóa học!");
    }

    @PutMapping("/{id}/reject")
    public ResponseEntity<String> rejectCourse(@PathVariable Long id) {
        courseService.rejectCourse(id);
        return ResponseEntity.ok("Đã từ chối khóa học!");
    }

    @DeleteMapping("/admin/{id}")
    public ResponseEntity<Void> deleteByAdmin(@PathVariable Long id) {
        courseService.deleteCourseByAdmin(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/stats")
    public ResponseEntity<Map<String, Object>> getAdminStats() {
        Map<String, Object> response = new HashMap<>();

        try {
            // 🔥 Code hay: Sử dụng Stream API để map dữ liệu database sang DTO gọn gàng
            List<CourseChartDTO> trend = courseRepository.getNewCoursesTrend().stream()
                    .map(obj -> new CourseChartDTO(
                            (String) obj[0],
                            ((Number) obj[1]).longValue()))
                    .collect(Collectors.toList());

            List<CourseChartDTO> topCourses = courseRepository.findTop5ByOrderByStudentCountDesc().stream()
                    .map(c -> new CourseChartDTO(c.getTitle(), c.getStudentCount().longValue()))
                    .collect(Collectors.toList());

            response.put("trend", trend);
            response.put("topCourses", topCourses);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("Lỗi khi lấy dữ liệu thống kê Admin: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PutMapping("/{id}/increment-student")
    public ResponseEntity<Void> incrementStudentCount(@PathVariable Long id, @RequestHeader(value = "X-Internal-Secret", required = false) String secret) {
        if (!internalSecret.equals(secret)) return ResponseEntity.status(403).build();
        courseService.increaseStudentCount(id);
        return ResponseEntity.ok().build();
    }
}
