package com.agdi.dto.request;

import com.agdi.model.enums.RequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ChangeRequestInput {
    private ChangeRequestInput() {
    }

    public record Create(@NotNull RequestType type, @NotNull @Positive Long targetId, @NotBlank @Size(max = 1000) String details) {}

    public record Review(@NotNull Boolean approved, @Size(max = 1000) String notes) {}
}
