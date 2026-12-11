package com.agdi.controller;

import java.util.List;
import com.agdi.dto.request.ChangeRequestInput;
import com.agdi.dto.response.ChangeResponse;
import com.agdi.model.enums.ReviewStatus;
import com.agdi.security.Actor;
import com.agdi.service.ChangeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ChangeController {
    private final ChangeService changes;

    ChangeController(ChangeService changes) {
        this.changes = changes;
    }

    @GetMapping("/api/change-requests")
    @PreAuthorize("hasRole('CLIENT')")
    List<ChangeResponse.Request> own(@AuthenticationPrincipal Actor actor) {
        return changes.own(actor.id());
    }

    @PostMapping("/api/change-requests")
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    ChangeResponse.Request submit(@AuthenticationPrincipal Actor actor, @Valid @RequestBody ChangeRequestInput.Create input) {
        return changes.submit(actor.id(), input);
    }

    @GetMapping("/api/admin/change-requests")
    List<ChangeResponse.Request> list(@RequestParam(required = false) ReviewStatus status) {
        return changes.list(status);
    }

    @PutMapping("/api/admin/change-requests/{requestId}/review")
    ChangeResponse.Request review(@AuthenticationPrincipal Actor actor, @PathVariable Long requestId,
                              @Valid @RequestBody ChangeRequestInput.Review input) {
        return changes.review(actor.id(), requestId, input);
    }
}
