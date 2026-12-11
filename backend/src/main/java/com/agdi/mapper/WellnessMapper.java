package com.agdi.mapper;

import com.agdi.dto.response.WellnessResponse;
import com.agdi.model.entity.Measurement;
import com.agdi.model.entity.NutritionPlan;

public final class WellnessMapper {
    private WellnessMapper() {
    }

    public static WellnessResponse.MeasurementView toMeasurementView(Measurement measurement) {
        return new WellnessResponse.MeasurementView(measurement.id, measurement.recordedById, measurement.measuredOn,
                measurement.weightKg, measurement.heightCm, measurement.bodyFatPercent, measurement.muscleMassKg,
                measurement.waistCm, measurement.musclePercent);
    }

    public static WellnessResponse.NutritionView toNutritionView(NutritionPlan plan) {
        return new WellnessResponse.NutritionView(plan.id, plan.clientId, plan.nutritionistId, plan.title, plan.guidance,
                plan.startsOn, plan.endsOn, plan.status, plan.allowedFoods, plan.restrictedFoods, plan.mealSchedule);
    }
}
