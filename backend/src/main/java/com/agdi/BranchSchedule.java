package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalTime;

@Entity
@Table(name = "branch_schedules")
class BranchSchedule extends GeneratedEntity {
    Long branchId;

    short isoDayOfWeek;

    LocalTime opensAt;

    LocalTime closesAt;
}
