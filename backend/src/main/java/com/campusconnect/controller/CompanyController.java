package com.campusconnect.controller;

import com.campusconnect.dto.ApiResponse;
import com.campusconnect.dto.company.*;
import com.campusconnect.security.UserPrincipal;
import com.campusconnect.service.CompanyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/company")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping("/profile")
    public ApiResponse<CompanyProfileDto> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(companyService.getMyCompanyProfile(principal.getId()));
    }

    @PutMapping("/profile")
    public ApiResponse<CompanyProfileDto> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CompanyProfileUpdateRequest request
    ) {
        return ApiResponse.ok("Company profile updated", companyService.updateCompanyProfile(principal.getId(), request));
    }

    @PostMapping(value = "/profile/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CompanyProfileDto> uploadLogo(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok("Company logo updated", companyService.uploadLogo(principal.getId(), file));
    }

    @GetMapping("/jobs")
    public ApiResponse<List<JobDto>> getCompanyJobs(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(companyService.getCompanyJobs(principal.getId()));
    }

    @PostMapping("/jobs")
    public ResponseEntity<ApiResponse<JobDto>> createJob(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody JobCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job submitted for admin approval", companyService.createJob(principal.getId(), request)));
    }

    @PutMapping("/jobs/{jobId}")
    public ApiResponse<JobDto> updateJob(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId,
            @Valid @RequestBody JobCreateRequest request
    ) {
        return ApiResponse.ok("Job updated and sent for re-approval", companyService.updateJob(principal.getId(), jobId, request));
    }

    @PatchMapping("/jobs/{jobId}/toggle-active")
    public ApiResponse<JobDto> toggleJobActive(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId
    ) {
        return ApiResponse.ok("Job visibility updated", companyService.toggleJobActive(principal.getId(), jobId));
    }

    @GetMapping("/jobs/{jobId}/applicants")
    public ApiResponse<List<ApplicantDetailDto>> getJobApplicants(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId
    ) {
        return ApiResponse.ok(companyService.getApplicantsForJob(principal.getId(), jobId));
    }

    @GetMapping("/applicants")
    public ApiResponse<List<ApplicantDetailDto>> getAllApplicants(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(companyService.getAllCompanyApplicants(principal.getId()));
    }

    @PatchMapping("/applications/{applicationId}/status")
    public ApiResponse<ApplicantDetailDto> updateApplicationStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId,
            @Valid @RequestBody UpdateApplicationStatusRequest request
    ) {
        return ApiResponse.ok("Application status updated",
                companyService.updateApplicationStatus(principal.getId(), applicationId, request));
    }

    @GetMapping("/interviews")
    public ApiResponse<List<InterviewScheduleDto>> getInterviews(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(companyService.getCompanyInterviews(principal.getId()));
    }

    @PostMapping("/interviews")
    public ResponseEntity<ApiResponse<InterviewScheduleDto>> scheduleInterview(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody InterviewScheduleRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Interview / drive scheduled", companyService.scheduleInterview(principal.getId(), request)));
    }
}
