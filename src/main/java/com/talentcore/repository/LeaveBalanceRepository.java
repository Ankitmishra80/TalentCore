package com.talentcore.repository;

import com.talentcore.entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    @Query("SELECT lb FROM LeaveBalance lb JOIN FETCH lb.leaveType " +
           "WHERE lb.employee.id = :employeeId AND lb.leaveYear = :year")
    List<LeaveBalance> findByEmployeeIdAndLeaveYear(@Param("employeeId") Long employeeId, @Param("year") Integer year);

    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeIdAndLeaveYear(Long employeeId, Long leaveTypeId, Integer leaveYear);
}
