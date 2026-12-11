package com.agdi.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ExerciseAssignment(@NotNull @Positive Long exerciseId, @NotNull @Min(1) @Max(7) Short isoDayOfWeek,
                          @NotNull @Positive Short exerciseOrder, @NotNull @Positive Short setCount,
                          @Positive Short repetitionCount, @Positive Integer durationSeconds,
                          @NotNull @PositiveOrZero Integer restSeconds) {}
