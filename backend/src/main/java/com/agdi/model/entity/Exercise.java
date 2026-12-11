package com.agdi.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "exercise_catalog")
public class Exercise extends GeneratedEntity {
    public String name;

    public String muscleGroup;

    public String equipment;

    public String instructions;
}
