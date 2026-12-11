package com.agdi.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.agdi.dto.ExerciseAssignment;
import com.agdi.dto.request.TrainingRequest;
import com.agdi.dto.response.TrainingResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.mapper.TrainingMapper;
import com.agdi.model.entity.Account;
import com.agdi.model.entity.Exercise;
import com.agdi.model.entity.Routine;
import com.agdi.model.entity.RoutineExercise;
import com.agdi.model.entity.TrainingRule;
import com.agdi.model.enums.Role;
import com.agdi.repository.ExerciseRepository;
import com.agdi.repository.RoutineExerciseRepository;
import com.agdi.repository.RoutineRepository;
import com.agdi.repository.TrainingRuleRepository;
import com.agdi.security.Actor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TrainingService {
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

    public List<TrainingResponse.ExerciseView> exercises() {
        return exercises.findAllByOrderByName().stream().map(TrainingMapper::toExerciseView).toList();
    }

    public TrainingResponse.ExerciseView exercise(Long id) {
        return TrainingMapper.toExerciseView(findExercise(id));
    }

    @Transactional
    public TrainingResponse.ExerciseView saveExercise(Long id, TrainingRequest.ExerciseInput input) {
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
        return TrainingMapper.toExerciseView(exercises.save(exercise));
    }

    @Transactional
    public void deleteExercise(Long id) {
        Exercise exercise = findExercise(id);
        if (assignments.existsByExerciseId(id)) {
            throw ApiErrors.conflict("The exercise is assigned to a routine");
        }
        exercises.delete(exercise);
    }

    public List<TrainingResponse.RoutineView> routines(Actor actor, Long clientId) {
        profiles.visibleClient(actor, clientId);
        return routines.findByClientIdOrderByStartsOnDescIdDesc(clientId).stream().map(this::view).toList();
    }

    @Transactional
    public TrainingResponse.RoutineView createRoutine(Actor actor, Long clientId, TrainingRequest.RoutineInput input) {
        Account client = profiles.visibleClient(actor, clientId);
        Routine routine = new Routine();
        routine.clientId = clientId;
        return writeRoutine(actor, client, routine, input);
    }

    @Transactional
    public TrainingResponse.RoutineView updateRoutine(Actor actor, Long id, TrainingRequest.RoutineInput input) {
        Routine routine = manageableRoutine(actor, id);
        return writeRoutine(actor, profiles.account(routine.clientId), routine, input);
    }

    @Transactional
    public void deleteRoutine(Actor actor, Long id) {
        Routine routine = manageableRoutine(actor, id);
        assignments.deleteByRoutineId(id);
        assignments.flush();
        routines.delete(routine);
    }

    public List<TrainingResponse.RuleView> rules() {
        return rules.findAllByOrderByDisplayOrder().stream().map(TrainingMapper::toRuleView).toList();
    }

    @Transactional
    public TrainingResponse.RuleView updateRule(String code, TrainingRequest.RuleInput input) {
        TrainingRule rule = rules.findByCode(code).orElseThrow(() -> ApiErrors.notFound("Training rule"));
        rule.title = input.title().strip();
        rule.instructions = input.instructions().strip();
        if (code.equals("REST")) {
            if (input.setRestSeconds() != null) rule.setRestSeconds = input.setRestSeconds();
            if (input.exerciseRestSeconds() != null) rule.exerciseRestSeconds = input.exerciseRestSeconds();
        }
        return TrainingMapper.toRuleView(rule);
    }

    private TrainingResponse.RoutineView writeRoutine(Actor actor, Account client, Routine routine, TrainingRequest.RoutineInput input) {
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

        for (ExerciseAssignment item : input.exercises()) {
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

    private void validateAssignments(List<ExerciseAssignment> requested) {
        Set<AssignmentPosition> positions = new HashSet<>();
        for (ExerciseAssignment assignment : requested) {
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

    private TrainingResponse.RoutineView view(Routine routine) {
        List<ExerciseAssignment> plan = assignments.findByRoutineIdOrderByIsoDayOfWeekAscExerciseOrderAsc(routine.id)
                .stream().map(TrainingMapper::toExerciseAssignment).toList();
        return new TrainingResponse.RoutineView(routine.id, routine.clientId, routine.trainerId, routine.name, routine.goal,
                routine.startsOn, routine.endsOn, plan);
    }

    private record AssignmentPosition(short day, short order) {}
}
