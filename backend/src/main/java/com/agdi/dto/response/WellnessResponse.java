package com.agdi.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.agdi.model.enums.NutritionStatus;

public final class WellnessResponse {
    private WellnessResponse() {
    }

    public record StaffClient(Long id, String firstName, String lastName, Integer age, BigDecimal weightKg, BigDecimal heightCm) {}

    public record MeasurementView(Long id, Long recordedById, LocalDate measuredOn, BigDecimal weightKg, BigDecimal heightCm,
                           BigDecimal bodyFatPercent, BigDecimal muscleMassKg, BigDecimal waistCm, BigDecimal musclePercent) {}

    public record FlagView(boolean enabled) {}

    public record NutritionAccess(boolean globalEnabled, boolean clientEnabled, boolean enabled, Boolean clientOverride) {}

    public record NutritionView(Long id, Long clientId, Long nutritionistId, String title, String guidance, LocalDate startsOn,
                         LocalDate endsOn, NutritionStatus status, String allowedFoods, String restrictedFoods, String mealSchedule) {}
}
