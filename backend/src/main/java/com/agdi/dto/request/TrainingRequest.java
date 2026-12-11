package com.agdi.dto.request;

import java.time.LocalDate;
import java.util.List;
import com.agdi.dto.ExerciseAssignment;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public final class TrainingRequest {
    private TrainingRequest() {
    }

    public record ExerciseInput(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 80) String muscleGroup,
                         @NotBlank @Size(max = 200) String equipment, @NotBlank @Size(max = 2000) String instructions) {}

    public record RoutineInput(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 500) String goal,
                        @NotNull LocalDate startsOn, LocalDate endsOn, @Positive Long trainerId,
                        @NotEmpty @Size(max = 200) List<@NotNull @Valid ExerciseAssignment> exercises) {}

    public record RuleInput(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 1000) String instructions,
                     @PositiveOrZero Integer setRestSeconds, @PositiveOrZero Integer exerciseRestSeconds) {}
}
