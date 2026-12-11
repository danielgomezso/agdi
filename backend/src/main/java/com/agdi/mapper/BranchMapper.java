package com.agdi.mapper;

import com.agdi.dto.Schedule;
import com.agdi.dto.response.BranchResponse;
import com.agdi.model.entity.BranchSchedule;
import com.agdi.model.entity.SlotReservation;

public final class BranchMapper {
    private BranchMapper() {
    }

    public static Schedule toSchedule(BranchSchedule schedule) {
        return new Schedule(schedule.isoDayOfWeek, schedule.opensAt, schedule.closesAt);
    }

    public static BranchResponse.Reservation toReservation(SlotReservation reservation) {
        return new BranchResponse.Reservation(reservation.id, reservation.branchId, reservation.reservedFor,
                reservation.startsAt, reservation.endsAt, reservation.status);
    }
}
