package com.agdi;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "subscriptions_payments")
class SubscriptionPayment extends GeneratedEntity {
    Long clientId;

    Long packageId;

    LocalDate startsOn;

    LocalDate endsOn;

    LocalDate dueOn;

    BigDecimal amountDue;

    @Column(columnDefinition = "CHAR(3)")
    String currencyCode;

    @Enumerated(EnumType.STRING)
    PaymentStatus paymentStatus;

    LocalDate paidOn;

    @Enumerated(EnumType.STRING)
    PaymentMethod paymentMethod;
}
