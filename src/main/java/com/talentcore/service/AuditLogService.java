package com.talentcore.service;

import com.talentcore.dto.AuditLogResponse;
import com.talentcore.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface AuditLogService {
    void logAction(Long companyId, Long userId, String username, String action, String module, String recordId, String ipAddress, String userAgent, String details);
    PageResponse<AuditLogResponse> getAuditLogs(Long companyId, String module, String action, Pageable pageable);
}
