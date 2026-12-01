package com.talentcore.service.impl;

import com.talentcore.dto.DashboardStatsResponse;
import com.talentcore.dto.response.EmployeeResponse;
import com.talentcore.entity.User;
import com.talentcore.repository.*;
import com.talentcore.service.AnnouncementService;
import com.talentcore.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveApplicationRepository leaveApplicationRepository;
    private final AnnouncementService announcementService;

    @Override
    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats(Long companyId, Long branchId, String username) {
        User user = userRepository.findByUsername(username).orElse(null);
        String primaryRole = "ROLE_EMPLOYEE";
        if (user != null && !user.getRoles().isEmpty()) {
            primaryRole = user.getRoles().iterator().next().getName();
        }

        Long targetCompanyId = (companyId != null) ? companyId : (user != null ? user.getCompany().getId() : 1L);

        // Fetch counts from DB
        long totalEmp = employeeRepository.count();
        long totalBr = branchRepository.count();
        long totalDept = departmentRepository.count();
        long totalDesig = designationRepository.count();

        // Today's attendance counts
        LocalDate today = LocalDate.now();
        var todayAttendances = attendanceRepository.findByAttendanceDate(today);
        long present = todayAttendances.stream().filter(a -> "PRESENT".equalsIgnoreCase(a.getStatus())).count();
        long late = todayAttendances.stream().filter(a -> "LATE".equalsIgnoreCase(a.getStatus())).count();
        long halfDay = todayAttendances.stream().filter(a -> "HALF_DAY".equalsIgnoreCase(a.getStatus())).count();
        long absent = totalEmp - todayAttendances.size();
        if (absent < 0) absent = 0;

        // Leave metrics
        long pendingLeaves = leaveApplicationRepository.countPendingByCompanyId(targetCompanyId);

        // Branch-wise employee distribution
        Map<String, Long> branchDist = new HashMap<>();
        branchRepository.findAll().forEach(b -> {
            branchDist.put(b.getBranchName(), 0L);
        });

        // Department-wise distribution
        Map<String, Long> deptDist = new HashMap<>();
        departmentRepository.findAll().forEach(d -> {
            deptDist.put(d.getDepartmentName(), employeeRepository.countByDepartmentId(d.getId()));
        });

        // Recent joinings
        var recentEmpEntities = employeeRepository.findAll(PageRequest.of(0, 5)).getContent();
        List<EmployeeResponse> recentEmployees = recentEmpEntities.stream().map(e -> EmployeeResponse.builder()
                .id(e.getId())
                .employeeCode(e.getEmployeeCode())
                .firstName(e.getFirstName())
                .lastName(e.getLastName())
                .joiningDate(e.getJoiningDate())
                .status(e.getStatus())
                .departmentName(e.getDepartment() != null ? e.getDepartment().getDepartmentName() : "General")
                .designationName(e.getDesignation() != null ? e.getDesignation().getName() : "Staff")
                .build()).toList();

        // Announcements
        var activeAnnouncements = announcementService.getActiveAnnouncementsForUser(targetCompanyId, branchId);

        return DashboardStatsResponse.builder()
                .role(primaryRole)
                .companyId(targetCompanyId)
                .companyName(user != null ? user.getCompany().getName() : "TalentCore")
                .totalEmployees(totalEmp)
                .activeEmployees(totalEmp)
                .totalBranches(totalBr)
                .totalDepartments(totalDept)
                .totalDesignations(totalDesig)
                .todayPresent(present)
                .todayLate(late)
                .todayHalfDay(halfDay)
                .todayAbsent(absent)
                .pendingLeaves(pendingLeaves)
                .branchWiseEmployeeCount(branchDist)
                .departmentWiseEmployeeCount(deptDist)
                .recentJoinings(recentEmployees)
                .announcements(activeAnnouncements)
                .build();
    }
}
