package com.campusconnect.dto.company;

import com.campusconnect.enums.DriveType;
import com.campusconnect.enums.InterviewMode;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record InterviewScheduleRequest(
        @NotNull(message = "Job ID is required")
        Long jobId,
        Long applicationId,
        @NotBlank(message = "Title is required")
        @Size(max = 160)
        String title,
        @NotNull(message = "Drive type is required")
        DriveType driveType,
        @NotNull(message = "Scheduled date/time is required")
        @Future(message = "Interview time must be in the future")
        Instant scheduledAt,
        @NotNull(message = "Mode is required")
        InterviewMode mode,
        @NotBlank(message = "Meeting link or venue is required")
        @Size(max = 255)
        String locationOrLink,
        @Size(max = 2000)
        String instructions
) {}
