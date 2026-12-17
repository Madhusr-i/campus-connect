package com.campusconnect.repository;

import com.campusconnect.entity.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {
    boolean existsByStudentProfileIdAndJobId(Long studentProfileId, Long jobId);
    Optional<Bookmark> findByStudentProfileIdAndJobId(Long studentProfileId, Long jobId);
    List<Bookmark> findByStudentProfileIdOrderByCreatedAtDesc(Long studentProfileId);
}
