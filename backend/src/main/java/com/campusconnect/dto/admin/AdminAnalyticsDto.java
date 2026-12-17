package com.campusconnect.dto.admin;

import java.util.Map;

public record AdminAnalyticsDto(
        long totalStudents,
        long totalCompanies,
        long verifiedCompanies,
        long pendingCompanies,
        long totalJobs,
        long approvedJobs,
        long pendingJobs,
        long flaggedJobs,
        long totalApplications,
        long totalPlacements,
        long shortlistedApplications,
        long openFeedbackCount,
        Map<String, Long> applicationsByStatus
) {}
