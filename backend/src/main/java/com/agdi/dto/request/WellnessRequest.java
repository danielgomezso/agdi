package com.agdi.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.agdi.model.enums.NutritionStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class WellnessRequest {
    private WellnessRequest() {
    }

    public record MeasurementInput(@NotNull LocalDate measuredOn,
                            @NotNull @Positive @Digits(integer = 4, fraction = 2) BigDecimal weightKg,
                            @NotNull @Positive @Digits(integer = 3, fraction = 2) BigDecimal heightCm,
                            @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal bodyFatPercent,
                            @Positive @Digits(integer = 4, fraction = 2) BigDecimal muscleMassKg,
                            @Positive @Digits(integer = 3, fraction = 2) BigDecimal waistCm,
                            @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal musclePercent) {}

    public record FlagUpdate(@NotNull Boolean enabled) {}

    public record NutritionInput(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 2000) String guidance,
                          @NotNull LocalDate startsOn, LocalDate endsOn, @NotNull NutritionStatus status,
                          @Positive Long nutritionistId, @Size(max = 1000) String allowedFoods,
                          @Size(max = 1000) String restrictedFoods, @Size(max = 2000) String mealSchedule) {}
}
