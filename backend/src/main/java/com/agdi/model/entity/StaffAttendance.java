package com.agdi.model.entity;

import java.time.Instant;
import java.time.LocalDate;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "staff_attendance")
public class StaffAttendance extends GeneratedEntity {
    public Long staffId;

    public Long branchId;

    public LocalDate workedOn;

    public Instant checkedInAt;

    public Instant checkedOutAt;
}
