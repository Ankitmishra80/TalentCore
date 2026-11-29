package com.talentcore.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendances")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attendance extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "check_in_time")
    private LocalDateTime checkInTime;

    @Column(name = "check_out_time")
    private LocalDateTime checkOutTime;

    @Builder.Default
    @Column(name = "working_hours", precision = 5, scale = 2)
    private BigDecimal workingHours = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "late_minutes")
    private Integer lateMinutes = 0;

    @Builder.Default
    @Column(name = "early_exit_minutes")
    private Integer earlyExitMinutes = 0;

    @Builder.Default
    @Column(name = "status", nullable = false, length = 50)
    private String status = "PRESENT";

    @Builder.Default
    @Column(name = "is_correction_requested", nullable = false)
    private Boolean isCorrectionRequested = false;

    @Column(name = "correction_reason", columnDefinition = "TEXT")
    private String correctionReason;

    @Column(name = "correction_status", length = 50)
    private String correctionStatus;

    @Column(name = "corrected_check_in")
    private LocalDateTime correctedCheckIn;

    @Column(name = "corrected_check_out")
    private LocalDateTime correctedCheckOut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corrected_by")
    private User correctedBy;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;
}
