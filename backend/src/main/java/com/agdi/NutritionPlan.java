package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "nutrition_plans")
class NutritionPlan extends GeneratedEntity {
    Long clientId;

    Long nutritionistId;

    String title;

    String guidance;

    String mealSchedule;

    String allowedFoods;

    String restrictedFoods;

    LocalDate startsOn;

    LocalDate endsOn;

    @Enumerated(EnumType.STRING)
    NutritionStatus status;
}
