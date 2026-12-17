package com.campusconnect.repository;

import com.campusconnect.entity.Feedback;
import com.campusconnect.enums.FeedbackStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Feedback> findAllByOrderByCreatedAtDesc();
    long countByStatus(FeedbackStatus status);
}
