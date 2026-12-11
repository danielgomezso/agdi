package com.agdi.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import com.agdi.dto.Schedule;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class BranchRequest {
    private BranchRequest() {
    }

    public record Details(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 240) String address,
                   @NotBlank @Size(max = 30) String phone, @NotBlank @Size(max = 64) String timeZone,
                   @Size(max = 500) String mapsUrl, @NotNull Boolean exceptionallyClosed,
                   @NotNull @Valid Availability availability) {}

    public record Closure(@NotNull Boolean closed) {}

    public record Availability(@NotNull @Min(1) @Max(1000) Integer slotCapacity,
                        @NotEmpty @Size(max = 56) List<@NotNull @Valid Schedule> schedules) {}

    public record Booking(@NotNull @Positive Long branchId, @NotNull LocalDate date, @NotNull LocalTime startsAt) {}
}
