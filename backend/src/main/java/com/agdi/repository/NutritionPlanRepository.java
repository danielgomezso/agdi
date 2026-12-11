package com.agdi.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.NutritionPlan;
import com.agdi.model.enums.NutritionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NutritionPlanRepository extends JpaRepository<NutritionPlan, Long> {
    List<NutritionPlan> findByClientIdOrderByStartsOnDescIdDesc(Long clientId);

    List<NutritionPlan> findByClientIdAndStatusAndStartsOnLessThanEqualOrderByStartsOnDescIdDesc(
            Long clientId, NutritionStatus status, LocalDate date);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select plan from NutritionPlan plan where plan.id = :id")
    Optional<NutritionPlan> lockById(@Param("id") Long id);
}
