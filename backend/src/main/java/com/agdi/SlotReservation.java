package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "slot_reservations")
class SlotReservation extends GeneratedEntity {
    Long clientId;

    Long branchId;

    LocalDate reservedFor;

    LocalTime startsAt;

    LocalTime endsAt;

    @Enumerated(EnumType.STRING)
    ReservationStatus status;
}
