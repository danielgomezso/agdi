package com.agdi.controller;

import java.util.List;
import com.agdi.dto.request.ProfileRequest;
import com.agdi.dto.response.ProfileResponse;
import com.agdi.security.Actor;
import com.agdi.service.AuthService;
import com.agdi.service.BillingService;
import com.agdi.service.Profiles;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ClientController {
    private final AuthService auth;
    private final Profiles profiles;
    private final BillingService billing;

    ClientController(AuthService auth, Profiles profiles, BillingService billing) {
        this.auth = auth;
        this.profiles = profiles;
        this.billing = billing;
    }

    @GetMapping("/api/profile")
    ProfileResponse.Profile own(@AuthenticationPrincipal Actor actor) {
        return profiles.own(actor);
    }

    @PutMapping("/api/profile")
    @PreAuthorize("hasRole('CLIENT')")
    @Transactional
    ProfileResponse.Profile update(@AuthenticationPrincipal Actor actor, @Valid @RequestBody ProfileRequest.UpdateClient input) {
        billing.requireUnrestricted(profiles.lockClient(actor.id()));
        return profiles.update(actor, input);
    }

    @GetMapping("/api/clients")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'NUTRITIONIST')")
    List<ProfileResponse.Profile> clients(@AuthenticationPrincipal Actor actor) {
        return profiles.clients(actor);
    }

    @GetMapping("/api/clients/{clientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'NUTRITIONIST', 'CLIENT')")
    ProfileResponse.Profile client(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId) {
        return profiles.client(actor, clientId);
    }

    @PostMapping("/api/admin/clients")
    @ResponseStatus(HttpStatus.CREATED)
    ProfileResponse.Profile createClient(@Valid @RequestBody ProfileRequest.Registration input) {
        return auth.createClientProfile(input);
    }
}
