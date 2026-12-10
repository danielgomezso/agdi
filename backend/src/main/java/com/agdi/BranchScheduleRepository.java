package com.agdi;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface BranchScheduleRepository extends JpaRepository<BranchSchedule, Long> {
    List<BranchSchedule> findByBranchIdOrderByIsoDayOfWeekAscOpensAtAsc(Long branchId);
    void deleteByBranchId(Long branchId);
}
