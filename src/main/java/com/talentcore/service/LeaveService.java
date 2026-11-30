package com.talentcore.service;

import com.talentcore.dto.request.LeaveApplicationRequest;
import com.talentcore.dto.response.LeaveApplicationResponse;
import com.talentcore.dto.response.LeaveBalanceResponse;
import com.talentcore.dto.response.PageResponse;

import java.time.LocalDate;
import java.util.List;

public interface LeaveService {
    LeaveApplicationResponse applyForLeave(LeaveApplicationRequest request);
    LeaveApplicationResponse processLeaveApproval(Long leaveApplicationId, Long approverUserId, boolean approve, String reason);
    LeaveApplicationResponse cancelLeave(Long leaveApplicationId, Long employeeId);
    PageResponse<LeaveApplicationResponse> getLeaveApplications(Long companyId, Long employeeId, Long managerId, String status, int page, int size);
    List<LeaveBalanceResponse> getEmployeeLeaveBalances(Long employeeId, Integer year);
    void initializeLeaveBalancesForEmployee(Long employeeId, Integer year);
}
