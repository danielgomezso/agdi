package com.agdi;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

final class ProfileDtos {
    private ProfileDtos() {
    }

    record Login(@NotBlank @Email @Size(max = 254) String email,
                 @NotBlank @Size(max = 72) String password) {}

    record Registration(@NotBlank @Size(max = 80) String firstName,
                        @NotBlank @Size(max = 100) String lastName,
                        @NotBlank @Email @Size(max = 254) String email,
                        @NotBlank @Size(min = 12, max = 72) String password,
                        @NotNull @Past LocalDate birthDate, @NotNull @Positive Long branchId,
                        @NotNull @Positive Long packageId) {}

    record StaffRegistration(@NotBlank @Size(max = 80) String firstName,
                             @NotBlank @Size(max = 100) String lastName,
                             @NotBlank @Email @Size(max = 254) String email,
                             @NotBlank @Size(min = 12, max = 72) String password,
                             @NotNull Role role, @NotEmpty List<@NotNull @Positive Long> branchIds) {}

    record UpdateClient(@NotBlank @Size(max = 80) String firstName,
                        @NotBlank @Size(max = 100) String lastName,
                        @NotNull @Past LocalDate birthDate) {}

    record Token(String accessToken, String tokenType, long expiresIn, Role role) {}

    record Profile(Long id, String firstName, String lastName, String email, Role role, Long branchId,
                   List<Long> branchIds, LocalDate birthDate, Integer age, LocalDate joinedOn) {}

    record RegistrationPackage(Long id, String name, String description, int durationDays,
                               java.math.BigDecimal price, String currencyCode) {}
}
