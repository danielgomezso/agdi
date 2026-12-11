package com.agdi.model.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "anthropometric_history")
public class Measurement extends GeneratedEntity {
    public Long clientId;

    public Long recordedById;

    public LocalDate measuredOn;

    public BigDecimal weightKg;

    public BigDecimal heightCm;

    public BigDecimal bodyFatPercent;

    public BigDecimal muscleMassKg;

    public BigDecimal musclePercent;

    public BigDecimal waistCm;
}
