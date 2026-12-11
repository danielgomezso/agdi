package com.agdi.model.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.agdi.model.enums.PaymentMethod;
import com.agdi.model.enums.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "subscriptions_payments")
public class SubscriptionPayment extends GeneratedEntity {
    public Long clientId;

    public Long packageId;

    public LocalDate startsOn;

    public LocalDate endsOn;

    public LocalDate dueOn;

    public BigDecimal amountDue;

    @Column(columnDefinition = "CHAR(3)")
    public String currencyCode;

    @Enumerated(EnumType.STRING)
    public PaymentStatus paymentStatus;

    public LocalDate paidOn;

    @Enumerated(EnumType.STRING)
    public PaymentMethod paymentMethod;
}
