package com.example.Skill_Hub_Learning_Platform.api.controller;

import com.example.Skill_Hub_Learning_Platform.application.dto.request.EnrollmentRequest;
import com.example.Skill_Hub_Learning_Platform.application.dto.request.ReviewRequest;
import com.example.Skill_Hub_Learning_Platform.application.exceptions.DuplicateResourceException;
import com.example.Skill_Hub_Learning_Platform.application.security.CustomUserDetailsService;
import com.example.Skill_Hub_Learning_Platform.application.security.JwtService;
import com.example.Skill_Hub_Learning_Platform.application.services.enrollment.EnrollmentService;
import com.example.Skill_Hub_Learning_Platform.application.services.review.ReviewService;
import com.example.Skill_Hub_Learning_Platform.application.services.section.SectionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Client errors must come back as 4xx, not as 500.
 */
@WebMvcTest(controllers = {EnrollmentController.class, ReviewController.class, SectionController.class})
@AutoConfigureMockMvc(addFilters = false)
class ErrorResponseIntegrationTest {

    private static final Authentication STUDENT =
            new UsernamePasswordAuthenticationToken("student@example.com", "n/a");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @MockitoBean
    private ReviewService reviewService;

    @MockitoBean
    private SectionService sectionService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private org.springframework.cache.CacheManager cacheManager;

    @Test
    void duplicateEnrollment_Returns409() throws Exception {
        when(enrollmentService.enroll(anyLong(), anyString()))
                .thenThrow(new DuplicateResourceException("Student is already enrolled in this course"));

        mockMvc.perform(post("/api/enrollments")
                        .principal(STUDENT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Student is already enrolled in this course"));
    }

    @Test
    void duplicateReview_Returns409() throws Exception {
        when(reviewService.createReview(anyLong(), any(ReviewRequest.class), anyString()))
                .thenThrow(new DuplicateResourceException("You have already reviewed this course"));

        mockMvc.perform(post("/api/courses/1/reviews")
                        .principal(STUDENT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"great\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You have already reviewed this course"));
    }

    @Test
    void malformedJsonBody_Returns400() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .principal(STUDENT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    void wrongTypedJsonBody_Returns400() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .principal(STUDENT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":\"not-a-number\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    void missingRequiredQueryParameter_Returns400() throws Exception {
        mockMvc.perform(get("/api/courses/1/sections/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required parameter: title"));
    }

    @Test
    void unknownUrl_Returns404() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Resource not found"));
    }
}
