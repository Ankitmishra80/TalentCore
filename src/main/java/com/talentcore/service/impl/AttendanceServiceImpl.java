package com.talentcore.service.impl;

import com.talentcore.dto.request.AttendanceCorrectionRequest;
import com.talentcore.dto.response.AttendanceResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.entity.*;
import com.talentcore.exception.BadRequestException;
import com.talentcore.exception.ResourceNotFoundException;
import com.talentcore.repository.*;
import com.talentcore.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final BranchEmployeeRepository branchEmployeeRepository;
    private final EmployeeShiftRepository employeeShiftRepository;
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public AttendanceResponse checkIn(Long employeeId, LocalDate date) {
        LocalDate attDate = date != null ? date : LocalDate.now();
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + employeeId));

        Optional<Attendance> existingOpt = attendanceRepository.findByEmployeeIdAndAttendanceDate(employeeId, attDate);
        if (existingOpt.isPresent() && existingOpt.get().getCheckInTime() != null) {
            throw new BadRequestException("Check-in already logged for employee on " + attDate);
        }

        Branch activeBranch = branchEmployeeRepository.findByEmployeeIdAndIsActiveTrue(employeeId)
                .map(BranchEmployee::getBranch).orElse(null);

        // Find shift to calculate late minutes
        Optional<EmployeeShift> empShiftOpt = employeeShiftRepository.findActiveShiftForEmployeeOnDate(employeeId, attDate);
        Shift shift = empShiftOpt.map(EmployeeShift::getShift)
                .orElseGet(() -> shiftRepository.findByCompanyIdAndIsActiveTrue(employee.getCompany().getId()).stream().findFirst().orElse(null));

        LocalDateTime checkInTime = LocalDateTime.now();
        int lateMinutes = 0;
        String status = "PRESENT";

        if (shift != null) {
            LocalTime shiftStart = shift.getStartTime();
            LocalTime actualCheckIn = checkInTime.toLocalTime();
            if (actualCheckIn.isAfter(shiftStart.plusMinutes(shift.getGracePeriodMinutes()))) {
                lateMinutes = (int) Duration.between(shiftStart, actualCheckIn).toMinutes();
                status = "LATE";
            }
        }

        Attendance attendance = existingOpt.orElseGet(() -> Attendance.builder()
                .employee(employee)
                .company(employee.getCompany())
                .branch(activeBranch)
                .attendanceDate(attDate)
                .build());

        attendance.setCheckInTime(checkInTime);
        attendance.setLateMinutes(lateMinutes);
        attendance.setStatus(status);

        Attendance saved = attendanceRepository.save(attendance);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public AttendanceResponse checkOut(Long employeeId, LocalDate date) {
        LocalDate attDate = date != null ? date : LocalDate.now();
        Attendance attendance = attendanceRepository.findByEmployeeIdAndAttendanceDate(employeeId, attDate)
                .orElseThrow(() -> new BadRequestException("No check-in record found for " + attDate + ". Cannot check out."));

        if (attendance.getCheckInTime() == null) {
            throw new BadRequestException("Cannot check out without a recorded check-in time.");
        }

        LocalDateTime checkOutTime = LocalDateTime.now();
        if (checkOutTime.isBefore(attendance.getCheckInTime())) {
            throw new BadRequestException("Check-out timestamp cannot be earlier than check-in timestamp.");
        }

        attendance.setCheckOutTime(checkOutTime);
        Duration duration = Duration.between(attendance.getCheckInTime(), checkOutTime);
        double hours = (double) duration.toMinutes() / 60.0;
        BigDecimal workingHours = BigDecimal.valueOf(hours).setScale(2, RoundingMode.HALF_UP);
        attendance.setWorkingHours(workingHours);

        // Evaluate half-day / full-day
        if (workingHours.compareTo(BigDecimal.valueOf(4.0)) < 0) {
            attendance.setStatus("HALF_DAY");
        } else if (!"LATE".equals(attendance.getStatus())) {
            attendance.setStatus("PRESENT");
        }

        Attendance saved = attendanceRepository.save(attendance);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AttendanceResponse> getAttendanceRecords(Long companyId, Long branchId, Long departmentId, Long employeeId,
                                                                 LocalDate startDate, LocalDate endDate, String status, int page, int size) {
        String statusFilter = (status == null || "all".equalsIgnoreCase(status)) ? null : status.toUpperCase();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "attendanceDate"));
        Page<Attendance> records = attendanceRepository.findAllWithFilter(companyId, branchId, departmentId, employeeId, startDate, endDate, statusFilter, pageable);
        return PageResponse.from(records.map(this::mapToResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getMonthlyAttendance(Long employeeId, int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        return attendanceRepository.findMonthlyAttendanceForEmployee(employeeId, ym.atDay(1), ym.atEndOfMonth()).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public AttendanceResponse requestCorrection(AttendanceCorrectionRequest request) {
        Attendance att = attendanceRepository.findById(request.getAttendanceId())
                .orElseThrow(() -> new ResourceNotFoundException("Attendance not found with ID: " + request.getAttendanceId()));

        att.setIsCorrectionRequested(true);
        att.setCorrectionReason(request.getReason());
        att.setCorrectionStatus("PENDING");
        att.setCorrectedCheckIn(request.getCorrectedCheckIn());
        att.setCorrectedCheckOut(request.getCorrectedCheckOut());

        Attendance saved = attendanceRepository.save(att);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public AttendanceResponse processCorrection(Long attendanceId, boolean approve, Long approverUserId, String remarks) {
        Attendance att = attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance not found with ID: " + attendanceId));

        User approver = userRepository.findById(approverUserId).orElse(null);
        att.setCorrectedBy(approver);
        att.setRemarks(remarks);

        if (approve) {
            att.setCorrectionStatus("APPROVED");
            if (att.getCorrectedCheckIn() != null) att.setCheckInTime(att.getCorrectedCheckIn());
            if (att.getCorrectedCheckOut() != null) att.setCheckOutTime(att.getCorrectedCheckOut());

            if (att.getCheckInTime() != null && att.getCheckOutTime() != null) {
                Duration duration = Duration.between(att.getCheckInTime(), att.getCheckOutTime());
                att.setWorkingHours(BigDecimal.valueOf((double) duration.toMinutes() / 60.0).setScale(2, RoundingMode.HALF_UP));
            }
            att.setStatus("PRESENT");
        } else {
            att.setCorrectionStatus("REJECTED");
        }
        att.setIsCorrectionRequested(false);

        Attendance saved = attendanceRepository.save(att);
        return mapToResponse(saved);
    }

    private AttendanceResponse mapToResponse(Attendance att) {
        Employee emp = att.getEmployee();
        Branch b = att.getBranch();
        return AttendanceResponse.builder()
                .id(att.getId())
                .employeeId(emp != null ? emp.getId() : null)
                .employeeCode(emp != null ? emp.getEmployeeCode() : null)
                .employeeName(emp != null ? emp.getFullName() : null)
                .companyId(att.getCompany() != null ? att.getCompany().getId() : null)
                .branchId(b != null ? b.getId() : null)
                .branchName(b != null ? b.getBranchName() : "Unassigned")
                .attendanceDate(att.getAttendanceDate())
                .checkInTime(att.getCheckInTime())
                .checkOutTime(att.getCheckOutTime())
                .workingHours(att.getWorkingHours())
                .lateMinutes(att.getLateMinutes())
                .earlyExitMinutes(att.getEarlyExitMinutes())
                .status(att.getStatus())
                .isCorrectionRequested(att.getIsCorrectionRequested())
                .correctionReason(att.getCorrectionReason())
                .correctionStatus(att.getCorrectionStatus())
                .build();
    }
}
