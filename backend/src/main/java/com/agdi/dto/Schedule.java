package com.agdi.dto;

import java.time.LocalTime;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record Schedule(@NotNull @Min(1) @Max(7) Short isoDayOfWeek, @NotNull LocalTime opensAt, @NotNull LocalTime closesAt) {}
