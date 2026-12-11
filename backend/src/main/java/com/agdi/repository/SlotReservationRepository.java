package com.agdi.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.SlotReservation;
import com.agdi.model.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SlotReservationRepository extends JpaRepository<SlotReservation, Long> {
    List<SlotReservation> findByReservedForBetweenAndStatusIn(
            LocalDate from, LocalDate to, Collection<ReservationStatus> statuses);

    List<SlotReservation> findByBranchIdAndReservedForBetweenAndStatusIn(
            Long branchId, LocalDate from, LocalDate to, Collection<ReservationStatus> statuses);

    Optional<SlotReservation> findByClientIdAndBranchIdAndReservedForAndStartsAt(
            Long clientId, Long branchId, LocalDate date, LocalTime startsAt);

    boolean existsByClientIdAndReservedForAndStatusInAndStartsAtLessThanAndEndsAtGreaterThan(
            Long clientId, LocalDate date, Collection<ReservationStatus> statuses, LocalTime endsAt, LocalTime startsAt);

    List<SlotReservation> findByBranchIdAndReservedForGreaterThanEqualAndStatus(Long branchId, LocalDate date, ReservationStatus status);

    List<SlotReservation> findByClientIdOrderByReservedForDescStartsAtDesc(Long clientId);
}
