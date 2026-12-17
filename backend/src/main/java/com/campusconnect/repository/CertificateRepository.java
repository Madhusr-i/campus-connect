package com.campusconnect.repository;

import com.campusconnect.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    List<Certificate> findByStudentProfileIdOrderByCreatedAtDesc(Long studentProfileId);
}
