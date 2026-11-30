package com.talentcore.controller.rest;

import com.talentcore.dto.request.AttendanceCheckInRequest;
import com.talentcore.dto.request.AttendanceCorrectionRequest;
import com.talentcore.dto.response.ApiResponse;
import com.talentcore.dto.response.AttendanceResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.security.CustomUserDetails;
import com.talentcore.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceRestController {

    private final AttendanceService attendanceService;

    @PostMapping("/check-in")
    public ResponseEntity<ApiResponse<AttendanceResponse>> checkIn(
            @Valid @RequestBody AttendanceCheckInRequest request) {
        AttendanceResponse response = attendanceService.checkIn(request.getEmployeeId(), request.getDate());
        return ResponseEntity.ok(ApiResponse.success("Check-in recorded successfully", response));
    }

    @PostMapping("/check-out")
    public ResponseEntity<ApiResponse<AttendanceResponse>> checkOut(
            @Valid @RequestBody AttendanceCheckInRequest request) {
        AttendanceResponse response = attendanceService.checkOut(request.getEmployeeId(), request.getDate());
        return ResponseEntity.ok(ApiResponse.success("Check-out recorded successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AttendanceResponse>>> getRecords(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success("Attendance records fetched",
                attendanceService.getAttendanceRecords(companyId, branchId, departmentId, employeeId, startDate, endDate, status, page, size)));
    }

    @GetMapping("/monthly")
    public ResponseEntity<ApiResponse<List<AttendanceResponse>>> getMonthly(
            @RequestParam Long employeeId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(ApiResponse.success("Monthly attendance records fetched",
                attendanceService.getMonthlyAttendance(employeeId, year, month)));
    }

    @PostMapping("/correction/request")
    public ResponseEntity<ApiResponse<AttendanceResponse>> requestCorrection(
            @Valid @RequestBody AttendanceCorrectionRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Attendance correction request submitted",
                attendanceService.requestCorrection(request)));
    }

    @PostMapping("/correction/process/{id}")
    public ResponseEntity<ApiResponse<AttendanceResponse>> processCorrection(
            @PathVariable Long id,
            @RequestParam boolean approve,
            @RequestParam(required = false) String remarks,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(approve ? "Correction approved" : "Correction rejected",
                attendanceService.processCorrection(id, approve, userDetails.getId(), remarks)));
    }
}
