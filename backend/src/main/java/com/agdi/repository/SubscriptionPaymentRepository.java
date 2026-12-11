package com.agdi.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.SubscriptionPayment;
import com.agdi.model.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubscriptionPaymentRepository extends JpaRepository<SubscriptionPayment, Long> {
    List<SubscriptionPayment> findByClientIdOrderByStartsOnDesc(Long clientId);
    List<SubscriptionPayment> findByPaymentStatusAndPaidOnBetween(
            PaymentStatus status, LocalDate from, LocalDate to);

    @Query("""
            select count(payment) > 0 from SubscriptionPayment payment
            where payment.clientId = :clientId and payment.paymentStatus = com.agdi.model.enums.PaymentStatus.PAID
                and payment.paidOn <= :today and payment.startsOn <= :today
                and (payment.startsOn >= :monthStart or payment.endsOn >= :graceEnd)
            """)
    boolean hasPaidCoverage(@Param("clientId") Long clientId, @Param("monthStart") LocalDate monthStart,
                            @Param("graceEnd") LocalDate graceEnd, @Param("today") LocalDate today);

    @Query("""
            select max(payment.endsOn) from SubscriptionPayment payment where payment.clientId = :clientId
                and payment.paymentStatus = com.agdi.model.enums.PaymentStatus.PAID and payment.startsOn < :monthStart
            """)
    Optional<LocalDate> findLatestPaidEndBefore(@Param("clientId") Long clientId, @Param("monthStart") LocalDate monthStart);

    Optional<SubscriptionPayment> findFirstByClientIdAndPaymentStatusInAndStartsOnBetweenOrderByStartsOnAsc(
            Long clientId, Collection<PaymentStatus> statuses, LocalDate from, LocalDate to);
}
