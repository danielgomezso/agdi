package com.agdi.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.agdi.model.enums.MembershipStatus;
import com.agdi.model.enums.OverdueOverride;
import com.agdi.model.enums.PaymentMethod;
import com.agdi.model.enums.PaymentStatus;

public final class BillingResponse {
    private BillingResponse() {
    }

    public record Payment(Long id, Long packageId, LocalDate startsOn, LocalDate endsOn, LocalDate dueOn,
                   BigDecimal amountDue, String currencyCode, PaymentStatus status, LocalDate paidOn, PaymentMethod method) {}

    public record Billing(Long clientId, Long packageId, MembershipStatus status, OverdueOverride override,
                   boolean restricted, LocalDate gracePeriodEndsOn, List<Payment> payments) {}
}
