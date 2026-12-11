package com.agdi.mapper;

import com.agdi.dto.response.BillingResponse;
import com.agdi.model.entity.SubscriptionPayment;

public final class BillingMapper {
    private BillingMapper() {
    }

    public static BillingResponse.Payment toPayment(SubscriptionPayment payment) {
        return new BillingResponse.Payment(payment.id, payment.packageId, payment.startsOn, payment.endsOn, payment.dueOn,
                payment.amountDue, payment.currencyCode, payment.paymentStatus, payment.paidOn, payment.paymentMethod);
    }
}
