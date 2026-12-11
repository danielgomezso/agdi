package com.agdi.controller;

import java.util.List;
import com.agdi.dto.request.WellnessRequest;
import com.agdi.dto.response.WellnessResponse;
import com.agdi.security.Actor;
import com.agdi.service.WellnessService;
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
class NutritionController {
    private final WellnessService wellness;

    NutritionController(WellnessService wellness) {
        this.wellness = wellness;
    }

    @GetMapping("/staff/clients")
    @PreAuthorize("hasAnyRole('TRAINER', 'NUTRITIONIST')")
    List<WellnessResponse.StaffClient> staffClients(@AuthenticationPrincipal Actor actor) {
        return wellness.staffClients(actor);
    }

    @GetMapping("/clients/{clientId}/measurements")
    List<WellnessResponse.MeasurementView> measurements(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId) {
        return wellness.measurements(actor, clientId);
    }

    @PostMapping("/clients/{clientId}/measurements")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'NUTRITIONIST')")
    @ResponseStatus(HttpStatus.CREATED)
    WellnessResponse.MeasurementView addMeasurement(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId,
                                                 @Valid @RequestBody WellnessRequest.MeasurementInput input) {
        return wellness.addMeasurement(actor, clientId, input);
    }

    @GetMapping("/admin/features/nutrition")
    WellnessResponse.FlagView globalFlag() {
        return wellness.globalFlag();
    }

    @PutMapping("/admin/features/nutrition")
    WellnessResponse.FlagView setGlobalFlag(@Valid @RequestBody WellnessRequest.FlagUpdate input) {
        return wellness.changeGlobalFlag(input.enabled());
    }

    @GetMapping("/admin/clients/{clientId}/features/nutrition")
    WellnessResponse.NutritionAccess flag(@PathVariable Long clientId) {
        return wellness.flag(clientId);
    }

    @PutMapping("/admin/clients/{clientId}/features/nutrition")
    WellnessResponse.NutritionAccess setFlag(@PathVariable Long clientId, @Valid @RequestBody WellnessRequest.FlagUpdate input) {
        return wellness.changeFlag(clientId, input.enabled());
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/admin/clients/{clientId}/features/nutrition")
    WellnessResponse.NutritionAccess resetFlag(@PathVariable Long clientId) {
        return wellness.changeFlag(clientId, null);
    }

    @GetMapping("/features/nutrition")
    @PreAuthorize("hasRole('CLIENT')")
    WellnessResponse.FlagView ownFlag(@AuthenticationPrincipal Actor actor) {
        return wellness.ownFlag(actor);
    }

    @GetMapping("/clients/{clientId}/nutrition-plans")
    @PreAuthorize("hasAnyRole('ADMIN', 'NUTRITIONIST', 'CLIENT')")
    List<WellnessResponse.NutritionView> plans(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId) {
        return wellness.plans(actor, clientId);
    }

    @PostMapping("/clients/{clientId}/nutrition-plans")
    @PreAuthorize("hasAnyRole('ADMIN', 'NUTRITIONIST')")
    @ResponseStatus(HttpStatus.CREATED)
    WellnessResponse.NutritionView createPlan(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId,
                                           @Valid @RequestBody WellnessRequest.NutritionInput input) {
        return wellness.createPlan(actor, clientId, input);
    }

    @PutMapping("/nutrition-plans/{planId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NUTRITIONIST')")
    WellnessResponse.NutritionView updatePlan(@AuthenticationPrincipal Actor actor, @PathVariable Long planId,
                                           @Valid @RequestBody WellnessRequest.NutritionInput input) {
        return wellness.updatePlan(actor, planId, input);
    }

    @DeleteMapping("/nutrition-plans/{planId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NUTRITIONIST')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deletePlan(@AuthenticationPrincipal Actor actor, @PathVariable Long planId) {
        wellness.deletePlan(actor, planId);
    }
}
