package com.talentcore.controller.mvc;

import com.talentcore.dto.DashboardStatsResponse;
import com.talentcore.dto.response.BranchContextDto;
import com.talentcore.repository.BranchRepository;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.DepartmentRepository;
import com.talentcore.repository.EmployeeRepository;
import com.talentcore.security.CustomUserDetails;
import com.talentcore.service.BranchSelectionService;
import com.talentcore.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardMvcController {

    private final BranchRepository branchRepository;
    private final CompanyRepository companyRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final BranchSelectionService branchSelectionService;
    private final DashboardService dashboardService;

    @GetMapping
    public String dashboard(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        Long userId = userDetails != null ? userDetails.getId() : 1L;
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        Long companyId = userDetails != null ? userDetails.getCompanyId() : 1L;

        BranchContextDto context = branchSelectionService.getCurrentContext(userId);
        Long activeBranchId = context != null ? context.getActiveBranchId() : null;

        DashboardStatsResponse stats = dashboardService.getDashboardStats(companyId, activeBranchId, username);

        model.addAttribute("user", userDetails);
        model.addAttribute("branchContext", context);
        model.addAttribute("stats", stats);
        model.addAttribute("totalBranches", branchRepository.count());
        model.addAttribute("totalCompanies", companyRepository.count());
        model.addAttribute("totalDepartments", departmentRepository.count());
        model.addAttribute("totalEmployees", employeeRepository.count());
        model.addAttribute("activePage", "dashboard");

        return "dashboard/index";
    }

    @PostMapping("/switch-branch")
    public String switchBranch(
            @RequestParam Long branchId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        branchSelectionService.selectActiveBranch(userDetails.getId(), branchId);
        return "redirect:/dashboard";
    }
}
