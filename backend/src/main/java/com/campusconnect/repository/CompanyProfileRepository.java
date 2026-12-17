package com.campusconnect.repository;

import com.campusconnect.entity.CompanyProfile;
import com.campusconnect.enums.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyProfileRepository extends JpaRepository<CompanyProfile, Long> {
    Optional<CompanyProfile> findByUserId(Long userId);
    List<CompanyProfile> findByVerificationStatusOrderByCreatedAtDesc(VerificationStatus status);
    List<CompanyProfile> findAllByOrderByCreatedAtDesc();
    long countByVerificationStatus(VerificationStatus status);
}
