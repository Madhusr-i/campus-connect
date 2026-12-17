package com.campusconnect.service;

import com.campusconnect.dto.company.CompanyProfileDto;
import com.campusconnect.dto.company.InterviewScheduleDto;
import com.campusconnect.dto.company.JobDto;
import com.campusconnect.dto.student.*;
import com.campusconnect.entity.*;
import com.campusconnect.enums.JobApprovalStatus;
import com.campusconnect.exception.BadRequestException;
import com.campusconnect.exception.ForbiddenException;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class StudentService {

    private final StudentProfileRepository studentProfileRepository;
    private final SkillRepository skillRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final CertificateRepository certificateRepository;
    private final ResumeRepository resumeRepository;
    private final BookmarkRepository bookmarkRepository;
    private final FollowedCompanyRepository followedCompanyRepository;
    private final JobRepository jobRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final JobApplicationRepository applicationRepository;
    private final InterviewScheduleRepository interviewRepository;
    private final FileStorageService fileStorageService;
    private final SmartMatchingService smartMatchingService;

    public StudentService(
            StudentProfileRepository studentProfileRepository,
            SkillRepository skillRepository,
            StudentSkillRepository studentSkillRepository,
            CertificateRepository certificateRepository,
            ResumeRepository resumeRepository,
            BookmarkRepository bookmarkRepository,
            FollowedCompanyRepository followedCompanyRepository,
            JobRepository jobRepository,
            CompanyProfileRepository companyProfileRepository,
            JobApplicationRepository applicationRepository,
            InterviewScheduleRepository interviewRepository,
            FileStorageService fileStorageService,
            SmartMatchingService smartMatchingService
    ) {
        this.studentProfileRepository = studentProfileRepository;
        this.skillRepository = skillRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.certificateRepository = certificateRepository;
        this.resumeRepository = resumeRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.followedCompanyRepository = followedCompanyRepository;
        this.jobRepository = jobRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.applicationRepository = applicationRepository;
        this.interviewRepository = interviewRepository;
        this.fileStorageService = fileStorageService;
        this.smartMatchingService = smartMatchingService;
    }

    @Transactional(readOnly = true)
    public StudentProfileDto getMyProfile(Long userId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        return toDto(profile);
    }

    @Transactional
    public StudentProfileDto updateProfile(Long userId, StudentProfileUpdateRequest req) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        User user = profile.getUser();

        if (StringUtils.hasText(req.firstName())) user.setFirstName(req.firstName().trim());
        if (StringUtils.hasText(req.lastName())) user.setLastName(req.lastName().trim());
        profile.setPhone(trimOrNull(req.phone()));
        profile.setBio(trimOrNull(req.bio()));
        profile.setCollegeName(trimOrNull(req.collegeName()));
        profile.setDegree(trimOrNull(req.degree()));
        profile.setBranch(trimOrNull(req.branch()));
        profile.setGraduationYear(req.graduationYear());
        profile.setCgpa(req.cgpa() == null ? BigDecimal.ZERO : req.cgpa());
        profile.setHasExperience(req.hasExperience());
        if (req.hasExperience()) {
            profile.setYearsOfExperience(req.yearsOfExperience() == null ? BigDecimal.ZERO : req.yearsOfExperience());
            profile.setPreviousJobTitle(trimOrNull(req.previousJobTitle()));
            profile.setPreviousCompany(trimOrNull(req.previousCompany()));
            profile.setExperienceSummary(trimOrNull(req.experienceSummary()));
        } else {
            profile.setYearsOfExperience(BigDecimal.ZERO);
            profile.setPreviousJobTitle(null);
            profile.setPreviousCompany(null);
            profile.setExperienceSummary(null);
        }
        profile.setLinkedinUrl(trimOrNull(req.linkedinUrl()));
        profile.setGithubUrl(trimOrNull(req.githubUrl()));
        profile.setPortfolioUrl(trimOrNull(req.portfolioUrl()));

        smartMatchingService.recalculateAndApplyScores(profile);
        studentProfileRepository.save(profile);
        return toDto(profile);
    }

    @Transactional
    public StudentProfileDto uploadProfilePhoto(Long userId, MultipartFile file) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        FileStorageService.StoredFile stored = fileStorageService.storeImage(file, "photos");
        if (StringUtils.hasText(profile.getProfilePhotoPath())) {
            fileStorageService.deleteIfExists(profile.getProfilePhotoPath());
        }
        profile.setProfilePhotoPath(stored.relativePath());
        profile.setProfilePhotoName(stored.originalFileName());
        smartMatchingService.recalculateAndApplyScores(profile);
        studentProfileRepository.save(profile);
        return toDto(profile);
    }

    @Transactional
    public StudentProfileDto addSkill(Long userId, SkillInputDto input) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        String cleanName = input.name().trim();
        String normalized = cleanName.toLowerCase(Locale.ROOT);

        Skill skill = skillRepository.findByNormalizedName(normalized)
                .orElseGet(() -> {
                    Skill created = new Skill();
                    created.setName(cleanName);
                    created.setNormalizedName(normalized);
                    created.setCategory(StringUtils.hasText(input.category()) ? input.category().trim().toUpperCase(Locale.ROOT) : "TECHNICAL");
                    return skillRepository.save(created);
                });

        StudentSkill studentSkill = studentSkillRepository
                .findByStudentProfileIdAndSkillId(profile.getId(), skill.getId())
                .orElseGet(() -> {
                    StudentSkill ss = new StudentSkill();
                    ss.setStudentProfile(profile);
                    ss.setSkill(skill);
                    profile.getStudentSkills().add(ss);
                    return ss;
                });

        studentSkill.setProficiency(StringUtils.hasText(input.proficiency())
                ? input.proficiency().trim().toUpperCase(Locale.ROOT)
                : "INTERMEDIATE");
        studentSkillRepository.save(studentSkill);

        smartMatchingService.recalculateAndApplyScores(profile);
        studentProfileRepository.save(profile);
        return toDto(profile);
    }

    @Transactional
    public StudentProfileDto removeSkill(Long userId, Long studentSkillId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        StudentSkill ss = studentSkillRepository.findById(studentSkillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill entry not found"));
        if (!ss.getStudentProfile().getId().equals(profile.getId())) {
            throw new ForbiddenException("Cannot remove another student's skill");
        }
        profile.getStudentSkills().remove(ss);
        studentSkillRepository.delete(ss);
        smartMatchingService.recalculateAndApplyScores(profile);
        studentProfileRepository.save(profile);
        return toDto(profile);
    }

    @Transactional
    public StudentProfileDto addCertificate(Long userId, CertificateRequest request, MultipartFile file) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        Certificate cert = new Certificate();
        cert.setStudentProfile(profile);
        cert.setTitle(request.title().trim());
        cert.setIssuingOrganization(request.issuingOrganization().trim());
        cert.setIssueDate(request.issueDate());
        cert.setCredentialId(trimOrNull(request.credentialId()));
        cert.setCredentialUrl(trimOrNull(request.credentialUrl()));

        if (file != null && !file.isEmpty()) {
            FileStorageService.StoredFile stored = fileStorageService.storeCertificate(file);
            cert.setFilePath(stored.relativePath());
            cert.setFileName(stored.originalFileName());
        }

        certificateRepository.save(cert);
        profile.getCertificates().add(cert);
        smartMatchingService.recalculateAndApplyScores(profile);
        studentProfileRepository.save(profile);
        return toDto(profile);
    }

    @Transactional
    public StudentProfileDto deleteCertificate(Long userId, Long certificateId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        Certificate cert = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found"));
        if (!cert.getStudentProfile().getId().equals(profile.getId())) {
            throw new ForbiddenException("Cannot delete another student's certificate");
        }
        if (StringUtils.hasText(cert.getFilePath())) {
            fileStorageService.deleteIfExists(cert.getFilePath());
        }
        profile.getCertificates().remove(cert);
        certificateRepository.delete(cert);
        smartMatchingService.recalculateAndApplyScores(profile);
        studentProfileRepository.save(profile);
        return toDto(profile);
    }

    @Transactional
    public ResumeDto uploadResume(Long userId, MultipartFile file) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        FileStorageService.StoredFile stored = fileStorageService.storeResume(file);

        // Mark existing resumes non-primary
        for (Resume existing : profile.getResumes()) {
            existing.setPrimary(false);
        }

        Resume resume = new Resume();
        resume.setStudentProfile(profile);
        resume.setFileName(stored.originalFileName());
        resume.setStoredFileName(stored.storedFileName());
        resume.setFilePath(stored.relativePath());
        resume.setContentType(stored.contentType());
        resume.setFileSize(stored.fileSize());
        resume.setPrimary(true);
        resume = resumeRepository.save(resume);

        profile.getResumes().add(resume);
        smartMatchingService.recalculateAndApplyScores(profile);
        studentProfileRepository.save(profile);

        return toResumeDto(resume);
    }

    @Transactional
    public void deleteResume(Long userId, Long resumeId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        if (!resume.getStudentProfile().getId().equals(profile.getId())) {
            throw new ForbiddenException("Cannot delete another student's resume");
        }
        boolean wasPrimary = resume.isPrimary();
        fileStorageService.deleteIfExists(resume.getFilePath());
        profile.getResumes().remove(resume);
        resumeRepository.delete(resume);

        if (wasPrimary && !profile.getResumes().isEmpty()) {
            profile.getResumes().get(0).setPrimary(true);
        }
        smartMatchingService.recalculateAndApplyScores(profile);
        studentProfileRepository.save(profile);
    }

    @Transactional
    public boolean toggleBookmark(Long userId, Long jobId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        var existing = bookmarkRepository.findByStudentProfileIdAndJobId(profile.getId(), jobId);
        if (existing.isPresent()) {
            bookmarkRepository.delete(existing.get());
            return false;
        }

        if (job.getApprovalStatus() != JobApprovalStatus.APPROVED || !job.isActive()) {
            throw new BadRequestException("Cannot bookmark an unavailable job");
        }

        Bookmark bookmark = new Bookmark();
        bookmark.setStudentProfile(profile);
        bookmark.setJob(job);
        bookmarkRepository.save(bookmark);
        return true;
    }

    @Transactional(readOnly = true)
    public List<JobDto> getBookmarkedJobs(Long userId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        return bookmarkRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId())
                .stream()
                .map(Bookmark::getJob)
                .filter(j -> j.getApprovalStatus() == JobApprovalStatus.APPROVED && j.isActive())
                .map(j -> toJobDtoForStudent(j, profile))
                .toList();
    }

    @Transactional
    public boolean toggleFollowCompany(Long userId, Long companyId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        CompanyProfile company = companyProfileRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        var existing = followedCompanyRepository.findByStudentProfileIdAndCompanyProfileId(profile.getId(), companyId);
        if (existing.isPresent()) {
            followedCompanyRepository.delete(existing.get());
            return false;
        }

        FollowedCompany follow = new FollowedCompany();
        follow.setStudentProfile(profile);
        follow.setCompanyProfile(company);
        followedCompanyRepository.save(follow);
        return true;
    }

    @Transactional(readOnly = true)
    public List<CompanyProfileDto> getFollowedCompanies(Long userId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        return followedCompanyRepository.findByStudentProfileIdOrderByCreatedAtDesc(profile.getId())
                .stream()
                .map(fc -> {
                    CompanyProfile c = fc.getCompanyProfile();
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
                            true,
                            openJobs,
                            c.getCreatedAt()
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewScheduleDto> getStudentInterviews(Long userId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        // Individual interviews + campus drives for jobs the student applied to
        List<Long> appliedJobIds = applicationRepository.findByStudentProfileIdOrderByAppliedAtDesc(profile.getId())
                .stream()
                .map(a -> a.getJob().getId())
                .toList();

        return interviewRepository.findAllByOrderByScheduledAtAsc().stream()
                .filter(i -> (i.getStudentProfile() != null && i.getStudentProfile().getId().equals(profile.getId()))
                        || (i.getStudentProfile() == null && appliedJobIds.contains(i.getJob().getId())))
                .map(CompanyService::toInterviewDto)
                .toList();
    }

    public StudentProfile getProfileEntityByUserId(Long userId) {
        return studentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
    }

    public StudentProfileDto toDto(StudentProfile p) {
        ReadinessBreakdownDto readiness = smartMatchingService.computeReadiness(p);
        User u = p.getUser();
        List<StudentSkillDto> skills = p.getStudentSkills().stream()
                .map(ss -> new StudentSkillDto(
                        ss.getId(),
                        ss.getSkill().getId(),
                        ss.getSkill().getName(),
                        ss.getSkill().getCategory(),
                        ss.getProficiency()
                ))
                .toList();

        List<CertificateDto> certs = p.getCertificates().stream()
                .map(c -> new CertificateDto(
                        c.getId(),
                        c.getTitle(),
                        c.getIssuingOrganization(),
                        c.getIssueDate(),
                        c.getCredentialId(),
                        c.getCredentialUrl(),
                        StringUtils.hasText(c.getFilePath()),
                        c.getFileName(),
                        StringUtils.hasText(c.getFilePath()) ? "/api/files/certificate/" + c.getId() : null,
                        c.getCreatedAt()
                ))
                .toList();

        List<ResumeDto> resumes = p.getResumes().stream()
                .map(this::toResumeDto)
                .toList();

        return new StudentProfileDto(
                p.getId(),
                u.getId(),
                u.getFirstName(),
                u.getLastName(),
                u.getUsername(),
                u.getEmail(),
                p.getPhone(),
                p.getBio(),
                p.getCollegeName(),
                p.getDegree(),
                p.getBranch(),
                p.getGraduationYear(),
                p.getCgpa(),
                p.isHasExperience(),
                p.getYearsOfExperience(),
                p.getPreviousJobTitle(),
                p.getPreviousCompany(),
                p.getExperienceSummary(),
                p.getLinkedinUrl(),
                p.getGithubUrl(),
                p.getPortfolioUrl(),
                StringUtils.hasText(p.getProfilePhotoPath()) ? "/api/files/public/student-photo/" + p.getId() : null,
                readiness.profileCompletion(),
                readiness.placementReadinessScore(),
                readiness.resumeScore(),
                readiness,
                skills,
                certs,
                resumes
        );
    }

    private ResumeDto toResumeDto(Resume r) {
        return new ResumeDto(
                r.getId(),
                r.getFileName(),
                r.getContentType(),
                r.getFileSize(),
                r.isPrimary(),
                "/api/files/resume/" + r.getId(),
                r.getUploadedAt()
        );
    }

    private JobDto toJobDtoForStudent(Job j, StudentProfile student) {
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
                bookmarkRepository.existsByStudentProfileIdAndJobId(student.getId(), j.getId()),
                applicationRepository.existsByJobIdAndStudentProfileId(j.getId(), student.getId()),
                smartMatchingService.evaluateJobMatch(student, j),
                j.getCreatedAt()
        );
    }

    private String trimOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
