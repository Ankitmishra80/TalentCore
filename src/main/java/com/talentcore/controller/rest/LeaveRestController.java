package com.talentcore.controller.rest;

import com.talentcore.dto.request.LeaveApplicationRequest;
import com.talentcore.dto.response.ApiResponse;
import com.talentcore.dto.response.LeaveApplicationResponse;
import com.talentcore.dto.response.LeaveBalanceResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.security.CustomUserDetails;
import com.talentcore.service.LeaveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/leaves")
@RequiredArgsConstructor
public class LeaveRestController {

    private final LeaveService leaveService;

    @PostMapping("/apply")
    public ResponseEntity<ApiResponse<LeaveApplicationResponse>> apply(
            @Valid @RequestBody LeaveApplicationRequest request) {
        LeaveApplicationResponse response = leaveService.applyForLeave(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Leave application submitted", response));
    }

    @PostMapping("/process/{id}")
    public ResponseEntity<ApiResponse<LeaveApplicationResponse>> processApproval(
            @PathVariable Long id,
            @RequestParam boolean approve,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        LeaveApplicationResponse response = leaveService.processLeaveApproval(id, userDetails.getId(), approve, reason);
        return ResponseEntity.ok(ApiResponse.success(approve ? "Leave approved" : "Leave rejected", response));
    }

    @PostMapping("/cancel/{id}")
    public ResponseEntity<ApiResponse<LeaveApplicationResponse>> cancel(
            @PathVariable Long id,
            @RequestParam Long employeeId) {
        LeaveApplicationResponse response = leaveService.cancelLeave(id, employeeId);
        return ResponseEntity.ok(ApiResponse.success("Leave cancelled successfully", response));
    }

    @GetMapping("/balances/{employeeId}")
    public ResponseEntity<ApiResponse<List<LeaveBalanceResponse>>> getBalances(
            @PathVariable Long employeeId,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(ApiResponse.success("Leave balances retrieved",
                leaveService.getEmployeeLeaveBalances(employeeId, year)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<LeaveApplicationResponse>>> getApplications(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long managerId,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Leave applications retrieved",
                leaveService.getLeaveApplications(companyId, employeeId, managerId, status, page, size)));
    }
}
