package com.talentcore.service;

import com.talentcore.dto.response.PageResponse;
import com.talentcore.dto.response.ShiftResponse;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

public interface ShiftService {
    ShiftResponse createShift(Long companyId, String name, LocalTime start, LocalTime end,
                             Integer breakMinutes, Integer graceMinutes, BigDecimal halfDayHours,
                             BigDecimal fullDayHours, Boolean isNightShift);
    List<ShiftResponse> getActiveShiftsByCompany(Long companyId);
    PageResponse<ShiftResponse> getAllShifts(Long companyId, String search, int page, int size);
    boolean assignShiftToEmployee(Long employeeId, Long shiftId, String startDate);
}
