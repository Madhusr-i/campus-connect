package com.campusconnect.config;

import com.campusconnect.entity.*;
import com.campusconnect.enums.*;
import com.campusconnect.repository.*;
import com.campusconnect.service.SmartMatchingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final SkillRepository skillRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final JobRepository jobRepository;
    private final InterviewScheduleRepository interviewRepository;
    private final PasswordEncoder passwordEncoder;
    private final SmartMatchingService smartMatchingService;
    private final Environment environment;

    public DataInitializer(
            AppProperties appProperties,
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            SkillRepository skillRepository,
            StudentSkillRepository studentSkillRepository,
            JobRepository jobRepository,
            InterviewScheduleRepository interviewRepository,
            PasswordEncoder passwordEncoder,
            SmartMatchingService smartMatchingService,
            Environment environment
    ) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.skillRepository = skillRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.jobRepository = jobRepository;
        this.interviewRepository = interviewRepository;
        this.passwordEncoder = passwordEncoder;
        this.smartMatchingService = smartMatchingService;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedBaselineSkills();

        if (!appProperties.getSeed().isEnabled()) {
            return;
        }
        if (!environment.acceptsProfiles(Profiles.of("dev"))
                || environment.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException("Demo data seeding is only allowed in the dev profile.");
        }
        if (userRepository.count() > 0) {
            return;
        }
        validateDemoPasswords();

        log.info("Seeding CampusConnect development sample data...");

        // 1. Admin Account
        createUser("Campus", "Admin", "admin", "admin@campusconnect.edu", appProperties.getSeed().getAdminPassword(), Role.ADMIN);

        // 2. Demo Student Account
        User studentUser = createUser("Aarav", "Sharma", "aarav.sharma", "aarav.sharma@gmail.com", appProperties.getSeed().getStudentPassword(), Role.STUDENT);
        StudentProfile student = new StudentProfile();
        student.setUser(studentUser);
        student.setPhone("+91 98765 43210");
        student.setBio("Final-year Computer Science student passionate about Java, Spring Boot, distributed backends, and cloud systems.");
        student.setCollegeName("National Institute of Technology");
        student.setDegree("B.Tech");
        student.setBranch("Computer Science & Engineering");
        student.setGraduationYear(2027);
        student.setCgpa(new BigDecimal("8.65"));
        student.setHasExperience(true);
        student.setYearsOfExperience(new BigDecimal("0.5"));
        student.setPreviousJobTitle("Backend Engineering Intern");
        student.setPreviousCompany("CloudScale Labs");
        student.setExperienceSummary("Built REST APIs in Spring Boot and optimized MySQL queries during a 6-month internship.");
        student.setGithubUrl("https://github.com/aarav-sharma");
        student.setLinkedinUrl("https://linkedin.com/in/aarav-sharma");
        student = studentProfileRepository.save(student);

        for (String sName : List.of("Java", "Spring Boot", "MySQL", "JavaScript", "REST APIs", "Git")) {
            Skill skill = skillRepository.findByNormalizedName(sName.toLowerCase(Locale.ROOT)).orElseThrow();
            StudentSkill ss = new StudentSkill();
            ss.setStudentProfile(student);
            ss.setSkill(skill);
            ss.setProficiency("ADVANCED");
            studentSkillRepository.save(ss);
            student.getStudentSkills().add(ss);
        }
        smartMatchingService.recalculateAndApplyScores(student);
        studentProfileRepository.save(student);

        // 3. Demo Companies
        User comp1User = createUser("Priya", "Nair", "technova.hr", "careers@technova.io", appProperties.getSeed().getTechNovaPassword(), Role.COMPANY);
        CompanyProfile techNova = new CompanyProfile();
        techNova.setUser(comp1User);
        techNova.setCompanyName("TechNova Systems");
        techNova.setIndustry("Enterprise Cloud & SaaS");
        techNova.setDescription("TechNova builds next-generation developer platforms and AI-assisted enterprise software.");
        techNova.setWebsite("https://technova.example.com");
        techNova.setLocation("Bengaluru");
        techNova.setContactEmail("careers@technova.io");
        techNova.setContactPhone("+91 80 4123 9900");
        techNova.setVerificationStatus(VerificationStatus.VERIFIED);
        techNova.setVerificationNotes("Verified campus recruitment partner");
        techNova.setVerifiedAt(Instant.now());
        techNova = companyProfileRepository.save(techNova);

        User comp2User = createUser("Rohan", "Mehta", "finpulse.talent", "talent@finpulse.com", appProperties.getSeed().getFinPulsePassword(), Role.COMPANY);
        CompanyProfile finPulse = new CompanyProfile();
        finPulse.setUser(comp2User);
        finPulse.setCompanyName("FinPulse Analytics");
        finPulse.setIndustry("FinTech & Data Engineering");
        finPulse.setDescription("FinPulse powers real-time risk analytics and payment infrastructure for digital banks.");
        finPulse.setWebsite("https://finpulse.example.com");
        finPulse.setLocation("Hyderabad");
        finPulse.setContactEmail("talent@finpulse.com");
        finPulse.setContactPhone("+91 40 2988 1200");
        finPulse.setVerificationStatus(VerificationStatus.VERIFIED);
        finPulse.setVerificationNotes("Verified FinTech recruiter");
        finPulse.setVerifiedAt(Instant.now());
        finPulse = companyProfileRepository.save(finPulse);

        // 4. Sample Approved Jobs + 1 Pending Job for Admin review
        Job job1 = createJob(
                techNova,
                "Associate Java Backend Engineer",
                "Backend Developer",
                "Design and build scalable microservices using Java 21, Spring Boot, Hibernate, and MySQL.",
                "Java, Spring Boot, MySQL, REST APIs, Git",
                "12 LPA",
                "Bengaluru",
                JobType.FULL_TIME,
                "B.Tech / B.E. CS/IT with strong DSA and backend fundamentals",
                new BigDecimal("7.50"),
                false,
                BigDecimal.ZERO,
                JobApprovalStatus.APPROVED
        );

        createJob(
                techNova,
                "Full Stack Web Engineering Intern",
                "Full Stack Intern",
                "Work with our product engineering team using HTML5, CSS3, JavaScript, Bootstrap, and Spring Boot APIs.",
                "JavaScript, HTML5, CSS3, Bootstrap, Java, SQL",
                "45,000 / month",
                "Remote / Bengaluru",
                JobType.INTERNSHIP,
                "Final-year undergraduates available for 6-month internship",
                new BigDecimal("7.00"),
                false,
                BigDecimal.ZERO,
                JobApprovalStatus.APPROVED
        );

        createJob(
                finPulse,
                "Data & Cloud Software Engineer",
                "Software Engineer",
                "Build high-throughput analytics pipelines using Python, SQL, Java, and Docker.",
                "Python, SQL, Java, Docker, AWS",
                "14.5 LPA",
                "Hyderabad",
                JobType.FULL_TIME,
                "CGPA >= 8.0 and minimum 0.5 years internship/project experience",
                new BigDecimal("8.00"),
                true,
                new BigDecimal("0.5"),
                JobApprovalStatus.APPROVED
        );

        createJob(
                finPulse,
                "Security & Platform Analyst",
                "Platform Engineer",
                "Secure cloud infrastructure, CI/CD pipelines, and API gateways.",
                "Linux, Docker, Kubernetes, Java, Security",
                "13 LPA",
                "Pune",
                JobType.FULL_TIME,
                "Open to 2027 graduating batch",
                new BigDecimal("7.50"),
                false,
                BigDecimal.ZERO,
                JobApprovalStatus.PENDING
        );

        // 5. Sample Campus Placement Drive
        InterviewSchedule drive = new InterviewSchedule();
        drive.setCompanyProfile(techNova);
        drive.setJob(job1);
        drive.setTitle("TechNova Campus Placement Drive 2026 - Pre-Placement Talk & Test");
        drive.setDriveType(DriveType.CAMPUS_DRIVE);
        drive.setScheduledAt(Instant.now().plus(7, ChronoUnit.DAYS));
        drive.setMode(InterviewMode.HYBRID);
        drive.setLocationOrLink("Main Auditorium & https://meet.example.com/technova-drive");
        drive.setInstructions("Bring your college ID card and updated resume PDF.");
        drive.setStatus(InterviewStatus.SCHEDULED);
        interviewRepository.save(drive);

        log.info("Sample development data initialized.");
    }

    private void validateDemoPasswords() {
        AppProperties.Seed seed = appProperties.getSeed();
        List<String> passwords = List.of(
                seed.getAdminPassword(),
                seed.getStudentPassword(),
                seed.getTechNovaPassword(),
                seed.getFinPulsePassword()
        );
        if (passwords.stream().anyMatch(password -> !StringUtils.hasText(password) || password.length() < 16)) {
            throw new IllegalStateException("Set demo account passwords of at least 16 characters before enabling demo data seeding.");
        }
        if (passwords.stream().distinct().count() != passwords.size()) {
            throw new IllegalStateException("Demo accounts must use different passwords.");
        }
    }

    private void seedBaselineSkills() {
        List<String> defaults = List.of(
                "Java", "Spring Boot", "MySQL", "SQL", "JavaScript", "HTML5", "CSS3",
                "Bootstrap", "React", "Python", "REST APIs", "Git", "Docker", "Kubernetes",
                "AWS", "Data Structures", "Algorithms", "System Design", "Linux", "Security"
        );
        for (String name : defaults) {
            String norm = name.toLowerCase(Locale.ROOT);
            if (skillRepository.findByNormalizedName(norm).isEmpty()) {
                Skill s = new Skill();
                s.setName(name);
                s.setNormalizedName(norm);
                s.setCategory("TECHNICAL");
                skillRepository.save(s);
            }
        }
    }

    private User createUser(String first, String last, String username, String email, String rawPassword, Role role) {
        User u = new User();
        u.setFirstName(first);
        u.setLastName(last);
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setEmailVerified(true);
        u.setActive(true);
        return userRepository.save(u);
    }

    private Job createJob(
            CompanyProfile company,
            String title,
            String roleName,
            String description,
            String requiredSkills,
            String salary,
            String location,
            JobType type,
            String eligibility,
            BigDecimal minCgpa,
            boolean expReq,
            BigDecimal minExp,
            JobApprovalStatus status
    ) {
        Job j = new Job();
        j.setCompanyProfile(company);
        j.setTitle(title);
        j.setRoleName(roleName);
        j.setDescription(description);
        j.setRequiredSkills(requiredSkills);
        j.setSalaryPackage(salary);
        j.setLocation(location);
        j.setJobType(type);
        j.setEligibilityCriteria(eligibility);
        j.setMinCgpa(minCgpa);
        j.setExperienceRequired(expReq);
        j.setMinExperienceYears(minExp);
        j.setApplicationDeadline(LocalDate.now().plusDays(45));
        j.setOpeningsCount(5);
        j.setApprovalStatus(status);
        j.setActive(true);
        return jobRepository.save(j);
    }
}
