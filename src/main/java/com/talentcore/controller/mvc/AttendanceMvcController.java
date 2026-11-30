package com.talentcore.controller.mvc;

import com.talentcore.dto.response.AttendanceResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.entity.Company;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.EmployeeRepository;
import com.talentcore.service.AttendanceService;
import com.talentcore.service.BranchService;
import com.talentcore.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class AttendanceMvcController {

    private final AttendanceService attendanceService;
    private final CompanyRepository companyRepository;
    private final BranchService branchService;
    private final DepartmentService departmentService;
    private final EmployeeRepository employeeRepository;

    @GetMapping
    public String attendanceDashboard(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            Model model) {

        Long effectiveCompId = companyId != null ? companyId : 1L;
        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate end = endDate != null ? endDate : LocalDate.now();

        PageResponse<AttendanceResponse> records = attendanceService.getAttendanceRecords(
                effectiveCompId, branchId, departmentId, employeeId, start, end, status, page, size);

        model.addAttribute("records", records);
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("branches", branchService.getActiveBranchesByCompany(effectiveCompId));
        model.addAttribute("departments", departmentService.getActiveDepartmentsByCompany(effectiveCompId));
        model.addAttribute("employees", employeeRepository.findByCompanyIdAndStatus(effectiveCompId, "ACTIVE"));
        model.addAttribute("companyId", effectiveCompId);
        model.addAttribute("branchId", branchId);
        model.addAttribute("departmentId", departmentId);
        model.addAttribute("employeeId", employeeId);
        model.addAttribute("startDate", start);
        model.addAttribute("endDate", end);
        model.addAttribute("status", status);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("activePage", "attendance");

        return "attendance/index";
    }
}
