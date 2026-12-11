package com.agdi.service;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import com.agdi.dto.response.AttendanceResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.mapper.AttendanceMapper;
import com.agdi.model.entity.Account;
import com.agdi.model.entity.Branch;
import com.agdi.model.entity.StaffAttendance;
import com.agdi.repository.AccountRepository;
import com.agdi.repository.BranchRepository;
import com.agdi.repository.StaffAttendanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AttendanceService {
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

    public AttendanceResponse.Shift latest(Long staffId) {
        return attendance.findFirstByStaffIdOrderByCheckedInAtDescIdDesc(staffId)
                .map(AttendanceMapper::toShift).orElse(null);
    }

    @Transactional
    public AttendanceResponse.Shift checkIn(Long staffId, Long branchId) {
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
        return AttendanceMapper.toShift(attendance.save(shift));
    }

    @Transactional
    public AttendanceResponse.Shift checkOut(Long staffId) {
        lockStaff(staffId);
        StaffAttendance shift = attendance.findByStaffIdAndCheckedOutAtIsNull(staffId)
                .orElseThrow(() -> ApiErrors.conflict("The staff member has no open shift"));
        Instant now = currentInstant();
        if (!now.isAfter(shift.checkedInAt)) {
            throw ApiErrors.conflict("Check-out must be after check-in");
        }
        shift.checkedOutAt = now;
        return AttendanceMapper.toShift(shift);
    }

    public AttendanceResponse.Report report(YearMonth month, Long branchId) {
        if (branchId != null && !branches.existsById(branchId)) {
            throw ApiErrors.notFound("Branch");
        }
        List<AttendanceResponse.Shift> shifts = attendance.findByWorkedOnBetweenOrderByWorkedOnAscStaffIdAscCheckedInAtAsc(
                        month.atDay(1), month.atEndOfMonth()).stream()
                .filter(shift -> branchId == null || branchId.equals(shift.branchId))
                .map(AttendanceMapper::toShift).toList();
        Map<Long, List<AttendanceResponse.Shift>> byStaff = shifts.stream()
                .collect(Collectors.groupingBy(AttendanceResponse.Shift::staffId, TreeMap::new, Collectors.toList()));
        List<AttendanceResponse.StaffTotal> totals = byStaff.entrySet().stream()
                .map(entry -> total(profiles.account(entry.getKey()), entry.getValue())).toList();
        return new AttendanceResponse.Report(month, branchId, totals, shifts);
    }

    private AttendanceResponse.StaffTotal total(Account staff, List<AttendanceResponse.Shift> shifts) {
        long completed = shifts.stream().filter(shift -> shift.checkedOutAt() != null).count();
        long seconds = shifts.stream().filter(shift -> shift.workedSeconds() != null)
                .mapToLong(AttendanceResponse.Shift::workedSeconds).sum();
        return new AttendanceResponse.StaffTotal(staff.id, staff.firstName, staff.lastName, staff.role.code,
                completed, shifts.size() - completed, seconds);
    }

    private Account lockStaff(Long staffId) {
        return accounts.lockById(staffId).orElseThrow(() -> ApiErrors.notFound("Staff member"));
    }

    private Instant currentInstant() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
