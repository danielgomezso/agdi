package com.agdi;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface TrainingRuleRepository extends JpaRepository<TrainingRule, Long> {
    List<TrainingRule> findAllByOrderByDisplayOrder();
    Optional<TrainingRule> findByCode(String code);
}
