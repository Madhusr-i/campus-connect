package com.campusconnect.service;

import com.campusconnect.dto.application.ApplicationTimelineItemDto;
import com.campusconnect.dto.application.ApplyJobRequest;
import com.campusconnect.dto.application.JobApplicationDto;
import com.campusconnect.dto.application.JobMatchResultDto;
import com.campusconnect.dto.company.CompanyProfileDto;
import com.campusconnect.dto.company.JobDto;
import com.campusconnect.entity.*;
import com.campusconnect.enums.ApplicationStatus;
import com.campusconnect.enums.JobApprovalStatus;
import com.campusconnect.enums.NotificationType;
import com.campusconnect.enums.VerificationStatus;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ConflictException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final JobApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final ResumeRepository resumeRepository;
    private final BookmarkRepository bookmarkRepository;
    private final FollowedCompanyRepository followedCompanyRepository;
    private final SmartMatchingService smartMatchingService;
    private final NotificationService notificationService;

    public JobService(
            JobRepository jobRepository,
            CompanyProfileRepository companyProfileRepository,
            StudentProfileRepository studentProfileRepository,
            JobApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            ResumeRepository resumeRepository,
            BookmarkRepository bookmarkRepository,
            FollowedCompanyRepository followedCompanyRepository,
            SmartMatchingService smartMatchingService,
            NotificationService notificationService
    ) {
        this.jobRepository = jobRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.resumeRepository = resumeRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.followedCompanyRepository = followedCompanyRepository;
        this.smartMatchingService = smartMatchingService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<JobDto> searchPublicJobs(
            String keyword,
            String company,
            String role,
            String location,
            String skill,
            boolean eligibleOnly,
            Long currentStudentUserId
    ) {
        StudentProfile student = currentStudentUserId != null
                ? studentProfileRepository.findByUserId(currentStudentUserId).orElse(null)
                : null;

        List<Job> jobs = jobRepository.searchApprovedJobs(
                blankToNull(keyword),
                blankToNull(company),
                blankToNull(role),
                blankToNull(location),
                blankToNull(skill)
        );

        return jobs.stream()
                .map(job -> toPublicJobDto(job, student))
                .filter(dto -> !eligibleOnly || (dto.matchResult() != null && dto.matchResult().eligible()))
                .toList();
    }

    @Transactional(readOnly = true)
    public JobDto getPublicJobDetail(Long jobId, Long currentStudentUserId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (job.getApprovalStatus() != JobApprovalStatus.APPROVED || !job.isActive()
                || job.getCompanyProfile().getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ResourceNotFoundException("Job is not publicly available");
        }
        StudentProfile student = currentStudentUserId != null
                ? studentProfileRepository.findByUserId(currentStudentUserId).orElse(null)
                : null;
        return toPublicJobDto(job, student);
    }

    @Transactional(readOnly = true)
    public List<CompanyProfileDto> listVerifiedCompanies(Long currentStudentUserId) {
        StudentProfile student = currentStudentUserId != null
                ? studentProfileRepository.findByUserId(currentStudentUserId).orElse(null)
                : null;

        return companyProfileRepository.findByVerificationStatusOrderByCreatedAtDesc(VerificationStatus.VERIFIED)
                .stream()
                .map(c -> toPublicCompanyDto(c, student))
                .toList();
    }

    @Transactional(readOnly = true)
    public CompanyProfileDto getCompanyPublicDetail(Long companyId, Long currentStudentUserId) {
        CompanyProfile company = companyProfileRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        StudentProfile student = currentStudentUserId != null
                ? studentProfileRepository.findByUserId(currentStudentUserId).orElse(null)
                : null;
        return toPublicCompanyDto(company, student);
    }

    @Transactional
    public JobApplicationDto applyForJob(Long userId, Long jobId, ApplyJobRequest req) {
        StudentProfile student = studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        if (job.getApprovalStatus() != JobApprovalStatus.APPROVED || !job.isActive()
                || job.getCompanyProfile().getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new BadRequestException("This job is currently not accepting applications");
        }

        if (job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(LocalDate.now())) {
            throw new BadRequestException("Application deadline for this job has passed");
        }

        if (applicationRepository.existsByJobIdAndStudentProfileId(jobId, student.getId())) {
            throw new ConflictException("You have already applied to this job");
        }

        JobMatchResultDto match = smartMatchingService.evaluateJobMatch(student, job);
        if (!match.eligible()) {
            throw new BadRequestException("You are not eligible to apply: " + String.join("; ", match.eligibilityIssues()));
        }

        Resume resume;
        if (req != null && req.resumeId() != null) {
            resume = resumeRepository.findById(req.resumeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected resume not found"));
            if (!resume.getStudentProfile().getId().equals(student.getId())) {
                throw new ForbiddenException("Cannot attach another student's resume");
            }
        } else {
            resume = resumeRepository.findFirstByStudentProfileIdAndPrimaryTrueOrderByUploadedAtDesc(student.getId())
                    .orElseGet(() -> student.getResumes().stream().findFirst()
                            .orElseThrow(() -> new BadRequestException("Please upload a resume before applying")));
        }

        JobApplication app = new JobApplication();
        app.setJob(job);
        app.setStudentProfile(student);
        app.setResume(resume);
        app.setCoverNote(req != null && StringUtils.hasText(req.coverNote()) ? req.coverNote().trim() : null);
        app.setStatus(ApplicationStatus.APPLIED);
        app.setMatchPercentage(match.matchPercentage());
        app.setMatchExplanation(String.join(" | ", match.explanationPoints()));
        app = applicationRepository.save(app);

        ApplicationStatusHistory initialHistory = new ApplicationStatusHistory();
        initialHistory.setApplication(app);
        initialHistory.setPreviousStatus(null);
        initialHistory.setNewStatus(ApplicationStatus.APPLIED);
        initialHistory.setChangedByUser(student.getUser());
        initialHistory.setRemarks("Application submitted with " + match.matchPercentage() + "% profile match.");
        historyRepository.save(initialHistory);

        // Notify recruiter / company
        User companyUser = job.getCompanyProfile().getUser();
        String studentFullName = student.getUser().getFirstName() + " " + student.getUser().getLastName();
        notificationService.createNotification(
                companyUser,
                "New Applicant: " + studentFullName,
                studentFullName + " applied for " + job.getTitle() + " (" + match.matchPercentage() + "% match).",
                NotificationType.APPLICATION,
                app.getId()
        );

        return toApplicationDto(app);
    }

    @Transactional(readOnly = true)
    public List<JobApplicationDto> getStudentApplications(Long userId) {
        StudentProfile student = studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        return applicationRepository.findByStudentProfileIdOrderByAppliedAtDesc(student.getId())
                .stream()
                .map(this::toApplicationDto)
                .toList();
    }

    @Transactional
    public JobApplicationDto declineApplication(Long userId, Long applicationId, String reason) {
        StudentProfile student = studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        JobApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        if (!app.getStudentProfile().getId().equals(student.getId())) {
            throw new ForbiddenException("Cannot decline another student's application");
        }
        if (app.getStatus() == ApplicationStatus.REJECTED || app.getStatus() == ApplicationStatus.DECLINED) {
            throw new BadRequestException("Application is already " + app.getStatus().name());
        }

        ApplicationStatus previous = app.getStatus();
        app.setStatus(ApplicationStatus.DECLINED);
        app = applicationRepository.save(app);

        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setApplication(app);
        history.setPreviousStatus(previous);
        history.setNewStatus(ApplicationStatus.DECLINED);
        history.setChangedByUser(student.getUser());
        history.setRemarks(StringUtils.hasText(reason) ? reason.trim() : "Candidate declined / withdrew application");
        historyRepository.save(history);

        notificationService.createNotification(
                app.getJob().getCompanyProfile().getUser(),
                "Candidate Declined: " + app.getJob().getTitle(),
                student.getUser().getFirstName() + " " + student.getUser().getLastName() + " declined/withdrew their application.",
                NotificationType.APPLICATION,
                app.getId()
        );

        return toApplicationDto(app);
    }

    public JobApplicationDto toApplicationDto(JobApplication app) {
        Job j = app.getJob();
        CompanyProfile c = j.getCompanyProfile();
        StudentProfile s = app.getStudentProfile();
        User su = s.getUser();

        List<ApplicationTimelineItemDto> timeline = historyRepository
                .findByApplicationIdOrderByChangedAtAsc(app.getId())
                .stream()
                .map(h -> new ApplicationTimelineItemDto(
                        h.getId(),
                        h.getPreviousStatus(),
                        h.getNewStatus(),
                        h.getChangedByUser() != null
                                ? h.getChangedByUser().getFirstName() + " " + h.getChangedByUser().getLastName()
                                : "System",
                        h.getRemarks(),
                        h.getChangedAt()
                ))
                .toList();

        return new JobApplicationDto(
                app.getId(),
                j.getId(),
                j.getTitle(),
                j.getRoleName(),
                j.getLocation(),
                j.getSalaryPackage(),
                c.getId(),
                c.getCompanyName(),
                StringUtils.hasText(c.getLogoPath()) ? "/api/files/public/company-logo/" + c.getId() : null,
                s.getId(),
                su.getFirstName() + " " + su.getLastName(),
                su.getEmail(),
                app.getStatus(),
                app.getMatchPercentage(),
                app.getMatchExplanation(),
                app.getCoverNote(),
                app.getRecruiterNotes(),
                app.getResume() != null ? app.getResume().getId() : null,
                app.getResume() != null ? app.getResume().getFileName() : null,
                app.getResume() != null ? "/api/files/resume/" + app.getResume().getId() : null,
                app.getAppliedAt(),
                app.getUpdatedAt(),
                timeline
        );
    }

    private JobDto toPublicJobDto(Job j, StudentProfile student) {
        CompanyProfile c = j.getCompanyProfile();
        boolean bookmarked = student != null && bookmarkRepository.existsByStudentProfileIdAndJobId(student.getId(), j.getId());
        boolean applied = student != null && applicationRepository.existsByJobIdAndStudentProfileId(j.getId(), student.getId());
        JobMatchResultDto match = student != null ? smartMatchingService.evaluateJobMatch(student, j) : null;

        return new JobDto(
                j.getId(),
                c.getId(),
                c.getCompanyName(),
                c.getIndustry(),
                c.getLocation(),
                StringUtils.hasText(c.getLogoPath()) ? "/api/files/public/company-logo/" + c.getId() : null,
                c.getVerificationStatus(),
                j.getTitle(),
                j.getRoleName(),
                j.getDescription(),
                smartMatchingService.parseRequiredSkills(j.getRequiredSkills()),
                j.getSalaryPackage(),
                j.getLocation(),
                j.getJobType(),
                j.getEligibilityCriteria(),
                j.getMinCgpa(),
                j.getMinExperienceYears(),
                j.isExperienceRequired(),
                j.getApplicationDeadline(),
                j.getOpeningsCount(),
                j.getApprovalStatus(),
                j.getAdminRemarks(),
                j.isActive(),
                applicationRepository.countByJobId(j.getId()),
                bookmarked,
                applied,
                match,
                j.getCreatedAt()
        );
    }

    private CompanyProfileDto toPublicCompanyDto(CompanyProfile c, StudentProfile student) {
        boolean following = student != null && followedCompanyRepository
                .existsByStudentProfileIdAndCompanyProfileId(student.getId(), c.getId());
        long openJobs = jobRepository.findByCompanyProfileIdOrderByCreatedAtDesc(c.getId())
                .stream()
                .filter(j -> j.getApprovalStatus() == JobApprovalStatus.APPROVED && j.isActive())
                .count();
        return new CompanyProfileDto(
                c.getId(),
                c.getUser().getId(),
                c.getCompanyName(),
                c.getIndustry(),
                c.getDescription(),
                c.getWebsite(),
                c.getLocation(),
                c.getContactEmail(),
                c.getContactPhone(),
                StringUtils.hasText(c.getLogoPath()) ? "/api/files/public/company-logo/" + c.getId() : null,
                c.getVerificationStatus(),
                c.getVerificationNotes(),
                c.getVerifiedAt(),
                followedCompanyRepository.countByCompanyProfileId(c.getId()),
                following,
                openJobs,
                c.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
