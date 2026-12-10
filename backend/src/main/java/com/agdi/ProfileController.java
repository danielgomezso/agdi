package com.agdi;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProfileController {
    private final AuthService auth;
    private final Profiles profiles;

    ProfileController(AuthService auth, Profiles profiles) {
        this.auth = auth;
        this.profiles = profiles;
    }

    @PostMapping("/api/auth/login")
    ProfileDtos.Token login(@Valid @RequestBody ProfileDtos.Login input) {
        return auth.login(input);
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    ProfileDtos.Token register(@Valid @RequestBody ProfileDtos.Registration input) {
        return auth.register(input);
    }

    @GetMapping("/api/auth/registration-packages")
    List<ProfileDtos.RegistrationPackage> registrationPackages() {
        return profiles.registrationPackages();
    }

    @GetMapping("/api/profile")
    ProfileDtos.Profile own(@AuthenticationPrincipal Actor actor) {
        return profiles.own(actor);
    }

    @PutMapping("/api/profile")
    @PreAuthorize("hasRole('CLIENT')")
    ProfileDtos.Profile update(@AuthenticationPrincipal Actor actor, @Valid @RequestBody ProfileDtos.UpdateClient input) {
        return profiles.update(actor, input);
    }

    @GetMapping("/api/clients")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'NUTRITIONIST')")
    List<ProfileDtos.Profile> clients(@AuthenticationPrincipal Actor actor) {
        return profiles.clients(actor);
    }

    @GetMapping("/api/clients/{clientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'NUTRITIONIST', 'CLIENT')")
    ProfileDtos.Profile client(@AuthenticationPrincipal Actor actor, @PathVariable Long clientId) {
        return profiles.client(actor, clientId);
    }

    @PostMapping("/api/admin/clients")
    @ResponseStatus(HttpStatus.CREATED)
    ProfileDtos.Profile createClient(@Valid @RequestBody ProfileDtos.Registration input) {
        return auth.createClientProfile(input);
    }

    @PostMapping("/api/admin/staff")
    @ResponseStatus(HttpStatus.CREATED)
    ProfileDtos.Profile createStaff(@Valid @RequestBody ProfileDtos.StaffRegistration input) {
        return auth.createStaff(input);
    }
}
