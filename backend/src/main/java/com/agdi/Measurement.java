package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "anthropometric_history")
class Measurement extends GeneratedEntity {
    Long clientId;

    Long recordedById;

    LocalDate measuredOn;

    BigDecimal weightKg;

    BigDecimal heightCm;

    BigDecimal bodyFatPercent;

    BigDecimal muscleMassKg;

    BigDecimal musclePercent;

    BigDecimal waistCm;
}
