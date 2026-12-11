package com.agdi.mapper;

import java.time.Duration;
import com.agdi.dto.response.AttendanceResponse;
import com.agdi.model.entity.StaffAttendance;

public final class AttendanceMapper {
    private AttendanceMapper() {
    }

    public static AttendanceResponse.Shift toShift(StaffAttendance attendance) {
        Long total = attendance.checkedOutAt == null ? null
                : Duration.between(attendance.checkedInAt, attendance.checkedOutAt).getSeconds();
        return new AttendanceResponse.Shift(attendance.id, attendance.staffId, attendance.branchId, attendance.workedOn,
                attendance.checkedInAt, attendance.checkedOutAt, total);
    }
}
