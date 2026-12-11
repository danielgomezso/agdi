package com.agdi.dto.request;

import java.time.LocalDate;
import java.util.List;
import com.agdi.model.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ProfileRequest {
    private ProfileRequest() {
    }

    public record Login(@NotBlank @Email @Size(max = 254) String email,
                 @NotBlank @Size(max = 72) String password) {}

    public record Registration(@NotBlank @Size(max = 80) String firstName,
                        @NotBlank @Size(max = 100) String lastName,
                        @NotBlank @Email @Size(max = 254) String email,
                        @NotBlank @Size(min = 8, max = 72) String password,
                        @NotNull @Past LocalDate birthDate, @NotNull @Positive Long branchId,
                        @NotNull @Positive Long packageId) {}

    public record StaffRegistration(@NotBlank @Size(max = 80) String firstName,
                             @NotBlank @Size(max = 100) String lastName,
                             @NotBlank @Email @Size(max = 254) String email,
                             @NotBlank @Size(min = 12, max = 72) String password,
                             @NotNull Role role, @NotEmpty List<@NotNull @Positive Long> branchIds) {}

    public record UpdateClient(@NotBlank @Size(max = 80) String firstName,
                        @NotBlank @Size(max = 100) String lastName,
                        @NotNull @Past LocalDate birthDate) {}
}
