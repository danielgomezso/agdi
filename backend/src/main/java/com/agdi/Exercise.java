package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "exercise_catalog")
class Exercise extends GeneratedEntity {
    String name;

    String muscleGroup;

    String equipment;

    String instructions;
}
