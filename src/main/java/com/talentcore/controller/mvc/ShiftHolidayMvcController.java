package com.talentcore.controller.mvc;

import com.talentcore.dto.response.HolidayResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.dto.response.ShiftResponse;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.service.BranchService;
import com.talentcore.service.HolidayService;
import com.talentcore.service.ShiftService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Controller
@RequiredArgsConstructor
public class ShiftHolidayMvcController {

    private final ShiftService shiftService;
    private final HolidayService holidayService;
    private final CompanyRepository companyRepository;
    private final BranchService branchService;

    @GetMapping("/shifts")
    public String listShifts(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        Long effectiveCompId = companyId != null ? companyId : 1L;
        PageResponse<ShiftResponse> shifts = shiftService.getAllShifts(effectiveCompId, search, page, size);
        model.addAttribute("shifts", shifts);
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("companyId", effectiveCompId);
        model.addAttribute("search", search != null ? search : "");
        model.addAttribute("activePage", "shifts");
        return "shift/list";
    }

    @PostMapping("/shifts/create")
    public String createShift(
            @RequestParam Long companyId,
            @RequestParam String shiftName,
            @RequestParam String startTime,
            @RequestParam String endTime,
            @RequestParam(defaultValue = "60") Integer breakMinutes,
            @RequestParam(defaultValue = "15") Integer graceMinutes,
            @RequestParam(defaultValue = "false") Boolean isNightShift,
            RedirectAttributes redirectAttributes) {

        shiftService.createShift(companyId, shiftName, LocalTime.parse(startTime), LocalTime.parse(endTime),
                breakMinutes, graceMinutes, BigDecimal.valueOf(4.00), BigDecimal.valueOf(8.00), isNightShift);
        redirectAttributes.addFlashAttribute("successMessage", "Work shift created successfully.");
        return "redirect:/shifts";
    }

    @GetMapping("/holidays")
    public String listHolidays(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            Model model) {

        Long effectiveCompId = companyId != null ? companyId : 1L;
        PageResponse<HolidayResponse> holidays = holidayService.getAllHolidays(effectiveCompId, search, page, size);
        model.addAttribute("holidays", holidays);
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("branches", branchService.getActiveBranchesByCompany(effectiveCompId));
        model.addAttribute("companyId", effectiveCompId);
        model.addAttribute("search", search != null ? search : "");
        model.addAttribute("activePage", "holidays");
        return "holiday/list";
    }

    @PostMapping("/holidays/create")
    public String createHoliday(
            @RequestParam Long companyId,
            @RequestParam(required = false) Long branchId,
            @RequestParam String holidayName,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate holidayDate,
            @RequestParam(defaultValue = "NATIONAL") String holidayType,
            @RequestParam(required = false) String description,
            RedirectAttributes redirectAttributes) {

        holidayService.createHoliday(companyId, branchId, holidayName, holidayDate, holidayType, description);
        redirectAttributes.addFlashAttribute("successMessage", "Holiday added to official calendar.");
        return "redirect:/holidays";
    }
}
