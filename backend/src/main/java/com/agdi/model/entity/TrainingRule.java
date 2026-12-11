package com.agdi.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "training_rules")
public class TrainingRule extends GeneratedEntity {
    public String code;

    public String title;

    public String instructions;

    public short displayOrder;

    public Integer setRestSeconds;

    public Integer exerciseRestSeconds;
}
