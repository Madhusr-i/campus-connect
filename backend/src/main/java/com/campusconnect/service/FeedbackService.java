package com.campusconnect.service;

import com.campusconnect.dto.admin.FeedbackRespondRequest;
import com.campusconnect.dto.common.FeedbackCreateRequest;
import com.campusconnect.dto.common.FeedbackDto;
import com.campusconnect.entity.Feedback;
import com.campusconnect.entity.User;
import com.campusconnect.enums.FeedbackStatus;
import com.campusconnect.enums.NotificationType;
import com.campusconnect.exception.ResourceNotFoundException;
import com.campusconnect.repository.FeedbackRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.feedbackRepository = feedbackRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public FeedbackDto submitFeedback(Long userId, FeedbackCreateRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Feedback fb = new Feedback();
        fb.setUser(user);
        fb.setSubject(req.subject().trim());
        fb.setCategory(StringUtils.hasText(req.category()) ? req.category().trim().toUpperCase() : "GENERAL");
        fb.setMessage(req.message().trim());
        fb.setStatus(FeedbackStatus.OPEN);
        fb = feedbackRepository.save(fb);
        return toDto(fb);
    }

    @Transactional(readOnly = true)
    public List<FeedbackDto> getMyFeedback(Long userId) {
        return feedbackRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackDto> getAllFeedback() {
        return feedbackRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public FeedbackDto respondToFeedback(Long adminUserId, Long feedbackId, FeedbackRespondRequest req) {
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        Feedback fb = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found"));

        fb.setStatus(req.status());
        fb.setAdminResponse(req.adminResponse().trim());
        fb.setRespondedByUser(admin);
        fb.setRespondedAt(Instant.now());
        fb = feedbackRepository.save(fb);

        notificationService.createNotification(
                fb.getUser(),
                "Feedback Response: " + fb.getSubject(),
                "Admin updated your feedback status to " + req.status().name() + ": " + req.adminResponse().trim(),
                NotificationType.FEEDBACK,
                fb.getId()
        );
        return toDto(fb);
    }

    @Transactional
    public void deleteFeedback(Long feedbackId) {
        Feedback fb = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found"));
        feedbackRepository.delete(fb);
    }

    private FeedbackDto toDto(Feedback f) {
        User u = f.getUser();
        User resp = f.getRespondedByUser();
        return new FeedbackDto(
                f.getId(),
                u.getId(),
                u.getFirstName() + " " + u.getLastName(),
                u.getEmail(),
                u.getRole(),
                f.getSubject(),
                f.getCategory(),
                f.getMessage(),
                f.getStatus(),
                f.getAdminResponse(),
                resp != null ? resp.getFirstName() + " " + resp.getLastName() : null,
                f.getRespondedAt(),
                f.getCreatedAt()
        );
    }
}
