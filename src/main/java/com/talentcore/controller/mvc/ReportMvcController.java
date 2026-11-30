package com.talentcore.controller.mvc;

import com.talentcore.dto.response.AttendanceResponse;
import com.talentcore.dto.response.LeaveApplicationResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.service.AttendanceService;
import com.talentcore.service.BranchService;
import com.talentcore.service.DepartmentService;
import com.talentcore.service.LeaveService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;

@Controller
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportMvcController {

    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final CompanyRepository companyRepository;
    private final BranchService branchService;
    private final DepartmentService departmentService;

    @GetMapping("/attendance")
    public String attendanceReports(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model) {

        Long compId = companyId != null ? companyId : 1L;
        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate end = endDate != null ? endDate : LocalDate.now();

        PageResponse<AttendanceResponse> records = attendanceService.getAttendanceRecords(
                compId, branchId, departmentId, null, start, end, null, 0, 50);

        model.addAttribute("records", records);
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("branches", branchService.getActiveBranchesByCompany(compId));
        model.addAttribute("departments", departmentService.getActiveDepartmentsByCompany(compId));
        model.addAttribute("startDate", start);
        model.addAttribute("endDate", end);
        model.addAttribute("activePage", "reports");
        return "reports/attendance";
    }

    @GetMapping("/attendance/export")
    public void exportAttendanceCsv(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            HttpServletResponse response) throws IOException {

        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"attendance_report_" + LocalDate.now() + ".csv\"");

        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        PageResponse<AttendanceResponse> page = attendanceService.getAttendanceRecords(companyId, branchId, null, null, start, end, null, 0, 1000);

        PrintWriter writer = response.getWriter();
        writer.println("EmployeeCode,EmployeeName,Date,CheckIn,CheckOut,Hours,Status");
        for (AttendanceResponse a : page.getContent()) {
            writer.printf("%s,\"%s\",%s,%s,%s,%s,%s%n",
                    a.getEmployeeCode(), a.getEmployeeName(), a.getAttendanceDate(),
                    a.getCheckInTime(), a.getCheckOutTime(), a.getWorkingHours(), a.getStatus());
        }
        writer.flush();
    }

    @GetMapping("/leaves")
    public String leaveReports(
            @RequestParam(required = false) Long companyId,
            @RequestParam(defaultValue = "all") String status,
            Model model) {

        Long compId = companyId != null ? companyId : 1L;
        PageResponse<LeaveApplicationResponse> leaves = leaveService.getLeaveApplications(compId, null, null, status, 0, 50);

        model.addAttribute("leaves", leaves);
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("activePage", "reports");
        return "reports/leaves";
    }
}
