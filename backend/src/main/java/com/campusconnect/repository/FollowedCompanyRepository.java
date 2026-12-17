package com.campusconnect.repository;

import com.campusconnect.entity.FollowedCompany;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FollowedCompanyRepository extends JpaRepository<FollowedCompany, Long> {
    boolean existsByStudentProfileIdAndCompanyProfileId(Long studentProfileId, Long companyProfileId);
    Optional<FollowedCompany> findByStudentProfileIdAndCompanyProfileId(Long studentProfileId, Long companyProfileId);
    List<FollowedCompany> findByStudentProfileIdOrderByCreatedAtDesc(Long studentProfileId);
    List<FollowedCompany> findByCompanyProfileId(Long companyProfileId);
    long countByCompanyProfileId(Long companyProfileId);
}
