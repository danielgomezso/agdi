package com.agdi.repository;

import java.util.List;
import com.agdi.model.entity.BranchSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchScheduleRepository extends JpaRepository<BranchSchedule, Long> {
    List<BranchSchedule> findByBranchIdOrderByIsoDayOfWeekAscOpensAtAsc(Long branchId);
    void deleteByBranchId(Long branchId);
}
