package com.soa.course_service.service.impl;

import com.soa.course_service.config.UploadStorage;
import com.soa.course_service.dto.ExerciseRequestDTO;
import com.soa.course_service.dto.ExerciseResponseDTO;
import com.soa.course_service.entity.*;
import com.soa.course_service.repository.ExerciseRepository;
import com.soa.course_service.repository.SubmissionRepository;
import com.soa.course_service.repository.VideoRepository;
import com.soa.course_service.security.MediaLinks;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExerciseServiceImplTest {

    @Mock
    private ExerciseRepository exerciseRepository;
    @Mock
    private VideoRepository videoRepository;
    @Mock
    private MediaLinks mediaLinks;
    @Mock
    private SubmissionRepository submissionRepository;

    @TempDir
    Path tempDir;

    private ExerciseServiceImpl exerciseService;

    @BeforeEach
    void setUp() {
        UploadStorage storage = new UploadStorage(tempDir.toString());
        lenient().when(mediaLinks.sign(any())).thenAnswer(inv -> inv.getArgument(0));
        exerciseService = new ExerciseServiceImpl(
                exerciseRepository, videoRepository, storage, mediaLinks, submissionRepository);
    }

    @Test
    void createExercise_linkedToVideoByOwner_setsIsFreeFalseAndUploadsFile() throws IOException {
        Course course = new Course();
        course.setId(1L);
        course.setTeacherEmail("teacher@test.com");

        Video video = new Video();
        video.setId(10L);
        video.setCourse(course);

        ExerciseRequestDTO req = new ExerciseRequestDTO();
        req.setTitle("Grammar Test");
        req.setDescription("Solve all");
        req.setType(ExerciseType.GRAMMAR);
        req.setIsFree(true);
        req.setVideoId(10L);

        MockMultipartFile file = new MockMultipartFile("file", "q.pdf", "application/pdf", "pdf-data".getBytes());

        when(videoRepository.findById(10L)).thenReturn(Optional.of(video));
        when(exerciseRepository.save(any(Exercise.class))).thenAnswer(inv -> {
            Exercise e = inv.getArgument(0);
            e.setId(5L);
            return e;
        });

        ExerciseResponseDTO res = exerciseService.createExercise(req, file, "teacher@test.com");

        assertEquals(5L, res.getId());
        assertFalse(res.getIsFree());
        assertEquals(10L, res.getVideoId());
        assertEquals(1L, res.getCourseId());
        assertTrue(res.getQuestionUrl().startsWith("/exercises/"));
    }

    @Test
    void createExercise_wrongTeacher_throwsRuntimeException() {
        Course course = new Course();
        course.setId(1L);
        course.setTeacherEmail("owner@test.com");
        Video video = new Video();
        video.setId(10L);
        video.setCourse(course);

        ExerciseRequestDTO req = new ExerciseRequestDTO();
        req.setTitle("Quiz");
        req.setVideoId(10L);

        when(videoRepository.findById(10L)).thenReturn(Optional.of(video));

        assertThrows(RuntimeException.class, () -> exerciseService.createExercise(req, null, "intruder@test.com"));
        verify(exerciseRepository, never()).save(any());
    }

    @Test
    void getFreeExercises_withAndWithoutType_queriesCorrectRepositoryMethod() {
        Exercise ex = new Exercise();
        ex.setId(1L);
        ex.setTitle("Vocab");
        ex.setIsFree(true);
        ex.setType(ExerciseType.VOCABULARY);

        when(exerciseRepository.findByIsFreeTrueAndType(ExerciseType.VOCABULARY)).thenReturn(List.of(ex));
        when(exerciseRepository.findByIsFreeTrue()).thenReturn(List.of(ex));

        assertEquals(1, exerciseService.getFreeExercises(ExerciseType.VOCABULARY).size());
        assertEquals(1, exerciseService.getFreeExercises(null).size());
    }

    @Test
    void submitExercise_success_savesSubmission() throws IOException {
        Exercise ex = new Exercise();
        ex.setId(3L);
        when(exerciseRepository.findById(3L)).thenReturn(Optional.of(ex));

        exerciseService.submitExercise(3L, "My answer", null, "student@test.com");

        ArgumentCaptor<ExerciseSubmission> captor = ArgumentCaptor.forClass(ExerciseSubmission.class);
        verify(submissionRepository).save(captor.capture());
        assertEquals("student@test.com", captor.getValue().getStudentEmail());
        assertEquals("My answer", captor.getValue().getAnswerText());
    }

    @Test
    void gradeSubmission_byCourseOwner_updatesScoreAndFeedback() {
        Course course = new Course();
        course.setTeacherEmail("teacher@test.com");
        Video video = new Video();
        video.setCourse(course);
        Exercise ex = new Exercise();
        ex.setIsFree(false);
        ex.setVideo(video);

        ExerciseSubmission submission = new ExerciseSubmission();
        submission.setId(9L);
        submission.setExercise(ex);

        when(submissionRepository.findById(9L)).thenReturn(Optional.of(submission));

        exerciseService.gradeSubmission(9L, 9.5, "Great job!", "teacher@test.com");

        assertEquals(9.5, submission.getScore());
        assertEquals("Great job!", submission.getTeacherFeedback());
        verify(submissionRepository).save(submission);
    }

    @Test
    void gradeSubmission_byWrongTeacher_throwsRuntimeException() {
        Course course = new Course();
        course.setTeacherEmail("owner@test.com");
        Video video = new Video();
        video.setCourse(course);
        Exercise ex = new Exercise();
        ex.setIsFree(false);
        ex.setVideo(video);

        ExerciseSubmission submission = new ExerciseSubmission();
        submission.setId(9L);
        submission.setExercise(ex);

        when(submissionRepository.findById(9L)).thenReturn(Optional.of(submission));

        assertThrows(RuntimeException.class,
                () -> exerciseService.gradeSubmission(9L, 5.0, "Bad", "other@test.com"));
        verify(submissionRepository, never()).save(any());
    }
}
