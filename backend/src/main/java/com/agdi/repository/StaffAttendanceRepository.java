package com.agdi.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.StaffAttendance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffAttendanceRepository extends JpaRepository<StaffAttendance, Long> {
    Optional<StaffAttendance> findFirstByStaffIdOrderByCheckedInAtDescIdDesc(Long staffId);
    Optional<StaffAttendance> findByStaffIdAndCheckedOutAtIsNull(Long staffId);
    List<StaffAttendance> findByWorkedOnBetweenOrderByWorkedOnAscStaffIdAscCheckedInAtAsc(LocalDate from, LocalDate to);
}
