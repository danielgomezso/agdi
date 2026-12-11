package com.agdi.dto.response;

import java.time.LocalDate;
import java.util.List;
import com.agdi.model.enums.Role;

public final class ProfileResponse {
    private ProfileResponse() {
    }

    public record Token(String accessToken, String tokenType, long expiresIn, Role role) {}

    public record Profile(Long id, String firstName, String lastName, String email, Role role, Long branchId,
                   List<Long> branchIds, LocalDate birthDate, Integer age, LocalDate joinedOn) {}

    public record RegistrationPackage(Long id, String name, String description, int durationDays,
                               java.math.BigDecimal price, String currencyCode) {}
}
