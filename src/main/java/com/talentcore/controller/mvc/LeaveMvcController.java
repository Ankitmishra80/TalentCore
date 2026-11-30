package com.talentcore.controller.mvc;

import com.talentcore.dto.request.LeaveApplicationRequest;
import com.talentcore.dto.response.LeaveApplicationResponse;
import com.talentcore.dto.response.LeaveBalanceResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.entity.Company;
import com.talentcore.entity.LeaveType;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.EmployeeRepository;
import com.talentcore.repository.LeaveTypeRepository;
import com.talentcore.security.CustomUserDetails;
import com.talentcore.service.LeaveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/leaves")
@RequiredArgsConstructor
public class LeaveMvcController {

    private final LeaveService leaveService;
    private final LeaveTypeRepository leaveTypeRepository;
    private final EmployeeRepository employeeRepository;
    private final CompanyRepository companyRepository;

    @GetMapping
    public String leaveDashboard(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Long effectiveCompId = companyId != null ? companyId : 1L;
        PageResponse<LeaveApplicationResponse> leaves = leaveService.getLeaveApplications(
                effectiveCompId, employeeId, null, status, page, size);

        // Fetch balances for the current user/employee if associated
        employeeRepository.findByUserId(userDetails.getId()).ifPresent(emp -> {
            List<LeaveBalanceResponse> balances = leaveService.getEmployeeLeaveBalances(emp.getId(), LocalDate.now().getYear());
            model.addAttribute("myBalances", balances);
            model.addAttribute("myEmployeeId", emp.getId());
        });

        model.addAttribute("leaves", leaves);
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("companyId", effectiveCompId);
        model.addAttribute("employeeId", employeeId);
        model.addAttribute("status", status);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("leaveTypes", leaveTypeRepository.findByCompanyIdAndIsActiveTrue(effectiveCompId));
        model.addAttribute("employees", employeeRepository.findByCompanyIdAndStatus(effectiveCompId, "ACTIVE"));
        model.addAttribute("activePage", "leaves");

        return "leave/index";
    }

    @GetMapping("/apply")
    public String showApplyForm(Model model, @AuthenticationPrincipal CustomUserDetails userDetails) {
        LeaveApplicationRequest form = new LeaveApplicationRequest();
        employeeRepository.findByUserId(userDetails.getId()).ifPresent(emp -> form.setEmployeeId(emp.getId()));

        model.addAttribute("leaveForm", form);
        model.addAttribute("leaveTypes", leaveTypeRepository.findByCompanyIdAndIsActiveTrue(1L));
        model.addAttribute("employees", employeeRepository.findAll());
        model.addAttribute("activePage", "leaves");
        return "leave/apply";
    }

    @PostMapping("/apply")
    public String submitLeave(
            @Valid @ModelAttribute("leaveForm") LeaveApplicationRequest leaveForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("leaveTypes", leaveTypeRepository.findByCompanyIdAndIsActiveTrue(1L));
            model.addAttribute("employees", employeeRepository.findAll());
            model.addAttribute("activePage", "leaves");
            return "leave/apply";
        }

        try {
            leaveService.applyForLeave(leaveForm);
            redirectAttributes.addFlashAttribute("successMessage", "Leave application submitted successfully!");
            return "redirect:/leaves";
        } catch (Exception e) {
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("leaveTypes", leaveTypeRepository.findByCompanyIdAndIsActiveTrue(1L));
            model.addAttribute("employees", employeeRepository.findAll());
            model.addAttribute("activePage", "leaves");
            return "leave/apply";
        }
    }

    @PostMapping("/process/{id}")
    public String processDecision(
            @PathVariable Long id,
            @RequestParam boolean approve,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        try {
            leaveService.processLeaveApproval(id, userDetails.getId(), approve, reason);
            redirectAttributes.addFlashAttribute("successMessage", approve ? "Leave approved successfully." : "Leave rejected.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/leaves";
    }
}
