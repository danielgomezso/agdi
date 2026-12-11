package com.agdi.dto.response;

import java.time.LocalDate;
import java.util.List;
import com.agdi.dto.ExerciseAssignment;

public final class TrainingResponse {
    private TrainingResponse() {
    }

    public record ExerciseView(Long id, String name, String muscleGroup, String equipment, String instructions) {}

    public record RoutineView(Long id, Long clientId, Long trainerId, String name, String goal, LocalDate startsOn, LocalDate endsOn,
                       List<ExerciseAssignment> exercises) {}

    public record RuleView(String code, String title, String instructions, short displayOrder, Integer setRestSeconds, Integer exerciseRestSeconds) {}
}
