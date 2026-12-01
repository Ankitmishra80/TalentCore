package com.talentcore.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnnouncementResponse {
    private Long id;
    private Long companyId;
    private Long branchId;
    private String branchName;
    private Long departmentId;
    private String departmentName;
    private String title;
    private String content;
    private String priority;
    private Boolean isPublished;
    private LocalDateTime publishedAt;
    private LocalDateTime expiresAt;
    private String createdBy;
}
