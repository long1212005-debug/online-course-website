package com.soa.course_service.service.impl;

import com.soa.course_service.config.UploadStorage;
import com.soa.course_service.dto.VideoResponseDTO;
import com.soa.course_service.entity.Course;
import com.soa.course_service.entity.Video;
import com.soa.course_service.repository.CourseRepository;
import com.soa.course_service.repository.VideoRepository;
import com.soa.course_service.security.MediaLinks;
import com.soa.course_service.service.HlsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VideoServiceImplTest {

    @Mock
    private VideoRepository videoRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private ApplicationEventPublisher events;
    @Mock
    private MediaLinks mediaLinks;

    @TempDir
    Path tempDir;

    private VideoServiceImpl videoService;

    @BeforeEach
    void setUp() {
        UploadStorage storage = new UploadStorage(tempDir.toString());
        lenient().when(mediaLinks.sign(any())).thenAnswer(inv -> inv.getArgument(0));
        videoService = new VideoServiceImpl(videoRepository, courseRepository, events, storage, mediaLinks);
    }

    private Course courseOf(Long id, String email) {
        Course c = new Course();
        c.setId(id);
        c.setTeacherEmail(email);
        c.setSections(new ArrayList<>());
        return c;
    }

    @Test
    void addVideoToCourse_noSections_createsDefaultSectionAndTriggersHls() throws IOException {
        Course course = courseOf(1L, "teacher@test.com");
        MockMultipartFile file = new MockMultipartFile("file", "lesson1.mp4", "video/mp4", "video-bytes".getBytes());

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(videoRepository.save(any(Video.class))).thenAnswer(inv -> {
            Video v = inv.getArgument(0);
            v.setId(50L);
            return v;
        });

        VideoResponseDTO res = videoService.addVideoToCourse(1L, null, "Lesson 1", file, 180, "teacher@test.com");

        assertEquals(50L, res.getId());
        assertEquals("Lesson 1", res.getTitle());
        assertEquals("PROCESSING", res.getStatus());
        assertEquals(180, res.getDurationInSeconds());
        assertEquals(1, course.getSections().size());
        assertEquals("Chương 1", course.getSections().get(0).getTitle());
        verify(events).publishEvent(any(HlsService.Upload.class));
    }

    @Test
    void addVideoToCourse_emptyFile_throwsRuntimeException() {
        Course course = courseOf(1L, "teacher@test.com");
        MockMultipartFile empty = new MockMultipartFile("file", "empty.mp4", "video/mp4", new byte[0]);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));

        assertThrows(RuntimeException.class,
                () -> videoService.addVideoToCourse(1L, null, "Lesson", empty, 10, "teacher@test.com"));
    }

    @Test
    void addVideoToCourse_nonOwner_throwsRuntimeException() {
        Course course = courseOf(1L, "owner@test.com");
        MockMultipartFile file = new MockMultipartFile("file", "a.mp4", "video/mp4", "data".getBytes());
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));

        assertThrows(RuntimeException.class,
                () -> videoService.addVideoToCourse(1L, null, "Lesson", file, 10, "hacker@test.com"));
    }

    @Test
    void deleteVideo_byOwner_deletesVideo() {
        Course course = courseOf(1L, "owner@test.com");
        Video video = new Video();
        video.setId(20L);
        video.setCourse(course);

        when(videoRepository.findById(20L)).thenReturn(Optional.of(video));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));

        videoService.deleteVideo(20L, "owner@test.com");

        verify(videoRepository).delete(video);
    }

    @Test
    void getVideosForCourse_returnsMappedList() {
        Course course = courseOf(1L, "owner@test.com");
        Video v = new Video();
        v.setId(1L);
        v.setTitle("Intro");
        v.setCourse(course);

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(videoRepository.findByCourse(course)).thenReturn(List.of(v));

        List<VideoResponseDTO> list = videoService.getVideosForCourse(1L, "student@test.com", "ROLE_STUDENT");

        assertEquals(1, list.size());
        assertEquals("Intro", list.get(0).getTitle());
    }

    @Test
    void getVideoById_notFound_throwsRuntimeException() {
        when(videoRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> videoService.getVideoById(999L));
    }
}
