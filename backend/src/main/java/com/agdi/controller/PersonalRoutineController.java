package com.agdi.controller;

import java.util.List;
import com.agdi.dto.request.PersonalRoutineRequest;
import com.agdi.dto.response.PersonalRoutineResponse;
import com.agdi.security.Actor;
import com.agdi.service.BillingService;
import com.agdi.service.Profiles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile/personal-routine")
@PreAuthorize("hasRole('CLIENT')")
class PersonalRoutineController {
    private final JdbcTemplate jdbc;
    private final Profiles profiles;
    private final BillingService billing;

    PersonalRoutineController(JdbcTemplate jdbc, Profiles profiles, BillingService billing) {
        this.jdbc = jdbc;
        this.profiles = profiles;
        this.billing = billing;
    }

    @GetMapping
    List<PersonalRoutineResponse.Day> days(@AuthenticationPrincipal Actor actor) {
        return jdbc.query("""
                SELECT iso_day_of_week, exercises FROM personal_routine_days
                WHERE client_id = ? ORDER BY iso_day_of_week
                """, (row, index) -> new PersonalRoutineResponse.Day(row.getInt(1), row.getString(2)), actor.id());
    }

    @PutMapping("/{day}")
    @Transactional
    PersonalRoutineResponse.Day save(@AuthenticationPrincipal Actor actor, @PathVariable @Min(1) @Max(7) int day,
             @Valid @RequestBody PersonalRoutineRequest.DayInput input) {
        billing.requireUnrestricted(profiles.lockClient(actor.id()));
        String exercises = input.exercises().strip();
        jdbc.update("""
                DELETE FROM personal_routine_days WHERE client_id = ? AND iso_day_of_week = ?
                """, actor.id(), day);
        if (!exercises.isEmpty()) {
            jdbc.update("""
                    INSERT INTO personal_routine_days (client_id, iso_day_of_week, exercises) VALUES (?, ?, ?)
                    """, actor.id(), day, exercises);
        }
        return new PersonalRoutineResponse.Day(day, exercises);
    }
}
