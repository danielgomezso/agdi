package com.agdi;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
class AdministrationController {
    private final AdministrationService administration;
    private final BranchService branches;
    private final LandingService landing;

    AdministrationController(AdministrationService administration, BranchService branches, LandingService landing) {
        this.administration = administration;
        this.branches = branches;
        this.landing = landing;
    }

    @GetMapping("/memberships")
    List<AdministrationService.Membership> memberships() {
        return administration.memberships();
    }

    @GetMapping("/report")
    AdministrationService.Report report(@RequestParam YearMonth month) {
        return administration.report(month);
    }

    @GetMapping("/staff")
    List<AdministrationService.Staff> staff() {
        return administration.staff();
    }

    @PutMapping("/staff/{id}")
    AdministrationService.Staff updateStaff(@PathVariable Long id, @Valid @RequestBody StaffUpdate input) {
        return administration.updateStaff(id, input);
    }

    @PostMapping("/branches")
    @ResponseStatus(HttpStatus.CREATED)
    BranchDtos.BranchView createBranch(@Valid @RequestBody BranchDtos.Details input) {
        return branches.saveBranch(null, input);
    }

    @PutMapping("/branches/{id}")
    BranchDtos.BranchView updateBranch(@PathVariable Long id, @Valid @RequestBody BranchDtos.Details input) {
        return branches.saveBranch(id, input);
    }

    @DeleteMapping("/branches/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBranch(@PathVariable Long id) {
        branches.deleteBranch(id);
    }

    @PutMapping("/packages/{id}")
    ProfileDtos.RegistrationPackage updatePackage(@PathVariable Long id, @Valid @RequestBody PackageUpdate input) {
        return administration.updatePackage(id, input);
    }

    @PutMapping("/landing/entries")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void saveLanding(@RequestBody @Valid Map<
            @NotBlank @Size(max = 60) String, @Size(max = 2000) String> entries) {
        landing.saveEntries(entries);
    }

    record StaffUpdate(@NotEmpty List<@NotNull @Positive Long> branchIds, @NotNull Boolean enabled) {}

    record PackageUpdate(@NotBlank @Size(max = 100) String name,
                         @NotBlank @Size(max = 500) String description,
                         @NotNull @Positive Integer durationDays,
                         @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal price) {}
}
