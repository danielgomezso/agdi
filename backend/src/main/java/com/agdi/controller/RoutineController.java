package com.agdi.controller;

import java.util.List;
import com.agdi.dto.request.TrainingRequest;
import com.agdi.dto.response.TrainingResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.security.Actor;
import com.agdi.service.TrainingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class RoutineController {
    private final TrainingService training;

    RoutineController(TrainingService training) {
        this.training = training;
    }

    @GetMapping("/exercises")
    List<TrainingResponse.ExerciseView> exercises() {
        return training.exercises();
    }

    @GetMapping("/exercises/{exerciseId}")
    TrainingResponse.ExerciseView exercise(@PathVariable Long exerciseId) {
        return training.exercise(exerciseId);
    }

    @PostMapping("/exercises")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    @ResponseStatus(HttpStatus.CREATED)
    TrainingResponse.ExerciseView createExercise(@Valid @RequestBody TrainingRequest.ExerciseInput input) {
        return training.saveExercise(null, input);
    }

    @PutMapping("/exercises/{exerciseId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    TrainingResponse.ExerciseView updateExercise(@PathVariable Long exerciseId, @Valid @RequestBody TrainingRequest.ExerciseInput input) {
        return training.saveExercise(exerciseId, input);
    }

    @DeleteMapping("/exercises/{exerciseId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteExercise(@PathVariable Long exerciseId) {
        training.deleteExercise(exerciseId);
    }

    @GetMapping("/clients/{clientId}/routines")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'CLIENT')")
    List<TrainingResponse.RoutineView> routines(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId) {
        return training.routines(actor, clientId);
    }

    @PostMapping("/clients/{clientId}/routines")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    @ResponseStatus(HttpStatus.CREATED)
    TrainingResponse.RoutineView createRoutine(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId,
                                           @Valid @RequestBody TrainingRequest.RoutineInput input) {
        return training.createRoutine(actor, clientId, input);
    }

    @PutMapping("/routines/{routineId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    TrainingResponse.RoutineView updateRoutine(@AuthenticationPrincipal Actor actor, @PathVariable Long routineId,
                                           @Valid @RequestBody TrainingRequest.RoutineInput input) {
        return training.updateRoutine(actor, routineId, input);
    }

    @DeleteMapping("/routines/{routineId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteRoutine(@AuthenticationPrincipal Actor actor, @PathVariable Long routineId) {
        training.deleteRoutine(actor, routineId);
    }

    @GetMapping("/training-rules")
    List<TrainingResponse.RuleView> rules() {
        return training.rules();
    }

    @PutMapping("/staff/training-rules/{code}")
    @PreAuthorize("hasRole('TRAINER')")
    TrainingResponse.RuleView updateStaffRule(@PathVariable String code, @Valid @RequestBody TrainingRequest.RuleInput input) {
        if (!code.equals("REST") && !code.equals("WARM_UP")) {
            throw ApiErrors.notFound("Training rule");
        }
        return training.updateRule(code, input);
    }

    @PutMapping("/admin/training-rules/{code}")
    TrainingResponse.RuleView updateRule(@PathVariable String code, @Valid @RequestBody TrainingRequest.RuleInput input) {
        return training.updateRule(code, input);
    }
}
