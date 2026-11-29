package com.talentcore.repository;

import com.talentcore.entity.LeaveApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LeaveApprovalRepository extends JpaRepository<LeaveApproval, Long> {
    List<LeaveApproval> findByLeaveApplicationIdOrderByActionDateDesc(Long leaveApplicationId);
}
