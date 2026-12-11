package com.agdi.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import com.agdi.model.enums.Role;

public final class AttendanceResponse {
    private AttendanceResponse() {
    }

    public record Shift(Long id, Long staffId, Long branchId, LocalDate workedOn, Instant checkedInAt, Instant checkedOutAt,
                 Long workedSeconds) {}

    public record StaffTotal(Long staffId, String firstName, String lastName, Role role, long completedShifts, long openShifts,
                      long workedSeconds) {}

    public record Report(YearMonth month, Long branchId, List<StaffTotal> totals, List<Shift> shifts) {}
}
