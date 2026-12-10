package com.agdi;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import jakarta.validation.constraints.NotNull;

final class BillingDtos {
    private BillingDtos() {
    }

    record RecordPayment(@NotNull PaymentMethod method) {}

    record ChangeOverride(@NotNull OverdueOverride mode) {}

    record Payment(Long id, Long packageId, LocalDate startsOn, LocalDate endsOn, LocalDate dueOn,
                   BigDecimal amountDue, String currencyCode, PaymentStatus status, LocalDate paidOn, PaymentMethod method) {
        static Payment of(SubscriptionPayment payment) {
            return new Payment(payment.id, payment.packageId, payment.startsOn, payment.endsOn, payment.dueOn,
                    payment.amountDue, payment.currencyCode, payment.paymentStatus, payment.paidOn, payment.paymentMethod);
        }
    }

    record Billing(Long clientId, Long packageId, MembershipStatus status, OverdueOverride override,
                   boolean restricted, LocalDate gracePeriodEndsOn, List<Payment> payments) {}
}
