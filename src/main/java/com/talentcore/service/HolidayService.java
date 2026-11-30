package com.talentcore.service;

import com.talentcore.dto.response.HolidayResponse;
import com.talentcore.dto.response.PageResponse;

import java.time.LocalDate;
import java.util.List;

public interface HolidayService {
    HolidayResponse createHoliday(Long companyId, Long branchId, String name, LocalDate date, String type, String description);
    List<HolidayResponse> getHolidaysBetween(Long companyId, Long branchId, LocalDate start, LocalDate end);
    PageResponse<HolidayResponse> getAllHolidays(Long companyId, String search, int page, int size);
    boolean deleteHoliday(Long id);
}
