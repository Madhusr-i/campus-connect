package com.campusconnect.service;

import com.campusconnect.dto.application.ApplicationTimelineItemDto;
import com.campusconnect.dto.company.*;
import com.campusconnect.dto.student.CertificateDto;
import com.campusconnect.dto.student.StudentSkillDto;
import com.campusconnect.entity.*;
import com.campusconnect.enums.*;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CompanyService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a z").withZone(ZoneId.systemDefault());

    private final CompanyProfileRepository companyProfileRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final InterviewScheduleRepository interviewRepository;
    private final FollowedCompanyRepository followedCompanyRepository;
    private final FileStorageService fileStorageService;
    private final SmartMatchingService smartMatchingService;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public CompanyService(
            CompanyProfileRepository companyProfileRepository,
            JobRepository jobRepository,
            JobApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            InterviewScheduleRepository interviewRepository,
            FollowedCompanyRepository followedCompanyRepository,
            FileStorageService fileStorageService,
            SmartMatchingService smartMatchingService,
            NotificationService notificationService,
            EmailService emailService
    ) {
        this.companyProfileRepository = companyProfileRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.interviewRepository = interviewRepository;
        this.followedCompanyRepository = followedCompanyRepository;
        this.fileStorageService = fileStorageService;
        this.smartMatchingService = smartMatchingService;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public CompanyProfileDto getMyCompanyProfile(Long userId) {
        CompanyProfile company = getCompanyByUserId(userId);
        return toCompanyDto(company, false);
    }

    @Transactional
    public CompanyProfileDto updateCompanyProfile(Long userId, CompanyProfileUpdateRequest req) {
        CompanyProfile company = getCompanyByUserId(userId);
        company.setCompanyName(req.companyName().trim());
        company.setIndustry(trimOrNull(req.industry()));
        company.setDescription(trimOrNull(req.description()));
        company.setWebsite(trimOrNull(req.website()));
        company.setLocation(trimOrNull(req.location()));
        company.setContactEmail(trimOrNull(req.contactEmail()));
        company.setContactPhone(trimOrNull(req.contactPhone()));
        company = companyProfileRepository.save(company);
        return toCompanyDto(company, false);
    }

    @Transactional
    public CompanyProfileDto uploadLogo(Long userId, MultipartFile file) {
        CompanyProfile company = getCompanyByUserId(userId);
        FileStorageService.StoredFile stored = fileStorageService.storeImage(file, "logos");
        if (StringUtils.hasText(company.getLogoPath())) {
            fileStorageService.deleteIfExists(company.getLogoPath());
        }
        company.setLogoPath(stored.relativePath());
        company.setLogoName(stored.originalFileName());
        company = companyProfileRepository.save(company);
        return toCompanyDto(company, false);
    }

    @Transactional
    public JobDto createJob(Long userId, JobCreateRequest req) {
        CompanyProfile company = getCompanyByUserId(userId);
        if (company.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ForbiddenException("Your company must be verified by an administrator before posting jobs.");
        }

        Job job = new Job();
        job.setCompanyProfile(company);
        applyJobFields(job, req);
        job.setApprovalStatus(JobApprovalStatus.PENDING); // Always requires admin approval before going public
        job.setActive(true);
        job = jobRepository.save(job);
        return toJobDto(job);
    }

    @Transactional
    public JobDto updateJob(Long userId, Long jobId, JobCreateRequest req) {
        CompanyProfile company = getCompanyByUserId(userId);
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (!job.getCompanyProfile().getId().equals(company.getId())) {
            throw new ForbiddenException("You can only edit your own job postings");
        }
        applyJobFields(job, req);
        job.setApprovalStatus(JobApprovalStatus.PENDING); // Re-review after edits
        job = jobRepository.save(job);
        return toJobDto(job);
    }

    @Transactional
    public JobDto toggleJobActive(Long userId, Long jobId) {
        CompanyProfile company = getCompanyByUserId(userId);
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (!job.getCompanyProfile().getId().equals(company.getId())) {
            throw new ForbiddenException("Cannot modify another company's job");
        }
        job.setActive(!job.isActive());
        job = jobRepository.save(job);
        return toJobDto(job);
    }

    @Transactional(readOnly = true)
    public List<JobDto> getCompanyJobs(Long userId) {
        CompanyProfile company = getCompanyByUserId(userId);
        return jobRepository.findByCompanyProfileIdOrderByCreatedAtDesc(company.getId())
                .stream()
                .map(this::toJobDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicantDetailDto> getApplicantsForJob(Long userId, Long jobId) {
        CompanyProfile company = getCompanyByUserId(userId);
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (!job.getCompanyProfile().getId().equals(company.getId())) {
            throw new ForbiddenException("You can only view applicants for your own jobs");
        }
        return applicationRepository.findByJobIdOrderByAppliedAtDesc(jobId)
                .stream()
                .map(this::toApplicantDetailDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicantDetailDto> getAllCompanyApplicants(Long userId) {
        CompanyProfile company = getCompanyByUserId(userId);
        return applicationRepository.findByJobCompanyProfileIdOrderByAppliedAtDesc(company.getId())
                .stream()
                .map(this::toApplicantDetailDto)
                .toList();
    }

    @Transactional
    public ApplicantDetailDto updateApplicationStatus(Long userId, Long applicationId, UpdateApplicationStatusRequest req) {
        CompanyProfile company = getCompanyByUserId(userId);
        JobApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        if (!application.getJob().getCompanyProfile().getId().equals(company.getId())) {
            throw new ForbiddenException("You can only update applications for your own company's jobs");
        }

        if (req.status() == ApplicationStatus.DECLINED || req.status() == ApplicationStatus.APPLIED) {
            throw new BadRequestException("Recruiters can update status to SHORTLISTED, ACCEPTED, or REJECTED");
        }

        ApplicationStatus previousStatus = application.getStatus();
        application.setStatus(req.status());
        if (StringUtils.hasText(req.recruiterNotes())) {
            application.setRecruiterNotes(req.recruiterNotes().trim());
        }
        application = applicationRepository.save(application);

        ApplicationStatusHistory historyItem = new ApplicationStatusHistory();
        historyItem.setApplication(application);
        historyItem.setPreviousStatus(previousStatus);
        historyItem.setNewStatus(req.status());
        historyItem.setChangedByUser(company.getUser());
        historyItem.setRemarks(StringUtils.hasText(req.remarks())
                ? req.remarks().trim()
                : "Status updated by " + company.getCompanyName());
        historyRepository.save(historyItem);

        User studentUser = application.getStudentProfile().getUser();
        notificationService.createNotification(
                studentUser,
                "Application Status: " + req.status().name(),
                "Your application for " + application.getJob().getTitle() + " at " + company.getCompanyName()
                        + " is now " + req.status().name() + ".",
                NotificationType.APPLICATION,
                application.getId()
        );

        emailService.sendApplicationStatusEmail(
                studentUser.getEmail(),
                studentUser.getFirstName(),
                application.getJob().getTitle(),
                company.getCompanyName(),
                req.status().name(),
                req.remarks()
        );

        return toApplicantDetailDto(application);
    }

    @Transactional
    public InterviewScheduleDto scheduleInterview(Long userId, InterviewScheduleRequest req) {
        CompanyProfile company = getCompanyByUserId(userId);
        Job job = jobRepository.findById(req.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (!job.getCompanyProfile().getId().equals(company.getId())) {
            throw new ForbiddenException("Cannot schedule interview for another company's job");
        }

        JobApplication application = null;
        StudentProfile studentProfile = null;
        if (req.applicationId() != null) {
            application = applicationRepository.findById(req.applicationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
            if (!application.getJob().getId().equals(job.getId())) {
                throw new BadRequestException("Application does not belong to the specified job");
            }
            studentProfile = application.getStudentProfile();
        }

        InterviewSchedule schedule = new InterviewSchedule();
        schedule.setCompanyProfile(company);
        schedule.setJob(job);
        schedule.setApplication(application);
        schedule.setStudentProfile(studentProfile);
        schedule.setTitle(req.title().trim());
        schedule.setDriveType(req.driveType());
        schedule.setScheduledAt(req.scheduledAt());
        schedule.setMode(req.mode());
        schedule.setLocationOrLink(req.locationOrLink().trim());
        schedule.setInstructions(trimOrNull(req.instructions()));
        schedule.setStatus(InterviewStatus.SCHEDULED);
        schedule = interviewRepository.save(schedule);

        String formattedTime = DATE_FORMATTER.format(schedule.getScheduledAt());

        if (studentProfile != null) {
            User studentUser = studentProfile.getUser();
            notificationService.createNotification(
                    studentUser,
                    "Interview Scheduled: " + schedule.getTitle(),
                    company.getCompanyName() + " scheduled an interview on " + formattedTime,
                    NotificationType.INTERVIEW,
                    schedule.getId()
            );
            emailService.sendInterviewScheduledEmail(
                    studentUser.getEmail(),
                    studentUser.getFirstName(),
                    schedule.getTitle(),
                    company.getCompanyName(),
                    formattedTime,
                    schedule.getMode().name(),
                    schedule.getLocationOrLink()
            );
        } else {
            // Notify all active applicants of the job for a placement drive
            List<JobApplication> applicants = applicationRepository.findByJobIdOrderByAppliedAtDesc(job.getId());
            for (JobApplication app : applicants) {
                if (app.getStatus() == ApplicationStatus.REJECTED || app.getStatus() == ApplicationStatus.DECLINED) {
                    continue;
                }
                User studentUser = app.getStudentProfile().getUser();
                notificationService.createNotification(
                        studentUser,
                        "Placement Drive Scheduled: " + schedule.getTitle(),
                        company.getCompanyName() + " scheduled a drive for " + job.getTitle() + " on " + formattedTime,
                        NotificationType.INTERVIEW,
                        schedule.getId()
                );
            }
        }

        return toInterviewDto(schedule);
    }

    @Transactional(readOnly = true)
    public List<InterviewScheduleDto> getCompanyInterviews(Long userId) {
        CompanyProfile company = getCompanyByUserId(userId);
        return interviewRepository.findByCompanyProfileIdOrderByScheduledAtAsc(company.getId())
                .stream()
                .map(CompanyService::toInterviewDto)
                .toList();
    }

    public CompanyProfile getCompanyByUserId(Long userId) {
        return companyProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Company profile not found"));
    }

    private void applyJobFields(Job job, JobCreateRequest req) {
        job.setTitle(req.title().trim());
        job.setRoleName(req.roleName().trim());
        job.setDescription(req.description().trim());
        job.setRequiredSkills(req.requiredSkills().trim());
        job.setSalaryPackage(trimOrNull(req.salaryPackage()));
        job.setLocation(req.location().trim());
        job.setJobType(req.jobType() == null ? JobType.FULL_TIME : req.jobType());
        job.setEligibilityCriteria(trimOrNull(req.eligibilityCriteria()));
        job.setMinCgpa(req.minCgpa() == null ? BigDecimal.ZERO : req.minCgpa());
        job.setExperienceRequired(req.experienceRequired());
        job.setMinExperienceYears(req.experienceRequired() && req.minExperienceYears() != null
                ? req.minExperienceYears() : BigDecimal.ZERO);
        job.setApplicationDeadline(req.applicationDeadline());
        job.setOpeningsCount(req.openingsCount() == null ? 1 : req.openingsCount());
    }

    public CompanyProfileDto toCompanyDto(CompanyProfile c, boolean following) {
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

    public JobDto toJobDto(Job j) {
        CompanyProfile c = j.getCompanyProfile();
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
                false,
                false,
                null,
                j.getCreatedAt()
        );
    }

    private ApplicantDetailDto toApplicantDetailDto(JobApplication app) {
        StudentProfile s = app.getStudentProfile();
        User u = s.getUser();
        List<StudentSkillDto> skills = s.getStudentSkills().stream()
                .map(ss -> new StudentSkillDto(ss.getId(), ss.getSkill().getId(), ss.getSkill().getName(),
                        ss.getSkill().getCategory(), ss.getProficiency()))
                .toList();

        List<CertificateDto> certs = s.getCertificates().stream()
                .map(c -> new CertificateDto(c.getId(), c.getTitle(), c.getIssuingOrganization(),
                        c.getIssueDate(), c.getCredentialId(), c.getCredentialUrl(),
                        StringUtils.hasText(c.getFilePath()), c.getFileName(),
                        StringUtils.hasText(c.getFilePath()) ? "/api/files/certificate/" + c.getId() : null,
                        c.getCreatedAt()))
                .toList();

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

        Resume resume = app.getResume();
        return new ApplicantDetailDto(
                app.getId(),
                app.getJob().getId(),
                app.getJob().getTitle(),
                s.getId(),
                u.getFirstName() + " " + u.getLastName(),
                u.getUsername(),
                u.getEmail(),
                s.getPhone(),
                s.getCollegeName(),
                s.getDegree(),
                s.getBranch(),
                s.getGraduationYear(),
                s.getCgpa(),
                s.isHasExperience(),
                s.getYearsOfExperience(),
                s.getPreviousJobTitle(),
                s.getPreviousCompany(),
                s.getExperienceSummary(),
                s.getLinkedinUrl(),
                s.getGithubUrl(),
                s.getPortfolioUrl(),
                StringUtils.hasText(s.getProfilePhotoPath()) ? "/api/files/public/student-photo/" + s.getId() : null,
                app.getMatchPercentage(),
                app.getMatchExplanation(),
                s.getResumeScore(),
                s.getPlacementReadinessScore(),
                app.getStatus(),
                app.getCoverNote(),
                app.getRecruiterNotes(),
                resume != null ? resume.getId() : null,
                resume != null ? resume.getFileName() : null,
                resume != null ? "/api/files/resume/" + resume.getId() : null,
                skills,
                certs,
                timeline,
                app.getAppliedAt(),
                app.getUpdatedAt()
        );
    }

    public static InterviewScheduleDto toInterviewDto(InterviewSchedule i) {
        return new InterviewScheduleDto(
                i.getId(),
                i.getJob().getId(),
                i.getJob().getTitle(),
                i.getApplication() != null ? i.getApplication().getId() : null,
                i.getCompanyProfile().getId(),
                i.getCompanyProfile().getCompanyName(),
                i.getStudentProfile() != null ? i.getStudentProfile().getId() : null,
                i.getStudentProfile() != null
                        ? i.getStudentProfile().getUser().getFirstName() + " " + i.getStudentProfile().getUser().getLastName()
                        : "All Eligible Applicants (Campus Drive)",
                i.getTitle(),
                i.getDriveType(),
                i.getScheduledAt(),
                i.getMode(),
                i.getLocationOrLink(),
                i.getInstructions(),
                i.getStatus(),
                i.getCreatedAt()
        );
    }

    private String trimOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
