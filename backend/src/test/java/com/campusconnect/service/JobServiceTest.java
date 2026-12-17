package com.campusconnect.service;

import com.campusconnect.dto.application.ApplyJobRequest;
import com.campusconnect.dto.application.JobApplicationDto;
import com.campusconnect.dto.application.JobMatchResultDto;
import com.campusconnect.dto.company.ApplicantDetailDto;
import com.campusconnect.dto.company.UpdateApplicationStatusRequest;
import com.campusconnect.entity.*;
import com.campusconnect.enums.*;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ConflictException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock private JobRepository jobRepository;
    @Mock private CompanyProfileRepository companyProfileRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private JobApplicationRepository applicationRepository;
    @Mock private ApplicationStatusHistoryRepository historyRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private BookmarkRepository bookmarkRepository;
    @Mock private FollowedCompanyRepository followedCompanyRepository;
    @Mock private SmartMatchingService smartMatchingService;
    @Mock private NotificationService notificationService;
    @Mock private InterviewScheduleRepository interviewRepository;
    @Mock private EmailService emailService;

    private JobService jobService;
    private CompanyService companyService;

    @BeforeEach
    void setUp() {
        jobService = new JobService(
                jobRepository,
                companyProfileRepository,
                studentProfileRepository,
                applicationRepository,
                historyRepository,
                resumeRepository,
                bookmarkRepository,
                followedCompanyRepository,
                smartMatchingService,
                notificationService
        );
        companyService = new CompanyService(
                companyProfileRepository,
                jobRepository,
                applicationRepository,
                historyRepository,
                interviewRepository,
                followedCompanyRepository,
                new FileStorageService(new com.campusconnect.config.AppProperties()),
                smartMatchingService,
                notificationService,
                emailService
        );
    }

    @Test
    void applyForJob_success() {
        User studentUser = new User();
        studentUser.setId(1L);
        studentUser.setFirstName("Aarav");
        studentUser.setLastName("Sharma");
        studentUser.setEmail("aarav@gmail.com");

        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);
        student.setCgpa(BigDecimal.valueOf(8.5));

        User companyUser = new User();
        companyUser.setId(2L);
        CompanyProfile company = new CompanyProfile();
        company.setId(20L);
        company.setUser(companyUser);
        company.setCompanyName("TechNova");
        company.setVerificationStatus(VerificationStatus.VERIFIED);

        Job job = new Job();
        job.setId(100L);
        job.setCompanyProfile(company);
        job.setTitle("Java Developer");
        job.setApprovalStatus(JobApprovalStatus.APPROVED);
        job.setActive(true);
        job.setApplicationDeadline(LocalDate.now().plusDays(10));

        Resume resume = new Resume();
        resume.setId(50L);
        resume.setStudentProfile(student);
        resume.setFileName("resume.pdf");

        JobMatchResultDto match = new JobMatchResultDto(
                true, 85, List.of(), List.of("Java"), List.of(), List.of("CGPA meets requirement"), "Eligible"
        );

        when(studentProfileRepository.findByUserId(1L)).thenReturn(Optional.of(student));
        when(jobRepository.findById(100L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndStudentProfileId(100L, 10L)).thenReturn(false);
        when(smartMatchingService.evaluateJobMatch(student, job)).thenReturn(match);
        when(resumeRepository.findFirstByStudentProfileIdAndPrimaryTrueOrderByUploadedAtDesc(10L))
                .thenReturn(Optional.of(resume));
        when(applicationRepository.save(any(JobApplication.class))).thenAnswer(inv -> {
            JobApplication app = inv.getArgument(0);
            app.setId(500L);
            return app;
        });
        when(historyRepository.findByApplicationIdOrderByChangedAtAsc(500L)).thenReturn(List.of());

        JobApplicationDto dto = jobService.applyForJob(1L, 100L, new ApplyJobRequest(null, "Interested"));

        assertNotNull(dto);
        assertEquals(ApplicationStatus.APPLIED, dto.status());
        assertEquals(85, dto.matchPercentage());
        verify(historyRepository).save(any(ApplicationStatusHistory.class));
        verify(notificationService).createNotification(eq(companyUser), anyString(), anyString(), any(), eq(500L));
    }

    @Test
    void applyForJob_duplicate_throwsConflict() {
        StudentProfile student = new StudentProfile();
        student.setId(10L);
        CompanyProfile company = new CompanyProfile();
        company.setVerificationStatus(VerificationStatus.VERIFIED);
        Job job = new Job();
        job.setId(100L);
        job.setCompanyProfile(company);
        job.setApprovalStatus(JobApprovalStatus.APPROVED);
        job.setActive(true);

        when(studentProfileRepository.findByUserId(1L)).thenReturn(Optional.of(student));
        when(jobRepository.findById(100L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndStudentProfileId(100L, 10L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> jobService.applyForJob(1L, 100L, null));
    }

    @Test
    void applyForJob_ineligibleCgpa_throwsBadRequest() {
        StudentProfile student = new StudentProfile();
        student.setId(10L);
        CompanyProfile company = new CompanyProfile();
        company.setVerificationStatus(VerificationStatus.VERIFIED);
        Job job = new Job();
        job.setId(100L);
        job.setCompanyProfile(company);
        job.setApprovalStatus(JobApprovalStatus.APPROVED);
        job.setActive(true);

        JobMatchResultDto ineligible = new JobMatchResultDto(
                false, 30, List.of("CGPA below minimum 7.0"), List.of(), List.of("Java"), List.of(), "Not eligible"
        );

        when(studentProfileRepository.findByUserId(1L)).thenReturn(Optional.of(student));
        when(jobRepository.findById(100L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndStudentProfileId(100L, 10L)).thenReturn(false);
        when(smartMatchingService.evaluateJobMatch(student, job)).thenReturn(ineligible);

        assertThrows(BadRequestException.class, () -> jobService.applyForJob(1L, 100L, null));
    }

    @Test
    void getPublicJobDetail_notFound_throwsResourceNotFound() {
        when(jobRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> jobService.getPublicJobDetail(999L, null));
    }

    @Test
    void updateApplicationStatus_success() {
        User companyUser = new User();
        companyUser.setId(2L);
        CompanyProfile company = new CompanyProfile();
        company.setId(20L);
        company.setUser(companyUser);
        company.setCompanyName("TechNova");

        Job job = new Job();
        job.setId(100L);
        job.setTitle("Java Developer");
        job.setCompanyProfile(company);

        User studentUser = new User();
        studentUser.setId(1L);
        studentUser.setFirstName("Aarav");
        studentUser.setLastName("Sharma");
        studentUser.setEmail("aarav@gmail.com");
        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);

        JobApplication app = new JobApplication();
        app.setId(500L);
        app.setJob(job);
        app.setStudentProfile(student);
        app.setStatus(ApplicationStatus.APPLIED);

        when(companyProfileRepository.findByUserId(2L)).thenReturn(Optional.of(company));
        when(applicationRepository.findById(500L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(JobApplication.class))).thenAnswer(inv -> inv.getArgument(0));
        when(historyRepository.findByApplicationIdOrderByChangedAtAsc(500L)).thenReturn(List.of());

        ApplicantDetailDto result = companyService.updateApplicationStatus(
                2L, 500L, new UpdateApplicationStatusRequest(ApplicationStatus.SHORTLISTED, "Good profile", "Round 1")
        );

        assertEquals(ApplicationStatus.SHORTLISTED, result.status());
        verify(historyRepository).save(any(ApplicationStatusHistory.class));
        verify(notificationService).createNotification(eq(studentUser), anyString(), anyString(), any(), eq(500L));
        verify(emailService).sendApplicationStatusEmail(
                eq("aarav@gmail.com"), eq("Aarav"), eq("Java Developer"), eq("TechNova"), eq("SHORTLISTED"), eq("Good profile")
        );
    }

    @Test
    void updateApplicationStatus_differentCompany_throwsForbidden() {
        CompanyProfile myCompany = new CompanyProfile();
        myCompany.setId(20L);

        CompanyProfile otherCompany = new CompanyProfile();
        otherCompany.setId(99L);
        Job job = new Job();
        job.setCompanyProfile(otherCompany);
        JobApplication app = new JobApplication();
        app.setId(500L);
        app.setJob(job);

        when(companyProfileRepository.findByUserId(2L)).thenReturn(Optional.of(myCompany));
        when(applicationRepository.findById(500L)).thenReturn(Optional.of(app));

        assertThrows(ForbiddenException.class, () -> companyService.updateApplicationStatus(
                2L, 500L, new UpdateApplicationStatusRequest(ApplicationStatus.SHORTLISTED, "ok", null)
        ));
    }
}
