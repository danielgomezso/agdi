package com.agdi.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import com.agdi.dto.response.BillingResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.mapper.BillingMapper;
import com.agdi.model.entity.ClientProfile;
import com.agdi.model.entity.MembershipPackage;
import com.agdi.model.entity.SubscriptionPayment;
import com.agdi.model.enums.MembershipStatus;
import com.agdi.model.enums.OverdueOverride;
import com.agdi.model.enums.PaymentMethod;
import com.agdi.model.enums.PaymentStatus;
import com.agdi.repository.MembershipPackageRepository;
import com.agdi.repository.SubscriptionPaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BillingService {
    private static final int GRACE_PERIOD_END_DAY = 5;
    private static final EnumSet<PaymentStatus> UNPAID = EnumSet.of(PaymentStatus.PENDING, PaymentStatus.OVERDUE);

    private final Profiles profiles;
    private final SubscriptionPaymentRepository payments;
    private final MembershipPackageRepository packages;
    private final Clock clock;

    BillingService(Profiles profiles, SubscriptionPaymentRepository payments, MembershipPackageRepository packages, Clock clock) {
        this.profiles = profiles;
        this.payments = payments;
        this.packages = packages;
        this.clock = clock;
    }

    public BillingResponse.Billing billing(Long clientId) {
        return view(profiles.clientProfile(clientId), LocalDate.now(clock));
    }

    @Transactional
    public BillingResponse.Payment recordPayment(Long clientId, PaymentMethod method) {
        ClientProfile client = profiles.lockClient(clientId);
        LocalDate today = LocalDate.now(clock);
        if (client.membershipStatus == MembershipStatus.INACTIVE) {
            throw ApiErrors.conflict("Membership is inactive");
        }
        if (hasCoverage(client, today)) {
            throw ApiErrors.conflict("A payment already covers this billing month");
        }
        SubscriptionPayment payment = currentCharge(client, today);
        payment.paymentStatus = PaymentStatus.PAID;
        payment.paidOn = today;
        payment.paymentMethod = method;
        payments.save(payment);
        client.membershipStatus = status(client, today);
        return BillingMapper.toPayment(payment);
    }

    @Transactional
    public BillingResponse.Billing changeOverride(Long clientId, OverdueOverride mode) {
        ClientProfile client = profiles.lockClient(clientId);
        if (client.membershipStatus == MembershipStatus.INACTIVE) throw ApiErrors.conflict("Membership is inactive");
        client.overdueOverride = mode;
        client.membershipStatus = status(client, LocalDate.now(clock));
        return view(client, LocalDate.now(clock));
    }

    @Transactional
    public void refresh(Long clientId, LocalDate today) {
        ClientProfile client = profiles.lockClient(clientId);
        if (client.membershipStatus == MembershipStatus.INACTIVE || client.joinedOn.isAfter(today)) {
            return;
        }
        client.membershipStatus = status(client, today);
        if (client.membershipStatus == MembershipStatus.OVERDUE) {
            SubscriptionPayment charge = currentCharge(client, today);
            charge.paymentStatus = PaymentStatus.OVERDUE;
            payments.save(charge);
        }
    }

    boolean restricted(ClientProfile client) {
        return restricted(client, status(client, LocalDate.now(clock)));
    }

    public void requireUnrestricted(ClientProfile client) {
        if (restricted(client)) {
            throw ApiErrors.forbidden("Membership restrictions prevent editing");
        }
    }

    private BillingResponse.Billing view(ClientProfile client, LocalDate today) {
        MembershipStatus status = status(client, today);
        List<BillingResponse.Payment> history = payments.findByClientIdOrderByStartsOnDesc(client.userId)
                .stream().map(BillingMapper::toPayment).toList();
        return new BillingResponse.Billing(client.userId, client.packageId, status, client.overdueOverride,
                restricted(client, status), today.withDayOfMonth(GRACE_PERIOD_END_DAY), history);
    }

    private boolean restricted(ClientProfile client, MembershipStatus status) {
        return status == MembershipStatus.INACTIVE || switch (client.overdueOverride) {
            case AUTOMATIC -> status == MembershipStatus.OVERDUE;
            case WAIVED -> false;
            case ENFORCED -> true;
        };
    }

    public MembershipStatus status(ClientProfile client, LocalDate today) {
        if (client.membershipStatus == MembershipStatus.INACTIVE) {
            return MembershipStatus.INACTIVE;
        }
        if (client.overdueOverride == OverdueOverride.ENFORCED) return MembershipStatus.SUSPENDED;
        return today.getDayOfMonth() > GRACE_PERIOD_END_DAY && !hasCoverage(client, today)
                ? MembershipStatus.OVERDUE : MembershipStatus.ACTIVE;
    }

    private boolean hasCoverage(ClientProfile client, LocalDate today) {
        return payments.hasPaidCoverage(client.userId, today.withDayOfMonth(1), today.withDayOfMonth(GRACE_PERIOD_END_DAY), today);
    }

    private SubscriptionPayment currentCharge(ClientProfile client, LocalDate today) {
        LocalDate monthStart = today.withDayOfMonth(1);
        SubscriptionPayment charge = payments.findFirstByClientIdAndPaymentStatusInAndStartsOnBetweenOrderByStartsOnAsc(
                        client.userId, UNPAID, monthStart, today)
                .orElseGet(SubscriptionPayment::new);
        MembershipPackage plan = packages.findById(client.packageId).orElseThrow();
        if (charge.id == null) {
            charge.clientId = client.userId;
            charge.startsOn = client.joinedOn.isAfter(monthStart) ? client.joinedOn : monthStart;
            LocalDate previousCoverageEnds = payments.findLatestPaidEndBefore(client.userId, monthStart).orElse(null);
            if (previousCoverageEnds != null && !previousCoverageEnds.isBefore(charge.startsOn)) {
                charge.startsOn = previousCoverageEnds.plusDays(1);
            }
            charge.dueOn = monthStart;
        }
        if (!plan.id.equals(charge.packageId)) {
            charge.packageId = plan.id;
            charge.endsOn = charge.startsOn.plusDays(plan.durationDays - 1L);
            charge.amountDue = plan.price;
            charge.currencyCode = plan.currencyCode;
        }
        return charge;
    }
}
