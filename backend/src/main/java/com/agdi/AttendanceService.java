package com.agdi;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class AttendanceService {
    private final AccountRepository accounts;
    private final BranchRepository branches;
    private final StaffAttendanceRepository attendance;
    private final Profiles profiles;
    private final Clock clock;

    AttendanceService(AccountRepository accounts, BranchRepository branches, StaffAttendanceRepository attendance,
                      Profiles profiles, Clock clock) {
        this.accounts = accounts;
        this.branches = branches;
        this.attendance = attendance;
        this.profiles = profiles;
        this.clock = clock;
    }

    AttendanceDtos.Shift latest(Long staffId) {
        return attendance.findFirstByStaffIdOrderByCheckedInAtDescIdDesc(staffId)
                .map(AttendanceDtos.Shift::of).orElse(null);
    }

    @Transactional
    AttendanceDtos.Shift checkIn(Long staffId, Long branchId) {
        Account staff = lockStaff(staffId);
        if (attendance.findByStaffIdAndCheckedOutAtIsNull(staffId).isPresent()) {
            throw ApiErrors.conflict("The staff member already has an open shift");
        }
        List<Long> assigned = staff.staffBranchIds();
        Long selected = branchId == null && assigned.size() == 1 ? assigned.get(0) : branchId;
        if (selected == null || !assigned.contains(selected)) {
            throw ApiErrors.badRequest("Select an assigned branch");
        }
        Branch branch = branches.findById(selected).orElseThrow(() -> ApiErrors.notFound("Branch"));
        Instant now = currentInstant();
        StaffAttendance shift = new StaffAttendance();
        shift.staffId = staff.id;
        shift.branchId = branch.id;
        shift.workedOn = now.atZone(ZoneId.of(branch.timeZone)).toLocalDate();
        shift.checkedInAt = now;
        return AttendanceDtos.Shift.of(attendance.save(shift));
    }

    @Transactional
    AttendanceDtos.Shift checkOut(Long staffId) {
        lockStaff(staffId);
        StaffAttendance shift = attendance.findByStaffIdAndCheckedOutAtIsNull(staffId)
                .orElseThrow(() -> ApiErrors.conflict("The staff member has no open shift"));
        Instant now = currentInstant();
        if (!now.isAfter(shift.checkedInAt)) {
            throw ApiErrors.conflict("Check-out must be after check-in");
        }
        shift.checkedOutAt = now;
        return AttendanceDtos.Shift.of(shift);
    }

    AttendanceDtos.Report report(YearMonth month, Long branchId) {
        if (branchId != null && !branches.existsById(branchId)) {
            throw ApiErrors.notFound("Branch");
        }
        List<AttendanceDtos.Shift> shifts = attendance.findByWorkedOnBetweenOrderByWorkedOnAscStaffIdAscCheckedInAtAsc(
                        month.atDay(1), month.atEndOfMonth()).stream()
                .filter(shift -> branchId == null || branchId.equals(shift.branchId))
                .map(AttendanceDtos.Shift::of).toList();
        Map<Long, List<AttendanceDtos.Shift>> byStaff = shifts.stream()
                .collect(Collectors.groupingBy(AttendanceDtos.Shift::staffId, TreeMap::new, Collectors.toList()));
        List<AttendanceDtos.StaffTotal> totals = byStaff.entrySet().stream()
                .map(entry -> total(profiles.account(entry.getKey()), entry.getValue())).toList();
        return new AttendanceDtos.Report(month, branchId, totals, shifts);
    }

    private AttendanceDtos.StaffTotal total(Account staff, List<AttendanceDtos.Shift> shifts) {
        long completed = shifts.stream().filter(shift -> shift.checkedOutAt() != null).count();
        long seconds = shifts.stream().filter(shift -> shift.workedSeconds() != null)
                .mapToLong(AttendanceDtos.Shift::workedSeconds).sum();
        return new AttendanceDtos.StaffTotal(staff.id, staff.firstName, staff.lastName, staff.role.code,
                completed, shifts.size() - completed, seconds);
    }

    private Account lockStaff(Long staffId) {
        return accounts.lockById(staffId).orElseThrow(() -> ApiErrors.notFound("Staff member"));
    }

    private Instant currentInstant() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
