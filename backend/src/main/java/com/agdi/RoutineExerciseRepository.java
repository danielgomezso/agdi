package com.agdi;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface RoutineExerciseRepository extends JpaRepository<RoutineExercise, Long> {
    List<RoutineExercise> findByRoutineIdOrderByIsoDayOfWeekAscExerciseOrderAsc(Long routineId);
    boolean existsByExerciseId(Long exerciseId);
    void deleteByRoutineId(Long routineId);
}
