package com.agdi.controller;

import java.time.LocalDate;
import java.util.List;
import com.agdi.dto.request.BranchRequest;
import com.agdi.dto.response.BranchResponse;
import com.agdi.security.Actor;
import com.agdi.service.BranchService;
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
    List<BranchResponse.BranchView> branches() {
        return branches.branches();
    }

    @GetMapping("/api/branches/{branchId}/slots")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    BranchResponse.Week week(@PathVariable Long branchId,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekOf) {
        return branches.week(branchId, weekOf);
    }

    @PutMapping("/api/admin/branches/{branchId}/closure")
    BranchResponse.BranchView closure(@PathVariable Long branchId, @Valid @RequestBody BranchRequest.Closure input) {
        return branches.changeClosure(branchId, input.closed());
    }

    @PutMapping("/api/admin/branches/{branchId}/availability")
    BranchResponse.BranchView availability(@PathVariable Long branchId, @Valid @RequestBody BranchRequest.Availability input) {
        return branches.changeAvailability(branchId, input);
    }

    @PostMapping("/api/reservations")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    BranchResponse.Reservation book(@AuthenticationPrincipal Actor actor, @Valid @RequestBody BranchRequest.Booking input) {
        return branches.book(actor.id(), input);
    }

    @GetMapping("/api/reservations")
    @PreAuthorize("hasRole('CLIENT')")
    List<BranchResponse.Reservation> reservations(@AuthenticationPrincipal Actor actor) {
        return branches.ownReservations(actor.id());
    }

    @DeleteMapping("/api/reservations/{reservationId}")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@AuthenticationPrincipal Actor actor, @PathVariable Long reservationId) {
        branches.cancel(actor.id(), reservationId);
    }

    @PostMapping("/api/admin/branches")
    @ResponseStatus(HttpStatus.CREATED)
    BranchResponse.BranchView createBranch(@Valid @RequestBody BranchRequest.Details input) {
        return branches.saveBranch(null, input);
    }

    @PutMapping("/api/admin/branches/{id}")
    BranchResponse.BranchView updateBranch(@PathVariable Long id, @Valid @RequestBody BranchRequest.Details input) {
        return branches.saveBranch(id, input);
    }

    @DeleteMapping("/api/admin/branches/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBranch(@PathVariable Long id) {
        branches.deleteBranch(id);
    }
}
