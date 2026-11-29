package com.talentcore.repository;

import com.talentcore.entity.Shift;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ShiftRepository extends JpaRepository<Shift, Long> {
    List<Shift> findByCompanyIdAndIsActiveTrue(Long companyId);

    @Query("SELECT s FROM Shift s WHERE (:companyId IS NULL OR s.company.id = :companyId) " +
           "AND (:search IS NULL OR LOWER(s.shiftName) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Shift> findAllWithFilter(@Param("companyId") Long companyId, @Param("search") String search, Pageable pageable);
}
