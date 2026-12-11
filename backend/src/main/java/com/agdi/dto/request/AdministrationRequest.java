package com.agdi.dto.request;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public final class AdministrationRequest {
    private AdministrationRequest() {
    }

    public record StaffUpdate(@NotEmpty List<@NotNull @Positive Long> branchIds, @NotNull Boolean enabled) {}

    public record PackageUpdate(@NotBlank @Size(max = 100) String name,
                         @NotBlank @Size(max = 500) String description,
                         @NotNull @Positive Integer durationDays,
                         @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal price) {}
}
