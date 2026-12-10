package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "staff_attendance")
class StaffAttendance extends GeneratedEntity {
    Long staffId;

    Long branchId;

    LocalDate workedOn;

    Instant checkedInAt;

    Instant checkedOutAt;
}
