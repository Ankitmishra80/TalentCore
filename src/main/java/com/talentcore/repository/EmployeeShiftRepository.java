package com.talentcore.repository;

import com.talentcore.entity.EmployeeShift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface EmployeeShiftRepository extends JpaRepository<EmployeeShift, Long> {

    @Query("SELECT es FROM EmployeeShift es JOIN FETCH es.shift s " +
           "WHERE es.employee.id = :employeeId AND es.isActive = true " +
           "AND es.startDate <= :date AND (es.endDate IS NULL OR es.endDate >= :date)")
    Optional<EmployeeShift> findActiveShiftForEmployeeOnDate(@Param("employeeId") Long employeeId, @Param("date") LocalDate date);

    Optional<EmployeeShift> findByEmployeeIdAndIsActiveTrue(Long employeeId);
}
