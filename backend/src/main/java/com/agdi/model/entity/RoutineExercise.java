package com.agdi.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "routine_exercises")
public class RoutineExercise extends GeneratedEntity {
    public Long routineId;

    public Long exerciseId;

    public short isoDayOfWeek;

    public short exerciseOrder;

    public short setCount;

    public Short repetitionCount;

    public Integer durationSeconds;

    public int restSeconds;
}
