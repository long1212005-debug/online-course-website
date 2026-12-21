package com.soa.course_service.service.impl;

import com.soa.course_service.config.UploadStorage;
import com.soa.course_service.dto.*;
import com.soa.course_service.entity.*;
import com.soa.course_service.repository.CourseRepository;
import com.soa.course_service.repository.UserLessonProgressRepository;
import com.soa.course_service.repository.VideoRepository;
import com.soa.course_service.security.MediaLinks;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceImplTest {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private EntityManager entityManager;
    @Mock
    private VideoRepository videoRepository;
    @Mock
    private UserLessonProgressRepository progressRepository;
    @Mock
    private MediaLinks mediaLinks;

    @TempDir
    Path tempDir;

    private UploadStorage uploadStorage;
    private CourseServiceImpl courseService;

    @BeforeEach
    void setUp() {
        uploadStorage = new UploadStorage(tempDir.toString());
        lenient().when(mediaLinks.sign(any())).thenAnswer(inv -> inv.getArgument(0));
        courseService = new CourseServiceImpl(
                courseRepository, entityManager, videoRepository, progressRepository, uploadStorage, mediaLinks);
    }

    private Course sampleCourse(Long id, String teacherEmail) {
        Course c = new Course();
        c.setId(id);
        c.setTitle("Spring Boot Mastery");
        c.setDescription("Full course");
        c.setPrice(new BigDecimal("499000"));
        c.setTeacherEmail(teacherEmail);
        c.setTeacherId(10L);
        c.setStatus(CourseStatus.PENDING);
        c.setStudentCount(0);
        c.setSections(new ArrayList<>());
        return c;
    }

    @Test
    void createCourse_withImage_savesFileAndReturnsPendingCourse() throws IOException {
        CourseRequestDTO req = new CourseRequestDTO();
        req.setTitle("Java Core");
        req.setDescription("Learn Java");
        req.setPrice(new BigDecimal("299000"));

        MockMultipartFile image = new MockMultipartFile("image", "cover.png", "image/png", "img-bytes".getBytes());
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> {
            Course saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        CourseResponseDTO dto = courseService.createCourse(req, image, "teacher@test.com", 10L);

        assertEquals(1L, dto.getId());
        assertEquals("Java Core", dto.getTitle());
        assertEquals("PENDING", dto.getStatus());
        assertEquals(0, dto.getStudentCount());
        assertNotNull(dto.getImageUrl());
        assertTrue(dto.getImageUrl().startsWith("/images/"));
    }

    @Test
    void getAllCourses_returnsOnlyApprovedCourses() {
        Course approved = sampleCourse(1L, "t@test.com");
        approved.setStatus(CourseStatus.APPROVED);
        when(courseRepository.findByStatus(CourseStatus.APPROVED)).thenReturn(List.of(approved));

        List<CourseResponseDTO> result = courseService.getAllCourses();

        assertEquals(1, result.size());
        assertEquals("APPROVED", result.get(0).getStatus());
    }

    @Test
    void getCourseById_notFound_throwsRuntimeException() {
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> courseService.getCourseById(99L));
    }

    @Test
    void updateCourse_byOwner_updatesFields() throws IOException {
        Course existing = sampleCourse(1L, "owner@test.com");
        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> inv.getArgument(0));

        CourseRequestDTO req = new CourseRequestDTO();
        req.setTitle("Updated Title");
        req.setDescription("Updated Desc");
        req.setPrice(new BigDecimal("599000"));

        CourseResponseDTO updated = courseService.updateCourse(1L, req, null, "owner@test.com");

        assertEquals("Updated Title", updated.getTitle());
        assertEquals(new BigDecimal("599000"), updated.getPrice());
    }

    @Test
    void updateCourse_byNonOwner_throwsRuntimeException() {
        Course existing = sampleCourse(1L, "owner@test.com");
        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));

        CourseRequestDTO req = new CourseRequestDTO();
        req.setTitle("Hacked");

        assertThrows(RuntimeException.class, () -> courseService.updateCourse(1L, req, null, "other@test.com"));
        verify(courseRepository, never()).save(any());
    }

    @Test
    void deleteCourse_byOwner_deletesCourse() {
        Course existing = sampleCourse(1L, "owner@test.com");
        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));

        courseService.deleteCourse(1L, "owner@test.com");

        verify(courseRepository).delete(existing);
    }

    @Test
    void createSection_byOwner_addsSectionAndSaves() {
        Course existing = sampleCourse(1L, "owner@test.com");
        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));
        SectionRequestDTO req = new SectionRequestDTO();
        req.setTitle("Section 1");

        SectionDTO dto = courseService.createSection(1L, req, "owner@test.com");

        assertEquals("Section 1", dto.getTitle());
        assertEquals(1, existing.getSections().size());
        verify(entityManager).persist(any(Section.class));
    }

    @Test
    void getCourseContent_mapsVideosExercisesDurationAndProgress() {
        Course course = sampleCourse(1L, "owner@test.com");
        Section section = new Section();
        section.setId(10L);
        section.setTitle("Intro");

        Video v1 = new Video();
        v1.setId(100L);
        v1.setTitle("Welcome");
        v1.setVideoUrl("/hls/v1/index.m3u8");
        v1.setDurationInSeconds(125); // 02:05
        v1.setStatus("READY");

        Video v2 = new Video();
        v2.setId(101L);
        v2.setTitle("Deep Dive");
        v2.setVideoUrl("/hls/v2/index.m3u8");
        v2.setDurationInSeconds(3661); // 01:01:01
        v2.setStatus("READY");

        Exercise ex = new Exercise();
        ex.setId(200L);
        ex.setTitle("Quiz 1");

        section.setVideos(List.of(v1, v2));
        section.setExercises(List.of(ex));
        course.setSections(List.of(section));

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(progressRepository.findCompletedVideoIdsByCourse(7L, 1L)).thenReturn(Set.of(100L));

        List<SectionDTO> content = courseService.getCourseContent(1L, 7L);

        assertEquals(1, content.size());
        List<LessonDTO> lessons = content.get(0).getLessons();
        assertEquals(3, lessons.size());
        assertEquals("02:05", lessons.get(0).getDuration());
        assertTrue(lessons.get(0).isCompleted());
        assertEquals("01:01:01", lessons.get(1).getDuration());
        assertFalse(lessons.get(1).isCompleted());
        assertEquals("exercise", lessons.get(2).getType());
    }

    @Test
    void markVideoAsCompleted_newProgress_savesProgress() {
        when(videoRepository.existsById(5L)).thenReturn(true);
        when(progressRepository.existsByUserIdAndVideoId(10L, 5L)).thenReturn(false);

        courseService.markVideoAsCompleted(5L, 10L);

        verify(progressRepository).save(any(UserLessonProgress.class));
    }

    @Test
    void markVideoAsCompleted_videoNotFound_throwsRuntimeException() {
        when(videoRepository.existsById(5L)).thenReturn(false);
        assertThrows(RuntimeException.class, () -> courseService.markVideoAsCompleted(5L, 10L));
    }

    @Test
    void approveAndRejectCourse_updatesStatus() {
        Course course = sampleCourse(1L, "t@test.com");
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));

        courseService.approveCourse(1L);
        assertEquals(CourseStatus.APPROVED, course.getStatus());

        courseService.rejectCourse(1L);
        assertEquals(CourseStatus.REJECTED, course.getStatus());
        verify(courseRepository, times(2)).save(course);
    }

    @Test
    void increaseStudentCount_updatesOrThrowsWhenNotFound() {
        when(courseRepository.incrementStudentCount(1L)).thenReturn(1);
        assertDoesNotThrow(() -> courseService.increaseStudentCount(1L));

        when(courseRepository.incrementStudentCount(99L)).thenReturn(0);
        assertThrows(com.soa.course_service.exception.ResourceNotFoundException.class,
                () -> courseService.increaseStudentCount(99L));
    }
}
