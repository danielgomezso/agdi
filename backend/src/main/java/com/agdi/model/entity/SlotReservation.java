package com.agdi.model.entity;

import java.time.LocalDate;
import java.time.LocalTime;
import com.agdi.model.enums.ReservationStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "slot_reservations")
public class SlotReservation extends GeneratedEntity {
    public Long clientId;

    public Long branchId;

    public LocalDate reservedFor;

    public LocalTime startsAt;

    public LocalTime endsAt;

    @Enumerated(EnumType.STRING)
    public ReservationStatus status;
}
