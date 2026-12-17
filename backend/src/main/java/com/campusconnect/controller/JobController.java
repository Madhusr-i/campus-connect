package com.campusconnect.controller;

import com.campusconnect.dto.ApiResponse;
import com.campusconnect.dto.application.ApplyJobRequest;
import com.campusconnect.dto.application.JobApplicationDto;
import com.campusconnect.dto.company.CompanyProfileDto;
import com.campusconnect.dto.company.JobDto;
import com.campusconnect.entity.Skill;
import com.campusconnect.enums.Role;
import com.campusconnect.repository.SkillRepository;
import com.campusconnect.security.UserPrincipal;
import com.campusconnect.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class JobController {

    private final JobService jobService;
    private final SkillRepository skillRepository;

    public JobController(JobService jobService, SkillRepository skillRepository) {
        this.jobService = jobService;
        this.skillRepository = skillRepository;
    }

    @GetMapping("/jobs")
    public ApiResponse<List<JobDto>> listPublicJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "false") boolean eligibleOnly,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long studentUserId = (principal != null && principal.getRole() == Role.STUDENT) ? principal.getId() : null;
        return ApiResponse.ok(jobService.searchPublicJobs(keyword, company, role, location, skill, eligibleOnly, studentUserId));
    }

    @GetMapping("/jobs/{jobId}")
    public ApiResponse<JobDto> getJobDetail(
            @PathVariable Long jobId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long studentUserId = (principal != null && principal.getRole() == Role.STUDENT) ? principal.getId() : null;
        return ApiResponse.ok(jobService.getPublicJobDetail(jobId, studentUserId));
    }

    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/jobs/{jobId}/apply")
    public ResponseEntity<ApiResponse<JobApplicationDto>> applyToJob(
            @PathVariable Long jobId,
            @Valid @RequestBody(required = false) ApplyJobRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        JobApplicationDto created = jobService.applyForJob(principal.getId(), jobId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Application submitted successfully", created));
    }

    @GetMapping("/companies")
    public ApiResponse<List<CompanyProfileDto>> listCompanies(@AuthenticationPrincipal UserPrincipal principal) {
        Long studentUserId = (principal != null && principal.getRole() == Role.STUDENT) ? principal.getId() : null;
        return ApiResponse.ok(jobService.listVerifiedCompanies(studentUserId));
    }

    @GetMapping("/companies/{companyId}")
    public ApiResponse<CompanyProfileDto> getCompanyDetail(
            @PathVariable Long companyId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long studentUserId = (principal != null && principal.getRole() == Role.STUDENT) ? principal.getId() : null;
        return ApiResponse.ok(jobService.getCompanyPublicDetail(companyId, studentUserId));
    }

    @GetMapping("/skills")
    public ApiResponse<List<String>> listSkills(@RequestParam(required = false) String q) {
        List<Skill> skills = (q == null || q.isBlank())
                ? skillRepository.findAllByOrderByNameAsc()
                : skillRepository.findByNameContainingIgnoreCaseOrderByNameAsc(q.trim());
        return ApiResponse.ok(skills.stream().map(Skill::getName).toList());
    }
}
