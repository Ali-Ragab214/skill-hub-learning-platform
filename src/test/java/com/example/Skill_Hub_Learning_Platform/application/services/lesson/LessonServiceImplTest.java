package com.example.Skill_Hub_Learning_Platform.application.services.lesson;

import com.example.Skill_Hub_Learning_Platform.application.dto.response.LessonResponse;
import com.example.Skill_Hub_Learning_Platform.application.mapper.LessonMapper;
import com.example.Skill_Hub_Learning_Platform.domain.enums.CourseLevel;
import com.example.Skill_Hub_Learning_Platform.domain.enums.CourseStatus;
import com.example.Skill_Hub_Learning_Platform.domain.enums.Role;
import com.example.Skill_Hub_Learning_Platform.domain.models.Course;
import com.example.Skill_Hub_Learning_Platform.domain.models.Lesson;
import com.example.Skill_Hub_Learning_Platform.domain.models.Section;
import com.example.Skill_Hub_Learning_Platform.domain.models.User;
import com.example.Skill_Hub_Learning_Platform.infrastructure.repository.EnrollmentRepository;
import com.example.Skill_Hub_Learning_Platform.infrastructure.repository.LessonRepository;
import com.example.Skill_Hub_Learning_Platform.infrastructure.repository.SectionRepository;
import com.example.Skill_Hub_Learning_Platform.infrastructure.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * A non-preview lesson is paid content: its videoUrl is only readable by the course instructor
 * and by students enrolled in the course. Preview lessons stay open to everyone.
 */
@ExtendWith(MockitoExtension.class)
class LessonServiceImplTest {

    @Mock
    private LessonRepository lessonRepository;

    @Spy
    private LessonMapper lessonMapper = new LessonMapper();

    @Mock
    private SectionRepository sectionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @InjectMocks
    private LessonServiceImpl lessonService;

    private static final Long COURSE_ID = 10L;
    private static final Long SECTION_ID = 20L;
    private static final Long LESSON_ID = 30L;
    private static final String VIDEO_URL = "https://videos.example.com/paid-lesson.mp4";
    private static final String INSTRUCTOR_EMAIL = "instructor@example.com";
    private static final String STUDENT_EMAIL = "student@example.com";

    private Lesson lesson;
    private User instructor;
    private User student;

    @BeforeEach
    void setUp() {
        instructor = User.builder()
                .name("Instructor")
                .email(INSTRUCTOR_EMAIL)
                .password("encoded")
                .role(Role.Instructor)
                .build();
        instructor.setId(1L);

        student = User.builder()
                .name("Student")
                .email(STUDENT_EMAIL)
                .password("encoded")
                .role(Role.Student)
                .build();
        student.setId(2L);

        Course course = Course.builder()
                .title("Spring Boot")
                .description("desc")
                .price(BigDecimal.TEN)
                .level(CourseLevel.BEGINNER)
                .status(CourseStatus.PUBLISHED)
                .instructor(instructor)
                .build();
        course.setId(COURSE_ID);

        Section section = Section.builder()
                .title("Section 1")
                .orderIndex(0)
                .course(course)
                .build();
        section.setId(SECTION_ID);

        lesson = Lesson.builder()
                .title("Paid lesson")
                .videoUrl(VIDEO_URL)
                .duration(10)
                .isPreview(false)
                .orderIndex(0)
                .section(section)
                .build();
        lesson.setId(LESSON_ID);
    }

    @Test
    void getLessonById_NonPreviewLesson_AnonymousViewer_IsDenied() {
        when(lessonRepository.findByIdAndSectionIdAndSectionCourseId(LESSON_ID, SECTION_ID, COURSE_ID))
                .thenReturn(Optional.of(lesson));

        assertThrows(AccessDeniedException.class,
                () -> lessonService.getLessonById(COURSE_ID, SECTION_ID, LESSON_ID, null));

        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void getLessonById_NonPreviewLesson_SignedInButNotEnrolled_IsDenied() {
        when(lessonRepository.findByIdAndSectionIdAndSectionCourseId(LESSON_ID, SECTION_ID, COURSE_ID))
                .thenReturn(Optional.of(lesson));
        when(userRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(student));
        when(enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), COURSE_ID)).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> lessonService.getLessonById(COURSE_ID, SECTION_ID, LESSON_ID, STUDENT_EMAIL));
    }

    @Test
    void getLessonById_NonPreviewLesson_EnrolledStudent_ReturnsVideoUrl() {
        when(lessonRepository.findByIdAndSectionIdAndSectionCourseId(LESSON_ID, SECTION_ID, COURSE_ID))
                .thenReturn(Optional.of(lesson));
        when(userRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(student));
        when(enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), COURSE_ID)).thenReturn(true);

        LessonResponse response = lessonService.getLessonById(COURSE_ID, SECTION_ID, LESSON_ID, STUDENT_EMAIL);

        assertEquals(VIDEO_URL, response.videoUrl());
    }

    @Test
    void getLessonById_NonPreviewLesson_CourseInstructor_ReturnsVideoUrl() {
        when(lessonRepository.findByIdAndSectionIdAndSectionCourseId(LESSON_ID, SECTION_ID, COURSE_ID))
                .thenReturn(Optional.of(lesson));

        LessonResponse response = lessonService.getLessonById(COURSE_ID, SECTION_ID, LESSON_ID, INSTRUCTOR_EMAIL);

        assertEquals(VIDEO_URL, response.videoUrl());
    }

    @Test
    void getLessonById_PreviewLesson_AnonymousViewer_ReturnsVideoUrl() {
        lesson.setIsPreview(true);
        when(lessonRepository.findByIdAndSectionIdAndSectionCourseId(LESSON_ID, SECTION_ID, COURSE_ID))
                .thenReturn(Optional.of(lesson));

        LessonResponse response = lessonService.getLessonById(COURSE_ID, SECTION_ID, LESSON_ID, null);

        assertEquals(VIDEO_URL, response.videoUrl());
        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void getLessonById_UnknownLesson_ThrowsNotFound() {
        when(lessonRepository.findByIdAndSectionIdAndSectionCourseId(LESSON_ID, SECTION_ID, COURSE_ID))
                .thenReturn(Optional.empty());

        assertThrows(com.example.Skill_Hub_Learning_Platform.application.exceptions.ResourceNotFoundException.class,
                () -> lessonService.getLessonById(COURSE_ID, SECTION_ID, LESSON_ID, STUDENT_EMAIL));

        verify(enrollmentRepository, never()).existsByStudentIdAndCourseId(anyLong(), anyLong());
    }
}
