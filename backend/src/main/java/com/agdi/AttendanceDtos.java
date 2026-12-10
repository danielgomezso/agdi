package com.agdi;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

final class AttendanceDtos {
    private AttendanceDtos() {
    }

    record Shift(Long id, Long staffId, Long branchId, LocalDate workedOn, Instant checkedInAt, Instant checkedOutAt,
                 Long workedSeconds) {
        static Shift of(StaffAttendance attendance) {
            Long total = attendance.checkedOutAt == null ? null
                    : Duration.between(attendance.checkedInAt, attendance.checkedOutAt).getSeconds();
            return new Shift(attendance.id, attendance.staffId, attendance.branchId, attendance.workedOn,
                    attendance.checkedInAt, attendance.checkedOutAt, total);
        }
    }

    record StaffTotal(Long staffId, String firstName, String lastName, Role role, long completedShifts, long openShifts,
                      long workedSeconds) {}

    record Report(YearMonth month, Long branchId, List<StaffTotal> totals, List<Shift> shifts) {}
}
