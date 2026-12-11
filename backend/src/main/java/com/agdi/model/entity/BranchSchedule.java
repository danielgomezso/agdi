package com.agdi.model.entity;

import java.time.LocalTime;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "branch_schedules")
public class BranchSchedule extends GeneratedEntity {
    public Long branchId;

    public short isoDayOfWeek;

    public LocalTime opensAt;

    public LocalTime closesAt;
}
