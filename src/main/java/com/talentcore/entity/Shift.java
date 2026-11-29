package com.talentcore.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;

@Entity
@Table(name = "shifts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Shift extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "shift_name", nullable = false, length = 100)
    private String shiftName;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Builder.Default
    @Column(name = "break_duration_minutes", nullable = false)
    private Integer breakDurationMinutes = 60;

    @Builder.Default
    @Column(name = "grace_period_minutes", nullable = false)
    private Integer gracePeriodMinutes = 15;

    @Builder.Default
    @Column(name = "half_day_threshold_hours", nullable = false, precision = 4, scale = 2)
    private BigDecimal halfDayThresholdHours = BigDecimal.valueOf(4.00);

    @Builder.Default
    @Column(name = "full_day_threshold_hours", nullable = false, precision = 4, scale = 2)
    private BigDecimal fullDayThresholdHours = BigDecimal.valueOf(8.00);

    @Builder.Default
    @Column(name = "is_night_shift", nullable = false)
    private Boolean isNightShift = false;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
}
