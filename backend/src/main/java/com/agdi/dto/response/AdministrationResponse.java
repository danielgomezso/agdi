package com.agdi.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import com.agdi.model.enums.MembershipStatus;
import com.agdi.model.enums.Role;

public final class AdministrationResponse {
    private AdministrationResponse() {
    }

    public record Membership(Long clientId, Long branchId, Long packageId, MembershipStatus status) {}

    public record OccupiedSlot(Long branchId, LocalDate date, LocalTime startsAt) {}

    public record Report(List<Membership> memberships, Map<String, BigDecimal> income, List<OccupiedSlot> occupied) {}

    public record Staff(Long id, String firstName, String lastName, String email, Role role, List<Long> branchIds, boolean enabled) {}
}
