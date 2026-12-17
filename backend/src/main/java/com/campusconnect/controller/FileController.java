package com.campusconnect.controller;

import com.campusconnect.entity.Certificate;
import com.campusconnect.entity.CompanyProfile;
import com.campusconnect.entity.Resume;
import com.campusconnect.entity.StudentProfile;
import com.campusconnect.enums.Role;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.*;
import com.campusconnect.security.UserPrincipal;
import com.campusconnect.service.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final ResumeRepository resumeRepository;
    private final CertificateRepository certificateRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final JobApplicationRepository applicationRepository;
    private final FileStorageService fileStorageService;

    public FileController(
            ResumeRepository resumeRepository,
            CertificateRepository certificateRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            JobApplicationRepository applicationRepository,
            FileStorageService fileStorageService
    ) {
        this.resumeRepository = resumeRepository;
        this.certificateRepository = certificateRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.applicationRepository = applicationRepository;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/resume/{resumeId}")
    public ResponseEntity<Resource> downloadResume(
            @PathVariable Long resumeId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        authorizeStudentDocumentAccess(principal, resume.getStudentProfile());
        Resource resource = fileStorageService.loadAsResource(resume.getFilePath());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(resume.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + sanitizeHeaderFilename(resume.getFileName()) + "\"")
                .body(resource);
    }

    @GetMapping("/certificate/{certificateId}")
    public ResponseEntity<Resource> downloadCertificate(
            @PathVariable Long certificateId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Certificate cert = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found"));

        if (!StringUtils.hasText(cert.getFilePath())) {
            throw new ResourceNotFoundException("No file attached to this certificate");
        }
        authorizeStudentDocumentAccess(principal, cert.getStudentProfile());
        Resource resource = fileStorageService.loadAsResource(cert.getFilePath());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + sanitizeHeaderFilename(cert.getFileName()) + "\"")
                .body(resource);
    }

    @GetMapping("/public/student-photo/{studentId}")
    public ResponseEntity<Resource> getStudentPhoto(@PathVariable Long studentId) {
        StudentProfile profile = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        if (!StringUtils.hasText(profile.getProfilePhotoPath())) {
            throw new ResourceNotFoundException("Profile photo not found");
        }
        Resource resource = fileStorageService.loadAsResource(profile.getProfilePhotoPath());
        return ResponseEntity.ok()
                .contentType(detectImageMediaType(profile.getProfilePhotoPath()))
                .body(resource);
    }

    @GetMapping("/public/company-logo/{companyId}")
    public ResponseEntity<Resource> getCompanyLogo(@PathVariable Long companyId) {
        CompanyProfile company = companyProfileRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        if (!StringUtils.hasText(company.getLogoPath())) {
            throw new ResourceNotFoundException("Company logo not found");
        }
        Resource resource = fileStorageService.loadAsResource(company.getLogoPath());
        return ResponseEntity.ok()
                .contentType(detectImageMediaType(company.getLogoPath()))
                .body(resource);
    }

    private void authorizeStudentDocumentAccess(UserPrincipal principal, StudentProfile owner) {
        if (principal == null) {
            throw new ForbiddenException("Authentication required");
        }
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.STUDENT && owner.getUser().getId().equals(principal.getId())) {
            return;
        }
        if (principal.getRole() == Role.COMPANY) {
            CompanyProfile company = companyProfileRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ForbiddenException("Company profile not found"));
            boolean hasAppliedToCompany = applicationRepository.findByJobCompanyProfileIdOrderByAppliedAtDesc(company.getId())
                    .stream()
                    .anyMatch(app -> app.getStudentProfile().getId().equals(owner.getId()));
            if (hasAppliedToCompany) {
                return;
            }
        }
        throw new ForbiddenException("You are not authorized to access this private document");
    }

    private MediaType detectImageMediaType(String path) {
        String lower = path.toLowerCase();
        if (lower.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (lower.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }

    private String sanitizeHeaderFilename(String name) {
        if (!StringUtils.hasText(name)) return "document";
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
