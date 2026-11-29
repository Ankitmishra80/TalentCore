package com.talentcore.repository;

import com.talentcore.entity.LeaveApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface LeaveApplicationRepository extends JpaRepository<LeaveApplication, Long> {

    @Query("SELECT la FROM LeaveApplication la JOIN FETCH la.leaveType JOIN FETCH la.employee " +
           "WHERE la.employee.id = :employeeId AND la.status IN ('PENDING', 'APPROVED') " +
           "AND (:startDate <= la.endDate AND :endDate >= la.startDate)")
    List<LeaveApplication> findOverlappingApplications(@Param("employeeId") Long employeeId,
                                                      @Param("startDate") LocalDate startDate,
                                                      @Param("endDate") LocalDate endDate);

    @Query("SELECT la FROM LeaveApplication la " +
           "JOIN FETCH la.employee emp " +
           "JOIN FETCH la.leaveType " +
           "LEFT JOIN FETCH emp.department " +
           "WHERE (:companyId IS NULL OR emp.company.id = :companyId) " +
           "AND (:employeeId IS NULL OR emp.id = :employeeId) " +
           "AND (:managerId IS NULL OR emp.reportingManager.id = :managerId) " +
           "AND (:status IS NULL OR la.status = :status)")
    Page<LeaveApplication> findAllWithFilter(@Param("companyId") Long companyId,
                                             @Param("employeeId") Long employeeId,
                                             @Param("managerId") Long managerId,
                                             @Param("status") String status,
                                             Pageable pageable);

    List<LeaveApplication> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    @Query("SELECT COUNT(la) FROM LeaveApplication la WHERE la.employee.company.id = :companyId AND la.status = 'PENDING'")
    long countPendingByCompanyId(@Param("companyId") Long companyId);
}
