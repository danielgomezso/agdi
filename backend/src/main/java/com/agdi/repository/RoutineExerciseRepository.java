package com.agdi.repository;

import java.util.List;
import com.agdi.model.entity.RoutineExercise;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoutineExerciseRepository extends JpaRepository<RoutineExercise, Long> {
    List<RoutineExercise> findByRoutineIdOrderByIsoDayOfWeekAscExerciseOrderAsc(Long routineId);
    boolean existsByExerciseId(Long exerciseId);
    void deleteByRoutineId(Long routineId);
}
