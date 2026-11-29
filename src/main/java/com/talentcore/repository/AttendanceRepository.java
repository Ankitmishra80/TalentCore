package com.talentcore.repository;

import com.talentcore.entity.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);

    List<Attendance> findByAttendanceDate(LocalDate attendanceDate);

    @Query("SELECT a FROM Attendance a " +
           "JOIN FETCH a.employee emp " +
           "LEFT JOIN FETCH a.branch " +
           "LEFT JOIN FETCH emp.department " +
           "LEFT JOIN FETCH emp.designation " +
           "WHERE (:companyId IS NULL OR a.company.id = :companyId) " +
           "AND (:branchId IS NULL OR a.branch.id = :branchId) " +
           "AND (:departmentId IS NULL OR emp.department.id = :departmentId) " +
           "AND (:employeeId IS NULL OR a.employee.id = :employeeId) " +
           "AND (:startDate IS NULL OR a.attendanceDate >= :startDate) " +
           "AND (:endDate IS NULL OR a.attendanceDate <= :endDate) " +
           "AND (:status IS NULL OR a.status = :status)")
    Page<Attendance> findAllWithFilter(@Param("companyId") Long companyId,
                                       @Param("branchId") Long branchId,
                                       @Param("departmentId") Long departmentId,
                                       @Param("employeeId") Long employeeId,
                                       @Param("startDate") LocalDate startDate,
                                       @Param("endDate") LocalDate endDate,
                                       @Param("status") String status,
                                       Pageable pageable);

    @Query("SELECT a FROM Attendance a WHERE a.employee.id = :employeeId " +
           "AND a.attendanceDate BETWEEN :startDate AND :endDate ORDER BY a.attendanceDate ASC")
    List<Attendance> findMonthlyAttendanceForEmployee(@Param("employeeId") Long employeeId,
                                                     @Param("startDate") LocalDate startDate,
                                                     @Param("endDate") LocalDate endDate);

    @Query("SELECT a FROM Attendance a JOIN FETCH a.employee WHERE a.company.id = :companyId AND a.isCorrectionRequested = true AND a.correctionStatus = 'PENDING'")
    List<Attendance> findPendingCorrections(@Param("companyId") Long companyId);
}
