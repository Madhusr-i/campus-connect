package com.campusconnect.controller;

import com.campusconnect.dto.ApiResponse;
import com.campusconnect.dto.application.JobApplicationDto;
import com.campusconnect.security.UserPrincipal;
import com.campusconnect.service.JobService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
@PreAuthorize("hasRole('STUDENT')")
public class ApplicationController {

    private final JobService jobService;

    public ApplicationController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping("/my")
    public ApiResponse<List<JobApplicationDto>> getMyApplications(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(jobService.getStudentApplications(principal.getId()));
    }

    @PatchMapping("/{applicationId}/decline")
    public ApiResponse<JobApplicationDto> declineApplication(
            @PathVariable Long applicationId,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String reason = body != null ? body.get("reason") : null;
        return ApiResponse.ok("Application declined", jobService.declineApplication(principal.getId(), applicationId, reason));
    }
}
