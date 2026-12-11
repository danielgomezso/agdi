package com.agdi.repository;

import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.Routine;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoutineRepository extends JpaRepository<Routine, Long> {
    List<Routine> findByClientIdOrderByStartsOnDescIdDesc(Long clientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select routine from Routine routine where routine.id = :id")
    Optional<Routine> lockById(@Param("id") Long id);
}
