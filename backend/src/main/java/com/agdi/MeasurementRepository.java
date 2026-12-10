package com.agdi;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface MeasurementRepository extends JpaRepository<Measurement, Long> {
    List<Measurement> findByClientIdOrderByMeasuredOnAscIdAsc(Long clientId);
}
