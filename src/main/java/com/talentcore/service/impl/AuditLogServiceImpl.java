package com.talentcore.service.impl;

import com.talentcore.dto.AuditLogResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.entity.AuditLog;
import com.talentcore.repository.AuditLogRepository;
import com.talentcore.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAction(Long companyId, Long userId, String username, String action, String module,
                          String recordId, String ipAddress, String userAgent, String details) {
        try {
            AuditLog logEntry = AuditLog.builder()
                    .companyId(companyId)
                    .userId(userId)
                    .username(username)
                    .action(action)
                    .module(module)
                    .recordId(recordId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent != null && userAgent.length() > 250 ? userAgent.substring(0, 250) : userAgent)
                    .details(details)
                    .build();
            auditLogRepository.save(logEntry);
        } catch (Exception ex) {
            log.error("Failed to write audit log: {}", ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> getAuditLogs(Long companyId, String module, String action, Pageable pageable) {
        Page<AuditLog> page = auditLogRepository.filterAuditLogs(companyId, module, action, pageable);
        return PageResponse.<AuditLogResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    private AuditLogResponse mapToResponse(AuditLog a) {
        return AuditLogResponse.builder()
                .id(a.getId())
                .companyId(a.getCompanyId())
                .userId(a.getUserId())
                .username(a.getUsername())
                .action(a.getAction())
                .module(a.getModule())
                .recordId(a.getRecordId())
                .ipAddress(a.getIpAddress())
                .details(a.getDetails())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
