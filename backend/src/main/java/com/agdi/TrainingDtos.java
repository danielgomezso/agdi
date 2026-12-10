package com.agdi;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

final class TrainingDtos {
    private TrainingDtos() {
    }

    record ExerciseInput(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 80) String muscleGroup,
                         @NotBlank @Size(max = 200) String equipment, @NotBlank @Size(max = 2000) String instructions) {}

    record ExerciseView(Long id, String name, String muscleGroup, String equipment, String instructions) {
        static ExerciseView of(Exercise exercise) {
            return new ExerciseView(exercise.id, exercise.name, exercise.muscleGroup, exercise.equipment, exercise.instructions);
        }
    }

    record ExerciseAssignment(@NotNull @Positive Long exerciseId, @NotNull @Min(1) @Max(7) Short isoDayOfWeek,
                              @NotNull @Positive Short exerciseOrder, @NotNull @Positive Short setCount,
                              @Positive Short repetitionCount, @Positive Integer durationSeconds,
                              @NotNull @PositiveOrZero Integer restSeconds) {
        static ExerciseAssignment of(RoutineExercise assignment) {
            return new ExerciseAssignment(assignment.exerciseId, assignment.isoDayOfWeek, assignment.exerciseOrder,
                    assignment.setCount, assignment.repetitionCount, assignment.durationSeconds, assignment.restSeconds);
        }
    }

    record RoutineInput(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 500) String goal,
                        @NotNull LocalDate startsOn, LocalDate endsOn, @Positive Long trainerId,
                        @NotEmpty @Size(max = 200) List<@NotNull @Valid ExerciseAssignment> exercises) {}

    record RoutineView(Long id, Long clientId, Long trainerId, String name, String goal, LocalDate startsOn, LocalDate endsOn,
                       List<ExerciseAssignment> exercises) {}

    record RuleInput(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 1000) String instructions,
                     @PositiveOrZero Integer setRestSeconds, @PositiveOrZero Integer exerciseRestSeconds) {}

    record RuleView(String code, String title, String instructions, short displayOrder, Integer setRestSeconds, Integer exerciseRestSeconds) {
        static RuleView of(TrainingRule rule) {
            return new RuleView(rule.code, rule.title, rule.instructions, rule.displayOrder, rule.setRestSeconds, rule.exerciseRestSeconds);
        }
    }
}
