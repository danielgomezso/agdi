package com.agdi;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BranchController {
    private final BranchService branches;

    BranchController(BranchService branches) {
        this.branches = branches;
    }

    @GetMapping("/api/branches")
    List<BranchDtos.BranchView> branches() {
        return branches.branches();
    }

    @GetMapping("/api/branches/{branchId}/slots")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    BranchDtos.Week week(@PathVariable Long branchId,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekOf) {
        return branches.week(branchId, weekOf);
    }

    @PutMapping("/api/admin/branches/{branchId}/closure")
    BranchDtos.BranchView closure(@PathVariable Long branchId, @Valid @RequestBody BranchDtos.Closure input) {
        return branches.changeClosure(branchId, input.closed());
    }

    @PutMapping("/api/admin/branches/{branchId}/availability")
    BranchDtos.BranchView availability(@PathVariable Long branchId, @Valid @RequestBody BranchDtos.Availability input) {
        return branches.changeAvailability(branchId, input);
    }

    @PostMapping("/api/reservations")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    BranchDtos.Reservation book(@AuthenticationPrincipal Actor actor, @Valid @RequestBody BranchDtos.Booking input) {
        return branches.book(actor.id(), input);
    }

    @GetMapping("/api/reservations")
    @PreAuthorize("hasRole('CLIENT')")
    List<BranchDtos.Reservation> reservations(@AuthenticationPrincipal Actor actor) {
        return branches.ownReservations(actor.id());
    }

    @DeleteMapping("/api/reservations/{reservationId}")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@AuthenticationPrincipal Actor actor, @PathVariable Long reservationId) {
        branches.cancel(actor.id(), reservationId);
    }
}
