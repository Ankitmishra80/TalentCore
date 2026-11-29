package com.talentcore.repository;

import com.talentcore.entity.Holiday;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface HolidayRepository extends JpaRepository<Holiday, Long> {

    @Query("SELECT h FROM Holiday h WHERE h.company.id = :companyId " +
           "AND (h.branch IS NULL OR h.branch.id = :branchId) " +
           "AND h.holidayDate = :date AND h.isActive = true")
    List<Holiday> findByDateAndScope(@Param("companyId") Long companyId, @Param("branchId") Long branchId, @Param("date") LocalDate date);

    @Query("SELECT h FROM Holiday h WHERE h.company.id = :companyId " +
           "AND (h.branch IS NULL OR h.branch.id = :branchId) " +
           "AND h.holidayDate BETWEEN :startDate AND :endDate AND h.isActive = true " +
           "ORDER BY h.holidayDate ASC")
    List<Holiday> findHolidaysBetween(@Param("companyId") Long companyId, @Param("branchId") Long branchId,
                                      @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT h FROM Holiday h LEFT JOIN FETCH h.branch WHERE (:companyId IS NULL OR h.company.id = :companyId) " +
           "AND (:search IS NULL OR LOWER(h.holidayName) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Holiday> findAllWithFilter(@Param("companyId") Long companyId, @Param("search") String search, Pageable pageable);
}
