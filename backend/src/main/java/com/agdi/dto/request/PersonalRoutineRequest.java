package com.agdi.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class PersonalRoutineRequest {
    private PersonalRoutineRequest() {
    }

    public record DayInput(@NotNull @Size(max = 2000) String exercises) {}
}
