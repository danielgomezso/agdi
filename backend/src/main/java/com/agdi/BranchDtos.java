package com.agdi;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

final class BranchDtos {
    private BranchDtos() {
    }

    record Schedule(@NotNull @Min(1) @Max(7) Short isoDayOfWeek, @NotNull LocalTime opensAt, @NotNull LocalTime closesAt) {
        static Schedule of(BranchSchedule schedule) {
            return new Schedule(schedule.isoDayOfWeek, schedule.opensAt, schedule.closesAt);
        }
    }

    record BranchView(Long id, String name, String address, String phone, String timeZone, BranchStatus status,
                      boolean exceptionallyClosed, int slotCapacity, List<Schedule> schedules, String mapsUrl) {}

    record Details(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 240) String address,
                   @NotBlank @Size(max = 30) String phone, @NotBlank @Size(max = 64) String timeZone,
                   @Size(max = 500) String mapsUrl, @NotNull Boolean exceptionallyClosed,
                   @NotNull @Valid Availability availability) {}

    record Closure(@NotNull Boolean closed) {}

    record Availability(@NotNull @Min(1) @Max(1000) Integer slotCapacity,
                        @NotEmpty @Size(max = 56) List<@NotNull @Valid Schedule> schedules) {}

    record Slot(LocalDate date, LocalTime startsAt, LocalTime endsAt, int capacity, int remaining) {}

    record Week(Long branchId, LocalDate weekStartsOn, LocalDate weekEndsOn, List<Slot> slots) {}

    record Booking(@NotNull @Positive Long branchId, @NotNull LocalDate date, @NotNull LocalTime startsAt) {}

    record Reservation(Long id, Long branchId, LocalDate date, LocalTime startsAt, LocalTime endsAt, ReservationStatus status) {
        static Reservation of(SlotReservation reservation) {
            return new Reservation(reservation.id, reservation.branchId, reservation.reservedFor,
                    reservation.startsAt, reservation.endsAt, reservation.status);
        }
    }
}
