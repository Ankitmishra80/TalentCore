package com.talentcore.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogResponse {
    private Long id;
    private Long companyId;
    private Long userId;
    private String username;
    private String action;
    private String module;
    private String recordId;
    private String ipAddress;
    private String details;
    private LocalDateTime createdAt;
}
