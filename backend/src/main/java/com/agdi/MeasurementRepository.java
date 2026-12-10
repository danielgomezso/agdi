package com.agdi;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface MeasurementRepository extends JpaRepository<Measurement, Long> {
    Optional<Measurement> findFirstByClientIdOrderByMeasuredOnDescIdDesc(Long clientId);
    List<Measurement> findByClientIdOrderByMeasuredOnAscIdAsc(Long clientId);
}
