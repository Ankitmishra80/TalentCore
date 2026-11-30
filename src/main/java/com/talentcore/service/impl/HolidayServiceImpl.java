package com.talentcore.service.impl;

import com.talentcore.dto.response.HolidayResponse;
import com.talentcore.dto.response.PageResponse;
import com.talentcore.entity.Branch;
import com.talentcore.entity.Company;
import com.talentcore.entity.Holiday;
import com.talentcore.exception.BadRequestException;
import com.talentcore.exception.ResourceNotFoundException;
import com.talentcore.repository.BranchRepository;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.HolidayRepository;
import com.talentcore.service.HolidayService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HolidayServiceImpl implements HolidayService {

    private final HolidayRepository holidayRepository;
    private final CompanyRepository companyRepository;
    private final BranchRepository branchRepository;

    @Override
    @Transactional
    public HolidayResponse createHoliday(Long companyId, Long branchId, String name, LocalDate date, String type, String description) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));

        Branch branch = branchId != null ? branchRepository.findById(branchId).orElse(null) : null;

        List<Holiday> existing = holidayRepository.findByDateAndScope(companyId, branchId, date);
        if (!existing.isEmpty()) {
            throw new BadRequestException("Holiday already defined for date " + date + " in the selected scope.");
        }

        Holiday holiday = Holiday.builder()
                .company(company)
                .branch(branch)
                .holidayName(name)
                .holidayDate(date)
                .holidayType(type != null ? type : "NATIONAL")
                .description(description)
                .isActive(true)
                .build();

        Holiday saved = holidayRepository.save(holiday);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HolidayResponse> getHolidaysBetween(Long companyId, Long branchId, LocalDate start, LocalDate end) {
        return holidayRepository.findHolidaysBetween(companyId, branchId, start, end).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<HolidayResponse> getAllHolidays(Long companyId, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "holidayDate"));
        Page<Holiday> hPage = holidayRepository.findAllWithFilter(companyId, search, pageable);
        return PageResponse.from(hPage.map(this::mapToResponse));
    }

    @Override
    @Transactional
    public boolean deleteHoliday(Long id) {
        if (!holidayRepository.existsById(id)) {
            throw new ResourceNotFoundException("Holiday not found with ID: " + id);
        }
        holidayRepository.deleteById(id);
        return true;
    }

    private HolidayResponse mapToResponse(Holiday h) {
        Branch b = h.getBranch();
        return HolidayResponse.builder()
                .id(h.getId())
                .companyId(h.getCompany().getId())
                .branchId(b != null ? b.getId() : null)
                .branchName(b != null ? b.getBranchName() : "All Branches (Company-wide)")
                .holidayName(h.getHolidayName())
                .holidayDate(h.getHolidayDate())
                .holidayType(h.getHolidayType())
                .description(h.getDescription())
                .status(h.getIsActive())
                .build();
    }
}
