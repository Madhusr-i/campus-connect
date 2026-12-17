package com.campusconnect.service;

import com.campusconnect.dto.application.JobMatchResultDto;
import com.campusconnect.dto.student.ReadinessBreakdownDto;
import com.campusconnect.entity.Job;
import com.campusconnect.entity.StudentProfile;
import com.campusconnect.entity.StudentSkill;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SmartMatchingService {

    public List<String> parseRequiredSkills(String requiredSkills) {
        if (!StringUtils.hasText(requiredSkills)) {
            return List.of();
        }
        return Arrays.stream(requiredSkills.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    public JobMatchResultDto evaluateJobMatch(StudentProfile student, Job job) {
        List<String> jobSkills = parseRequiredSkills(job.getRequiredSkills());
        Set<String> studentNormalizedSkills = student.getStudentSkills().stream()
                .map(ss -> normalize(ss.getSkill().getName()))
                .collect(Collectors.toSet());

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        for (String skill : jobSkills) {
            String norm = normalize(skill);
            boolean matched = studentNormalizedSkills.contains(norm)
                    || studentNormalizedSkills.stream().anyMatch(s -> s.contains(norm) || norm.contains(s));
            if (matched) {
                matchedSkills.add(skill);
            } else {
                missingSkills.add(skill);
            }
        }

        // Eligibility Check
        List<String> eligibilityIssues = new ArrayList<>();
        BigDecimal studentCgpa = student.getCgpa() == null ? BigDecimal.ZERO : student.getCgpa();
        BigDecimal minCgpa = job.getMinCgpa() == null ? BigDecimal.ZERO : job.getMinCgpa();
        if (studentCgpa.compareTo(minCgpa) < 0) {
            eligibilityIssues.add("Minimum CGPA required is " + minCgpa + " (your CGPA: " + studentCgpa + ")");
        }

        BigDecimal studentExp = student.isHasExperience() && student.getYearsOfExperience() != null
                ? student.getYearsOfExperience() : BigDecimal.ZERO;
        BigDecimal minExp = job.getMinExperienceYears() == null ? BigDecimal.ZERO : job.getMinExperienceYears();
        if (job.isExperienceRequired() && studentExp.compareTo(minExp) < 0) {
            eligibilityIssues.add("Minimum experience required is " + minExp + " yrs (yours: " + studentExp + " yrs)");
        }

        if (student.getResumes().isEmpty()) {
            eligibilityIssues.add("Upload a resume in your profile before applying");
        }

        boolean eligible = eligibilityIssues.isEmpty();

        // Weighted Match Percentage: 55% skills, 25% CGPA, 10% experience, 10% profile/resume readiness
        double skillScore = jobSkills.isEmpty() ? 55.0 : (55.0 * matchedSkills.size() / jobSkills.size());

        double cgpaScore;
        if (minCgpa.compareTo(BigDecimal.ZERO) <= 0) {
            cgpaScore = 25.0;
        } else if (studentCgpa.compareTo(minCgpa) >= 0) {
            cgpaScore = 25.0;
        } else {
            cgpaScore = 25.0 * Math.max(0.0, studentCgpa.doubleValue() / minCgpa.doubleValue());
        }

        double expScore;
        if (!job.isExperienceRequired() || minExp.compareTo(BigDecimal.ZERO) <= 0) {
            expScore = studentExp.compareTo(BigDecimal.ZERO) > 0 ? 10.0 : 8.0;
        } else if (studentExp.compareTo(minExp) >= 0) {
            expScore = 10.0;
        } else {
            expScore = 10.0 * Math.max(0.0, studentExp.doubleValue() / minExp.doubleValue());
        }

        double readinessComponent = 10.0 * (Math.min(100, computeReadiness(student).placementReadinessScore()) / 100.0);

        int matchPercentage = (int) Math.round(Math.min(100.0, skillScore + cgpaScore + expScore + readinessComponent));

        List<String> explanationPoints = new ArrayList<>();
        if (!jobSkills.isEmpty()) {
            explanationPoints.add("Skills: Matched " + matchedSkills.size() + " of " + jobSkills.size()
                    + " required skills" + (matchedSkills.isEmpty() ? "" : " (" + String.join(", ", matchedSkills) + ")"));
        }
        if (studentCgpa.compareTo(minCgpa) >= 0) {
            explanationPoints.add("CGPA: Meets requirement (" + studentCgpa + " >= " + minCgpa + ")");
        } else {
            explanationPoints.add("CGPA: Below cutoff (" + studentCgpa + " < " + minCgpa + ")");
        }
        if (job.isExperienceRequired()) {
            explanationPoints.add(studentExp.compareTo(minExp) >= 0
                    ? "Experience: Meets requirement (" + studentExp + " >= " + minExp + " yrs)"
                    : "Experience: Below requirement (" + studentExp + " < " + minExp + " yrs)");
        } else {
            explanationPoints.add("Experience: Freshers eligible");
        }
        if (!missingSkills.isEmpty()) {
            explanationPoints.add("Skills to strengthen: " + String.join(", ", missingSkills));
        }

        String summary = (eligible ? "Eligible" : "Not Eligible")
                + " • " + matchPercentage + "% match ("
                + matchedSkills.size() + "/" + jobSkills.size() + " skills matched)";

        return new JobMatchResultDto(
                eligible,
                matchPercentage,
                eligibilityIssues,
                matchedSkills,
                missingSkills,
                explanationPoints,
                summary
        );
    }

    public ReadinessBreakdownDto computeReadiness(StudentProfile student) {
        int completion = 0;
        List<String> strengths = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        // Personal & Contact (20)
        if (StringUtils.hasText(student.getPhone())) completion += 10;
        else recommendations.add("Add your phone number in Personal Details.");
        if (StringUtils.hasText(student.getBio())) completion += 10;
        else recommendations.add("Write a concise career bio highlighting your goals.");

        // Education & CGPA (25)
        if (StringUtils.hasText(student.getCollegeName()) && StringUtils.hasText(student.getDegree())
                && StringUtils.hasText(student.getBranch()) && student.getGraduationYear() != null) {
            completion += 15;
        } else {
            recommendations.add("Complete your college, degree, branch, and graduation year.");
        }
        if (student.getCgpa() != null && student.getCgpa().compareTo(BigDecimal.ZERO) > 0) {
            completion += 10;
            if (student.getCgpa().compareTo(new BigDecimal("7.5")) >= 0) {
                strengths.add("Strong academic CGPA (" + student.getCgpa() + ")");
            }
        } else {
            recommendations.add("Add your current CGPA so smart eligibility checking works accurately.");
        }

        // Skills (20)
        int skillCount = student.getStudentSkills().size();
        if (skillCount >= 5) {
            completion += 20;
            strengths.add("Well-rounded skillset (" + skillCount + " skills listed)");
        } else if (skillCount > 0) {
            completion += 10;
            recommendations.add("Add at least 5 relevant technical/soft skills to boost job match scores.");
        } else {
            recommendations.add("Add your technical skills (e.g., Java, SQL, Spring Boot, JavaScript).");
        }

        // Resume (20)
        boolean hasResume = !student.getResumes().isEmpty();
        if (hasResume) {
            completion += 20;
            strengths.add("Resume uploaded and ready for applications");
        } else {
            recommendations.add("Upload a PDF/DOCX resume to unlock one-click job applications.");
        }

        // Certificates, Photo & Links (15)
        if (!student.getCertificates().isEmpty()) {
            completion += 8;
            strengths.add(student.getCertificates().size() + " verified/listed certificate(s)");
        } else {
            recommendations.add("Add certifications or course credentials to stand out to recruiters.");
        }
        if (StringUtils.hasText(student.getProfilePhotoPath())) completion += 4;
        if (StringUtils.hasText(student.getLinkedinUrl()) || StringUtils.hasText(student.getGithubUrl())) completion += 3;
        else recommendations.add("Link your GitHub or LinkedIn profile.");

        completion = Math.min(100, completion);

        // Resume Score (0-100)
        int resumeScore = 0;
        if (hasResume) resumeScore += 35;
        resumeScore += Math.min(25, skillCount * 5);
        if (student.getCgpa() != null && student.getCgpa().compareTo(BigDecimal.ZERO) > 0) {
            resumeScore += student.getCgpa().compareTo(new BigDecimal("7.0")) >= 0 ? 15 : 10;
        }
        resumeScore += Math.min(15, student.getCertificates().size() * 7);
        if (student.isHasExperience()) {
            resumeScore += 10;
            strengths.add("Prior internship/work experience documented");
        } else if (StringUtils.hasText(student.getGithubUrl())) {
            resumeScore += 5;
        }
        resumeScore = Math.min(100, resumeScore);

        // Placement Readiness Score (weighted combination)
        int readiness = (int) Math.round(completion * 0.55 + resumeScore * 0.45);
        readiness = Math.min(100, readiness);

        String level = readiness >= 80 ? "Placement Ready"
                : readiness >= 55 ? "Making Good Progress"
                : "Needs Attention";

        return new ReadinessBreakdownDto(
                completion,
                readiness,
                resumeScore,
                level,
                strengths,
                recommendations
        );
    }

    public void recalculateAndApplyScores(StudentProfile student) {
        ReadinessBreakdownDto breakdown = computeReadiness(student);
        student.setProfileCompletion(breakdown.profileCompletion());
        student.setPlacementReadinessScore(breakdown.placementReadinessScore());
        student.setResumeScore(breakdown.resumeScore());
    }

    private String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }
}
