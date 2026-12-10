package com.agdi;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class TrainingService {
    private final ExerciseRepository exercises;
    private final RoutineRepository routines;
    private final RoutineExerciseRepository assignments;
    private final TrainingRuleRepository rules;
    private final Profiles profiles;

    TrainingService(ExerciseRepository exercises, RoutineRepository routines,
                    RoutineExerciseRepository assignments, TrainingRuleRepository rules, Profiles profiles) {
        this.exercises = exercises;
        this.routines = routines;
        this.assignments = assignments;
        this.rules = rules;
        this.profiles = profiles;
    }

    List<TrainingDtos.ExerciseView> exercises() {
        return exercises.findAllByOrderByName().stream().map(TrainingDtos.ExerciseView::of).toList();
    }

    TrainingDtos.ExerciseView exercise(Long id) {
        return TrainingDtos.ExerciseView.of(findExercise(id));
    }

    @Transactional
    TrainingDtos.ExerciseView saveExercise(Long id, TrainingDtos.ExerciseInput input) {
        Exercise exercise = id == null ? new Exercise() : findExercise(id);
        String name = input.name().strip();
        boolean duplicate = id == null ? exercises.existsByNameIgnoreCase(name) : exercises.existsByNameIgnoreCaseAndIdNot(name, id);
        if (duplicate) {
            throw ApiErrors.conflict("An exercise already uses this name");
        }
        exercise.name = name;
        exercise.muscleGroup = input.muscleGroup().strip();
        exercise.equipment = input.equipment().strip();
        exercise.instructions = input.instructions().strip();
        return TrainingDtos.ExerciseView.of(exercises.save(exercise));
    }

    @Transactional
    void deleteExercise(Long id) {
        Exercise exercise = findExercise(id);
        if (assignments.existsByExerciseId(id)) {
            throw ApiErrors.conflict("The exercise is assigned to a routine");
        }
        exercises.delete(exercise);
    }

    List<TrainingDtos.RoutineView> routines(Actor actor, Long clientId) {
        profiles.visibleClient(actor, clientId);
        return routines.findByClientIdOrderByStartsOnDescIdDesc(clientId).stream().map(this::view).toList();
    }

    @Transactional
    TrainingDtos.RoutineView createRoutine(Actor actor, Long clientId, TrainingDtos.RoutineInput input) {
        Account client = profiles.visibleClient(actor, clientId);
        Routine routine = new Routine();
        routine.clientId = clientId;
        return writeRoutine(actor, client, routine, input);
    }

    @Transactional
    TrainingDtos.RoutineView updateRoutine(Actor actor, Long id, TrainingDtos.RoutineInput input) {
        Routine routine = manageableRoutine(actor, id);
        return writeRoutine(actor, profiles.account(routine.clientId), routine, input);
    }

    @Transactional
    void deleteRoutine(Actor actor, Long id) {
        Routine routine = manageableRoutine(actor, id);
        assignments.deleteByRoutineId(id);
        assignments.flush();
        routines.delete(routine);
    }

    List<TrainingDtos.RuleView> rules() {
        return rules.findAllByOrderByDisplayOrder().stream().map(TrainingDtos.RuleView::of).toList();
    }

    @Transactional
    TrainingDtos.RuleView updateRule(String code, TrainingDtos.RuleInput input) {
        TrainingRule rule = rules.findByCode(code).orElseThrow(() -> ApiErrors.notFound("Training rule"));
        rule.title = input.title().strip();
        rule.instructions = input.instructions().strip();
        if (code.equals("REST")) {
            if (input.setRestSeconds() != null) rule.setRestSeconds = input.setRestSeconds();
            if (input.exerciseRestSeconds() != null) rule.exerciseRestSeconds = input.exerciseRestSeconds();
        }
        return TrainingDtos.RuleView.of(rule);
    }

    private TrainingDtos.RoutineView writeRoutine(Actor actor, Account client, Routine routine, TrainingDtos.RoutineInput input) {
        if (input.endsOn() != null && input.endsOn().isBefore(input.startsOn())) {
            throw ApiErrors.badRequest("Routine end date must be on or after its start date");
        }
        Long trainerId = resolveTrainer(actor, client, routine, input.trainerId());
        validateAssignments(input.exercises());
        if (routine.id != null) {
            assignments.deleteByRoutineId(routine.id);
            assignments.flush();
        }
        routine.trainerId = trainerId;
        routine.name = input.name().strip();
        routine.goal = input.goal().strip();
        routine.startsOn = input.startsOn();
        routine.endsOn = input.endsOn();
        routines.saveAndFlush(routine);

        for (TrainingDtos.ExerciseAssignment item : input.exercises()) {
            RoutineExercise assignment = new RoutineExercise();
            assignment.routineId = routine.id;
            assignment.exerciseId = item.exerciseId();
            assignment.isoDayOfWeek = item.isoDayOfWeek();
            assignment.exerciseOrder = item.exerciseOrder();
            assignment.setCount = item.setCount();
            assignment.repetitionCount = item.repetitionCount();
            assignment.durationSeconds = item.durationSeconds();
            assignment.restSeconds = item.restSeconds();
            assignments.save(assignment);
        }
        return view(routine);
    }

    private Long resolveTrainer(Actor actor, Account client, Routine routine, Long requestedTrainerId) {
        if (actor.role() == Role.TRAINER) {
            if (requestedTrainerId != null && !actor.id().equals(requestedTrainerId)) {
                throw ApiErrors.forbidden("Trainers can assign routines only under their own account");
            }
            return actor.id();
        }
        Long trainerId = requestedTrainerId == null ? routine.trainerId : requestedTrainerId;
        if (trainerId == null) {
            throw ApiErrors.badRequest("A trainer must be specified");
        }
        Account trainer = profiles.account(trainerId);
        if (trainer.role.code != Role.TRAINER || !trainer.enabled || (client.branchId == null || !trainer.staffBranchIds().contains(client.branchId))) {
            throw ApiErrors.badRequest("The trainer must be active at the client's branch");
        }
        return trainer.id;
    }

    private void validateAssignments(List<TrainingDtos.ExerciseAssignment> requested) {
        Set<AssignmentPosition> positions = new HashSet<>();
        for (TrainingDtos.ExerciseAssignment assignment : requested) {
            if (assignment.repetitionCount() == null && assignment.durationSeconds() == null) {
                throw ApiErrors.badRequest("Each exercise requires repetitions or duration");
            }
            if (!positions.add(new AssignmentPosition(assignment.isoDayOfWeek(), assignment.exerciseOrder()))) {
                throw ApiErrors.badRequest("Exercise order must be unique within each day");
            }
        }
        Set<Long> exerciseIds = new HashSet<>();
        requested.forEach(assignment -> exerciseIds.add(assignment.exerciseId()));
        if (exercises.findAllById(exerciseIds).size() != exerciseIds.size()) {
            throw ApiErrors.notFound("Exercise");
        }
    }

    private Routine manageableRoutine(Actor actor, Long id) {
        Routine routine = routines.lockById(id).orElseThrow(() -> ApiErrors.notFound("Routine"));
        profiles.visibleClient(actor, routine.clientId);
        if (actor.role() == Role.TRAINER && !actor.id().equals(routine.trainerId)) {
            throw ApiErrors.forbidden("The routine belongs to another trainer");
        }
        return routine;
    }

    private Exercise findExercise(Long id) {
        return exercises.findById(id).orElseThrow(() -> ApiErrors.notFound("Exercise"));
    }

    private TrainingDtos.RoutineView view(Routine routine) {
        List<TrainingDtos.ExerciseAssignment> plan = assignments.findByRoutineIdOrderByIsoDayOfWeekAscExerciseOrderAsc(routine.id)
                .stream().map(TrainingDtos.ExerciseAssignment::of).toList();
        return new TrainingDtos.RoutineView(routine.id, routine.clientId, routine.trainerId, routine.name, routine.goal,
                routine.startsOn, routine.endsOn, plan);
    }

    private record AssignmentPosition(short day, short order) {}
}
