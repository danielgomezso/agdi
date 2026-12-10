package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "routine_exercises")
class RoutineExercise extends GeneratedEntity {
    Long routineId;

    Long exerciseId;

    short isoDayOfWeek;

    short exerciseOrder;

    short setCount;

    Short repetitionCount;

    Integer durationSeconds;

    int restSeconds;
}
