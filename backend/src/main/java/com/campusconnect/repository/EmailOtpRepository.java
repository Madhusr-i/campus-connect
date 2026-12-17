package com.campusconnect.repository;

import com.campusconnect.entity.EmailOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {
    Optional<EmailOtp> findTopByEmailIgnoreCaseAndPurposeAndUsedFalseOrderByCreatedAtDesc(String email, String purpose);
    List<EmailOtp> findByEmailIgnoreCaseAndPurposeAndUsedFalse(String email, String purpose);
}
