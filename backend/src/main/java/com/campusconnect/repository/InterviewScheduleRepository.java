package com.campusconnect.repository;

import com.campusconnect.entity.InterviewSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewScheduleRepository extends JpaRepository<InterviewSchedule, Long> {
    List<InterviewSchedule> findByCompanyProfileIdOrderByScheduledAtAsc(Long companyProfileId);
    List<InterviewSchedule> findByStudentProfileIdOrderByScheduledAtAsc(Long studentProfileId);
    List<InterviewSchedule> findByJobIdOrderByScheduledAtAsc(Long jobId);
    List<InterviewSchedule> findAllByOrderByScheduledAtAsc();
}
