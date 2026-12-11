package com.agdi.controller;

import java.util.List;
import com.agdi.dto.request.ProfileRequest;
import com.agdi.dto.response.ProfileResponse;
import com.agdi.service.AuthService;
import com.agdi.service.Profiles;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AuthController {
    private final AuthService auth;
    private final Profiles profiles;

    AuthController(AuthService auth, Profiles profiles) {
        this.auth = auth;
        this.profiles = profiles;
    }

    @PostMapping("/api/auth/login")
    ProfileResponse.Token login(@Valid @RequestBody ProfileRequest.Login input) {
        return auth.login(input);
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    ProfileResponse.Token register(@Valid @RequestBody ProfileRequest.Registration input) {
        return auth.register(input);
    }

    @GetMapping("/api/auth/registration-packages")
    List<ProfileResponse.RegistrationPackage> registrationPackages() {
        return profiles.registrationPackages();
    }
}
