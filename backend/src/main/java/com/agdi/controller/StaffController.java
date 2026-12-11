package com.agdi.controller;

import java.util.List;
import com.agdi.dto.request.AdministrationRequest;
import com.agdi.dto.request.ProfileRequest;
import com.agdi.dto.response.AdministrationResponse;
import com.agdi.dto.response.ProfileResponse;
import com.agdi.service.AdministrationService;
import com.agdi.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
class StaffController {
    private final AdministrationService administration;
    private final AuthService auth;

    StaffController(AdministrationService administration, AuthService auth) {
        this.administration = administration;
        this.auth = auth;
    }

    @GetMapping("/staff")
    List<AdministrationResponse.Staff> staff() {
        return administration.staff();
    }

    @PutMapping("/staff/{id}")
    AdministrationResponse.Staff updateStaff(@PathVariable Long id, @Valid @RequestBody AdministrationRequest.StaffUpdate input) {
        return administration.updateStaff(id, input);
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    ProfileResponse.Profile createStaff(@Valid @RequestBody ProfileRequest.StaffRegistration input) {
        return auth.createStaff(input);
    }
}
