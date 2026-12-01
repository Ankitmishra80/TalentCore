package com.talentcore.dto;

import com.talentcore.dto.response.EmployeeResponse;
import lombok.*;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsResponse {
    private String role;
    private Long companyId;
    private String companyName;

    // Overview numbers
    private long totalEmployees;
    private long activeEmployees;
    private long totalBranches;
    private long totalDepartments;
    private long totalDesignations;

    // Today's Attendance breakdown
    private long todayPresent;
    private long todayAbsent;
    private long todayLate;
    private long todayHalfDay;

    // Leave metrics
    private long pendingLeaves;
    private long approvedLeavesThisMonth;

    // Distributions
    private Map<String, Long> branchWiseEmployeeCount;
    private Map<String, Long> departmentWiseEmployeeCount;

    // Recent items
    private List<EmployeeResponse> recentJoinings;
    private List<AnnouncementResponse> announcements;
}
