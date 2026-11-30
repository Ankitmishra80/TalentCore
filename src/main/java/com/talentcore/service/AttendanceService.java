package com.talentcore.service;

import com.talentcore.dto.request.AttendanceCorrectionRequest;
import com.talentcore.dto.response.AttendanceResponse;
import com.talentcore.dto.response.PageResponse;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {
    AttendanceResponse checkIn(Long employeeId, LocalDate date);
    AttendanceResponse checkOut(Long employeeId, LocalDate date);
    PageResponse<AttendanceResponse> getAttendanceRecords(Long companyId, Long branchId, Long departmentId, Long employeeId,
                                                         LocalDate startDate, LocalDate endDate, String status, int page, int size);
    List<AttendanceResponse> getMonthlyAttendance(Long employeeId, int year, int month);
    AttendanceResponse requestCorrection(AttendanceCorrectionRequest request);
    AttendanceResponse processCorrection(Long attendanceId, boolean approve, Long approverUserId, String remarks);
}
