package com.agdi.mapper;

import com.agdi.dto.ExerciseAssignment;
import com.agdi.dto.response.TrainingResponse;
import com.agdi.model.entity.Exercise;
import com.agdi.model.entity.RoutineExercise;
import com.agdi.model.entity.TrainingRule;

public final class TrainingMapper {
    private TrainingMapper() {
    }

    public static TrainingResponse.ExerciseView toExerciseView(Exercise exercise) {
        return new TrainingResponse.ExerciseView(exercise.id, exercise.name, exercise.muscleGroup, exercise.equipment, exercise.instructions);
    }

    public static ExerciseAssignment toExerciseAssignment(RoutineExercise assignment) {
        return new ExerciseAssignment(assignment.exerciseId, assignment.isoDayOfWeek, assignment.exerciseOrder,
                assignment.setCount, assignment.repetitionCount, assignment.durationSeconds, assignment.restSeconds);
    }

    public static TrainingResponse.RuleView toRuleView(TrainingRule rule) {
        return new TrainingResponse.RuleView(rule.code, rule.title, rule.instructions, rule.displayOrder, rule.setRestSeconds, rule.exerciseRestSeconds);
    }
}
