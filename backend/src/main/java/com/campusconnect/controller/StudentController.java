package com.campusconnect.controller;

import com.campusconnect.dto.ApiResponse;
import com.campusconnect.dto.company.CompanyProfileDto;
import com.campusconnect.dto.company.InterviewScheduleDto;
import com.campusconnect.dto.company.JobDto;
import com.campusconnect.dto.student.*;
import com.campusconnect.security.UserPrincipal;
import com.campusconnect.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/profile")
    public ApiResponse<StudentProfileDto> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(studentService.getMyProfile(principal.getId()));
    }

    @PutMapping("/profile")
    public ApiResponse<StudentProfileDto> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StudentProfileUpdateRequest request
    ) {
        return ApiResponse.ok("Profile updated successfully", studentService.updateProfile(principal.getId(), request));
    }

    @PostMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<StudentProfileDto> uploadPhoto(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok("Profile photo uploaded", studentService.uploadProfilePhoto(principal.getId(), file));
    }

    @PostMapping("/skills")
    public ApiResponse<StudentProfileDto> addSkill(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SkillInputDto request
    ) {
        return ApiResponse.ok("Skill added", studentService.addSkill(principal.getId(), request));
    }

    @DeleteMapping("/skills/{studentSkillId}")
    public ApiResponse<StudentProfileDto> removeSkill(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long studentSkillId
    ) {
        return ApiResponse.ok("Skill removed", studentService.removeSkill(principal.getId(), studentSkillId));
    }

    @PostMapping(value = "/certificates", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<StudentProfileDto>> addCertificate(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("title") String title,
            @RequestParam("issuingOrganization") String issuingOrganization,
            @RequestParam(value = "issueDate", required = false) LocalDate issueDate,
            @RequestParam(value = "credentialId", required = false) String credentialId,
            @RequestParam(value = "credentialUrl", required = false) String credentialUrl,
            @RequestParam(value = "file", required = false) MultipartFile file
    ) {
        CertificateRequest req = new CertificateRequest(title, issuingOrganization, issueDate, credentialId, credentialUrl);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Certificate added", studentService.addCertificate(principal.getId(), req, file)));
    }

    @DeleteMapping("/certificates/{certificateId}")
    public ApiResponse<StudentProfileDto> deleteCertificate(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long certificateId
    ) {
        return ApiResponse.ok("Certificate removed", studentService.deleteCertificate(principal.getId(), certificateId));
    }

    @PostMapping(value = "/resumes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ResumeDto>> uploadResume(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Resume uploaded successfully", studentService.uploadResume(principal.getId(), file)));
    }

    @DeleteMapping("/resumes/{resumeId}")
    public ApiResponse<Void> deleteResume(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long resumeId
    ) {
        studentService.deleteResume(principal.getId(), resumeId);
        return ApiResponse.okMessage("Resume deleted");
    }

    @GetMapping("/bookmarks")
    public ApiResponse<List<JobDto>> getBookmarks(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(studentService.getBookmarkedJobs(principal.getId()));
    }

    @PostMapping("/bookmarks/{jobId}")
    public ApiResponse<Map<String, Boolean>> toggleBookmark(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long jobId
    ) {
        boolean bookmarked = studentService.toggleBookmark(principal.getId(), jobId);
        return ApiResponse.ok(bookmarked ? "Job bookmarked" : "Bookmark removed", Map.of("bookmarked", bookmarked));
    }

    @GetMapping("/following")
    public ApiResponse<List<CompanyProfileDto>> getFollowedCompanies(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(studentService.getFollowedCompanies(principal.getId()));
    }

    @PostMapping("/follow/{companyId}")
    public ApiResponse<Map<String, Boolean>> toggleFollowCompany(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long companyId
    ) {
        boolean following = studentService.toggleFollowCompany(principal.getId(), companyId);
        return ApiResponse.ok(following ? "Company followed" : "Company unfollowed", Map.of("following", following));
    }

    @GetMapping("/interviews")
    public ApiResponse<List<InterviewScheduleDto>> getInterviews(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(studentService.getStudentInterviews(principal.getId()));
    }
}
