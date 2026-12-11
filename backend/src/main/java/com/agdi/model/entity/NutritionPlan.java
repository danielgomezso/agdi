package com.agdi.model.entity;

import java.time.LocalDate;
import com.agdi.model.enums.NutritionStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "nutrition_plans")
public class NutritionPlan extends GeneratedEntity {
    public Long clientId;

    public Long nutritionistId;

    public String title;

    public String guidance;

    public String mealSchedule;

    public String allowedFoods;

    public String restrictedFoods;

    public LocalDate startsOn;

    public LocalDate endsOn;

    @Enumerated(EnumType.STRING)
    public NutritionStatus status;
}
