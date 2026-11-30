package com.talentcore.service;

import com.talentcore.dto.request.AttendanceCheckInRequest;
import com.talentcore.dto.request.CompanyRequest;
import com.talentcore.dto.request.EmployeeRequest;
import com.talentcore.dto.request.LeaveApplicationRequest;
import com.talentcore.dto.response.*;
import com.talentcore.entity.LeaveType;
import com.talentcore.entity.User;
import com.talentcore.exception.BadRequestException;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.LeaveTypeRepository;
import com.talentcore.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OperationalModulesIntegrationTests {

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private LeaveService leaveService;

    @Autowired
    private ShiftService shiftService;

    @Autowired
    private HolidayService holidayService;

    @Autowired
    private CompanyService companyService;

    @Autowired
    private DepartmentService departmentService;

    @Autowired
    private DesignationService designationService;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private LeaveTypeRepository leaveTypeRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void testAttendanceCheckInAndCheckOut() {
        CompanyResponse comp = companyService.createCompany(CompanyRequest.builder().code("OPS-CORP").name("Ops Corp").build());
        var dept = departmentService.createDepartment(com.talentcore.dto.request.DepartmentRequest.builder().companyId(comp.getId()).departmentName("Ops").build());
        var desig = designationService.createDesignation(com.talentcore.dto.request.DesignationRequest.builder().departmentId(dept.getId()).name("Associate").build());
        EmployeeResponse emp = employeeService.createEmployee(EmployeeRequest.builder().companyId(comp.getId()).departmentId(dept.getId()).designationId(desig.getId()).firstName("Alice").lastName("Smith").joiningDate(LocalDate.now()).build());

        // Check-in
        AttendanceResponse in = attendanceService.checkIn(emp.getId(), LocalDate.now());
        assertNotNull(in.getId());
        assertNotNull(in.getCheckInTime());

        // Duplicate check-in prevention
        assertThrows(BadRequestException.class, () -> attendanceService.checkIn(emp.getId(), LocalDate.now()));

        // Check-out
        AttendanceResponse out = attendanceService.checkOut(emp.getId(), LocalDate.now());
        assertNotNull(out.getCheckOutTime());
        assertNotNull(out.getWorkingHours());
    }

    @Test
    void testLeaveWorkflowAndBalanceDeduction() {
        CompanyResponse comp = companyService.createCompany(CompanyRequest.builder().code("LV-CORP").name("Leave Corp").build());
        var dept = departmentService.createDepartment(com.talentcore.dto.request.DepartmentRequest.builder().companyId(comp.getId()).departmentName("HR").build());
        var desig = designationService.createDesignation(com.talentcore.dto.request.DesignationRequest.builder().departmentId(dept.getId()).name("Executive").build());
        EmployeeResponse emp = employeeService.createEmployee(EmployeeRequest.builder().companyId(comp.getId()).departmentId(dept.getId()).designationId(desig.getId()).firstName("Bob").lastName("Taylor").joiningDate(LocalDate.now()).build());

        LeaveType lt = leaveTypeRepository.save(LeaveType.builder()
                .company(com.talentcore.entity.Company.builder().id(comp.getId()).code("LV-CORP").name("Leave Corp").build())
                .name("Casual Leave")
                .code("CL")
                .annualQuota(12)
                .isPaid(true)
                .build());

        leaveService.initializeLeaveBalancesForEmployee(emp.getId(), LocalDate.now().getYear());

        // Apply for leave (3 days)
        LocalDate start = LocalDate.now().plusDays(5);
        LocalDate end = start.plusDays(2);
        LeaveApplicationResponse app = leaveService.applyForLeave(LeaveApplicationRequest.builder()
                .employeeId(emp.getId())
                .leaveTypeId(lt.getId())
                .startDate(start)
                .endDate(end)
                .reason("Personal work")
                .build());

        assertEquals("PENDING", app.getStatus());
        assertEquals(0, new BigDecimal("3.0").compareTo(app.getTotalDays()));

        // Test Overlapping prevention
        assertThrows(BadRequestException.class, () -> leaveService.applyForLeave(LeaveApplicationRequest.builder()
                .employeeId(emp.getId())
                .leaveTypeId(lt.getId())
                .startDate(start.plusDays(1))
                .endDate(end.plusDays(1))
                .reason("Overlap")
                .build()));

        // Approver user
        User approver = userRepository.save(User.builder()
                .company(com.talentcore.entity.Company.builder().id(comp.getId()).code("LV-CORP").name("Leave Corp").build())
                .username("approver_admin")
                .email("approver@test.com")
                .fullName("Approver Officer")
                .passwordHash("hash")
                .build());

        // Approve leave
        LeaveApplicationResponse approved = leaveService.processLeaveApproval(app.getId(), approver.getId(), true, "Approved");
        assertEquals("APPROVED", approved.getStatus());

        // Check balance deducted
        var balances = leaveService.getEmployeeLeaveBalances(emp.getId(), LocalDate.now().getYear());
        var clBalance = balances.stream().filter(b -> b.getLeaveTypeId().equals(lt.getId())).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("3.00").compareTo(clBalance.getUsedDays()));
        assertEquals(0, new BigDecimal("9.00").compareTo(clBalance.getAvailableDays()));
    }

    @Test
    void testShiftsAndHolidayManagement() {
        CompanyResponse comp = companyService.createCompany(CompanyRequest.builder().code("SH-CORP").name("Shift Holiday Corp").build());

        // Shift
        ShiftResponse shift = shiftService.createShift(comp.getId(), "Night Shift", LocalTime.of(22, 0), LocalTime.of(6, 0), 60, 15, BigDecimal.valueOf(4.0), BigDecimal.valueOf(8.0), true);
        assertNotNull(shift.getId());
        assertTrue(shift.getIsNightShift());

        // Holiday
        HolidayResponse hol = holidayService.createHoliday(comp.getId(), null, "Founders Day", LocalDate.of(2026, 8, 15), "NATIONAL", "Annual celebration");
        assertNotNull(hol.getId());
        assertEquals("Founders Day", hol.getHolidayName());

        // Duplicate holiday on same date & scope prevention
        assertThrows(BadRequestException.class, () -> holidayService.createHoliday(comp.getId(), null, "Another", LocalDate.of(2026, 8, 15), "NATIONAL", ""));
    }
}
