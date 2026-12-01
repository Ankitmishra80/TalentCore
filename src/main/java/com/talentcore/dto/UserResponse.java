package com.talentcore.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {
    private Long id;
    private Long companyId;
    private String companyName;
    private Long employeeId;
    private String employeeName;
    private String employeeCode;
    private String username;
    private String email;
    private String fullName;
    private Boolean isActive;
    private String accountStatus;
    private LocalDateTime lastLoginAt;
    private Set<String> roles;
    private LocalDateTime createdAt;
}
