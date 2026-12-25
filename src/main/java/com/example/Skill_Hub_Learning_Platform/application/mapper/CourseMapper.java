package com.example.Skill_Hub_Learning_Platform.application.mapper;

import com.example.Skill_Hub_Learning_Platform.application.dto.request.CourseRequest;
import com.example.Skill_Hub_Learning_Platform.application.dto.response.CourseResponse;
import com.example.Skill_Hub_Learning_Platform.application.dto.response.LessonResponse;
import com.example.Skill_Hub_Learning_Platform.application.dto.response.SectionResponse;
import com.example.Skill_Hub_Learning_Platform.application.dto.response.UserResponse;
import com.example.Skill_Hub_Learning_Platform.domain.models.Course;
import com.example.Skill_Hub_Learning_Platform.domain.enums.CourseStatus;
import lombok.RequiredArgsConstructor;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CourseMapper {

    private static  UserMapper userMapper = new UserMapper();
    private final SectionMapper sectionMapper;

    public  Course toEntity(CourseRequest request) {
        return Course.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .price(request.getPrice())
                .level(request.getLevel())
                .status(request.getStatus() != null ? request.getStatus() : CourseStatus.DRAFT)
                .build();
    }

    public CourseResponse toResponse(Course course) {
        return toResponse(course, null);
    }

    public CourseResponse toResponse(Course course, Long currentUserId) {
        UserResponse instructor =
                userMapper.toUserResponse(course.getInstructor());
        boolean isOwner = currentUserId != null
                && course.getInstructor() != null
                && course.getInstructor().getId().equals(currentUserId);
        List<SectionResponse> sections = course.getSections().stream()
                .map(sectionMapper::toResponse)
                .toList();
        return CourseResponse.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .price(course.getPrice())
                .level(course.getLevel())
                .status(course.getStatus())
                .instructor(instructor)
                .sections(isOwner ? sections : maskNonPreviewVideos(sections))
                .totalEnrollments(course.getTotalEnrollments())
                .averageRating(course.getAverageRating())
                .isOwner(isOwner)
                .createdAt(course.getCreatedAt())
                .updatedAt(course.getUpdatedAt())
                .build();
    }

    /**
     * A lesson video is only served to the course owner in a course payload. Everyone else reads a
     * lesson's video through the lesson endpoint, which checks enrollment. Preview lessons stay open.
     */
    private List<SectionResponse> maskNonPreviewVideos(List<SectionResponse> sections) {
        return sections.stream()
                .map(section -> new SectionResponse(
                        section.id(),
                        section.title(),
                        section.orderIndex(),
                        section.lessons() == null
                                ? List.of()
                                : section.lessons().stream()
                                .map(this::maskNonPreviewVideo)
                                .toList()))
                .toList();
    }

    private LessonResponse maskNonPreviewVideo(LessonResponse lesson) {
        if (Boolean.TRUE.equals(lesson.isPreview())) {
            return lesson;
        }
        return new LessonResponse(
                lesson.id(),
                lesson.title(),
                null,
                lesson.duration(),
                lesson.isPreview(),
                lesson.orderIndex(),
                lesson.sectionId()
        );
    }

    public CourseResponse toCreationResponse(Course course) {
        UserResponse instructor =
                userMapper.toUserResponse(course.getInstructor());
        return CourseResponse.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .price(course.getPrice())
                .level(course.getLevel())
                .status(course.getStatus())
                .instructor(instructor)
                .sections(List.of())
                .totalEnrollments(0)
                .averageRating(0.0)
                .isOwner(true)
                .createdAt(course.getCreatedAt())
                .updatedAt(course.getUpdatedAt())
                .build();
    }
}