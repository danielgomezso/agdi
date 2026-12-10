package com.agdi;

import java.util.List;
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
class WellnessController {
    private final WellnessService wellness;

    WellnessController(WellnessService wellness) {
        this.wellness = wellness;
    }

    @GetMapping("/staff/clients")
    @PreAuthorize("hasAnyRole('TRAINER', 'NUTRITIONIST')")
    List<WellnessDtos.StaffClient> staffClients(@AuthenticationPrincipal Actor actor) {
        return wellness.staffClients(actor);
    }

    @GetMapping("/clients/{clientId}/measurements")
    List<WellnessDtos.MeasurementView> measurements(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId) {
        return wellness.measurements(actor, clientId);
    }

    @PostMapping("/clients/{clientId}/measurements")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'NUTRITIONIST')")
    @ResponseStatus(HttpStatus.CREATED)
    WellnessDtos.MeasurementView addMeasurement(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId,
                                                 @Valid @RequestBody WellnessDtos.MeasurementInput input) {
        return wellness.addMeasurement(actor, clientId, input);
    }

    @GetMapping("/admin/features/nutrition")
    WellnessDtos.FlagView globalFlag() {
        return wellness.globalFlag();
    }

    @PutMapping("/admin/features/nutrition")
    WellnessDtos.FlagView setGlobalFlag(@Valid @RequestBody WellnessDtos.FlagUpdate input) {
        return wellness.changeGlobalFlag(input.enabled());
    }

    @GetMapping("/admin/clients/{clientId}/features/nutrition")
    WellnessDtos.NutritionAccess flag(@PathVariable Long clientId) {
        return wellness.flag(clientId);
    }

    @PutMapping("/admin/clients/{clientId}/features/nutrition")
    WellnessDtos.NutritionAccess setFlag(@PathVariable Long clientId, @Valid @RequestBody WellnessDtos.FlagUpdate input) {
        return wellness.changeFlag(clientId, input.enabled());
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/admin/clients/{clientId}/features/nutrition")
    WellnessDtos.NutritionAccess resetFlag(@PathVariable Long clientId) {
        return wellness.changeFlag(clientId, null);
    }

    @GetMapping("/features/nutrition")
    @PreAuthorize("hasRole('CLIENT')")
    WellnessDtos.FlagView ownFlag(@AuthenticationPrincipal Actor actor) {
        return wellness.ownFlag(actor);
    }

    @GetMapping("/clients/{clientId}/nutrition-plans")
    @PreAuthorize("hasAnyRole('ADMIN', 'NUTRITIONIST', 'CLIENT')")
    List<WellnessDtos.NutritionView> plans(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId) {
        return wellness.plans(actor, clientId);
    }

    @PostMapping("/clients/{clientId}/nutrition-plans")
    @PreAuthorize("hasAnyRole('ADMIN', 'NUTRITIONIST')")
    @ResponseStatus(HttpStatus.CREATED)
    WellnessDtos.NutritionView createPlan(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId,
                                           @Valid @RequestBody WellnessDtos.NutritionInput input) {
        return wellness.createPlan(actor, clientId, input);
    }

    @PutMapping("/nutrition-plans/{planId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NUTRITIONIST')")
    WellnessDtos.NutritionView updatePlan(@AuthenticationPrincipal Actor actor, @PathVariable Long planId,
                                           @Valid @RequestBody WellnessDtos.NutritionInput input) {
        return wellness.updatePlan(actor, planId, input);
    }

    @DeleteMapping("/nutrition-plans/{planId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NUTRITIONIST')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deletePlan(@AuthenticationPrincipal Actor actor, @PathVariable Long planId) {
        wellness.deletePlan(actor, planId);
    }
}
