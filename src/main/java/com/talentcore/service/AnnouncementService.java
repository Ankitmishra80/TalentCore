package com.talentcore.service;

import com.talentcore.dto.AnnouncementResponse;
import com.talentcore.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

public interface AnnouncementService {
    AnnouncementResponse createAnnouncement(Long companyId, Long branchId, Long departmentId, String title, String content, String priority, LocalDateTime expiresAt, Long createdByUserId);
    AnnouncementResponse updateAnnouncement(Long id, String title, String content, String priority, Boolean isPublished, LocalDateTime expiresAt);
    List<AnnouncementResponse> getActiveAnnouncementsForUser(Long companyId, Long branchId);
    PageResponse<AnnouncementResponse> getAnnouncements(Long companyId, Pageable pageable);
    void deleteAnnouncement(Long id);
}
