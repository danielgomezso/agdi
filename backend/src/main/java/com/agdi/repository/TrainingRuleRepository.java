package com.agdi.repository;

import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.TrainingRule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingRuleRepository extends JpaRepository<TrainingRule, Long> {
    List<TrainingRule> findAllByOrderByDisplayOrder();
    Optional<TrainingRule> findByCode(String code);
}
