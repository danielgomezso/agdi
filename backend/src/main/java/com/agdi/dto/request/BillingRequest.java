package com.agdi.dto.request;

import com.agdi.model.enums.OverdueOverride;
import com.agdi.model.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public final class BillingRequest {
    private BillingRequest() {
    }

    public record RecordPayment(@NotNull PaymentMethod method) {}

    public record ChangeOverride(@NotNull OverdueOverride mode) {}
}
