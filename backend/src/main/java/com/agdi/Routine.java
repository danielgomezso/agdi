package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "routines")
class Routine extends GeneratedEntity {
    Long clientId;

    Long trainerId;

    String name;

    String goal;

    LocalDate startsOn;

    LocalDate endsOn;
}
