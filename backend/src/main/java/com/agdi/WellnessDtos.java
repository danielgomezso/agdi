package com.agdi;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

final class WellnessDtos {
    private WellnessDtos() {
    }

    record StaffClient(Long id, String firstName, String lastName, Integer age, BigDecimal weightKg, BigDecimal heightCm) {}

    record MeasurementInput(@NotNull LocalDate measuredOn,
                            @NotNull @Positive @Digits(integer = 4, fraction = 2) BigDecimal weightKg,
                            @NotNull @Positive @Digits(integer = 3, fraction = 2) BigDecimal heightCm,
                            @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal bodyFatPercent,
                            @Positive @Digits(integer = 4, fraction = 2) BigDecimal muscleMassKg,
                            @Positive @Digits(integer = 3, fraction = 2) BigDecimal waistCm,
                            @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal musclePercent) {}

    record MeasurementView(Long id, Long recordedById, LocalDate measuredOn, BigDecimal weightKg, BigDecimal heightCm,
                           BigDecimal bodyFatPercent, BigDecimal muscleMassKg, BigDecimal waistCm, BigDecimal musclePercent) {
        static MeasurementView of(Measurement measurement) {
            return new MeasurementView(measurement.id, measurement.recordedById, measurement.measuredOn,
                    measurement.weightKg, measurement.heightCm, measurement.bodyFatPercent, measurement.muscleMassKg,
                    measurement.waistCm, measurement.musclePercent);
        }
    }

    record FlagUpdate(@NotNull Boolean enabled) {}

    record FlagView(boolean enabled) {}

    record NutritionAccess(boolean globalEnabled, boolean clientEnabled, boolean enabled, Boolean clientOverride) {}

    record NutritionInput(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 2000) String guidance,
                          @NotNull LocalDate startsOn, LocalDate endsOn, @NotNull NutritionStatus status,
                          @Positive Long nutritionistId, @Size(max = 1000) String allowedFoods,
                          @Size(max = 1000) String restrictedFoods, @Size(max = 2000) String mealSchedule) {}

    record NutritionView(Long id, Long clientId, Long nutritionistId, String title, String guidance, LocalDate startsOn,
                         LocalDate endsOn, NutritionStatus status, String allowedFoods, String restrictedFoods, String mealSchedule) {
        static NutritionView of(NutritionPlan plan) {
            return new NutritionView(plan.id, plan.clientId, plan.nutritionistId, plan.title, plan.guidance,
                    plan.startsOn, plan.endsOn, plan.status, plan.allowedFoods, plan.restrictedFoods, plan.mealSchedule);
        }
    }
}
