package com.agdi.model.entity;

import java.time.LocalDate;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "routines")
public class Routine extends GeneratedEntity {
    public Long clientId;

    public Long trainerId;

    public String name;

    public String goal;

    public LocalDate startsOn;

    public LocalDate endsOn;
}
