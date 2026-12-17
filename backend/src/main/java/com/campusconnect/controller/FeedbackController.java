package com.campusconnect.controller;

import com.campusconnect.dto.ApiResponse;
import com.campusconnect.dto.common.FeedbackCreateRequest;
import com.campusconnect.dto.common.FeedbackDto;
import com.campusconnect.security.UserPrincipal;
import com.campusconnect.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FeedbackDto>> submitFeedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody FeedbackCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Feedback submitted successfully", feedbackService.submitFeedback(principal.getId(), request)));
    }

    @GetMapping("/my")
    public ApiResponse<List<FeedbackDto>> getMyFeedback(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(feedbackService.getMyFeedback(principal.getId()));
    }
}
