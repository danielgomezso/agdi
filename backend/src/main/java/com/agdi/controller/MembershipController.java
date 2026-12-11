package com.agdi.controller;

import java.util.List;
import com.agdi.dto.request.AdministrationRequest;
import com.agdi.dto.response.AdministrationResponse;
import com.agdi.dto.response.ProfileResponse;
import com.agdi.service.AdministrationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
class MembershipController {
    private final AdministrationService administration;

    MembershipController(AdministrationService administration) {
        this.administration = administration;
    }

    @GetMapping("/memberships")
    List<AdministrationResponse.Membership> memberships() {
        return administration.memberships();
    }

    @PutMapping("/packages/{id}")
    ProfileResponse.RegistrationPackage updatePackage(@PathVariable Long id, @Valid @RequestBody AdministrationRequest.PackageUpdate input) {
        return administration.updatePackage(id, input);
    }
}
