package com.talentcore.repository;

import com.talentcore.entity.Announcement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    @Query("SELECT a FROM Announcement a WHERE a.company.id = :companyId AND a.isPublished = true " +
           "AND (a.expiresAt IS NULL OR a.expiresAt > :now) " +
           "AND (a.branch.id IS NULL OR a.branch.id = :branchId) " +
           "ORDER BY a.publishedAt DESC")
    List<Announcement> findActiveAnnouncements(
            @Param("companyId") Long companyId,
            @Param("branchId") Long branchId,
            @Param("now") LocalDateTime now
    );

    Page<Announcement> findByCompanyIdOrderByCreatedAtDesc(Long companyId, Pageable pageable);
}
