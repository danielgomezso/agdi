package com.agdi.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class LandingRequest {
    private LandingRequest() {
    }

    public record Create(@NotBlank @Size(max = 60) String key, @NotBlank @Size(max = 2000) String value) {}

    public record Update(@NotBlank @Size(max = 2000) String value) {}
}
