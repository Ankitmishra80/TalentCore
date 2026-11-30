package com.talentcore.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HolidayResponse {
    private Long id;
    private Long companyId;
    private Long branchId;
    private String branchName;
    private String holidayName;
    private LocalDate holidayDate;
    private String holidayType;
    private String description;
    private Boolean status;
}
