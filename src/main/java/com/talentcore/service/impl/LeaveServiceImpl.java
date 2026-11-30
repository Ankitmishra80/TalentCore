package com.talentcore.service.impl;

import com.talentcore.dto.request.LeaveApplicationRequest;
import com.talentcore.dto.response.LeaveApplicationResponse;
import com.talentcore.dto.response.LeaveBalanceResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.entity.*;
import com.talentcore.exception.BadRequestException;
import com.talentcore.exception.ResourceNotFoundException;
import com.talentcore.repository.*;
import com.talentcore.service.LeaveService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LeaveServiceImpl implements LeaveService {

    private final LeaveApplicationRepository leaveApplicationRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveApprovalRepository leaveApprovalRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public LeaveApplicationResponse applyForLeave(LeaveApplicationRequest request) {
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("Leave end date cannot be before start date.");
        }

        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + request.getEmployeeId()));

        LeaveType leaveType = leaveTypeRepository.findById(request.getLeaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found with ID: " + request.getLeaveTypeId()));

        // Validate overlapping leaves
        List<LeaveApplication> overlaps = leaveApplicationRepository.findOverlappingApplications(
                employee.getId(), request.getStartDate(), request.getEndDate());
        if (!overlaps.isEmpty()) {
            throw new BadRequestException("Overlapping leave application already exists for this date range.");
        }

        // Calculate days (inclusive)
        long daysBetween = ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1;
        BigDecimal totalDays = BigDecimal.valueOf(daysBetween);

        // Validate leave balance if paid leave
        int leaveYear = request.getStartDate().getYear();
        if (leaveType.getIsPaid()) {
            LeaveBalance balance = leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndLeaveYear(employee.getId(), leaveType.getId(), leaveYear)
                    .orElseGet(() -> {
                        // Initialize on the fly if not yet populated
                        LeaveBalance init = LeaveBalance.builder()
                                .employee(employee)
                                .leaveType(leaveType)
                                .leaveYear(leaveYear)
                                .allocatedDays(BigDecimal.valueOf(leaveType.getAnnualQuota()))
                                .usedDays(BigDecimal.ZERO)
                                .carriedForwardDays(BigDecimal.ZERO)
                                .build();
                        return leaveBalanceRepository.save(init);
                    });

            if (balance.getAvailableDays().compareTo(totalDays) < 0) {
                throw new BadRequestException("Insufficient leave balance. Available: " + balance.getAvailableDays() + " days, Requested: " + totalDays + " days.");
            }
        }

        LeaveApplication application = LeaveApplication.builder()
                .employee(employee)
                .leaveType(leaveType)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(totalDays)
                .reason(request.getReason())
                .status("PENDING")
                .build();

        LeaveApplication saved = leaveApplicationRepository.save(application);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public LeaveApplicationResponse processLeaveApproval(Long leaveApplicationId, Long approverUserId, boolean approve, String reason) {
        LeaveApplication application = leaveApplicationRepository.findById(leaveApplicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave application not found with ID: " + leaveApplicationId));

        User approver = userRepository.findById(approverUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Approver user not found with ID: " + approverUserId));

        // Prevent self-approval
        if (application.getEmployee().getUser() != null && application.getEmployee().getUser().getId().equals(approverUserId)) {
            throw new BadRequestException("Self-approval is strictly prohibited. An independent manager or HR must review this request.");
        }

        if (!"PENDING".equalsIgnoreCase(application.getStatus())) {
            throw new BadRequestException("Leave application is already " + application.getStatus());
        }

        if (approve) {
            application.setStatus("APPROVED");

            // Deduct balance atomically if paid
            if (application.getLeaveType().getIsPaid()) {
                int leaveYear = application.getStartDate().getYear();
                Optional<LeaveBalance> balanceOpt = leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndLeaveYear(
                        application.getEmployee().getId(), application.getLeaveType().getId(), leaveYear);
                if (balanceOpt.isPresent()) {
                    LeaveBalance balance = balanceOpt.get();
                    balance.setUsedDays(balance.getUsedDays().add(application.getTotalDays()));
                    leaveBalanceRepository.save(balance);
                }
            }
        } else {
            application.setStatus("REJECTED");
        }

        LeaveApproval approvalLog = LeaveApproval.builder()
                .leaveApplication(application)
                .approver(approver)
                .decision(application.getStatus())
                .decisionReason(reason)
                .actionDate(LocalDateTime.now())
                .build();
        leaveApprovalRepository.save(approvalLog);

        LeaveApplication updated = leaveApplicationRepository.save(application);
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public LeaveApplicationResponse cancelLeave(Long leaveApplicationId, Long employeeId) {
        LeaveApplication application = leaveApplicationRepository.findById(leaveApplicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave application not found with ID: " + leaveApplicationId));

        if (!application.getEmployee().getId().equals(employeeId)) {
            throw new BadRequestException("Unauthorized: you may only cancel your own leave requests.");
        }

        // If previously approved, refund used days
        if ("APPROVED".equalsIgnoreCase(application.getStatus()) && application.getLeaveType().getIsPaid()) {
            int leaveYear = application.getStartDate().getYear();
            leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndLeaveYear(employeeId, application.getLeaveType().getId(), leaveYear)
                    .ifPresent(balance -> {
                        balance.setUsedDays(balance.getUsedDays().subtract(application.getTotalDays()));
                        leaveBalanceRepository.save(balance);
                    });
        }

        application.setStatus("CANCELLED");
        LeaveApplication updated = leaveApplicationRepository.save(application);
        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LeaveApplicationResponse> getLeaveApplications(Long companyId, Long employeeId, Long managerId, String status, int page, int size) {
        String statusFilter = (status == null || "all".equalsIgnoreCase(status)) ? null : status.toUpperCase();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<LeaveApplication> records = leaveApplicationRepository.findAllWithFilter(companyId, employeeId, managerId, statusFilter, pageable);
        return PageResponse.from(records.map(this::mapToResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> getEmployeeLeaveBalances(Long employeeId, Integer year) {
        int yr = year != null ? year : LocalDate.now().getYear();
        return leaveBalanceRepository.findByEmployeeIdAndLeaveYear(employeeId, yr).stream()
                .map(this::mapBalanceToResponse)
                .toList();
    }

    @Override
    @Transactional
    public void initializeLeaveBalancesForEmployee(Long employeeId, Integer year) {
        int yr = year != null ? year : LocalDate.now().getYear();
        Employee emp = employeeRepository.findById(employeeId).orElse(null);
        if (emp == null || emp.getCompany() == null) return;

        List<LeaveType> types = leaveTypeRepository.findByCompanyIdAndIsActiveTrue(emp.getCompany().getId());
        for (LeaveType lt : types) {
            if (leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndLeaveYear(emp.getId(), lt.getId(), yr).isEmpty()) {
                LeaveBalance lb = LeaveBalance.builder()
                        .employee(emp)
                        .leaveType(lt)
                        .leaveYear(yr)
                        .allocatedDays(BigDecimal.valueOf(lt.getAnnualQuota()))
                        .usedDays(BigDecimal.ZERO)
                        .carriedForwardDays(BigDecimal.ZERO)
                        .build();
                leaveBalanceRepository.save(lb);
            }
        }
    }

    private LeaveApplicationResponse mapToResponse(LeaveApplication app) {
        Employee emp = app.getEmployee();
        LeaveType lt = app.getLeaveType();
        return LeaveApplicationResponse.builder()
                .id(app.getId())
                .employeeId(emp != null ? emp.getId() : null)
                .employeeCode(emp != null ? emp.getEmployeeCode() : null)
                .employeeName(emp != null ? emp.getFullName() : null)
                .leaveTypeId(lt != null ? lt.getId() : null)
                .leaveTypeName(lt != null ? lt.getName() : null)
                .leaveTypeCode(lt != null ? lt.getCode() : null)
                .startDate(app.getStartDate())
                .endDate(app.getEndDate())
                .totalDays(app.getTotalDays())
                .reason(app.getReason())
                .status(app.getStatus())
                .createdAt(app.getCreatedAt())
                .build();
    }

    private LeaveBalanceResponse mapBalanceToResponse(LeaveBalance lb) {
        return LeaveBalanceResponse.builder()
                .id(lb.getId())
                .employeeId(lb.getEmployee().getId())
                .leaveTypeId(lb.getLeaveType().getId())
                .leaveTypeName(lb.getLeaveType().getName())
                .leaveTypeCode(lb.getLeaveType().getCode())
                .leaveYear(lb.getLeaveYear())
                .allocatedDays(lb.getAllocatedDays())
                .usedDays(lb.getUsedDays())
                .carriedForwardDays(lb.getCarriedForwardDays())
                .availableDays(lb.getAvailableDays())
                .build();
    }
}
