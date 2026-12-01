package com.talentcore.service;

import com.talentcore.dto.DashboardStatsResponse;

public interface DashboardService {
    DashboardStatsResponse getDashboardStats(Long companyId, Long branchId, String username);
}
