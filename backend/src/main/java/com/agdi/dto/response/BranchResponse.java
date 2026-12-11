package com.agdi.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import com.agdi.dto.Schedule;
import com.agdi.model.enums.BranchStatus;
import com.agdi.model.enums.ReservationStatus;

public final class BranchResponse {
    private BranchResponse() {
    }

    public record BranchView(Long id, String name, String address, String phone, String timeZone, BranchStatus status,
                      boolean exceptionallyClosed, int slotCapacity, List<Schedule> schedules, String mapsUrl) {}

    public record Slot(LocalDate date, LocalTime startsAt, LocalTime endsAt, int capacity, int remaining) {}

    public record Week(Long branchId, LocalDate weekStartsOn, LocalDate weekEndsOn, List<Slot> slots) {}

    public record Reservation(Long id, Long branchId, LocalDate date, LocalTime startsAt, LocalTime endsAt, ReservationStatus status) {}
}
