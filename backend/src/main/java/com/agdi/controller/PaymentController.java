package com.agdi.controller;

import com.agdi.dto.request.BillingRequest;
import com.agdi.dto.response.BillingResponse;
import com.agdi.security.Actor;
import com.agdi.service.BillingService;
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
class PaymentController {
    private final BillingService billing;

    PaymentController(BillingService billing) {
        this.billing = billing;
    }

    @GetMapping("/api/billing")
    @PreAuthorize("hasRole('CLIENT')")
    BillingResponse.Billing own(@AuthenticationPrincipal Actor actor) {
        return billing.billing(actor.id());
    }

    @GetMapping("/api/admin/clients/{clientId}/billing")
    @PreAuthorize("hasRole('ADMIN')")
    BillingResponse.Billing client(@PathVariable Long clientId) {
        return billing.billing(clientId);
    }

    @PostMapping("/api/admin/clients/{clientId}/payments")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    BillingResponse.Payment payment(@PathVariable Long clientId, @Valid @RequestBody BillingRequest.RecordPayment input) {
        return billing.recordPayment(clientId, input.method());
    }

    @PutMapping("/api/admin/clients/{clientId}/overdue-override")
    @PreAuthorize("hasRole('ADMIN')")
    BillingResponse.Billing override(@PathVariable Long clientId, @Valid @RequestBody BillingRequest.ChangeOverride input) {
        return billing.changeOverride(clientId, input.mode());
    }
}
