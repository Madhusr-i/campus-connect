package com.campusconnect.controller;

import com.campusconnect.dto.ApiResponse;
import com.campusconnect.dto.admin.*;
import com.campusconnect.dto.application.JobApplicationDto;
import com.campusconnect.dto.common.FeedbackDto;
import com.campusconnect.dto.company.CompanyProfileDto;
import com.campusconnect.dto.company.JobDto;
import com.campusconnect.security.UserPrincipal;
import com.campusconnect.service.AdminService;
import com.campusconnect.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final FeedbackService feedbackService;

    public AdminController(AdminService adminService, FeedbackService feedbackService) {
        this.adminService = adminService;
        this.feedbackService = feedbackService;
    }

    @GetMapping("/analytics")
    public ApiResponse<AdminAnalyticsDto> getAnalytics() {
        return ApiResponse.ok(adminService.getAnalytics());
    }

    @GetMapping("/users")
    public ApiResponse<List<UserManagementDto>> getUsers() {
        return ApiResponse.ok(adminService.getAllUsers());
    }

    @PatchMapping("/users/{userId}/toggle-active")
    public ApiResponse<UserManagementDto> toggleUserActive(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId
    ) {
        return ApiResponse.ok("User status updated", adminService.toggleUserActive(principal.getId(), userId));
    }

    @GetMapping("/companies")
    public ApiResponse<List<CompanyProfileDto>> getCompanies() {
        return ApiResponse.ok(adminService.getAllCompanies());
    }

    @PatchMapping("/companies/{companyId}/verify")
    public ApiResponse<CompanyProfileDto> verifyCompany(
            @PathVariable Long companyId,
            @Valid @RequestBody VerifyCompanyRequest request
    ) {
        return ApiResponse.ok("Company verification updated", adminService.verifyCompany(companyId, request));
    }

    @GetMapping("/jobs")
    public ApiResponse<List<JobDto>> getAllJobs() {
        return ApiResponse.ok(adminService.getAllJobsForAdmin());
    }

    @PatchMapping("/jobs/{jobId}/moderate")
    public ApiResponse<JobDto> moderateJob(
            @PathVariable Long jobId,
            @Valid @RequestBody ModerateJobRequest request
    ) {
        return ApiResponse.ok("Job moderation updated", adminService.moderateJob(jobId, request));
    }

    @DeleteMapping("/jobs/{jobId}")
    public ApiResponse<Void> deleteSpamJob(@PathVariable Long jobId) {
        adminService.deleteJobAsSpam(jobId);
        return ApiResponse.okMessage("Job removed");
    }

    @GetMapping("/applications")
    public ApiResponse<List<JobApplicationDto>> getAllApplications() {
        return ApiResponse.ok(adminService.getAllApplications());
    }

    @GetMapping("/feedback")
    public ApiResponse<List<FeedbackDto>> getAllFeedback() {
        return ApiResponse.ok(feedbackService.getAllFeedback());
    }

    @PatchMapping("/feedback/{feedbackId}/respond")
    public ApiResponse<FeedbackDto> respondToFeedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long feedbackId,
            @Valid @RequestBody FeedbackRespondRequest request
    ) {
        return ApiResponse.ok("Feedback response saved", feedbackService.respondToFeedback(principal.getId(), feedbackId, request));
    }

    @DeleteMapping("/feedback/{feedbackId}")
    public ApiResponse<Void> deleteFeedback(@PathVariable Long feedbackId) {
        feedbackService.deleteFeedback(feedbackId);
        return ApiResponse.okMessage("Feedback deleted");
    }
}
