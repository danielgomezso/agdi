package com.agdi.repository;

import java.util.List;
import java.util.Optional;
import com.agdi.model.entity.Measurement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasurementRepository extends JpaRepository<Measurement, Long> {
    Optional<Measurement> findFirstByClientIdOrderByMeasuredOnDescIdDesc(Long clientId);
    List<Measurement> findByClientIdOrderByMeasuredOnAscIdAsc(Long clientId);
}
