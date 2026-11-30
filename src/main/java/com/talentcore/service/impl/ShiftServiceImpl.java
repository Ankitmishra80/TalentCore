package com.talentcore.service.impl;

import com.talentcore.dto.response.PageResponse;
import com.talentcore.dto.response.ShiftResponse;
import com.talentcore.entity.Company;
import com.talentcore.entity.Employee;
import com.talentcore.entity.EmployeeShift;
import com.talentcore.entity.Shift;
import com.talentcore.exception.ResourceNotFoundException;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.EmployeeRepository;
import com.talentcore.repository.EmployeeShiftRepository;
import com.talentcore.repository.ShiftRepository;
import com.talentcore.service.ShiftService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ShiftServiceImpl implements ShiftService {

    private final ShiftRepository shiftRepository;
    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeShiftRepository employeeShiftRepository;

    @Override
    @Transactional
    public ShiftResponse createShift(Long companyId, String name, LocalTime start, LocalTime end,
                                     Integer breakMinutes, Integer graceMinutes, BigDecimal halfDayHours,
                                     BigDecimal fullDayHours, Boolean isNightShift) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));

        Shift shift = Shift.builder()
                .company(company)
                .shiftName(name)
                .startTime(start)
                .endTime(end)
                .breakDurationMinutes(breakMinutes != null ? breakMinutes : 60)
                .gracePeriodMinutes(graceMinutes != null ? graceMinutes : 15)
                .halfDayThresholdHours(halfDayHours != null ? halfDayHours : BigDecimal.valueOf(4.00))
                .fullDayThresholdHours(fullDayHours != null ? fullDayHours : BigDecimal.valueOf(8.00))
                .isNightShift(isNightShift != null ? isNightShift : false)
                .isActive(true)
                .build();

        Shift saved = shiftRepository.save(shift);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftResponse> getActiveShiftsByCompany(Long companyId) {
        return shiftRepository.findByCompanyIdAndIsActiveTrue(companyId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShiftResponse> getAllShifts(Long companyId, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Shift> sPage = shiftRepository.findAllWithFilter(companyId, search, pageable);
        return PageResponse.from(sPage.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public boolean assignShiftToEmployee(Long employeeId, Long shiftId, String startDateStr) {
        Employee emp = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + employeeId));

        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Shift not found with ID: " + shiftId));

        LocalDate startDate = startDateStr != null ? LocalDate.parse(startDateStr) : LocalDate.now();

        Optional<EmployeeShift> existingOpt = employeeShiftRepository.findByEmployeeIdAndIsActiveTrue(employeeId);
        if (existingOpt.isPresent()) {
            EmployeeShift existing = existingOpt.get();
            existing.setIsActive(false);
            existing.setEndDate(startDate.minusDays(1));
            employeeShiftRepository.save(existing);
        }

        EmployeeShift newAssignment = EmployeeShift.builder()
                .employee(emp)
                .shift(shift)
                .startDate(startDate)
                .isActive(true)
                .build();
        employeeShiftRepository.save(newAssignment);
        return true;
    }

    private ShiftResponse mapToResponse(Shift s) {
        return ShiftResponse.builder()
                .id(s.getId())
                .companyId(s.getCompany().getId())
                .shiftName(s.getShiftName())
                .startTime(s.getStartTime())
                .endTime(s.getEndTime())
                .breakDurationMinutes(s.getBreakDurationMinutes())
                .gracePeriodMinutes(s.getGracePeriodMinutes())
                .halfDayThresholdHours(s.getHalfDayThresholdHours())
                .fullDayThresholdHours(s.getFullDayThresholdHours())
                .isNightShift(s.getIsNightShift())
                .status(s.getIsActive())
                .build();
    }
}
