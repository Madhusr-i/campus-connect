package com.campusconnect.service;

import com.campusconnect.dto.admin.*;
import com.campusconnect.dto.application.JobApplicationDto;
import com.campusconnect.dto.company.CompanyProfileDto;
import com.campusconnect.dto.company.JobDto;
import com.campusconnect.entity.*;
import com.campusconnect.enums.*;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final FeedbackRepository feedbackRepository;
    private final CompanyService companyService;
    private final JobService jobService;
    private final NotificationService notificationService;

    public AdminService(
            UserRepository userRepository,
            CompanyProfileRepository companyProfileRepository,
            JobRepository jobRepository,
            JobApplicationRepository applicationRepository,
            FeedbackRepository feedbackRepository,
            CompanyService companyService,
            JobService jobService,
            NotificationService notificationService
    ) {
        this.userRepository = userRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.feedbackRepository = feedbackRepository;
        this.companyService = companyService;
        this.jobService = jobService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public AdminAnalyticsDto getAnalytics() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            byStatus.put(s.name(), applicationRepository.countByStatus(s));
        }

        return new AdminAnalyticsDto(
                userRepository.countByRole(Role.STUDENT),
                companyProfileRepository.count(),
                companyProfileRepository.countByVerificationStatus(VerificationStatus.VERIFIED),
                companyProfileRepository.countByVerificationStatus(VerificationStatus.PENDING),
                jobRepository.count(),
                jobRepository.countByApprovalStatus(JobApprovalStatus.APPROVED),
                jobRepository.countByApprovalStatus(JobApprovalStatus.PENDING),
                jobRepository.countByApprovalStatus(JobApprovalStatus.FLAGGED),
                applicationRepository.count(),
                applicationRepository.countByStatus(ApplicationStatus.ACCEPTED),
                applicationRepository.countByStatus(ApplicationStatus.SHORTLISTED),
                feedbackRepository.countByStatus(FeedbackStatus.OPEN),
                byStatus
        );
    }

    @Transactional(readOnly = true)
    public List<UserManagementDto> getAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(u -> new UserManagementDto(
                        u.getId(),
                        u.getFirstName(),
                        u.getLastName(),
                        u.getUsername(),
                        u.getEmail(),
                        u.getRole(),
                        u.isEmailVerified(),
                        u.isActive(),
                        u.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public UserManagementDto toggleUserActive(Long adminUserId, Long targetUserId) {
        if (adminUserId.equals(targetUserId)) {
            throw new BadRequestException("Administrators cannot deactivate their own account");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setActive(!user.isActive());
        user = userRepository.save(user);
        return new UserManagementDto(
                user.getId(), user.getFirstName(), user.getLastName(),
                user.getUsername(), user.getEmail(), user.getRole(),
                user.isEmailVerified(), user.isActive(), user.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<CompanyProfileDto> getAllCompanies() {
        return companyProfileRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(c -> companyService.toCompanyDto(c, false))
                .toList();
    }

    @Transactional
    public CompanyProfileDto verifyCompany(Long companyId, VerifyCompanyRequest req) {
        CompanyProfile company = companyProfileRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        company.setVerificationStatus(req.status());
        company.setVerificationNotes(StringUtils.hasText(req.notes()) ? req.notes().trim() : null);
        company.setVerifiedAt(req.status() == VerificationStatus.VERIFIED ? Instant.now() : null);
        company = companyProfileRepository.save(company);

        notificationService.createNotification(
                company.getUser(),
                "Company Verification: " + req.status().name(),
                "Your company verification status is now " + req.status().name()
                        + (StringUtils.hasText(req.notes()) ? ". Note: " + req.notes() : "."),
                NotificationType.APPROVAL,
                company.getId()
        );
        return companyService.toCompanyDto(company, false);
    }

    @Transactional(readOnly = true)
    public List<JobDto> getAllJobsForAdmin() {
        return jobRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(companyService::toJobDto)
                .toList();
    }

    @Transactional
    public JobDto moderateJob(Long jobId, ModerateJobRequest req) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        job.setApprovalStatus(req.status());
        job.setAdminRemarks(StringUtils.hasText(req.remarks()) ? req.remarks().trim() : null);
        if (req.status() == JobApprovalStatus.FLAGGED || req.status() == JobApprovalStatus.REJECTED) {
            job.setActive(false);
        } else if (req.status() == JobApprovalStatus.APPROVED) {
            job.setActive(true);
        }
        job = jobRepository.save(job);

        notificationService.createNotification(
                job.getCompanyProfile().getUser(),
                "Job Moderation Update: " + job.getTitle(),
                "Your job posting '" + job.getTitle() + "' status is now " + req.status().name()
                        + (StringUtils.hasText(req.remarks()) ? ". Remarks: " + req.remarks() : "."),
                NotificationType.APPROVAL,
                job.getId()
        );
        return companyService.toJobDto(job);
    }

    @Transactional
    public void deleteJobAsSpam(Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        User owner = job.getCompanyProfile().getUser();
        String title = job.getTitle();
        jobRepository.delete(job);
        notificationService.createNotification(
                owner,
                "Job Removed by Moderator",
                "Job posting '" + title + "' was removed by administration for policy/spam compliance.",
                NotificationType.APPROVAL,
                null
        );
    }

    @Transactional(readOnly = true)
    public List<JobApplicationDto> getAllApplications() {
        return applicationRepository.findAllByOrderByAppliedAtDesc()
                .stream()
                .map(jobService::toApplicationDto)
                .toList();
    }
}
