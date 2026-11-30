package com.talentcore.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShiftResponse {
    private Long id;
    private Long companyId;
    private String shiftName;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer breakDurationMinutes;
    private Integer gracePeriodMinutes;
    private BigDecimal halfDayThresholdHours;
    private BigDecimal fullDayThresholdHours;
    private Boolean isNightShift;
    private Boolean status;
}
