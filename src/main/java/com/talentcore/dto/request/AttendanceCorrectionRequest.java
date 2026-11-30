package com.talentcore.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceCorrectionRequest {
    @NotNull(message = "Attendance record ID is required")
    private Long attendanceId;

    @NotNull(message = "Corrected check-in time is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime correctedCheckIn;

    @NotNull(message = "Corrected check-out time is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime correctedCheckOut;

    @NotBlank(message = "Reason for correction is required")
    private String reason;
}
